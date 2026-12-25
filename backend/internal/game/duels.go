package game

import (
	"bytes"
	"context"
	"crypto/rand"
	"encoding/json"
	"errors"
	"fmt"
	"slices"
	"strings"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

var (
	ErrDuelNotFound    = errors.New("duel not found")
	ErrDuelSelf        = errors.New("cannot duel oneself")
	ErrDuelLevelLocked = errors.New("duel level not opened by both players")
	ErrDuelNotReady    = errors.New("too few questions for a duel")
	ErrDuelOver        = errors.New("duel is over")
	ErrDuelPartDone    = errors.New("duel part already played")
	ErrDuelNotStarted  = errors.New("duel part not started")
	ErrDuelWrongTurn   = errors.New("not the next duel question")
	ErrDuelNotAccepted = errors.New("the called player has not said yes")
	ErrDuelNotYours    = errors.New("only the called player can accept a duel")
	ErrDuelAccepted    = errors.New("duel is already accepted")
)

const (
	// DuelSize is how many questions a duel asks both players.
	DuelSize = 5
	// DuelTimeLimit is the time one player has for their part.
	DuelTimeLimit = 2 * time.Minute
	// DuelOpenFor is how long an invitation waits for an answer, and after a yes how long
	// the two have to play their parts.
	DuelOpenFor = 24 * time.Hour
	// DuelPaidPerDay is how many duels a day pay XP and coins. More can be
	// played for fun, so two friends cannot farm the league with duels.
	DuelPaidPerDay = 3

	// A last answer may arrive this long after the time is up. It is short, so
	// the player who ran out of time sees how the duel stands at once.
	duelGrace = 2 * time.Second

	duelXPPerCorrect = 10
	duelXPWinBonus   = 30
	duelXPDrawBonus  = 15
	duelCoinsWin     = 30
	duelCoinsDraw    = 15

	duelCodeLen        = 6
	duelCodeAlphabet   = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
	duelCodeTries      = 5
	duelListSize       = 20
	duelSweepSize      = 100
	maxDuelAnswerItems = 8
	coinReasonDuel     = "duel"
)

// Where a duel stands.
const (
	DuelOpen    = "open"
	DuelSettled = "settled"
	DuelExpired = "expired"
)

// What one player has done with their part of a duel.
const (
	DuelSideWaiting = "waiting"
	DuelSidePlaying = "playing"
	DuelSideDone    = "done"
)

// How a settled duel ended for the player who asks.
const (
	DuelWon  = "won"
	DuelLost = "lost"
	DuelDraw = "draw"
)

// DuelSide is one player's half of a duel.
type DuelSide struct {
	UserID      uuid.UUID
	DisplayName string
	Avatar      *string
	Frame       *string
	State       string
	// Marks holds right or wrong for the answered questions, in order. The
	// other player's marks stay empty until that player is done.
	Marks        []bool
	CorrectCount int
	// Seconds is how long the part took; 0 until it is done.
	Seconds int
	XP      int
	Coins   int
}

// Duel is a duel as one of its two players sees it.
type Duel struct {
	Code string
	// LevelNumber is nil for a mix of the levels both players have opened.
	LevelNumber  *int
	LevelTitleBn *string
	LevelTitleEn *string
	State        string
	// Outcome is empty until the duel is settled, and after one that ran out.
	Outcome string
	Sent    bool
	// Accepted is true once the called player said yes. Nobody plays before that.
	Accepted bool
	// Declined is true when the called player said no or the challenger took the duel back.
	Declined  bool
	CreatedAt time.Time
	ExpiresAt time.Time
	Me        DuelSide
	Opponent  DuelSide
	// Wins and Losses count every finished duel between the two.
	Wins   int
	Losses int
}

// DuelPlay is the player's running part: the questions without the answer key.
type DuelPlay struct {
	Duel       Duel
	DeadlineAt time.Time
	Questions  []Question
}

// CreateDuel challenges another player. Two players have one open duel at a
// time: a second challenge hands back the one that is still open. Challenging a
// player whose own invitation waits for an answer is a yes to that one.
func (s *Service) CreateDuel(ctx context.Context, userID, opponentID uuid.UUID, levelNumber *int) (Duel, error) {
	if userID == opponentID {
		return Duel{}, ErrDuelSelf
	}
	if err := s.closeRunOutDuel(ctx, userID, opponentID); err != nil {
		return Duel{}, err
	}
	var code string
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if err := q.LockPlayerPair(ctx, store.LockPlayerPairParams{One: userID, Other: opponentID}); err != nil {
			return fmt.Errorf("lock player pair: %w", err)
		}
		me, err := duelPlayer(ctx, q, userID)
		if err != nil {
			return err
		}
		other, err := duelPlayer(ctx, q, opponentID)
		if err != nil {
			return err
		}
		blocks, err := q.GetBlocks(ctx, store.GetBlocksParams{UserID: userID, OtherID: opponentID})
		if err != nil {
			return fmt.Errorf("load blocks: %w", err)
		}
		if blocks.ByMe || blocks.ByThem {
			return ErrPlayerHidden
		}

		pair := store.GetOpenDuelOfPairParams{One: userID, Other: opponentID}
		open, err := q.GetOpenDuelOfPair(ctx, pair)
		if err == nil {
			code = open
			return nil
		}
		if !errors.Is(err, pgx.ErrNoRows) {
			return fmt.Errorf("find open duel: %w", err)
		}

		shared := min(me.CurrentLevel, other.CurrentLevel)
		pick := store.PickDuelQuestionsParams{MaxLevel: shared, Size: DuelSize}
		var level *int16
		if levelNumber != nil {
			if *levelNumber < 1 || int32(*levelNumber) > shared {
				return ErrDuelLevelLocked
			}
			number := int32(*levelNumber)
			pick.LevelNumber = &number
			stored := int16(*levelNumber)
			level = &stored
		}
		questionIDs, err := q.PickDuelQuestions(ctx, pick)
		if err != nil {
			return fmt.Errorf("pick duel questions: %w", err)
		}
		if len(questionIDs) < DuelSize {
			return ErrDuelNotReady
		}

		now := s.now()
		for range duelCodeTries {
			code, err = newDuelCode()
			if err != nil {
				return err
			}
			inserted, err := q.InsertDuel(ctx, store.InsertDuelParams{
				Code: code, ChallengerID: userID, OpponentID: opponentID, LevelNumber: level,
				QuestionIds: questionIDs, CreatedAt: now, ExpiresAt: now.Add(DuelOpenFor),
			})
			if err != nil {
				return fmt.Errorf("save duel: %w", err)
			}
			if inserted == 1 {
				return notify(ctx, q, now, duelNotice(noticeDuelInvite, userID, me.DisplayName, opponentID, code))
			}
			// The code was taken.
		}
		return errors.New("no free duel code")
	})
	if err != nil {
		return Duel{}, err
	}
	var duel Duel
	err = s.withDuel(ctx, userID, code, func(d *duelTurn) error {
		if d.duel.OpponentID == userID && d.duel.SettledAt == nil {
			if err := d.accept(ctx); err != nil {
				return err
			}
		}
		var err error
		duel, err = d.view(ctx)
		return err
	})
	return duel, err
}

