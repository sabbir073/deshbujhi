package httpapi

import (
	"net/http"
	"testing"
	"time"

	"github.com/google/uuid"
)

func (e *testEnv) announcements(t *testing.T, token string) AnnouncementList {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/announcements", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("announcements: status = %d, body = %s", res.status, res.body)
	}
	var list AnnouncementList
	res.decode(t, &list)
	return list
}

// announce publishes a message at the given moment; a nil reader sends it to everyone.
func (e *testEnv) announce(t *testing.T, title string, at time.Time, reader *uuid.UUID) uuid.UUID {
	t.Helper()
	var id uuid.UUID
	err := e.db.QueryRow(t.Context(),
		`INSERT INTO announcements (user_id, kind, title_bn, summary_bn, body_bn, action, popup, publish_at)
		 VALUES ($1, 'event', $2, 'সারাংশ', 'পুরো বার্তা', 'event', true, $3) RETURNING id`,
		reader, title, at).Scan(&id)
	if err != nil {
		t.Fatalf("announce: %v", err)
	}
	return id
}

func (e *testEnv) userExists(t *testing.T, id uuid.UUID) bool {
	t.Helper()
	var exists bool
	if err := e.db.QueryRow(t.Context(), `SELECT EXISTS (SELECT 1 FROM users WHERE id = $1)`, id).Scan(&exists); err != nil {
		t.Fatalf("look for user: %v", err)
	}
	return exists
}

