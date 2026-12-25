package push

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// DailyLimit is the most pushes one player gets in a day, automatic and one-off together.
	DailyLimit = 2
	// PersonalLimit is the most pushes about other players one player gets in a day. They do not
	// count against DailyLimit, which would swallow a friend request.
	PersonalLimit = 30
	// One round of the worker takes this many pushes of each sort at most.
	dueBatch = 20
	// A class can have 200 students, who all hear of new work at once.
	personalBatch = 200
	// A push about another player that could not leave for this long is no news any more.
	personalLife = 24 * time.Hour
	// The counts and runs of older days are of no use to anyone.
	daysKept = 7 * 24 * time.Hour

	// The screens a tap on a push opens. The app knows the same names.
	OpensNextRound = "next_round"
	OpensDaily     = "daily"
	OpensEvent     = "event"
	OpensHome      = "home"

	// The kinds of automatic pushes. Each has a switch in the admin panel.
	KindDuels       = "duels"
	KindNewLevels   = "new_levels"
	KindReportFixed = "report_fixed"
	KindFriends     = "friends"
	KindClasses     = "classes"

	runStreakWarning = "streak_warning"
	runLeagueResult  = "league_result"
	audienceAll      = "all"
	audienceAtRisk   = "streak_at_risk"
	audienceLeague   = "league_ended"

	streakWarningTitle = "আজ না খেললে আপনার স্ট্রিক ভেঙে যাবে!"
	leagueResultTitle  = "গত সপ্তাহের লিগের রেজাল্ট এসেছে! দেখে নিন"
	// The league result goes out in the morning of the day a new week starts.
	leagueResultHour = 9
)

// Sender hands a push to the push service.
type Sender interface {
	Send(ctx context.Context, tokens []string, title, opens string) error
	// SendData hands over a push without a notification: the app draws it, with its buttons.
	SendData(ctx context.Context, tokens []string, data map[string]string) error
}

// Delivery sends the pushes whose time has come.
type Delivery struct {
	db     *pgxpool.Pool
	sender Sender
	logger *slog.Logger
	now    func() time.Time
}

func NewDelivery(db *pgxpool.Pool, sender Sender, logger *slog.Logger, now func() time.Time) *Delivery {
	return &Delivery{db: db, sender: sender, logger: logger, now: now}
}

// Forget drops the address of a phone the push service calls dead.
func Forget(db *pgxpool.Pool, logger *slog.Logger) func(ctx context.Context, token string) {
	return func(ctx context.Context, token string) {
		if err := store.New(db).ForgetPushToken(ctx, token); err != nil {
			logger.ErrorContext(ctx, "forget push token failed", "err", err)
		}
	}
}

// Run sends due pushes until ctx is cancelled.
func (d *Delivery) Run(ctx context.Context, interval time.Duration) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			if n, err := d.DeliverDue(ctx); err != nil {
				d.logger.ErrorContext(ctx, "push delivery failed", "err", err)
			} else if n > 0 {
				d.logger.InfoContext(ctx, "sent pushes", "count", n)
			}
		}
	}
}

// outgoing is a push that is marked as sent and now has to leave.
type outgoing struct {
	title, opens string
	tokens       []string
}

// round is one pass of the worker: what it does in the database, and what has to leave after.
type round struct {
	q     *store.Queries
	now   time.Time
	today time.Time
	batch []outgoing
}

// DeliverDue sends every push whose time has come and returns how many it sent: the one-off
// pushes and messages of the admin panel, the automatic pushes that wait, and the streak warning.
//
// A push is marked as sent before it leaves. Should the server stop in between, the push
// is lost rather than sent twice: a missed notification is forgiven sooner than a double one.
func (d *Delivery) DeliverDue(ctx context.Context) (int, error) {
	now := d.now()
	r := &round{now: now, today: game.DhakaDay(now)}

	err := pgx.BeginFunc(ctx, d.db, func(tx pgx.Tx) error {
		r.q = store.New(tx)
		settings, err := loadSettings(ctx, r.q)
		if err != nil {
			return err
		}
		if err := r.oneOffs(ctx); err != nil {
			return err
		}
		if err := r.announcements(ctx); err != nil {
			return err
		}
		if err := r.automatic(ctx, settings); err != nil {
			return err
		}
		if err := r.streakWarning(ctx, settings); err != nil {
			return err
		}
		if err := r.leagueResult(ctx, settings); err != nil {
			return err
		}
		before := r.today.Add(-daysKept)
		if err := r.q.DeleteOldPushCounts(ctx, before); err != nil {
			return fmt.Errorf("delete old push counts: %w", err)
		}
		if err := r.q.DeleteOldPushRuns(ctx, before); err != nil {
			return fmt.Errorf("delete old push runs: %w", err)
		}
		return nil
	})
	if err != nil {
		return 0, err
	}

	for _, out := range r.batch {
		if len(out.tokens) == 0 {
			continue
		}
		if err := d.sender.Send(ctx, out.tokens, out.title, out.opens); err != nil {
			d.logger.ErrorContext(ctx, "push did not go out", "err", err, "title", out.title)
		}
	}
	return len(r.batch), nil
}