// AcceptDuel says yes to an invitation. From then on the two have a day to play.
func (s *Service) AcceptDuel(ctx context.Context, userID uuid.UUID, code string) (Duel, error) {
	var duel Duel
	err := s.withDuel(ctx, userID, code, func(d *duelTurn) error {
		if d.duel.ChallengerID == userID {
			return ErrDuelNotYours
		}
		if d.duel.SettledAt != nil {
			return ErrDuelOver
		}
		if err := d.accept(ctx); err != nil {
			return err
		}
		var err error
		duel, err = d.view(ctx)
		return err
	})
	return duel, err
}

// DeclineDuel turns an invitation down, or takes it back when the challenger asks.
func (s *Service) DeclineDuel(ctx context.Context, userID uuid.UUID, code string) error {
	return s.withDuel(ctx, userID, code, func(d *duelTurn) error {
		if d.duel.AcceptedAt != nil {
			return ErrDuelAccepted
		}
		if d.duel.SettledAt != nil {
			// Declined before, or it ran out: the invitation is gone either way.
			return nil
		}
		if err := d.q.DeclineDuel(ctx, store.DeclineDuelParams{ID: d.duel.ID, DeclinedAt: d.now}); err != nil {
			return fmt.Errorf("decline duel: %w", err)
		}
		if d.duel.ChallengerID == userID {
			return withdrawNotice(ctx, d.q, noticeDuelInvite, userID, d.duel.Code, d.duel.OpponentID)
		}
		return d.tell(ctx, noticeDuelDeclined, userID, d.duel.ChallengerID)
	})
}

