package httpapi

import (
	"bytes"
	"encoding/base64"
	"fmt"
	"net/http"
	"strings"
	"testing"
	"time"
	"unicode/utf8"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
)

func (e *testEnv) notifications(t *testing.T, token string) NotificationList {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/notifications", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("notifications: status = %d, body = %s", res.status, res.body)
	}
	var list NotificationList
	res.decode(t, &list)
	return list
}

// wantKinds checks the kinds in a player's list, the newest first.
func (e *testEnv) wantKinds(t *testing.T, token string, kinds ...string) []Notification {
	t.Helper()
	items := e.notifications(t, token).Items
	got := make([]string, 0, len(items))
	for _, item := range items {
		got = append(got, item.Kind)
	}
	if strings.Join(got, " ") != strings.Join(kinds, " ") {
		t.Fatalf("notifications = %v, want %v", got, kinds)
	}
	return items
}

// want sends a request without a body that must end with a status and, for an error, a code.
func (e *testEnv) want(t *testing.T, token, method, path string, status int, code string) {
	t.Helper()
	res := e.do(t, method, path, nil, bearer(token))
	if res.status != status || (code != "" && res.problemCode(t) != code) {
		t.Fatalf("%s %s: status = %d, body = %s, want %d %s", method, path, res.status, res.body, status, code)
	}
}

func (e *testEnv) rename(t *testing.T, token, name string) {
	t.Helper()
	if res := e.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{DisplayName: &name}, bearer(token)); res.status != http.StatusOK {
		t.Fatalf("rename: status = %d, body = %s", res.status, res.body)
	}
}

// pass makes a fresh access token, for tests that move the clock again and again.
func (e *testEnv) pass(t *testing.T, id uuid.UUID) string {
	t.Helper()
	issuer, err := auth.NewTokenIssuer(base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{7}, 32)), e.clock.Now)
	if err != nil {
		t.Fatal(err)
	}
	token, _, err := issuer.IssueAccess(auth.Identity{UserID: id})
	if err != nil {
		t.Fatal(err)
	}
	return token
}

func (e *testEnv) clearNotifications(t *testing.T) {
	t.Helper()
	if _, err := e.db.Exec(t.Context(), `DELETE FROM notifications`); err != nil {
		t.Fatal(err)
	}
}

func (e *testEnv) tend(t *testing.T) {
	t.Helper()
	if err := e.game.TendNotifications(t.Context()); err != nil {
		t.Fatalf("notification round: %v", err)
	}
}

// pushesTo returns the kinds of the data pushes one phone got since the last call.
func (f *fakeSender) pushesTo(token string) []string {
	f.mu.Lock()
	defer f.mu.Unlock()
	var kinds []string
	for _, push := range f.data {
		if len(push.tokens) == 1 && push.tokens[0] == token {
			kinds = append(kinds, push.data["kind"])
		}
	}
	f.data = nil
	return kinds
}