// toAudience queues a push for a group of players and returns how many players it reaches.
func (r *round) toAudience(ctx context.Context, audience, title, opens string) (int32, error) {
	targets, err := r.q.ListPushTargets(ctx, store.ListPushTargetsParams{Audience: audience, Today: r.today, DailyLimit: DailyLimit})
	if err != nil {
		return 0, fmt.Errorf("list push targets: %w", err)
	}
	// A player with two phones counts once.
	seen := map[uuid.UUID]bool{}
	var players []uuid.UUID
	out := outgoing{title: title, opens: opens}
	for _, target := range targets {
		if !seen[target.UserID] {
			seen[target.UserID] = true
			players = append(players, target.UserID)
		}
		out.tokens = append(out.tokens, target.Token)
	}
	if err := r.count(ctx, players); err != nil {
		return 0, err
	}
	r.batch = append(r.batch, out)
	return int32(len(players)), nil
}

// toPlayer queues a push for one player, unless they had their pushes for today.
func (r *round) toPlayer(ctx context.Context, userID uuid.UUID, title, opens string) error {
	tokens, err := r.q.ListPushTokensOfUser(ctx, store.ListPushTokensOfUserParams{UserID: userID, Today: r.today, DailyLimit: DailyLimit})
	if err != nil {
		return fmt.Errorf("list push tokens: %w", err)
	}
	if len(tokens) == 0 {
		return nil
	}
	if err := r.count(ctx, []uuid.UUID{userID}); err != nil {
		return err
	}
	r.batch = append(r.batch, outgoing{title: title, opens: opens, tokens: tokens})
	return nil
}

func (r *round) count(ctx context.Context, players []uuid.UUID) error {
	if len(players) == 0 {
		return nil
	}
	if err := r.q.CountPushes(ctx, store.CountPushesParams{UserIds: players, Today: r.today}); err != nil {
		return fmt.Errorf("count pushes: %w", err)
	}
	return nil
}

// oneOffs takes the pushes the team scheduled in the admin panel.
func (r *round) oneOffs(ctx context.Context) error {
	due, err := r.q.LockDuePushes(ctx, store.LockDuePushesParams{Now: r.now, MaxRows: dueBatch})
	if err != nil {
		return fmt.Errorf("find due pushes: %w", err)
	}
	for _, push := range due {
		reached, err := r.toAudience(ctx, push.Audience, push.TitleBn, push.Opens)
		if err != nil {
			return err
		}
		if err := r.q.MarkPushSent(ctx, store.MarkPushSentParams{ID: push.ID, SentAt: r.now, Reached: &reached}); err != nil {
			return fmt.Errorf("mark push sent: %w", err)
		}
	}
	return nil
}

// announcements takes the published messages that were written to go out as a push too.
func (r *round) announcements(ctx context.Context) error {
	due, err := r.q.LockAnnouncementPushes(ctx, store.LockAnnouncementPushesParams{Now: r.now, MaxRows: dueBatch})
	if err != nil {
		return fmt.Errorf("find announcement pushes: %w", err)
	}
	for _, message := range due {
		if _, err := r.toAudience(ctx, message.Audience, message.TitleBn, opensOfAction(message.Action)); err != nil {
			return err
		}
		if err := r.q.MarkAnnouncementPushed(ctx, store.MarkAnnouncementPushedParams{ID: message.ID, SentAt: r.now}); err != nil {
			return fmt.Errorf("mark announcement pushed: %w", err)
		}
	}
	return nil
}

// opensOfAction turns the button of a message into the screen its push opens.
func opensOfAction(action *string) string {
	if action == nil {
		return OpensHome
	}
	switch *action {
	case "play":
		return OpensNextRound
	case "event":
		return OpensEvent
	case "reminder":
		return OpensDaily
	default:
		return OpensHome
	}
}

// automatic takes the pushes other parts of the server left waiting. One whose switch is
// off is dropped.
func (r *round) automatic(ctx context.Context, settings settings) error {
	waiting, err := r.q.LockPushOutbox(ctx, dueBatch)
	if err != nil {
		return fmt.Errorf("read push outbox: %w", err)
	}
	ids := make([]uuid.UUID, 0, len(waiting))
	for _, push := range waiting {
		ids = append(ids, push.ID)
		if !settings.allows(push.Kind) {
			continue
		}
		if push.UserID == nil {
			_, err = r.toAudience(ctx, audienceAll, push.TitleBn, push.Opens)
		} else {
			err = r.toPlayer(ctx, *push.UserID, push.TitleBn, push.Opens)
		}
		if err != nil {
			return err
		}
	}
	if len(ids) == 0 {
		return nil
	}
	if err := r.q.DeletePushOutbox(ctx, ids); err != nil {
		return fmt.Errorf("clear push outbox: %w", err)
	}
	return nil
}