// settleDueDuels closes the duels and parts whose time ran out while nobody looked, so the
// other player hears of it.
func (s *Service) settleDueDuels(ctx context.Context) error {
	now := s.now()
	due, err := store.New(s.db).ListDueDuels(ctx, store.ListDueDuelsParams{
		Now: now, PartCutoff: now.Add(-duelGrace), MaxCount: duelSweepSize,
	})
	if err != nil {
		return fmt.Errorf("list due duels: %w", err)
	}
	var failed []error
	for _, duel := range due {
		if err := s.withDuel(ctx, duel.ChallengerID, duel.Code, func(*duelTurn) error { return nil }); err != nil {
			failed = append(failed, fmt.Errorf("close duel %s: %w", duel.Code, err))
		}
	}
	return errors.Join(failed...)
}

// closeRunOutDuel settles the open duel of a pair when its day is over. Nobody may have looked
// at it since, and a new challenge would hand back a duel that can no longer be played.
func (s *Service) closeRunOutDuel(ctx context.Context, userID, opponentID uuid.UUID) error {
	code, err := store.New(s.db).GetOpenDuelOfPair(ctx, store.GetOpenDuelOfPairParams{One: userID, Other: opponentID})
	if errors.Is(err, pgx.ErrNoRows) {
		return nil
	}
	if err != nil {
		return fmt.Errorf("find open duel: %w", err)
	}
	return s.withDuel(ctx, userID, code, func(*duelTurn) error { return nil })
}

// Duel returns one duel of the player.
func (s *Service) Duel(ctx context.Context, userID uuid.UUID, code string) (Duel, error) {
	var duel Duel
	err := s.withDuel(ctx, userID, code, func(d *duelTurn) error {
		var err error
		duel, err = d.view(ctx)
		return err
	})
	return duel, err
}

// Duels lists the player's latest duels, the newest first.
func (s *Service) Duels(ctx context.Context, userID uuid.UUID) ([]Duel, error) {
	codes, err := store.New(s.db).ListDuelCodes(ctx, store.ListDuelCodesParams{UserID: userID, MaxCount: duelListSize})
	if err != nil {
		return nil, fmt.Errorf("list duels: %w", err)
	}
	duels := make([]Duel, 0, len(codes))
	for _, code := range codes {
		duel, err := s.Duel(ctx, userID, code)
		if err != nil {
			return nil, err
		}
		duels = append(duels, duel)
	}
	return duels, nil
}