func TestFriendNotifications(t *testing.T) {
	env := newTestEnv(t)
	env.clock.now = time.Date(2026, 3, 10, 6, 0, 0, 0, time.UTC)
	asha, _ := env.phone(t, "phone-asha")
	babul, _ := env.phone(t, "phone-babul")
	mitu, _ := env.phone(t, "phone-mitu")
	ashaToken, babulToken, mituToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken, mitu.Tokens.AccessToken
	env.rename(t, ashaToken, "আশা")
	sender := &fakeSender{}
	delivery := env.delivery(sender)
	deliver := func() {
		t.Helper()
		if _, err := delivery.DeliverPersonal(t.Context()); err != nil {
			t.Fatal(err)
		}
	}

	t.Run("a request tells the asked player only, once", func(t *testing.T) {
		for range 2 {
			env.relation(t, env.addFriend(t, ashaToken, AddFriendRequest{UserId: &babul.Me.Id}))
		}
		items := env.wantKinds(t, babulToken, "friend_request")
		got := items[0]
		if got.TitleBn != "আশা আপনার বন্ধু হতে চায়" || got.TitleEn != "আশা wants to be your friend" || !got.Actionable || got.Read {
			t.Fatalf("notification = %+v", got)
		}
		if got.Actor == nil || got.Actor.UserId != asha.Me.Id || got.Ref == nil || *got.Ref != asha.Me.Id.String() {
			t.Fatalf("notification = %+v", got)
		}
		env.wantKinds(t, ashaToken)
		env.wantKinds(t, mituToken)
		if sent := env.friends(t, ashaToken).Sent; len(sent) != 1 || sent[0].UserId != babul.Me.Id || sent[0].Relation != "requested" {
			t.Fatalf("sent = %+v", sent)
		}
		if sent := env.friends(t, babulToken).Sent; len(sent) != 0 {
			t.Fatalf("asked player's sent = %+v", sent)
		}

		deliver()
		if len(sender.data) != 1 || sender.data[0].tokens[0] != "phone-babul" {
			t.Fatalf("pushes = %+v", sender.data)
		}
		want := map[string]string{
			"kind": "friend_request", "notification_id": got.Id.String(), "title_bn": got.TitleBn, "title_en": got.TitleEn,
			"opens": "friends", "ref": asha.Me.Id.String(), "actor_id": asha.Me.Id.String(),
		}
		if fmt.Sprint(sender.data[0].data) != fmt.Sprint(want) {
			t.Fatalf("data = %v, want %v", sender.data[0].data, want)
		}
		deliver()
		if len(sender.data) != 1 {
			t.Fatal("the push went out twice")
		}
		sender.data = nil
	})

	t.Run("reading all clears the count", func(t *testing.T) {
		if unread := env.notifications(t, babulToken).Unread; unread != 1 {
			t.Fatalf("unread = %d", unread)
		}
		env.want(t, babulToken, http.MethodPost, "/v1/notifications/read", http.StatusNoContent, "")
		if list := env.notifications(t, babulToken); list.Unread != 0 || !list.Items[0].Read || !list.Items[0].Actionable {
			t.Fatalf("list = %+v", list)
		}
	})

	t.Run("a yes tells the player who asked, once", func(t *testing.T) {
		for range 2 {
			env.want(t, babulToken, http.MethodPost, "/v1/friends/"+asha.Me.Id.String()+"/accept", http.StatusNoContent, "")
		}
		got := env.wantKinds(t, ashaToken, "friend_accepted")[0]
		if *got.Ref != babul.Me.Id.String() || got.Actionable {
			t.Fatalf("notification = %+v", got)
		}
		if env.wantKinds(t, babulToken, "friend_request")[0].Actionable {
			t.Fatal("an answered request still asks for an answer")
		}
		deliver()
		if opens := sender.data[0].data["opens"]; len(sender.data) != 1 || opens != "player/"+babul.Me.Id.String() {
			t.Fatalf("pushes = %+v", sender.data)
		}
		sender.data = nil
	})

	t.Run("a friend code tells its owner", func(t *testing.T) {
		code := env.friends(t, mituToken).FriendCode
		env.relation(t, env.addFriend(t, ashaToken, AddFriendRequest{Code: &code}))
		env.wantKinds(t, mituToken, "friend_accepted")
	})

	t.Run("asking back tells the first one of the friendship", func(t *testing.T) {
		env.relation(t, env.addFriend(t, mituToken, AddFriendRequest{UserId: &babul.Me.Id}))
		env.relation(t, env.addFriend(t, babulToken, AddFriendRequest{UserId: &mitu.Me.Id}))
		env.wantKinds(t, mituToken, "friend_accepted", "friend_accepted")
	})

	env.clearNotifications(t)
	t.Run("a request taken back leaves no trace, not even a push", func(t *testing.T) {
		rafi, _ := env.phone(t, "phone-rafi")
		rafiToken := rafi.Tokens.AccessToken
		env.relation(t, env.addFriend(t, rafiToken, AddFriendRequest{UserId: &asha.Me.Id}))
		env.want(t, rafiToken, http.MethodDelete, "/v1/friends/"+asha.Me.Id.String(), http.StatusNoContent, "")
		env.wantKinds(t, ashaToken)
		deliver()
		if got := sender.pushesTo("phone-asha"); len(got) != 0 {
			t.Fatalf("pushes = %v", got)
		}

		// Turned down: the one who asked hears nothing.
		env.relation(t, env.addFriend(t, rafiToken, AddFriendRequest{UserId: &asha.Me.Id}))
		env.want(t, ashaToken, http.MethodDelete, "/v1/friends/"+rafi.Me.Id.String(), http.StatusNoContent, "")
		env.wantKinds(t, rafiToken)
		if env.wantKinds(t, ashaToken, "friend_request")[0].Actionable {
			t.Fatal("a request turned down still asks for an answer")
		}
	})

	t.Run("a block removes what the two told each other and nothing else", func(t *testing.T) {
		env.clearNotifications(t)
		sadia := env.signInGuest(t)
		env.relation(t, env.addFriend(t, sadia.Tokens.AccessToken, AddFriendRequest{UserId: &asha.Me.Id}))
		karim := env.signInGuest(t)
		env.relation(t, env.addFriend(t, karim.Tokens.AccessToken, AddFriendRequest{UserId: &asha.Me.Id}))
		env.want(t, ashaToken, http.MethodPost, "/v1/players/"+sadia.Me.Id.String()+"/block", http.StatusNoContent, "")
		if left := env.wantKinds(t, ashaToken, "friend_request")[0]; left.Actor.UserId != karim.Me.Id {
			t.Fatalf("left = %+v", left)
		}
	})

	t.Run("a player who leaves takes their notifications along", func(t *testing.T) {
		env.clearNotifications(t)
		gone := env.signInGuest(t)
		env.relation(t, env.addFriend(t, gone.Tokens.AccessToken, AddFriendRequest{UserId: &asha.Me.Id}))
		env.want(t, ashaToken, http.MethodPost, "/v1/friends/"+gone.Me.Id.String()+"/accept", http.StatusNoContent, "")
		env.want(t, gone.Tokens.AccessToken, http.MethodDelete, "/v1/me", http.StatusNoContent, "")
		env.wantKinds(t, ashaToken)
		var left int
		if err := env.db.QueryRow(t.Context(), `SELECT count(*) FROM notifications WHERE $1 IN (user_id, actor_id)`, gone.Me.Id).Scan(&left); err != nil || left != 0 {
			t.Fatalf("left = %d, err = %v", left, err)
		}
	})

	t.Run("a long name is cut so the title fits", func(t *testing.T) {
		env.clearNotifications(t)
		long := env.signInGuest(t)
		env.rename(t, long.Tokens.AccessToken, strings.Repeat("ক", 40))
		env.seedLevel(t, 1, true)
		duel := env.challenge(t, ashaToken, long, nil)
		env.want(t, long.Tokens.AccessToken, http.MethodPost, "/v1/duels/"+duel.Code+"/decline", http.StatusNoContent, "")
		got := env.wantKinds(t, ashaToken, "duel_declined")[0]
		if utf8.RuneCountInString(got.TitleEn) != 65 || !strings.HasSuffix(got.TitleEn, "… can't play a duel right now") {
			t.Fatalf("title = %q", got.TitleEn)
		}
	})
}

