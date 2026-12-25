package httpapi

import (
	"net/http"
	"strings"
	"testing"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/google/uuid"
)

// A duel from the invitation to the shared result, as two phones and a chat see it.
func TestDuelFromInvitationToSharedResult(t *testing.T) {
	env := newTestEnv(t)
	env.clock.now = time.Date(2026, 3, 10, 6, 0, 0, 0, time.UTC) // noon in Dhaka, away from the evening pushes
	env.seedLevel(t, 1, true)
	sender := &fakeSender{}
	asha, _ := env.phone(t, "phone-asha")
	babul, _ := env.phone(t, "phone-babul")
	ashaToken, babulToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken
	for token, name := range map[string]string{ashaToken: `<b>Asha</b>`, babulToken: "Babul Rival"} {
		if res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{DisplayName: &name}, bearer(token)); res.status != http.StatusOK {
			t.Fatalf("name: status = %d, body = %s", res.status, res.body)
		}
	}

	code := env.challenge(t, ashaToken, babul, nil).Code
	if _, err := env.delivery(sender).DeliverPersonal(t.Context()); err != nil {
		t.Fatal(err)
	}
	if len(sender.data) != 1 || sender.data[0].tokens[0] != "phone-babul" || !strings.Contains(sender.data[0].data["title_bn"], "Asha") {
		t.Fatalf("pushes = %+v", sender.data)
	}
	if page := env.page(t, "/d/"+strings.ToLower(code), http.StatusOK, code, "&lt;b&gt;Asha"); strings.Contains(page, "<b>Asha") {
		t.Error("the name is on the invitation as markup")
	}

	var list DuelList
	env.do(t, http.MethodGet, "/v1/duels", nil, bearer(babulToken)).decode(t, &list)
	if len(list.Duels) != 1 || list.Duels[0].Code != code || list.Duels[0].Sent {
		t.Fatalf("invited player's duels = %+v", list.Duels)
	}

	env.accept(t, babulToken, code)
	env.playDuel(t, ashaToken, code, 1, 30*time.Second)
	if res := env.share(t, ashaToken, CreateShareRequestKindDuel, code); res.status != http.StatusNotFound {
		t.Errorf("a duel still open was shared: status = %d", res.status)
	}
	if done := env.playDuel(t, babulToken, code, 3, 30*time.Second); done.State != "settled" || done.Outcome == nil || *done.Outcome != "lost" {
		t.Fatalf("duel = %+v", done)
	}

	won := env.page(t, env.sharePath(t, ashaToken, CreateShareRequestKindDuel, code), http.StatusOK, "ডুয়েলে জিতেছি!", "৪–২")
	if strings.Contains(won, "Babul") || strings.Contains(won, "<b>Asha") {
		t.Error("the shared result names the rival or carries markup")
	}
	env.page(t, env.sharePath(t, babulToken, CreateShareRequestKindDuel, code), http.StatusOK, "ডুয়েল খেললাম!", "২–৪")
	stranger := env.signInGuest(t).Tokens.AccessToken
	if res := env.share(t, stranger, CreateShareRequestKindDuel, code); res.status != http.StatusNotFound {
		t.Errorf("a stranger shared the duel: status = %d", res.status)
	}
}

func TestClassInvitePage(t *testing.T) {
	env := newTestEnv(t)
	var teacher GoogleSignInSession
	env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "teacher-1", nil), nil).decode(t, &teacher)
	var class ClassCard
	school := "Secret School"
	body := NewClass{Name: `<i>Class</i> 9`, School: &school}
	env.do(t, http.MethodPost, "/v1/classes", body, bearer(teacher.Tokens.AccessToken)).decode(t, &class)

	page := env.page(t, "/c/"+strings.ToLower(*class.Code), http.StatusOK, *class.Code, "&lt;i&gt;Class")
	if strings.Contains(page, "<i>Class") || strings.Contains(page, school) || strings.Contains(page, teacher.Me.DisplayName) {
		t.Errorf("the page shows too much:\n%s", page)
	}
	env.page(t, "/c/ZZZZZZ", http.StatusNotFound)
}