// StartDuel starts the player's part, or hands back the part still running.
func (s *Service) StartDuel(ctx context.Context, userID uuid.UUID, code string) (DuelPlay, error) {
	var play DuelPlay
	err := s.withDuel(ctx, userID, code, func(d *duelTurn) error {
		part := d.part(userID)
		switch {
		case part != nil && part.FinishedAt != nil:
			return ErrDuelPartDone
		case d.duel.SettledAt != nil:
			return ErrDuelOver
		case part == nil:
			if !d.now.Before(d.duel.ExpiresAt) {
				return ErrDuelOver
			}
			if d.duel.AcceptedAt == nil && d.duel.ChallengerID == userID {
				return ErrDuelNotAccepted
			}
			// Apps from before 0.5.0 have no button to accept: their player says yes by playing.
			if err := d.accept(ctx); err != nil {
				return err
			}
			created := store.DuelPart{
				DuelID: d.duel.ID, UserID: userID, StartedAt: d.now, DeadlineAt: d.now.Add(DuelTimeLimit),
				Answers: []byte("{}"), Marks: []bool{},
			}
			err := d.q.InsertDuelPart(ctx, store.InsertDuelPartParams{
				DuelID: created.DuelID, UserID: userID, StartedAt: created.StartedAt, DeadlineAt: created.DeadlineAt,
			})
			if err != nil {
				return fmt.Errorf("start duel part: %w", err)
			}
			d.parts = append(d.parts, created)
			part = &d.parts[len(d.parts)-1]
		}

		questions, items, err := loadQuestions(ctx, d.q, d.duel.QuestionIds)
		if err != nil {
			return err
		}
		play.DeadlineAt = part.DeadlineAt
		for _, id := range d.duel.QuestionIds {
			question, ok := questions[id]
			if !ok {
				continue
			}
			play.Questions = append(play.Questions, Question{
				ID:       id,
				Type:     question.Type,
				PromptBn: question.PromptBn,
				PromptEn: question.PromptEn,
				// Both players see the options in the same order.
				Items: shuffledItems(d.duel.ID, question.Type, items[id]),
			})
		}
		play.Duel, err = d.view(ctx)
		return err
	})
	return play, err
}

// AnswerDuel locks the player's answer to the next question of their part.
// The last answer finishes the part, and the duel when the other is done too.
func (s *Service) AnswerDuel(ctx context.Context, userID uuid.UUID, code string, questionID uuid.UUID, itemIDs []uuid.UUID) (Duel, error) {
	var duel Duel
	err := s.withDuel(ctx, userID, code, func(d *duelTurn) error {
		part := d.part(userID)
		switch {
		case part == nil:
			return ErrDuelNotStarted
		case part.FinishedAt != nil:
			// The time ran out, or the answer was sent twice: the part stands as it is.
			var err error
			duel, err = d.view(ctx)
			return err
		case len(itemIDs) == 0 || len(itemIDs) > maxDuelAnswerItems:
			return ErrInvalidAnswers
		}
		next := len(part.Marks)
		if next >= len(d.duel.QuestionIds) || d.duel.QuestionIds[next] != questionID {
			return ErrDuelWrongTurn
		}

		questions, items, err := loadQuestions(ctx, d.q, []uuid.UUID{questionID})
		if err != nil {
			return err
		}
		itemIDs := storedAnswers(d.duel.ID, items, Answers{questionID: itemIDs})[questionID]
		question, ok := questions[questionID]
		right := ok && isCorrect(question.Type, items[questionID], itemIDs)

		answers, err := decodeAnswers(part.Answers)
		if err != nil {
			return err
		}
		if answers == nil {
			answers = Answers{}
		}
		answers[questionID] = itemIDs
		raw, err := json.Marshal(answers)
		if err != nil {
			return fmt.Errorf("encode answers: %w", err)
		}
		part.Answers = raw
		part.Marks = append(part.Marks, right)
		if right {
			part.CorrectCount++
		}
		err = d.q.SaveDuelAnswer(ctx, store.SaveDuelAnswerParams{
			DuelID: d.duel.ID, UserID: userID, Answers: raw, Marks: part.Marks, CorrectCount: part.CorrectCount,
		})
		if err != nil {
			return fmt.Errorf("save duel answer: %w", err)
		}
		if len(part.Marks) == len(d.duel.QuestionIds) {
			if err := d.finishPart(ctx, part, d.now); err != nil {
				return err
			}
			if err := d.settleIfDue(ctx); err != nil {
				return err
			}
		}
		duel, err = d.view(ctx)
		return err
	})
	return duel, err
}

// duelTurn is one request about a duel, inside its transaction.
type duelTurn struct {
	q      *store.Queries
	userID uuid.UUID
	now    time.Time
	duel   store.Duel
	parts  []store.DuelPart
}

func (d *duelTurn) part(userID uuid.UUID) *store.DuelPart {
	for i := range d.parts {
		if d.parts[i].UserID == userID {
			return &d.parts[i]
		}
	}
	return nil
}

func (d *duelTurn) otherID() uuid.UUID {
	return d.rivalOf(d.userID)
}