func TestDuelNotifications(t *testing.T) {
	env := newTestEnv(t)
	env.clock.now = time.Date(2026, 3, 10, 6, 0, 0, 0, time.UTC)
	env.seedLevel(t, 1, true)
	asha, babul, mitu := env.signInGuest(t), env.signInGuest(t), env.signInGuest(t)
	ashaToken, babulToken, mituToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken, mitu.Tokens.AccessToken
	env.rename(t, ashaToken, "Asha")
	env.rename(t, babulToken, "Babul")
	// The passes of the players run out when the clock moves far.
	later := func(d time.Duration) {
		t.Helper()
		env.clock.Advance(d)
		ashaToken, babulToken, mituToken = env.pass(t, asha.Me.Id), env.pass(t, babul.Me.Id), env.pass(t, mitu.Me.Id)
	}
	path := func(code, what string) string { return "/v1/duels/" + code + "/" + what }

	t.Run("nobody plays before the yes, and each step tells the other", func(t *testing.T) {
		code := env.challenge(t, ashaToken, babul, nil).Code
		env.challenge(t, ashaToken, babul, nil)
		invite := env.wantKinds(t, babulToken, "duel_invite")[0]
		if !invite.Actionable || *invite.Ref != code || invite.TitleEn != "Asha challenged you to a duel" || invite.BodyBn != "৫টি প্রশ্ন, ২ মিনিট। খেলবেন?" {
			t.Fatalf("invite = %+v", invite)
		}
		env.want(t, ashaToken, http.MethodPost, path(code, "start"), http.StatusConflict, "duel_not_accepted")
		env.want(t, ashaToken, http.MethodPost, path(code, "accept"), http.StatusConflict, "duel_not_yours_to_accept")
		env.want(t, mituToken, http.MethodPost, path(code, "accept"), http.StatusNotFound, "duel_not_found")
		env.want(t, mituToken, http.MethodPost, path(code, "decline"), http.StatusNotFound, "duel_not_found")

		later(20 * time.Hour)
		duel := env.accept(t, babulToken, code)
		if !duel.Accepted || !duel.ExpiresAt.Equal(env.clock.Now().Add(24*time.Hour).UTC().Truncate(time.Microsecond)) {
			t.Fatalf("accepted duel = %+v", duel)
		}
		later(time.Hour)
		if again := env.accept(t, babulToken, code); !again.ExpiresAt.Equal(duel.ExpiresAt) {
			t.Fatal("a second yes moved the end")
		}
		env.wantKinds(t, ashaToken, "duel_accepted")
		if env.wantKinds(t, babulToken, "duel_invite")[0].Actionable {
			t.Fatal("an accepted invitation still asks for an answer")
		}
		for _, token := range []string{ashaToken, babulToken} {
			env.want(t, token, http.MethodPost, path(code, "decline"), http.StatusConflict, "duel_already_accepted")
		}

		env.playDuel(t, ashaToken, code, 1, 10*time.Second)
		env.clock.Advance(time.Second)
		env.wantKinds(t, babulToken, "duel_turn", "duel_invite")
		env.playDuel(t, babulToken, code, 0, 10*time.Second)
		result := env.wantKinds(t, ashaToken, "duel_result", "duel_accepted")[0]
		if result.TitleEn != "Babul won the duel" || result.TitleBn != "ডুয়েলে Babul জিতেছে" {
			t.Fatalf("result = %+v", result)
		}
		// The one who finished last saw the end.
		env.wantKinds(t, babulToken, "duel_turn", "duel_invite")
		env.want(t, babulToken, http.MethodPost, path(code, "accept"), http.StatusConflict, "duel_over")
	})

	t.Run("the called player says no", func(t *testing.T) {
		env.clearNotifications(t)
		code := env.challenge(t, ashaToken, babul, nil).Code
		for range 2 {
			env.want(t, babulToken, http.MethodPost, path(code, "decline"), http.StatusNoContent, "")
		}
		env.wantKinds(t, ashaToken, "duel_declined")
		if env.wantKinds(t, babulToken, "duel_invite")[0].Actionable {
			t.Fatal("a declined invitation still asks for an answer")
		}
		duel := env.duel(t, ashaToken, code)
		if duel.State != "expired" || !duel.Declined || duel.Accepted || duel.Outcome != nil || duel.Wins+duel.Losses != 1 {
			t.Fatalf("declined duel = %+v", duel)
		}
		env.want(t, babulToken, http.MethodPost, path(code, "accept"), http.StatusConflict, "duel_over")
		env.want(t, babulToken, http.MethodPost, path(code, "start"), http.StatusConflict, "duel_over")
		if next := env.challenge(t, ashaToken, babul, nil); next.Code == code || next.State != "open" {
			t.Fatalf("next duel = %+v", next)
		}
	})

	t.Run("the challenger takes it back", func(t *testing.T) {
		env.clearNotifications(t)
		code := env.challenge(t, mituToken, babul, nil).Code
		for range 2 {
			env.want(t, mituToken, http.MethodPost, path(code, "decline"), http.StatusNoContent, "")
		}
		env.wantKinds(t, babulToken)
		env.wantKinds(t, mituToken)
		if duel := env.duel(t, babulToken, code); !duel.Declined || duel.State != "expired" {
			t.Fatalf("duel = %+v", duel)
		}
	})

	t.Run("two who call each other have one accepted duel", func(t *testing.T) {
		env.clearNotifications(t)
		first := env.challenge(t, mituToken, babul, nil)
		if second := env.challenge(t, babulToken, mitu, nil); second.Code != first.Code || !second.Accepted {
			t.Fatalf("second = %+v", second)
		}
		env.wantKinds(t, mituToken, "duel_accepted")
		env.wantKinds(t, babulToken, "duel_invite")
	})

	t.Run("an app without the button says yes by playing", func(t *testing.T) {
		env.clearNotifications(t)
		rafi := env.signInGuest(t)
		code := env.challenge(t, ashaToken, rafi, nil).Code
		env.playDuel(t, rafi.Tokens.AccessToken, code, 0, 10*time.Second)
		env.clock.Advance(time.Second)
		if !env.duel(t, ashaToken, code).Accepted {
			t.Fatal("the duel is not accepted")
		}
		var accepted, turn bool
		for _, n := range env.wantKindsOf(t, ashaToken) {
			accepted = accepted || n == "duel_accepted"
			turn = turn || n == "duel_turn"
		}
		if !accepted || !turn {
			t.Fatal("the challenger did not hear of both")
		}
	})

	t.Run("time runs out without anyone looking", func(t *testing.T) {
		env.clearNotifications(t)
		karim, sadia := env.signInGuest(t), env.signInGuest(t)
		karimToken, sadiaToken := karim.Tokens.AccessToken, sadia.Tokens.AccessToken
		code := env.challenge(t, karimToken, sadia, nil).Code
		env.accept(t, sadiaToken, code)
		// Karim starts, answers nothing and puts the phone away.
		env.want(t, karimToken, http.MethodPost, path(code, "start"), http.StatusOK, "")
		env.tend(t)
		env.wantKinds(t, sadiaToken, "duel_invite")
		env.clock.Advance(3 * time.Minute)
		env.tend(t)
		env.wantKinds(t, sadiaToken, "duel_turn", "duel_invite")
		// Sadia does the same. Karim finished first and hears how it ended: nobody was right.
		env.want(t, sadiaToken, http.MethodPost, path(code, "start"), http.StatusOK, "")
		env.clock.Advance(3 * time.Minute)
		env.tend(t)
		env.tend(t)
		if got := env.wantKinds(t, karimToken, "duel_result", "duel_accepted")[0]; !strings.HasPrefix(got.TitleEn, "Your duel with") {
			t.Fatalf("result = %+v", got)
		}
		env.wantKinds(t, sadiaToken, "duel_turn", "duel_invite")

		// An invitation nobody answers ends after a day and tells nobody.
		env.clearNotifications(t)
		code = env.challenge(t, karimToken, sadia, nil).Code
		later(25 * time.Hour)
		karimToken, sadiaToken = env.pass(t, karim.Me.Id), env.pass(t, sadia.Me.Id)
		env.tend(t)
		var settled bool
		if err := env.db.QueryRow(t.Context(), `SELECT settled_at IS NOT NULL AND expired FROM duels WHERE code = $1`, code).Scan(&settled); err != nil || !settled {
			t.Fatalf("settled = %v, err = %v", settled, err)
		}
		env.wantKinds(t, karimToken)
		if env.wantKinds(t, sadiaToken, "duel_invite")[0].Actionable {
			t.Fatal("an invitation that ran out still asks for an answer")
		}
		if duel := env.duel(t, sadiaToken, code); duel.State != "expired" || duel.Declined {
			t.Fatalf("duel = %+v", duel)
		}
		env.want(t, sadiaToken, http.MethodPost, path(code, "accept"), http.StatusConflict, "duel_over")
		env.want(t, sadiaToken, http.MethodPost, path(code, "decline"), http.StatusNoContent, "")
	})

	t.Run("a block ends the open duel", func(t *testing.T) {
		env.clearNotifications(t)
		nila, omar := env.signInGuest(t), env.signInGuest(t)
		nilaToken, omarToken := nila.Tokens.AccessToken, omar.Tokens.AccessToken
		code := env.challenge(t, nilaToken, omar, nil).Code
		env.accept(t, omarToken, code)
		env.playDuel(t, nilaToken, code, 0, 10*time.Second)
		env.want(t, omarToken, http.MethodPost, "/v1/players/"+nila.Me.Id.String()+"/block", http.StatusNoContent, "")
		env.wantKinds(t, nilaToken)
		env.wantKinds(t, omarToken)
		if duel := env.duel(t, nilaToken, code); duel.State != "expired" || duel.Outcome != nil || duel.Me.Xp != 0 {
			t.Fatalf("duel = %+v", duel)
		}
		env.want(t, omarToken, http.MethodPost, path(code, "start"), http.StatusConflict, "duel_over")
	})
}

