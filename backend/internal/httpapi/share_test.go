package httpapi

import (
	"bytes"
	"image/jpeg"
	"net/http"
	"strings"
	"testing"

	"github.com/google/uuid"
)

func (e *testEnv) share(t *testing.T, token string, kind CreateShareRequestKind, ref string) response {
	t.Helper()
	return e.do(t, http.MethodPost, "/v1/shares", CreateShareRequest{Kind: kind, Ref: &ref}, bearer(token))
}

func (e *testEnv) sharePath(t *testing.T, token string, kind CreateShareRequestKind, ref string) string {
	t.Helper()
	res := e.share(t, token, kind, ref)
	if res.status != http.StatusCreated {
		t.Fatalf("share %s %q: status = %d, body = %s", kind, ref, res.status, res.body)
	}
	var share Share
	res.decode(t, &share)
	return share.Path
}

func (e *testEnv) page(t *testing.T, path string, status int, wants ...string) string {
	t.Helper()
	res := e.do(t, http.MethodGet, path, nil, nil)
	if res.status != status {
		t.Fatalf("%s: status = %d, body = %s", path, res.status, res.body)
	}
	for _, want := range wants {
		if !strings.Contains(string(res.body), want) {
			t.Errorf("%s misses %q:\n%s", path, want, res.body)
		}
	}
	return string(res.body)
}

func TestShareRound(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	session := env.signInGuest(t)
	token := session.Tokens.AccessToken
	attempt, _ := env.playRound(t, token, 1, 1, 1)

	path := env.sharePath(t, token, CreateShareRequestKindRound, attempt.Id.String())
	if again := env.sharePath(t, token, CreateShareRequestKindRound, attempt.Id.String()); again != path {
		t.Errorf("sharing again gave %s, not %s", again, path)
	}
	env.page(t, path, http.StatusOK, "লেভেল ১, রাউন্ড ১ পাস! ৯/১০", `property="og:image"`, "/wide.jpg?v=")

	for _, name := range []string{"/wide.jpg", "/square.jpg"} {
		res := env.do(t, http.MethodGet, path+name, nil, nil)
		if _, err := jpeg.DecodeConfig(bytes.NewReader(res.body)); res.status != http.StatusOK || err != nil {
			t.Errorf("%s: status = %d, err = %v", name, res.status, err)
		}
	}

	t.Run("a name cannot bring markup into the page", func(t *testing.T) {
		name := `<script>"x"`
		if res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{DisplayName: &name}, bearer(token)); res.status != http.StatusOK {
			t.Skipf("the name is refused already: %s", res.body)
		}
		if strings.Contains(env.page(t, path, http.StatusOK), "<script>") {
			t.Error("the name is on the page as markup")
		}
	})

	t.Run("a round of someone else cannot be shared", func(t *testing.T) {
		other := env.signInGuest(t).Tokens.AccessToken
		res := env.share(t, other, CreateShareRequestKindRound, attempt.Id.String())
		if res.status != http.StatusNotFound || res.problemCode(t) != "nothing_to_share" {
			t.Errorf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the link stops with the account", func(t *testing.T) {
		if res := env.do(t, http.MethodDelete, "/v1/me", nil, bearer(token)); res.status >= 300 {
			t.Fatalf("delete: status = %d, body = %s", res.status, res.body)
		}
		if strings.Contains(env.page(t, path, http.StatusNotFound), "og:image") {
			t.Error("the page of a deleted player still has a picture")
		}
	})
}

func TestShareOtherThings(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	token := env.signInGuest(t).Tokens.AccessToken

	env.page(t, env.sharePath(t, token, CreateShareRequestKindProfile, ""), http.StatusOK, "লেভেল ১")
	if _, err := env.db.Exec(t.Context(),
		`INSERT INTO offices (key, level_number, name_bn, name_en, summary_bn, summary_en, reach_bn, reach_en,
		                      when_title_bn, when_title_en, source_title_bn, source_title_en)
		 VALUES ('helpline', 1, 'তথ্য সেবা', 'Helpline', 'কাজ', 'Work', 'জাতীয়', 'National', 'কখন', 'When', 'সূত্র', 'Source')`); err != nil {
		t.Fatal(err)
	}
	env.page(t, env.sharePath(t, token, CreateShareRequestKindOffice, "helpline"), http.StatusOK, "তথ্য সেবা")
	env.page(t, env.sharePath(t, token, CreateShareRequestKindMap, ""), http.StatusOK, "দেশ আলোয় ভরে উঠছে")
	for kind, ref := range map[CreateShareRequestKind]string{
		CreateShareRequestKindRound:  uuid.NewString(),
		CreateShareRequestKindDaily:  "",
		CreateShareRequestKindEvent:  "no_event",
		CreateShareRequestKindLevel:  "1",
		CreateShareRequestKindBadge:  "first_win",
		CreateShareRequestKindOffice: "no_office",
		CreateShareRequestKindDuel:   "ABCDEF",
		CreateShareRequestKindStreak: "",
	} {
		if res := env.share(t, token, kind, ref); res.status != http.StatusNotFound {
			t.Errorf("%s: status = %d, body = %s", kind, res.status, res.body)
		}
	}

	env.playRound(t, token, 1, 1, 0)
	env.page(t, env.sharePath(t, token, CreateShareRequestKindBadge, "first_win"), http.StatusOK, "প্রথম জয়")
	env.page(t, env.sharePath(t, token, CreateShareRequestKindStreak, ""), http.StatusOK, "১ দিন")
}

func TestInvitePages(t *testing.T) {
	env := newTestEnv(t)
	session := env.signInGuest(t)
	var code string
	if err := env.db.QueryRow(t.Context(), "SELECT friend_code FROM profiles WHERE user_id = $1", session.Me.Id).Scan(&code); err != nil {
		t.Fatal(err)
	}
	env.page(t, "/f/"+strings.ToLower(code), http.StatusOK, code, "og:image")
	env.page(t, "/f/ZZZZZZZ", http.StatusNotFound)
	env.page(t, "/d/%3Cscript%3E", http.StatusNotFound)
}