func (d *duelTurn) rivalOf(userID uuid.UUID) uuid.UUID {
	if d.duel.ChallengerID == userID {
		return d.duel.OpponentID
	}
	return d.duel.ChallengerID
}

// accept is the yes of the called player. It does nothing when they said yes before.
func (d *duelTurn) accept(ctx context.Context) error {
	if d.duel.AcceptedAt != nil {
		return nil
	}
	expires := d.now.Add(DuelOpenFor)
	if err := d.q.AcceptDuel(ctx, store.AcceptDuelParams{ID: d.duel.ID, AcceptedAt: d.now, ExpiresAt: expires}); err != nil {
		return fmt.Errorf("accept duel: %w", err)
	}
	d.duel.AcceptedAt, d.duel.ExpiresAt = &d.now, expires
	return d.tell(ctx, noticeDuelAccepted, d.duel.OpponentID, d.duel.ChallengerID)
}

// tell leaves a notification about this duel, from one of its players to the other.
func (d *duelTurn) tell(ctx context.Context, kind string, from, to uuid.UUID) error {
	player, err := d.q.GetDuelPlayer(ctx, from)
	if err != nil {
		return fmt.Errorf("load duel player: %w", err)
	}
	return notify(ctx, d.q, d.now, duelNotice(kind, from, player.DisplayName, to, d.duel.Code))
}

// withDuel locks the duel, closes the parts whose time ran out while the app
// was away, and settles the duel when that is due. A duel is only shown to
// its two players.
func (s *Service) withDuel(ctx context.Context, userID uuid.UUID, code string, fn func(*duelTurn) error) error {
	code = strings.ToUpper(strings.TrimSpace(code))
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		d := &duelTurn{q: store.New(tx), userID: userID, now: s.now()}
		var err error
		d.duel, err = d.q.LockDuel(ctx, code)
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrDuelNotFound
		}
		if err != nil {
			return fmt.Errorf("lock duel: %w", err)
		}
		if userID != d.duel.ChallengerID && userID != d.duel.OpponentID {
			return ErrDuelNotFound
		}
		if d.parts, err = d.q.ListDuelParts(ctx, d.duel.ID); err != nil {
			return fmt.Errorf("load duel parts: %w", err)
		}
		for i := range d.parts {
			part := &d.parts[i]
			if part.FinishedAt == nil && d.now.After(part.DeadlineAt.Add(duelGrace)) {
				if err := d.finishPart(ctx, part, part.DeadlineAt); err != nil {
					return err
				}
			}
		}
		if err := d.settleIfDue(ctx); err != nil {
			return err
		}
		return fn(d)
	})
}

// finishPart closes a part. A part with at least one answer counts as playing
// that day, so it keeps the streak alive like a round does.
func (d *duelTurn) finishPart(ctx context.Context, part *store.DuelPart, at time.Time) error {
	if at.After(part.DeadlineAt) {
		at = part.DeadlineAt
	}
	err := d.q.FinishDuelPart(ctx, store.FinishDuelPartParams{DuelID: d.duel.ID, UserID: part.UserID, FinishedAt: &at})
	if err != nil {
		return fmt.Errorf("finish duel part: %w", err)
	}
	part.FinishedAt = &at
	// The other player hears that it is their turn, unless they are playing or have no time left.
	rival := d.rivalOf(part.UserID)
	if d.duel.SettledAt == nil && d.part(rival) == nil && d.now.Before(d.duel.ExpiresAt) {
		if err := d.tell(ctx, noticeDuelTurn, part.UserID, rival); err != nil {
			return err
		}
	}
	if len(part.Marks) == 0 {
		return nil
	}
	profile, err := lockProfile(ctx, d.q, part.UserID)
	if err != nil {
		return err
	}
	streak, _, err := markPlayed(ctx, d.q, part.UserID, profile, dhakaDay(at))
	if err != nil {
		return err
	}
	_, err = awardBadges(ctx, d.q, part.UserID, roundFacts{streak: streak}, at)
	return err
}

