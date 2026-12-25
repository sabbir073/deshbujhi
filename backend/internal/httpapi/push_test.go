package httpapi

import (
	"context"
	"io"
	"log/slog"
	"net/http"
	"sort"
	"sync"
	"testing"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/push"
)

// fakeSender remembers the pushes it was handed instead of sending them.
type fakeSender struct {
	mu   sync.Mutex
	sent []sentPush
	data []dataPush
}

// dataPush is a push the app draws itself.
type dataPush struct {
	tokens []string
	data   map[string]string
}

type sentPush struct {
	tokens       []string
	title, opens string
}

func (f *fakeSender) Send(_ context.Context, tokens []string, title, opens string) error {
	f.mu.Lock()
	defer f.mu.Unlock()
	sorted := append([]string(nil), tokens...)
	sort.Strings(sorted)
	f.sent = append(f.sent, sentPush{tokens: sorted, title: title, opens: opens})
	return nil
}

func (f *fakeSender) SendData(_ context.Context, tokens []string, data map[string]string) error {
	f.mu.Lock()
	defer f.mu.Unlock()
	f.data = append(f.data, dataPush{tokens: tokens, data: data})
	return nil
}

// phone signs a guest in and gives their phone a push address.
func (e *testEnv) phone(t *testing.T, token string) (AuthSession, uuid.UUID) {
	t.Helper()
	req := guestRequest()
	res := e.do(t, http.MethodPost, "/v1/auth/guest", req, nil)
	if res.status != http.StatusCreated {
		t.Fatalf("guest sign-in status = %d, body = %s", res.status, res.body)
	}
	var session AuthSession
	res.decode(t, &session)
	if token != "" {
		e.setPushToken(t, session, req.InstallId, token)
	}
	return session, req.InstallId
}

func (e *testEnv) setPushToken(t *testing.T, session AuthSession, install uuid.UUID, token string) {
	t.Helper()
	res := e.do(t, http.MethodPut, "/v1/devices/"+install.String()+"/push-token", PushTokenRequest{Token: &token}, bearer(session.Tokens.AccessToken))
	if res.status != http.StatusNoContent {
		t.Fatalf("set push token status = %d, body = %s", res.status, res.body)
	}
}

func (e *testEnv) pushTokenOf(t *testing.T, install uuid.UUID) *string {
	t.Helper()
	var token *string
	if err := e.db.QueryRow(context.Background(), `SELECT fcm_token FROM devices WHERE install_id = $1`, install).Scan(&token); err != nil {
		t.Fatalf("read push token: %v", err)
	}
	return token
}

func (e *testEnv) schedulePush(t *testing.T, title, audience string, at time.Time) uuid.UUID {
	t.Helper()
	var id uuid.UUID
	err := e.db.QueryRow(context.Background(),
		`INSERT INTO pushes (title_bn, audience, opens, send_at) VALUES ($1, $2, 'daily', $3) RETURNING id`, title, audience, at).Scan(&id)
	if err != nil {
		t.Fatalf("schedule push: %v", err)
	}
	return id
}

func (e *testEnv) delivery(sender push.Sender) *push.Delivery {
	return push.NewDelivery(e.db, sender, slog.New(slog.NewTextHandler(io.Discard, nil)), e.clock.Now)
}