func (e *testEnv) wantKindsOf(t *testing.T, token string) []string {
	t.Helper()
	var kinds []string
	for _, item := range e.notifications(t, token).Items {
		kinds = append(kinds, item.Kind)
	}
	return kinds
}

func TestClassNotifications(t *testing.T) {
	env := newTestEnv(t)
	env.clock.now = time.Date(2026, 3, 10, 1, 0, 0, 0, time.UTC) // seven in the morning in Dhaka
	env.seedLevel(t, 1, true)
	env.seedLevel(t, 2, true)
	var teacher GoogleSignInSession
	env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "class-teacher", nil), nil).decode(t, &teacher)
	teacherToken := teacher.Tokens.AccessToken
	asha, babul, outsider := env.signInGuest(t), env.signInGuest(t), env.signInGuest(t)
	ashaToken, babulToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken
	env.rename(t, ashaToken, "Asha")
	env.rename(t, babulToken, "Babul")

	var class ClassCard
	env.do(t, http.MethodPost, "/v1/classes", NewClass{Name: "নবম শ্রেণি"}, bearer(teacherToken)).decode(t, &class)
	base := "/v1/classes/" + class.Id.String()

	t.Run("the teacher hears who joins, once", func(t *testing.T) {
		for _, token := range []string{babulToken, babulToken, ashaToken} {
			if res := env.joinClass(t, token, *class.Code); res.status != http.StatusOK {
				t.Fatalf("join: status = %d, body = %s", res.status, res.body)
			}
		}
		items := env.wantKinds(t, teacherToken, "class_joined", "class_joined")
		if *items[0].Ref != class.Id.String() || items[0].Actor == nil || items[0].Actionable {
			t.Fatalf("notification = %+v", items[0])
		}
	})

	t.Run("the people of a class are listed by name", func(t *testing.T) {
		env.relation(t, env.addFriend(t, ashaToken, AddFriendRequest{UserId: &babul.Me.Id}))
		members := func(token string) ClassMembers {
			t.Helper()
			res := env.do(t, http.MethodGet, base+"/members", nil, bearer(token))
			if res.status != http.StatusOK {
				t.Fatalf("members: status = %d, body = %s", res.status, res.body)
			}
			var out ClassMembers
			res.decode(t, &out)
			return out
		}
		got := members(ashaToken)
		if got.Teacher.UserId != teacher.Me.Id || len(got.Members) != 2 || got.Members[0].DisplayName != "Asha" ||
			got.Members[0].Relation != "self" || got.Members[1].Relation != "requested" {
			t.Fatalf("members = %+v", got)
		}
		if got := members(babulToken); got.Members[0].Relation != "incoming" || got.Teacher.Relation != "none" {
			t.Fatalf("members = %+v", got)
		}
		if got := members(teacherToken); got.Teacher.Relation != "self" || len(got.Members) != 2 {
			t.Fatalf("members = %+v", got)
		}
		env.want(t, outsider.Tokens.AccessToken, http.MethodGet, base+"/members", http.StatusForbidden, "not_in_class")
		env.want(t, ashaToken, http.MethodGet, "/v1/classes/"+uuid.NewString()+"/members", http.StatusNotFound, "class_not_found")

		env.want(t, ashaToken, http.MethodPost, "/v1/players/"+babul.Me.Id.String()+"/block", http.StatusNoContent, "")
		for _, token := range []string{ashaToken, babulToken} {
			if got := members(token); len(got.Members) != 1 || got.Members[0].Relation != "self" {
				t.Fatalf("members after a block = %+v", got)
			}
		}
		if got := members(teacherToken); len(got.Members) != 2 {
			t.Fatalf("teacher's members after a block = %+v", got)
		}
	})

	work := func(level int, due string) {
		t.Helper()
		res := env.do(t, http.MethodPost, base+"/assignments", ClassWorkRequest{LevelNumber: level, DueOn: &due}, bearer(teacherToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("work: status = %d, body = %s", res.status, res.body)
		}
	}
	note := func(text string) {
		t.Helper()
		if res := env.do(t, http.MethodPatch, base, ClassChange{Note: &text}, bearer(teacherToken)); res.status != http.StatusNoContent {
			t.Fatalf("note: status = %d, body = %s", res.status, res.body)
		}
	}

	t.Run("students hear of new work and a new notice", func(t *testing.T) {
		env.clearNotifications(t)
		work(1, "2026-03-12")
		work(1, "2026-03-12") // sent twice
		env.clock.Advance(time.Second)
		long := strings.Repeat("নোটিশ ", 30)
		note(long)
		note(long)
		note("")
		for _, token := range []string{ashaToken, babulToken} {
			items := env.wantKinds(t, token, "class_note", "class_work")
			if items[1].TitleBn != "ক্লাসে নতুন কাজ: লেভেল ১" || items[1].BodyBn != class.Name || items[1].Actor != nil {
				t.Fatalf("work = %+v", items[1])
			}
			if utf8.RuneCountInString(items[0].BodyBn) > 120 || !strings.HasSuffix(items[0].BodyBn, "…") {
				t.Fatalf("note = %+v", items[0])
			}
		}
		env.wantKinds(t, teacherToken)
		env.wantKinds(t, outsider.Tokens.AccessToken)
	})

	t.Run("work due tomorrow is told once in the morning to those who have not passed", func(t *testing.T) {
		env.clearNotifications(t)
		_, err := env.db.Exec(t.Context(), `INSERT INTO user_level_progress (user_id, level_id, passed_at) SELECT $1, id, now() FROM levels WHERE number = 1`, babul.Me.Id)
		if err != nil {
			t.Fatal(err)
		}
		at := func(day, hour int) {
			t.Helper()
			env.clock.now = time.Date(2026, 3, day, hour-6, 0, 0, 0, time.UTC) // Dhaka is six hours ahead
			env.tend(t)
			ashaToken, babulToken, teacherToken = env.pass(t, asha.Me.Id), env.pass(t, babul.Me.Id), env.pass(t, teacher.Me.Id)
		}
		at(10, 10)
		at(11, 8)
		env.wantKinds(t, ashaToken)
		at(11, 9)
		at(11, 12)
		if got := env.wantKinds(t, ashaToken, "class_due")[0]; got.BodyBn != "লেভেল ১" || *got.Ref != class.Id.String() {
			t.Fatalf("due = %+v", got)
		}
		env.wantKinds(t, babulToken)
	})

	t.Run("a student taken out hears it and loses the news of the class", func(t *testing.T) {
		note("কাল পরীক্ষা")
		env.want(t, teacherToken, http.MethodDelete, base+"/members/"+asha.Me.Id.String(), http.StatusNoContent, "")
		got := env.wantKinds(t, ashaToken, "class_removed")[0]
		if got.Ref != nil || got.BodyBn != class.Name {
			t.Fatalf("removed = %+v", got)
		}
	})

	t.Run("leaving tells the student nothing, closing the class tells the rest", func(t *testing.T) {
		if res := env.joinClass(t, ashaToken, *class.Code); res.status != http.StatusOK {
			t.Fatalf("join: status = %d, body = %s", res.status, res.body)
		}
		env.clearNotifications(t)
		note("নতুন নোটিশ")
		env.want(t, ashaToken, http.MethodDelete, base+"/members/me", http.StatusNoContent, "")
		env.wantKinds(t, ashaToken)
		env.want(t, teacherToken, http.MethodDelete, base, http.StatusNoContent, "")
		env.wantKinds(t, babulToken, "class_removed")
		env.wantKinds(t, teacherToken)
	})
}

