package adminapi

import (
	"net/http"
	"testing"
	"time"
)

func TestAnnouncements(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	now := seedPlayers(t, env)
	editor := env.signIn(t, "editor")
	support := env.signIn(t, "support")
	const list = "/admin/v1/announcements"
	later := now.Add(3 * time.Hour)
	message := AnnouncementInput{
		TitleBn:  "৩টি নতুন লেভেল!",
		BodyBn:   "ভূমি ও সম্পত্তি, ভোক্তা অধিকার আর সড়ক নিরাপত্তা।",
		Button:   ButtonPlay,
		Audience: AudienceSignedIn,
		SendAt:   &later,
		Popup:    true,
		Push:     true,
		Draft:    true,
	}
	// How many messages a player would find in the inbox right now.
	inbox := func(player string) int {
		return env.count(t, `
			SELECT count(*)
			FROM announcements a
			         JOIN users u ON u.id = $1
			WHERE a.user_id IS NULL AND NOT a.draft AND a.publish_at <= $2
			  AND (a.audience = 'all' OR (a.audience = 'signed_in' AND NOT u.is_guest) OR (a.audience = 'guests' AND u.is_guest))`,
			player, env.clock.Now())
	}

	t.Run("only the people who write to players save a message", func(t *testing.T) {
		expect(t, support.do(t, http.MethodPost, list, message), http.StatusForbidden, "not_allowed")
		empty := message
		empty.TitleBn = "  "
		expect(t, editor.do(t, http.MethodPost, list, empty), http.StatusUnprocessableEntity, "invalid_announcement")
		odd := message
		odd.Audience = "everyone"
		expect(t, editor.do(t, http.MethodPost, list, odd), http.StatusUnprocessableEntity, "invalid_announcement")
		expect(t, support.do(t, http.MethodGet, list, nil), http.StatusOK, "")
	})

	var saved AdminAnnouncement
	t.Run("a draft is saved and no player sees it", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, list, message)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &saved)
		if saved.Status != AnnouncementIsDraft || saved.Button != ButtonPlay || saved.Audience != AudienceSignedIn ||
			!saved.Popup || !saved.Push || saved.Pinned || saved.WrittenBy != "editor" || !saved.SendAt.Equal(later) {
			t.Errorf("saved = %+v", saved)
		}
		if env.count(t, `SELECT count(*) FROM announcements WHERE id = $1 AND kind = 'levels'`, saved.Id) != 1 {
			t.Error("a message with the play button is not about levels")
		}
		if inbox(ayesha) != 0 {
			t.Error("a player sees a draft")
		}
	})

	page := list + "/" + saved.Id.String()
	t.Run("a draft is scheduled and waits for its time", func(t *testing.T) {
		message.Draft = false
		message.Pinned = true
		var scheduled AdminAnnouncement
		res := editor.do(t, http.MethodPut, page, message)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &scheduled)
		if scheduled.Status != AnnouncementIsScheduled || !scheduled.Pinned {
			t.Errorf("scheduled = %+v", scheduled)
		}
		if inbox(ayesha) != 0 {
			t.Error("a player sees a message before its time")
		}
	})

	t.Run("a message without a time goes out now, to its audience only", func(t *testing.T) {
		message.SendAt = nil
		var sent AdminAnnouncement
		res := editor.do(t, http.MethodPut, page, message)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &sent)
		if sent.Status != AnnouncementIsSent || !sent.SendAt.Equal(env.clock.Now()) {
			t.Errorf("sent = %+v", sent)
		}
		if inbox(ayesha) != 1 || inbox(guest) != 0 {
			t.Errorf("inbox of a signed-in player = %d, of a guest = %d", inbox(ayesha), inbox(guest))
		}
		expect(t, editor.do(t, http.MethodPut, page, message), http.StatusConflict, "announcement_already_sent")
	})

	t.Run("a sent message can be taken back", func(t *testing.T) {
		expect(t, support.do(t, http.MethodDelete, page, nil), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodDelete, page, nil), http.StatusNoContent, "")
		expect(t, editor.do(t, http.MethodDelete, page, nil), http.StatusNotFound, "announcement_not_found")
		expect(t, editor.do(t, http.MethodPut, page, message), http.StatusNotFound, "announcement_not_found")
		if inbox(ayesha) != 0 {
			t.Error("the message is still in the inbox")
		}
		want := []string{
			`Took the announcement "৩টি নতুন লেভেল!" out of every inbox`,
			`Scheduled the announcement "৩টি নতুন লেভেল!"`,
			`Scheduled the announcement "৩টি নতুন লেভেল!"`,
			`Saved the draft announcement "৩টি নতুন লেভেল!"`,
		}
		log := supportLog(t, env)
		if len(log) != len(want) {
			t.Fatalf("audit log = %q", log)
		}
		for i := range want {
			if log[i] != want[i] {
				t.Errorf("audit log line %d = %q, want %q", i, log[i], want[i])
			}
		}
	})
}