func TestDeletedAccountTakesItsPhotoAlong(t *testing.T) {
	env := newTestEnv(t)
	wear := func(token string) string {
		avatar := env.uploadPhoto(t, token)
		if res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Avatar: &avatar}, bearer(token)); res.status != http.StatusOK {
			t.Fatalf("wear: status = %d, body = %s", res.status, res.body)
		}
		return "/v1/photos/" + strings.TrimPrefix(avatar, photoPrefix)
	}
	stored := func() (count int) {
		if err := env.db.QueryRow(t.Context(), `SELECT count(*) FROM player_photos`).Scan(&count); err != nil {
			t.Fatal(err)
		}
		return count
	}

	guest := env.signInGuest(t).Tokens.AccessToken
	photo := wear(guest)
	env.do(t, http.MethodDelete, "/v1/me", nil, bearer(guest))
	if res := env.do(t, http.MethodGet, photo, nil, nil); res.status != http.StatusNotFound || stored() != 0 {
		t.Errorf("guest: status = %d, %d photos kept", res.status, stored())
	}

	var player GoogleSignInSession
	env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "photo-1", nil), nil).decode(t, &player)
	photo = wear(player.Tokens.AccessToken)
	env.do(t, http.MethodDelete, "/v1/me", nil, bearer(player.Tokens.AccessToken))
	if res := env.do(t, http.MethodGet, photo, nil, nil); res.status != http.StatusNotFound {
		t.Errorf("the photo of a deleted player still opens: status = %d", res.status)
	}
	env.clock.Advance(8 * 24 * time.Hour)
	if _, err := env.auth.PurgeDeleted(t.Context()); err != nil || stored() != 0 {
		t.Errorf("after the week %d photos are kept, err = %v", stored(), err)
	}
}

func TestOneBrokenRoundDoesNotHoldUpTheOthers(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	broken := env.startRound(t, env.signInGuest(t).Tokens.AccessToken, 1, 1)
	env.clock.Advance(time.Second) // the broken round is due first
	fine := env.startRound(t, env.signInGuest(t).Tokens.AccessToken, 1, 1)
	if _, err := env.db.Exec(t.Context(), `UPDATE round_attempts SET answers = '"broken"' WHERE id = $1`, broken.Id); err != nil {
		t.Fatal(err)
	}
	env.clock.Advance(11 * time.Minute)

	if n, err := env.game.AutoSubmitDue(t.Context()); n != 1 || err == nil {
		t.Fatalf("closed %d rounds, err = %v", n, err)
	}
	var submitted bool
	if err := env.db.QueryRow(t.Context(), `SELECT submitted_at IS NOT NULL FROM round_attempts WHERE id = $1`, fine.Id).Scan(&submitted); err != nil || !submitted {
		t.Errorf("submitted = %v, err = %v", submitted, err)
	}
}

// Every route of the app needs a signed-in player unless it is on the short list below.
func TestRoutesNeedAPlayer(t *testing.T) {
	env := newTestEnv(t)
	open := map[string]bool{
		"GET /health": true, "GET /v1/app/status": true, "GET /v1/media/{mediaId}": true, "GET /v1/photos/{photoId}": true,
		"POST /v1/auth/guest": true, "POST /v1/auth/google": true, "POST /v1/auth/refresh": true, "POST /v1/auth/logout": true,
		"POST /v1/account-deletions": true,
	}
	fill := strings.NewReplacer("{number}", "1", "{round}", "1", "{scope}", "weekly", "{code}", "ABCDEF", "{username}", "asha",
		"{itemKey}", "x")
	checked := 0
	err := chi.Walk(NewRouter(nil, env.db, env.auth, env.game).(chi.Routes), func(method, route string, _ http.Handler, _ ...func(http.Handler) http.Handler) error {
		if open[method+" "+route] || !strings.HasPrefix(route, "/v1/") {
			return nil
		}
		path := fill.Replace(route)
		for strings.Contains(path, "{") {
			start, end := strings.Index(path, "{"), strings.Index(path, "}")
			path = path[:start] + uuid.NewString() + path[end+1:]
		}
		// The names cover every query value a route insists on.
		path += "?q=asha&code=ABCDEF&district_id=1&opponent_id=" + uuid.NewString()
		if res := env.do(t, method, path, nil, nil); res.status != http.StatusUnauthorized {
			t.Errorf("%s %s: status = %d, body = %s", method, route, res.status, res.body)
		}
		checked++
		return nil
	})
	if err != nil || checked < 50 {
		t.Fatalf("checked %d routes, err = %v", checked, err)
	}
}