// settleIfDue ends the duel once both parts are done, or once its day ran out
// with nobody still playing.
func (d *duelTurn) settleIfDue(ctx context.Context) error {
	if d.duel.SettledAt != nil {
		return nil
	}
	mine, theirs := d.part(d.duel.ChallengerID), d.part(d.duel.OpponentID)
	bothDone := mine != nil && theirs != nil && mine.FinishedAt != nil && theirs.FinishedAt != nil
	running := (mine != nil && mine.FinishedAt == nil) || (theirs != nil && theirs.FinishedAt == nil)
	switch {
	case bothDone:
		return d.settle(ctx, mine, theirs)
	case !running && !d.now.Before(d.duel.ExpiresAt):
		err := d.q.SettleDuel(ctx, store.SettleDuelParams{ID: d.duel.ID, SettledAt: &d.now, Expired: true})
		if err != nil {
			return fmt.Errorf("expire duel: %w", err)
		}
		d.duel.SettledAt, d.duel.Expired = &d.now, true
	}
	return nil
}

// settle names the winner and pays both players. The better score wins; with
// the same score the faster player does.
func (d *duelTurn) settle(ctx context.Context, first, second *store.DuelPart) error {
	var winner *uuid.UUID
	switch order := compareDuelParts(first, second); {
	case order > 0:
		winner = &first.UserID
	case order < 0:
		winner = &second.UserID
	}
	settledAt := latest(*first.FinishedAt, *second.FinishedAt)
	err := d.q.SettleDuel(ctx, store.SettleDuelParams{ID: d.duel.ID, SettledAt: &settledAt, WinnerID: winner})
	if err != nil {
		return fmt.Errorf("settle duel: %w", err)
	}
	d.duel.SettledAt, d.duel.WinnerID = &settledAt, winner

	// Always in the same order, so two duels settling at once cannot wait for each other.
	parts := []*store.DuelPart{first, second}
	slices.SortFunc(parts, func(a, b *store.DuelPart) int { return bytes.Compare(a.UserID[:], b.UserID[:]) })
	for _, part := range parts {
		if err := d.pay(ctx, part, winner, settledAt); err != nil {
			return err
		}
	}
	return d.tellResult(ctx, first, second, winner)
}

// tellResult tells the player who finished first how the duel ended. The other one was
// there for the end.
func (d *duelTurn) tellResult(ctx context.Context, one, two *store.DuelPart, winner *uuid.UUID) error {
	waited := one
	if two.FinishedAt.Before(*one.FinishedAt) || (two.FinishedAt.Equal(*one.FinishedAt) && one.UserID == d.userID) {
		waited = two
	}
	kind := noticeDuelDraw
	switch {
	case winner == nil:
	case *winner == waited.UserID:
		kind = noticeDuelWon
	default:
		kind = noticeDuelLost
	}
	return d.tell(ctx, kind, d.rivalOf(waited.UserID), waited.UserID)
}

func (d *duelTurn) pay(ctx context.Context, part *store.DuelPart, winner *uuid.UUID, at time.Time) error {
	if _, err := lockProfile(ctx, d.q, part.UserID); err != nil {
		return err
	}
	dayStart := dhakaMidnight(at)
	paid, err := d.q.CountPaidDuelsSince(ctx, store.CountPaidDuelsSinceParams{UserID: part.UserID, Since: &dayStart})
	if err != nil {
		return fmt.Errorf("count paid duels: %w", err)
	}
	if paid >= DuelPaidPerDay {
		return nil
	}
	xp, coins := duelRewards(int(part.CorrectCount), winner == nil, winner != nil && *winner == part.UserID)
	if xp == 0 && coins == 0 {
		return nil
	}
	err = d.q.PayDuelPart(ctx, store.PayDuelPartParams{DuelID: d.duel.ID, UserID: part.UserID, Xp: int32(xp), Coins: int32(coins)})
	if err != nil {
		return fmt.Errorf("save duel rewards: %w", err)
	}
	part.Xp, part.Coins = int32(xp), int32(coins)
	err = d.q.AddRewards(ctx, store.AddRewardsParams{UserID: part.UserID, Xp: int32(xp), Coins: int32(coins)})
	if err != nil {
		return fmt.Errorf("add rewards: %w", err)
	}
	if xp > 0 {
		week := weekStart(dhakaDay(at))
		if _, _, err := joinLeague(ctx, d.q, part.UserID, week, at); err != nil {
			return err
		}
		err = d.q.AddWeeklyXp(ctx, store.AddWeeklyXpParams{WeekStart: week, UserID: part.UserID, Xp: int32(xp)})
		if err != nil {
			return fmt.Errorf("add weekly xp: %w", err)
		}
	}
	if coins > 0 {
		err = d.q.InsertCoinTransaction(ctx, store.InsertCoinTransactionParams{
			UserID: part.UserID, Amount: int32(coins), Reason: coinReasonDuel, RefID: &d.duel.ID,
		})
		if err != nil {
			return fmt.Errorf("log coins: %w", err)
		}
	}
	return nil
}