// streakWarning tells the players whose streak ends at midnight, once in the evening.
func (r *round) streakWarning(ctx context.Context, settings settings) error {
	if !settings.StreakWarning || game.DhakaHour(r.now) < settings.StreakWarningHour {
		return nil
	}
	claimed, err := r.q.ClaimPushRun(ctx, store.ClaimPushRunParams{Kind: runStreakWarning, Day: r.today})
	if err != nil {
		return fmt.Errorf("claim streak warning: %w", err)
	}
	if claimed == 0 {
		return nil
	}
	_, err = r.toAudience(ctx, audienceAtRisk, streakWarningTitle, OpensNextRound)
	return err
}

// leagueResult tells the players of last week's leagues that the week is over, on the
// morning the new week starts. The app shows how it ended when they open it.
func (r *round) leagueResult(ctx context.Context, settings settings) error {
	if !settings.LeagueResult || !r.today.Equal(game.WeekStart(r.today)) || game.DhakaHour(r.now) < leagueResultHour {
		return nil
	}
	claimed, err := r.q.ClaimPushRun(ctx, store.ClaimPushRunParams{Kind: runLeagueResult, Day: r.today})
	if err != nil {
		return fmt.Errorf("claim league result: %w", err)
	}
	if claimed == 0 {
		return nil
	}
	_, err = r.toAudience(ctx, audienceLeague, leagueResultTitle, OpensHome)
	return err
}

// settings is what the admin panel decides about automatic pushes.
type settings struct {
	StreakWarning     bool `json:"streak_warning"`
	NewLevels         bool `json:"new_levels"`
	Duels             bool `json:"duels"`
	Friends           bool `json:"friends"`
	Classes           bool `json:"classes"`
	ReportFixed       bool `json:"report_fixed"`
	LeagueResult      bool `json:"league_result"`
	StreakWarningHour int  `json:"streak_warning_hour"`
}

func (s settings) allows(kind string) bool {
	switch kind {
	case KindDuels:
		return s.Duels
	case KindFriends:
		return s.Friends
	case KindClasses:
		return s.Classes
	case KindNewLevels:
		return s.NewLevels
	case KindReportFixed:
		return s.ReportFixed
	default:
		return false
	}
}

// loadSettings reads the switches over the defaults of a fresh installation: every push on,
// the streak warning at ten in the evening.
func loadSettings(ctx context.Context, q *store.Queries) (settings, error) {
	s := settings{
		StreakWarning: true, NewLevels: true, Duels: true, Friends: true, Classes: true,
		ReportFixed: true, LeagueResult: true, StreakWarningHour: 22,
	}
	for _, key := range []string{"push", "game"} {
		raw, err := q.GetAppConfig(ctx, key)
		if errors.Is(err, pgx.ErrNoRows) {
			continue
		}
		if err != nil {
			return settings{}, fmt.Errorf("load push settings: %w", err)
		}
		// A row that cannot be read keeps the defaults.
		_ = json.Unmarshal(raw, &s)
	}
	return s, nil
}

// Enqueue leaves an automatic push for one player with the delivery worker. Call it with the
// queries of the transaction that makes the change the push tells of.
func Enqueue(ctx context.Context, q *store.Queries, kind string, userID uuid.UUID, title, opens string) error {
	return q.EnqueuePush(ctx, store.EnqueuePushParams{Kind: kind, UserID: &userID, TitleBn: fit(title), Opens: opens})
}

// EnqueueForAll leaves an automatic push for every player.
func EnqueueForAll(ctx context.Context, q *store.Queries, kind, title, opens string) error {
	return q.EnqueuePush(ctx, store.EnqueuePushParams{Kind: kind, TitleBn: fit(title), Opens: opens})
}

// EnqueueForPlayers leaves the same automatic push for several players.
func EnqueueForPlayers(ctx context.Context, q *store.Queries, kind string, userIDs []uuid.UUID, title, opens string) error {
	if len(userIDs) == 0 {
		return nil
	}
	return q.EnqueuePushes(ctx, store.EnqueuePushesParams{Kind: kind, UserIds: userIDs, TitleBn: fit(title), Opens: opens})
}

// A notification shows about this many letters before the phone cuts it.
const maxTitle = 65

func fit(title string) string {
	runes := []rune(title)
	if len(runes) <= maxTitle {
		return title
	}
	return string(runes[:maxTitle-1]) + "…"
}
