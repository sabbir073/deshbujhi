package adminapi

import (
	"context"
	"net/http"
	"testing"
	"time"
)

// fakePush stands in for the push service and remembers the last push it was handed.
type fakePush struct {
	tokens       []string
	title, opens string
}

func (f *fakePush) Send(_ context.Context, tokens []string, title, opens string) error {
	f.tokens, f.title, f.opens = tokens, title, opens
	return nil
}

// seedPushPhones gives three players a phone that takes pushes. Ayesha has played today.
func seedPushPhones(t *testing.T, env *testEnv) {
	t.Helper()
	seedPlayers(t, env)
	env.exec(t, `UPDATE devices SET fcm_token = 'token-' || user_id WHERE id = $1 OR user_id IN ($2, $3)`, ayesha, karimSir, guest)
	env.exec(t, `UPDATE profiles SET last_played_date = '2026-12-04' WHERE user_id = $1`, ayesha)
}

func TestPushPage(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	seedPushPhones(t, env)
	editor := env.signIn(t, "editor")
	support := env.signIn(t, "support")
	page := func() PushPage {
		t.Helper()
		var out PushPage
		res := support.do(t, http.MethodGet, "/admin/v1/push", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &out)
		return out
	}

	t.Run("a fresh installation sends every automatic push", func(t *testing.T) {
		got := page()
		if got.Automatic != defaultPushSwitches() || got.DailyLimit != 2 || got.Ready || len(got.Items) != 0 {
			t.Errorf("page = %+v", got)
		}
	})

	t.Run("a switch that is newer than the saved ones is on", func(t *testing.T) {
		env.exec(t, `INSERT INTO app_config (key, value, updated_at) VALUES ('push', '{"daily_reminder": true, "streak_warning": true, "new_levels": true, "duels": false, "league_result": true, "report_fixed": true}', now())`)
		if got := page().Automatic; !got.Friends || !got.Classes || got.Duels {
			t.Errorf("switches = %+v", got)
		}
		env.exec(t, `DELETE FROM app_config WHERE key = 'push'`)
	})

	t.Run("the people who write to players turn the automatic pushes off and on", func(t *testing.T) {
		switches := defaultPushSwitches()
		switches.Friends, switches.Duels, switches.Classes, switches.LeagueResult = false, false, false, false
		const automatic = "/admin/v1/push/automatic"
		expect(t, support.do(t, http.MethodPut, automatic, switches), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodPut, automatic, switches), http.StatusOK, "")
		// Saving the same again changes nothing and is not written down twice.
		expect(t, editor.do(t, http.MethodPut, automatic, switches), http.StatusOK, "")
		if got := page().Automatic; got != switches {
			t.Errorf("switches = %+v", got)
		}
	})

	t.Run("the reach counts the players of an audience with a phone that takes pushes", func(t *testing.T) {
		for audience, want := range map[string]int{"all": 3, "streak_7": 2, "idle_today": 2, "teachers": 1} {
			var reach PushReach
			res := support.do(t, http.MethodGet, "/admin/v1/push/reach?audience="+audience, nil)
			expect(t, res, http.StatusOK, "")
			res.decode(t, &reach)
			if reach.Players != want {
				t.Errorf("%s reaches %d players, want %d", audience, reach.Players, want)
			}
		}
	})

	later := env.clock.Now().Add(8 * time.Hour)
	push := PushInput{TitleBn: " আজকের রাউন্ড এখনো বাকি! ", Audience: PushToStreak7, Opens: PushOpensNextRound, SendAt: &later}
	var saved Push
	t.Run("a push is scheduled, listed and cancelled", func(t *testing.T) {
		const pushes = "/admin/v1/pushes"
		expect(t, support.do(t, http.MethodPost, pushes, push), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodPost, pushes, PushInput{TitleBn: " ", Audience: PushToAll, Opens: PushOpensHome}), http.StatusUnprocessableEntity, "invalid_push")
		expect(t, editor.do(t, http.MethodPost, pushes, PushInput{TitleBn: "ক", Audience: "nobody", Opens: PushOpensHome}), http.StatusUnprocessableEntity, "invalid_push")
		// Without a push service the push is saved and waits, and a test cannot go out.
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/push/test", push), http.StatusConflict, "push_not_ready")

		res := editor.do(t, http.MethodPost, pushes, push)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &saved)
		if saved.TitleBn != "আজকের রাউন্ড এখনো বাকি!" || saved.Status != PushIsScheduled || !saved.SendAt.Equal(later) || saved.WrittenBy != "editor" || saved.Reached != nil {
			t.Errorf("saved = %+v", saved)
		}
		if items := page().Items; len(items) != 1 || items[0].Id != saved.Id {
			t.Errorf("items = %+v", items)
		}

		one := pushes + "/" + saved.Id.String()
		env.exec(t, `UPDATE pushes SET sent_at = send_at, reached = 2 WHERE id = $1`, saved.Id)
		expect(t, editor.do(t, http.MethodDelete, one, nil), http.StatusConflict, "push_already_sent")
		if items := page().Items; items[0].Status != PushIsSent || items[0].Reached == nil || *items[0].Reached != 2 {
			t.Errorf("sent = %+v", items[0])
		}
		env.exec(t, `UPDATE pushes SET sent_at = NULL, reached = NULL WHERE id = $1`, saved.Id)
		expect(t, support.do(t, http.MethodDelete, one, nil), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodDelete, one, nil), http.StatusNoContent, "")
		expect(t, editor.do(t, http.MethodDelete, one, nil), http.StatusNotFound, "push_not_found")
	})

	t.Run("every change is in the audit log", func(t *testing.T) {
		want := []string{
			`Cancelled the push "আজকের রাউন্ড এখনো বাকি!"`,
			`Scheduled the push "আজকের রাউন্ড এখনো বাকি!" for streak_7`,
			"Automatic pushes: friends off, duels off, classes off, league result off",
		}
		log := supportLog(t, env)
		if len(log) != len(want) {
			t.Fatalf("audit log = %q", log)
		}
		for i := range want {
			if log[i] != want[i] {
				t.Errorf("log[%d] = %q, want %q", i, log[i], want[i])
			}
		}
	})
}

func TestTestPush(t *testing.T) {
	sender := &fakePush{}
	env := newTestEnv(t, Options{Push: sender})
	env.addMember(t, "editor", "editor")
	seedPushPhones(t, env)
	editor := env.signIn(t, "editor")
	push := PushInput{TitleBn: "পরীক্ষা", Audience: PushToAll, Opens: PushOpensDaily}
	const test = "/admin/v1/push/test"

	// No player account signs in with the member's e-mail yet.
	expect(t, editor.do(t, http.MethodPost, test, push), http.StatusConflict, "push_no_device")

	env.exec(t, `UPDATE user_identities SET email = (SELECT upper(email) FROM admin_members WHERE role = 'editor') WHERE user_id = $1`, ayesha)
	expect(t, editor.do(t, http.MethodPost, test, push), http.StatusNoContent, "")
	if len(sender.tokens) != 1 || sender.tokens[0] != "token-"+ayesha || sender.title != "পরীক্ষা" || sender.opens != "daily" {
		t.Errorf("sent = %+v", sender)
	}
}