func TestPersonalPushLimits(t *testing.T) {
	env := newTestEnv(t)
	env.clock.now = time.Date(2026, 3, 10, 6, 0, 0, 0, time.UTC)
	asha, _ := env.phone(t, "phone-asha")
	babul := env.signInGuest(t)
	sender := &fakeSender{}
	delivery := env.delivery(sender)
	deliver := func() []string {
		t.Helper()
		if _, err := delivery.DeliverPersonal(t.Context()); err != nil {
			t.Fatal(err)
		}
		return sender.pushesTo("phone-asha")
	}
	ask := func(from AuthSession) {
		t.Helper()
		env.relation(t, env.addFriend(t, from.Tokens.AccessToken, AddFriendRequest{UserId: &asha.Me.Id}))
	}

	t.Run("the daily limit of two does not swallow a friend request", func(t *testing.T) {
		for i := range 3 {
			env.schedulePush(t, fmt.Sprintf("খবর %d", i), "all", env.clock.Now().Add(-time.Minute))
		}
		if _, err := delivery.DeliverDue(t.Context()); err != nil {
			t.Fatal(err)
		}
		if len(sender.sent) != 2 {
			t.Fatalf("pushes of the team = %d, want 2", len(sender.sent))
		}
		ask(babul)
		if got := deliver(); len(got) != 1 || got[0] != "friend_request" {
			t.Fatalf("pushes = %v", got)
		}
	})

	t.Run("a push about a player leaves the two of the team", func(t *testing.T) {
		env.clock.Advance(24 * time.Hour)
		ask(env.signInGuest(t))
		deliver()
		before := len(sender.sent)
		env.schedulePush(t, "কালকের খবর", "all", env.clock.Now())
		if _, err := delivery.DeliverDue(t.Context()); err != nil || len(sender.sent) != before+1 {
			t.Fatalf("sent = %d, err = %v", len(sender.sent)-before, err)
		}
	})

	t.Run("thirty a day are the most, the list keeps them all", func(t *testing.T) {
		env.clock.Advance(24 * time.Hour)
		for range 32 {
			ask(env.signInGuest(t))
		}
		if got := deliver(); len(got) != 30 {
			t.Fatalf("pushes = %d, want 30", len(got))
		}
		if list := env.notifications(t, env.pass(t, asha.Me.Id)); list.Unread != 34 || len(list.Items) != 34 {
			t.Fatalf("unread = %d, items = %d", list.Unread, len(list.Items))
		}
	})

	t.Run("a switch stops the push, not the notification", func(t *testing.T) {
		env.clock.Advance(24 * time.Hour)
		env.clearNotifications(t)
		if _, err := env.db.Exec(t.Context(), `INSERT INTO app_config (key, value, updated_at) VALUES ('push', '{"friends": false}', now())`); err != nil {
			t.Fatal(err)
		}
		ask(env.signInGuest(t))
		if got := deliver(); len(got) != 0 {
			t.Fatalf("pushes = %v", got)
		}
		env.wantKinds(t, env.pass(t, asha.Me.Id), "friend_request")
	})

	t.Run("old notifications are cleared away after 30 days", func(t *testing.T) {
		env.clock.Advance(29 * 24 * time.Hour)
		env.tend(t)
		env.wantKinds(t, env.pass(t, asha.Me.Id), "friend_request")
		env.clock.Advance(25 * time.Hour)
		env.tend(t)
		var left int
		if err := env.db.QueryRow(t.Context(), `SELECT count(*) FROM notifications`).Scan(&left); err != nil || left != 0 {
			t.Fatalf("left = %d, err = %v", left, err)
		}
	})
}