// duelRewards is what a finished duel pays one player: XP for every right
// answer, and a bonus for the winner or for both after a draw. A player
// without a right answer wins nothing, so tapping through pays nothing.
func duelRewards(correct int, draw, won bool) (xp, coins int) {
	if correct == 0 {
		return 0, 0
	}
	xp = correct * duelXPPerCorrect
	switch {
	case won:
		return xp + duelXPWinBonus, duelCoinsWin
	case draw:
		return xp + duelXPDrawBonus, duelCoinsDraw
	}
	return xp, 0
}

// compareDuelParts is positive when the first part beats the second, negative
// the other way round and 0 for a draw.
func compareDuelParts(first, second *store.DuelPart) int {
	if first.CorrectCount != second.CorrectCount {
		return int(first.CorrectCount) - int(second.CorrectCount)
	}
	return duelSeconds(second) - duelSeconds(first)
}

// duelSeconds is how long a finished part took, in whole seconds.
func duelSeconds(part *store.DuelPart) int {
	if part.FinishedAt == nil {
		return 0
	}
	return int(part.FinishedAt.Sub(part.StartedAt).Round(time.Second) / time.Second)
}

// view builds the duel as the asking player sees it.
func (d *duelTurn) view(ctx context.Context) (Duel, error) {
	duel := Duel{
		Code:      d.duel.Code,
		State:     DuelOpen,
		Sent:      d.duel.ChallengerID == d.userID,
		Accepted:  d.duel.AcceptedAt != nil,
		Declined:  d.duel.DeclinedAt != nil,
		CreatedAt: d.duel.CreatedAt,
		ExpiresAt: d.duel.ExpiresAt,
	}
	switch {
	case d.duel.Expired:
		duel.State = DuelExpired
	case d.duel.SettledAt != nil:
		duel.State = DuelSettled
		switch {
		case d.duel.WinnerID == nil:
			duel.Outcome = DuelDraw
		case *d.duel.WinnerID == d.userID:
			duel.Outcome = DuelWon
		default:
			duel.Outcome = DuelLost
		}
	}
	if d.duel.LevelNumber != nil {
		number := int(*d.duel.LevelNumber)
		duel.LevelNumber = &number
		title, err := d.q.GetLevelTitle(ctx, int32(number))
		if err != nil && !errors.Is(err, pgx.ErrNoRows) {
			return Duel{}, fmt.Errorf("load duel level: %w", err)
		}
		if err == nil {
			duel.LevelTitleBn, duel.LevelTitleEn = &title.TitleBn, &title.TitleEn
		}
	}

	other := d.otherID()
	var err error
	if duel.Me, err = d.side(ctx, d.userID, true); err != nil {
		return Duel{}, err
	}
	if duel.Opponent, err = d.side(ctx, other, false); err != nil {
		return Duel{}, err
	}
	record, err := d.q.CountDuelRecord(ctx, store.CountDuelRecordParams{One: d.userID, Other: other})
	if err != nil {
		return Duel{}, fmt.Errorf("count duel record: %w", err)
	}
	duel.Wins, duel.Losses = int(record.Wins), int(record.Losses)
	return duel, nil
}