func TestAnnouncements(t *testing.T) {
	env := newTestEnv(t)
	old := env.announce(t, "পুরোনো খবর", env.clock.Now().Add(-48*time.Hour), nil)

	env.clock.Advance(time.Minute)
	asha, babul := env.signInGuest(t), env.signInGuest(t)
	ashaToken, babulToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken

	env.clock.Advance(time.Minute)
	now := env.clock.Now()
	fresh := env.announce(t, "বিজয় দিবসের কুইজ", now.Add(-time.Second), nil)
	personal := env.announce(t, "আপনার রিপোর্টের জন্য ধন্যবাদ", now.Add(-2*time.Second), &asha.Me.Id)
	later := env.announce(t, "আগামীকালের খবর", now.Add(24*time.Hour), nil)

	t.Run("the inbox is newest first and old news is not new to a new player", func(t *testing.T) {
		list := env.announcements(t, ashaToken)
		if len(list.Items) != 3 || list.Unread != 2 {
			t.Fatalf("items = %d, unread = %d, list = %+v", len(list.Items), list.Unread, list)
		}
		first := list.Items[0]
		if first.Id != fresh || first.Read || !first.Popup || first.Kind != "event" || first.Action == nil || *first.Action != "event" {
			t.Fatalf("first = %+v", first)
		}
		if list.Items[1].Id != personal || list.Items[1].Read {
			t.Fatalf("second = %+v", list.Items[1])
		}
		if list.Items[2].Id != old || !list.Items[2].Read {
			t.Fatalf("third = %+v", list.Items[2])
		}
	})

	t.Run("a personal message reaches only its player", func(t *testing.T) {
		list := env.announcements(t, babulToken)
		if len(list.Items) != 2 || list.Unread != 1 || list.Items[0].Id != fresh {
			t.Fatalf("list = %+v", list)
		}
		res := env.do(t, http.MethodPost, "/v1/announcements/"+personal.String()+"/read", nil, bearer(babulToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "announcement_not_found" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("reading a message is remembered, and reading it twice is fine", func(t *testing.T) {
		for range 2 {
			res := env.do(t, http.MethodPost, "/v1/announcements/"+fresh.String()+"/read", nil, bearer(ashaToken))
			if res.status != http.StatusNoContent {
				t.Fatalf("status = %d, body = %s", res.status, res.body)
			}
		}
		list := env.announcements(t, ashaToken)
		if list.Unread != 1 || !list.Items[0].Read {
			t.Fatalf("list = %+v", list)
		}
		if env.announcements(t, babulToken).Unread != 1 {
			t.Fatal("one player reading a message marked it read for another")
		}
	})

	t.Run("a message that is not out yet cannot be read", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/announcements/"+later.String()+"/read", nil, bearer(ashaToken))
		if res.status != http.StatusNotFound {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("an expired message leaves the inbox", func(t *testing.T) {
		if _, err := env.db.Exec(t.Context(), `UPDATE announcements SET expires_at = $2 WHERE id = $1`, fresh, now); err != nil {
			t.Fatalf("expire: %v", err)
		}
		env.clock.Advance(time.Minute)
		if list := env.announcements(t, babulToken); len(list.Items) != 1 || list.Unread != 0 {
			t.Fatalf("list = %+v", list)
		}
	})
}

func TestAppStatus(t *testing.T) {
	env := newTestEnv(t)

	status := func() AppStatus {
		t.Helper()
		res := env.do(t, http.MethodGet, "/v1/app/status", nil, nil)
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var s AppStatus
		res.decode(t, &s)
		return s
	}

	if s := status(); s.MinVersion < 1 || s.Maintenance {
		t.Fatalf("default status = %+v", s)
	}

	_, err := env.db.Exec(t.Context(),
		`INSERT INTO app_config (key, value) VALUES
		     ('min_app_version', '7'),
		     ('maintenance', '{"enabled": true, "message_bn": "রাত ২টায় ফিরছি", "message_en": null}')
		 ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value`)
	if err != nil {
		t.Fatalf("set config: %v", err)
	}
	s := status()
	if s.MinVersion != 7 || !s.Maintenance || s.MaintenanceMessageBn == nil || *s.MaintenanceMessageBn != "রাত ২টায় ফিরছি" || s.MaintenanceMessageEn != nil {
		t.Fatalf("status = %+v", s)
	}
}

func TestDeleteAccount(t *testing.T) {
	env := newTestEnv(t)
	now := env.clock.Now()

	t.Run("a guest is removed at once", func(t *testing.T) {
		guest := env.signInGuest(t)
		res := env.do(t, http.MethodDelete, "/v1/me", nil, bearer(guest.Tokens.AccessToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		if env.userExists(t, guest.Me.Id) {
			t.Fatal("the guest is still stored")
		}
		if res := env.refresh(t, guest.Tokens.RefreshToken); res.status != http.StatusUnauthorized {
			t.Fatalf("refresh after delete: status = %d", res.status)
		}
	})

	t.Run("a Google player is signed out, hidden and can come back within a week", func(t *testing.T) {
		idToken := env.google.idToken(t, now, "delete-1", nil)
		var first GoogleSignInSession
		env.googleSignIn(t, idToken, nil).decode(t, &first)
		if first.Me.Email == nil || *first.Me.Email == "" {
			t.Fatalf("me has no email: %+v", first.Me)
		}
		if _, err := env.db.Exec(t.Context(), `UPDATE profiles SET xp_total = 400 WHERE user_id = $1`, first.Me.Id); err != nil {
			t.Fatalf("give xp: %v", err)
		}
		watcher := env.signInGuest(t)

		res := env.do(t, http.MethodDelete, "/v1/me", nil, bearer(first.Tokens.AccessToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		if res := env.refresh(t, first.Tokens.RefreshToken); res.status != http.StatusUnauthorized {
			t.Fatalf("refresh after delete: status = %d", res.status)
		}
		if res := env.player(t, watcher.Tokens.AccessToken, first.Me.Id); res.status != http.StatusNotFound {
			t.Fatalf("deleted player's profile: status = %d", res.status)
		}

		env.clock.Advance(6 * 24 * time.Hour)
		if n, err := env.auth.PurgeDeleted(t.Context()); err != nil || n != 0 {
			t.Fatalf("purge inside the week removed %d, err = %v", n, err)
		}
		var back GoogleSignInSession
		res = env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "delete-1", nil), nil)
		if res.status != http.StatusOK {
			t.Fatalf("sign in again: status = %d, body = %s", res.status, res.body)
		}
		res.decode(t, &back)
		if back.Outcome != Restored || back.Me.Id != first.Me.Id || back.Me.XpTotal != 400 {
			t.Fatalf("restored session = %+v", back)
		}
	})

	t.Run("after a week the account is gone and the Google account starts afresh", func(t *testing.T) {
		var first GoogleSignInSession
		env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "delete-2", nil), nil).decode(t, &first)
		res := env.do(t, http.MethodDelete, "/v1/me", nil, bearer(first.Tokens.AccessToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}

		env.clock.Advance(8 * 24 * time.Hour)
		if n, err := env.auth.PurgeDeleted(t.Context()); err != nil || n != 1 {
			t.Fatalf("purge removed %d, err = %v", n, err)
		}
		if env.userExists(t, first.Me.Id) {
			t.Fatal("the account is still stored")
		}

		var again GoogleSignInSession
		env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "delete-2", nil), nil).decode(t, &again)
		if again.Outcome != Created || again.Me.Id == first.Me.Id {
			t.Fatalf("new session = %+v", again)
		}
	})

	t.Run("signing in after the week, before the purge ran, also starts afresh", func(t *testing.T) {
		var first GoogleSignInSession
		env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "delete-3", nil), nil).decode(t, &first)
		env.do(t, http.MethodDelete, "/v1/me", nil, bearer(first.Tokens.AccessToken))

		env.clock.Advance(8 * 24 * time.Hour)
		var again GoogleSignInSession
		res := env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "delete-3", nil), nil)
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		res.decode(t, &again)
		if again.Outcome != Created || again.Me.Id == first.Me.Id || env.userExists(t, first.Me.Id) {
			t.Fatalf("new session = %+v", again)
		}
	})
}

// The website deletes the account of a player who no longer has the app.
func TestAccountDeletionFromTheWebsite(t *testing.T) {
	env := newTestEnv(t)
	now := env.clock.Now()
	const path = "/v1/account-deletions"

	var player GoogleSignInSession
	env.googleSignIn(t, env.google.idToken(t, now, "web-delete-1", nil), nil).decode(t, &player)

	if res := env.do(t, http.MethodPost, path, AccountDeletionRequest{IdToken: "not a token"}, nil); res.status != http.StatusUnauthorized {
		t.Fatalf("a bad token: status = %d, body = %s", res.status, res.body)
	}
	stranger := AccountDeletionRequest{IdToken: env.google.idToken(t, now, "never-played", nil)}
	if res := env.do(t, http.MethodPost, path, stranger, nil); res.status != http.StatusNotFound {
		t.Fatalf("a Google account without a player: status = %d, body = %s", res.status, res.body)
	}

	request := AccountDeletionRequest{IdToken: env.google.idToken(t, now, "web-delete-1", nil)}
	if res := env.do(t, http.MethodPost, path, request, nil); res.status != http.StatusNoContent {
		t.Fatalf("status = %d, body = %s", res.status, res.body)
	}
	if res := env.refresh(t, player.Tokens.RefreshToken); res.status != http.StatusUnauthorized {
		t.Fatalf("refresh after delete: status = %d", res.status)
	}
	// Asking twice is fine, and does not start the week of grace again.
	env.clock.Advance(6 * 24 * time.Hour)
	request.IdToken = env.google.idToken(t, env.clock.Now(), "web-delete-1", nil)
	if res := env.do(t, http.MethodPost, path, request, nil); res.status != http.StatusNoContent {
		t.Fatalf("second request: status = %d, body = %s", res.status, res.body)
	}
	env.clock.Advance(2 * 24 * time.Hour)
	if n, err := env.auth.PurgeDeleted(t.Context()); err != nil || n != 1 {
		t.Fatalf("purge removed %d, err = %v", n, err)
	}
}

func TestIdleGuestsAreRemoved(t *testing.T) {
	env := newTestEnv(t)
	idle := env.signInGuest(t)
	active := env.signInGuest(t)
	var player GoogleSignInSession
	env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "idle-1", nil), nil).decode(t, &player)

	// Half a year later only one of the guests has opened the app in between.
	env.clock.Advance(181 * 24 * time.Hour)
	longAgo := env.clock.Now().Add(-181 * 24 * time.Hour)
	if _, err := env.db.Exec(t.Context(), `UPDATE users SET created_at = $1`, longAgo); err != nil {
		t.Fatalf("age users: %v", err)
	}
	if _, err := env.db.Exec(t.Context(), `UPDATE devices SET last_seen_at = $1 WHERE user_id <> $2`, longAgo, active.Me.Id); err != nil {
		t.Fatalf("age devices: %v", err)
	}
	if _, err := env.db.Exec(t.Context(), `UPDATE devices SET last_seen_at = $1 WHERE user_id = $2`, env.clock.Now(), active.Me.Id); err != nil {
		t.Fatalf("touch device: %v", err)
	}

	if n, err := env.auth.PurgeIdleGuests(t.Context()); err != nil || n != 1 {
		t.Fatalf("purge removed %d, err = %v", n, err)
	}
	if env.userExists(t, idle.Me.Id) || !env.userExists(t, active.Me.Id) || !env.userExists(t, player.Me.Id) {
		t.Fatal("the wrong accounts went")
	}
}