func TestSetPushToken(t *testing.T) {
	env := newTestEnv(t)

	t.Run("saves the address of the phone", func(t *testing.T) {
		_, install := env.phone(t, "address-1")
		if got := env.pushTokenOf(t, install); got == nil || *got != "address-1" {
			t.Fatalf("token = %v", got)
		}
	})

	t.Run("an empty address stops pushes", func(t *testing.T) {
		session, install := env.phone(t, "address-2")
		env.setPushToken(t, session, install, "")
		if got := env.pushTokenOf(t, install); got != nil {
			t.Fatalf("token = %q, want none", *got)
		}
	})

	t.Run("a phone belongs to the account that used it last", func(t *testing.T) {
		_, first := env.phone(t, "address-3")
		_, second := env.phone(t, "address-3")
		if got := env.pushTokenOf(t, first); got != nil {
			t.Fatalf("first account still has %q", *got)
		}
		if got := env.pushTokenOf(t, second); got == nil || *got != "address-3" {
			t.Fatalf("second account has %v", got)
		}
	})

	t.Run("an install of someone else is not found", func(t *testing.T) {
		_, install := env.phone(t, "")
		other, _ := env.phone(t, "")
		token := "address-4"
		res := env.do(t, http.MethodPut, "/v1/devices/"+install.String()+"/push-token", PushTokenRequest{Token: &token}, bearer(other.Tokens.AccessToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "device_not_found" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("needs a signed-in player", func(t *testing.T) {
		res := env.do(t, http.MethodPut, "/v1/devices/"+uuid.NewString()+"/push-token", PushTokenRequest{}, nil)
		if res.status != http.StatusUnauthorized {
			t.Fatalf("status = %d", res.status)
		}
	})
}

func TestPushDelivery(t *testing.T) {
	env := newTestEnv(t)
	// A Tuesday noon in Dhaka. The streak warning of the evening and the league result of a
	// Sunday morning are pushes too, so by the real clock the counts below were off at such hours.
	env.clock.now = time.Date(2026, 3, 10, 6, 0, 0, 0, time.UTC)
	ctx := context.Background()
	sender := &fakeSender{}
	delivery := env.delivery(sender)

	env.phone(t, "phone-a")
	env.phone(t, "phone-b")
	env.phone(t, "") // takes no pushes

	due := env.schedulePush(t, "আজকের চ্যালেঞ্জ", "all", env.clock.Now().Add(-time.Minute))
	later := env.schedulePush(t, "পরে", "all", env.clock.Now().Add(time.Hour))

	sent, err := delivery.DeliverDue(ctx)
	if err != nil || sent != 1 {
		t.Fatalf("sent = %d, err = %v", sent, err)
	}
	if len(sender.sent) != 1 || len(sender.sent[0].tokens) != 2 || sender.sent[0].opens != "daily" || sender.sent[0].title != "আজকের চ্যালেঞ্জ" {
		t.Fatalf("sent = %+v", sender.sent)
	}
	var reached int
	if err := env.db.QueryRow(ctx, `SELECT reached FROM pushes WHERE id = $1 AND sent_at IS NOT NULL`, due).Scan(&reached); err != nil || reached != 2 {
		t.Fatalf("reached = %d, err = %v", reached, err)
	}

	t.Run("a sent push is not sent again", func(t *testing.T) {
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 0 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
	})

	t.Run("nobody gets more than the daily limit", func(t *testing.T) {
		env.schedulePush(t, "দ্বিতীয়", "all", env.clock.Now().Add(-time.Minute))
		env.schedulePush(t, "তৃতীয়", "all", env.clock.Now().Add(-time.Second))
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 2 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		// The third found nobody left to tell, so nothing was handed to the push service.
		if last := sender.sent[len(sender.sent)-1]; len(sender.sent) != 2 || last.title != "দ্বিতীয়" {
			t.Fatalf("sent = %+v", sender.sent)
		}
	})

	t.Run("the limit starts anew the next day", func(t *testing.T) {
		env.clock.Advance(25 * time.Hour)
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 1 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		last := sender.sent[len(sender.sent)-1]
		if last.title != "পরে" || len(last.tokens) != 2 {
			t.Fatalf("push went to %+v", last)
		}
		_ = later
	})

}

func TestAutomaticPushes(t *testing.T) {
	env := newTestEnv(t)
	ctx := context.Background()
	sender := &fakeSender{}
	delivery := env.delivery(sender)
	// Noon in Dhaka: well before the streak warning.
	env.clock.now = time.Date(2026, 3, 10, 6, 0, 0, 0, time.UTC)

	challenger, _ := env.phone(t, "phone-a")
	opponent, _ := env.phone(t, "phone-b")
	env.seedLevel(t, 1, true)

	t.Run("a duel invite reaches the challenged player", func(t *testing.T) {
		env.challenge(t, challenger.Tokens.AccessToken, opponent, nil)
		// The worker of the team's pushes leaves it to the one for pushes about players.
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 0 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		if sent, err := delivery.DeliverPersonal(ctx); err != nil || sent != 1 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		got := sender.data[0]
		if len(got.tokens) != 1 || got.tokens[0] != "phone-b" || got.data["kind"] != "duel_invite" {
			t.Fatalf("push = %+v", got)
		}
	})

	t.Run("a push whose switch is off is dropped", func(t *testing.T) {
		_, err := env.db.Exec(ctx, `INSERT INTO app_config (key, value, updated_at) VALUES ('push', '{"duels": false, "streak_warning": true, "new_levels": true, "report_fixed": true}', now())`)
		if err != nil {
			t.Fatalf("save switches: %v", err)
		}
		_, err = env.db.Exec(ctx, `INSERT INTO push_outbox (kind, user_id, title_bn, opens) VALUES ('duels', $1, 'x', 'home')`, opponent.Me.Id)
		if err != nil {
			t.Fatalf("queue push: %v", err)
		}
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 0 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		var waiting int
		if err := env.db.QueryRow(ctx, `SELECT count(*) FROM push_outbox`).Scan(&waiting); err != nil || waiting != 0 {
			t.Fatalf("waiting = %d, err = %v", waiting, err)
		}
	})

	t.Run("a push for everyone reaches every phone", func(t *testing.T) {
		_, err := env.db.Exec(ctx, `INSERT INTO push_outbox (kind, title_bn, opens) VALUES ('new_levels', 'নতুন লেভেল', 'next_round')`)
		if err != nil {
			t.Fatalf("queue push: %v", err)
		}
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 1 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		if last := sender.sent[len(sender.sent)-1]; len(last.tokens) != 2 || last.opens != "next_round" {
			t.Fatalf("push = %+v", last)
		}
	})

	t.Run("the streak warning goes once in the evening to those who have not played", func(t *testing.T) {
		atRisk, _ := env.phone(t, "phone-c")
		_, err := env.db.Exec(ctx, `UPDATE profiles SET streak_current = 4, last_played_date = '2026-03-09' WHERE user_id = $1`, atRisk.Me.Id)
		if err != nil {
			t.Fatalf("set streak: %v", err)
		}
		before := len(sender.sent)
		if _, err := delivery.DeliverDue(ctx); err != nil || len(sender.sent) != before {
			t.Fatalf("a warning went out at noon: err = %v", err)
		}

		env.clock.now = time.Date(2026, 3, 10, 16, 30, 0, 0, time.UTC) // half past ten in the evening in Dhaka
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 1 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		if last := sender.sent[len(sender.sent)-1]; len(last.tokens) != 1 || last.tokens[0] != "phone-c" {
			t.Fatalf("push = %+v", last)
		}
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 0 {
			t.Fatalf("second round sent = %d, err = %v", sent, err)
		}
	})

	t.Run("a message written to go out as a push does", func(t *testing.T) {
		_, err := env.db.Exec(ctx, `INSERT INTO announcements (kind, title_bn, summary_bn, body_bn, action, audience, push, publish_at)
			VALUES ('event', 'বিজয় দিবস কুইজ', 's', 'b', 'event', 'guests', true, $1)`, env.clock.Now().Add(-time.Minute))
		if err != nil {
			t.Fatalf("write message: %v", err)
		}
		// A new day, so nobody is at the daily limit.
		env.clock.now = time.Date(2026, 3, 11, 6, 0, 0, 0, time.UTC)
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 1 {
			t.Fatalf("sent = %d, err = %v", sent, err)
		}
		if last := sender.sent[len(sender.sent)-1]; len(last.tokens) != 3 || last.opens != "event" || last.title != "বিজয় দিবস কুইজ" {
			t.Fatalf("push = %+v", last)
		}
		if sent, err := delivery.DeliverDue(ctx); err != nil || sent != 0 {
			t.Fatalf("second round sent = %d, err = %v", sent, err)
		}
	})
	t.Run("the league result goes out on the morning a new week starts", func(t *testing.T) {
		// Anyone who earned XP last week sits in a league.
		var members int
		if err := env.db.QueryRow(ctx, `SELECT count(*) FROM league_members`).Scan(&members); err != nil {
			t.Fatalf("count members: %v", err)
		}
		if members == 0 {
			_, err := env.db.Exec(ctx, `WITH g AS (INSERT INTO league_groups (week_start, tier) VALUES ('2026-03-07', 1) RETURNING id)
				INSERT INTO league_members (group_id, user_id, week_start) SELECT g.id, $1, '2026-03-07' FROM g`, challenger.Me.Id)
			if err != nil {
				t.Fatalf("seat player: %v", err)
			}
		}
		weekStart := game.WeekStart(time.Date(2026, 3, 20, 0, 0, 0, 0, time.UTC))
		env.clock.now = weekStart.Add(-time.Hour) // five in the morning in Dhaka
		before := len(sender.sent)
		if _, err := delivery.DeliverDue(ctx); err != nil || len(sender.sent) != before {
			t.Fatalf("a result went out before nine: err = %v", err)
		}
		env.clock.now = weekStart.Add(4 * time.Hour) // ten in the morning in Dhaka
		if _, err := delivery.DeliverDue(ctx); err != nil || len(sender.sent) != before+1 {
			t.Fatalf("sent = %d pushes, err = %v", len(sender.sent)-before, err)
		}
		if last := sender.sent[len(sender.sent)-1]; last.opens != "home" || len(last.tokens) == 0 {
			t.Fatalf("push = %+v", last)
		}
		if _, err := delivery.DeliverDue(ctx); err != nil || len(sender.sent) != before+1 {
			t.Fatalf("the result went out twice: err = %v", err)
		}
	})
}