func (d *duelTurn) side(ctx context.Context, userID uuid.UUID, own bool) (DuelSide, error) {
	player, err := d.q.GetDuelPlayer(ctx, userID)
	if err != nil {
		return DuelSide{}, fmt.Errorf("load duel player: %w", err)
	}
	side := DuelSide{
		UserID: userID, DisplayName: player.DisplayName, Avatar: player.Avatar, Frame: player.Frame,
		State: DuelSideWaiting, Marks: []bool{},
	}
	part := d.part(userID)
	if part == nil {
		return side, nil
	}
	side.State = DuelSidePlaying
	if part.FinishedAt != nil {
		side.State = DuelSideDone
		side.Seconds = duelSeconds(part)
	}
	// A part still running is not shown to the other player.
	if own || part.FinishedAt != nil {
		side.Marks = slices.Clone(part.Marks)
		side.CorrectCount = int(part.CorrectCount)
	}
	side.XP, side.Coins = int(part.Xp), int(part.Coins)
	return side, nil
}

// duelPlayer loads a player who can take part in a duel.
func duelPlayer(ctx context.Context, q *store.Queries, userID uuid.UUID) (store.GetDuelPlayerRow, error) {
	player, err := q.GetDuelPlayer(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) || (err == nil && !player.Active) {
		return store.GetDuelPlayerRow{}, ErrPlayerNotFound
	}
	if err != nil {
		return store.GetDuelPlayerRow{}, fmt.Errorf("load duel player: %w", err)
	}
	return player, nil
}

// newDuelCode makes the code of an invite link. It leaves out the letters and
// digits that are easy to mix up.
func newDuelCode() (string, error) {
	raw := make([]byte, duelCodeLen)
	if _, err := rand.Read(raw); err != nil {
		return "", fmt.Errorf("make duel code: %w", err)
	}
	code := make([]byte, duelCodeLen)
	for i, b := range raw {
		// The alphabet has 32 letters, so every one is as likely as the next.
		code[i] = duelCodeAlphabet[int(b)%len(duelCodeAlphabet)]
	}
	return string(code), nil
}

// dhakaMidnight is the moment the Dhaka day of a time began.
func dhakaMidnight(t time.Time) time.Time {
	y, m, day := t.In(dhaka).Date()
	return time.Date(y, m, day, 0, 0, 0, 0, dhaka)
}

func latest(a, b time.Time) time.Time {
	if a.After(b) {
		return a
	}
	return b
}

// DuelLevel is a level two players can duel about.
type DuelLevel struct {
	Number  int
	TitleBn string
	TitleEn string
}

// DuelTopics is what a challenge to one player can be about.
type DuelTopics struct {
	Opponent DuelSide
	// Levels are the levels both players have opened, the lowest first.
	Levels []DuelLevel
}

// DuelTopics lists the levels the player and another player have both opened.
func (s *Service) DuelTopics(ctx context.Context, userID, opponentID uuid.UUID) (DuelTopics, error) {
	if userID == opponentID {
		return DuelTopics{}, ErrDuelSelf
	}
	q := store.New(s.db)
	me, err := duelPlayer(ctx, q, userID)
	if err != nil {
		return DuelTopics{}, err
	}
	other, err := duelPlayer(ctx, q, opponentID)
	if err != nil {
		return DuelTopics{}, err
	}
	blocks, err := q.GetBlocks(ctx, store.GetBlocksParams{UserID: userID, OtherID: opponentID})
	if err != nil {
		return DuelTopics{}, fmt.Errorf("load blocks: %w", err)
	}
	if blocks.ByMe || blocks.ByThem {
		return DuelTopics{}, ErrPlayerHidden
	}
	rows, err := q.ListDuelLevels(ctx, min(me.CurrentLevel, other.CurrentLevel))
	if err != nil {
		return DuelTopics{}, fmt.Errorf("list duel levels: %w", err)
	}
	topics := DuelTopics{
		Opponent: DuelSide{
			UserID: opponentID, DisplayName: other.DisplayName, Avatar: other.Avatar, Frame: other.Frame,
			State: DuelSideWaiting, Marks: []bool{},
		},
		Levels: make([]DuelLevel, 0, len(rows)),
	}
	for _, row := range rows {
		topics.Levels = append(topics.Levels, DuelLevel{Number: int(row.Number), TitleBn: row.TitleBn, TitleEn: row.TitleEn})
	}
	return topics, nil
}
