package httpapi

import (
	"crypto/rand"
	"crypto/rsa"
	"encoding/base64"
	"encoding/json"
	"math/big"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/golang-jwt/jwt/v5"
	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
)

const testGoogleClientID = "test-client.apps.googleusercontent.com"

// fakeGoogle signs ID tokens and serves the matching public key, like Google does.
type fakeGoogle struct {
	key     *rsa.PrivateKey
	keysURL string
}

func newFakeGoogle(t *testing.T) *fakeGoogle {
	t.Helper()
	key, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatalf("generate key: %v", err)
	}
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		_ = json.NewEncoder(w).Encode(map[string]any{"keys": []map[string]string{{
			"kid": "test-key",
			"kty": "RSA",
			"n":   base64.RawURLEncoding.EncodeToString(key.N.Bytes()),
			"e":   base64.RawURLEncoding.EncodeToString(big.NewInt(int64(key.E)).Bytes()),
		}}})
	}))
	t.Cleanup(srv.Close)
	return &fakeGoogle{key: key, keysURL: srv.URL}
}

func (g *fakeGoogle) verifier(now func() time.Time) *auth.GoogleVerifier {
	return auth.NewGoogleVerifier(testGoogleClientID, g.keysURL, now)
}

// idToken signs a token for subject. change may alter the claims or the key used.
func (g *fakeGoogle) idToken(t *testing.T, now time.Time, subject string, change func(jwt.MapClaims, **rsa.PrivateKey)) string {
	t.Helper()
	claims := jwt.MapClaims{
		"iss":            "https://accounts.google.com",
		"aud":            testGoogleClientID,
		"sub":            subject,
		"email":          subject + "@example.com",
		"email_verified": true,
		"name":           "রহিম উদ্দিন",
		"iat":            now.Unix(),
		"exp":            now.Add(time.Hour).Unix(),
	}
	key := g.key
	if change != nil {
		change(claims, &key)
	}
	token := jwt.NewWithClaims(jwt.SigningMethodRS256, claims)
	token.Header["kid"] = "test-key"
	signed, err := token.SignedString(key)
	if err != nil {
		t.Fatalf("sign id token: %v", err)
	}
	return signed
}

func (e *testEnv) googleSignIn(t *testing.T, idToken string, headers map[string]string) response {
	t.Helper()
	return e.do(t, http.MethodPost, "/v1/auth/google", GoogleSignInRequest{
		IdToken:   idToken,
		InstallId: uuid.New(),
		Device:    DeviceInfo{AppVersion: 1, OsVersion: "16", Model: "Pixel 9"},
	}, headers)
}

func TestGoogleSignIn(t *testing.T) {
	env := newTestEnv(t)
	now := env.clock.Now()

	t.Run("a guest who signs in keeps the account and its progress", func(t *testing.T) {
		guest := env.signInGuest(t)
		if _, err := env.db.Exec(t.Context(), `UPDATE profiles SET xp_total = 250 WHERE user_id = $1`, guest.Me.Id); err != nil {
			t.Fatalf("give xp: %v", err)
		}

		res := env.googleSignIn(t, env.google.idToken(t, now, "link-1", nil), bearer(guest.Tokens.AccessToken))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var session GoogleSignInSession
		res.decode(t, &session)

		if session.Outcome != Linked {
			t.Errorf("outcome = %q, want linked", session.Outcome)
		}
		if session.Me.Id != guest.Me.Id {
			t.Errorf("player changed from %s to %s", guest.Me.Id, session.Me.Id)
		}
		if session.Me.IsGuest {
			t.Error("player is still a guest")
		}
		if session.Me.XpTotal != 250 {
			t.Errorf("xp = %d, want 250", session.Me.XpTotal)
		}
		if session.Me.DisplayName != "রহিম উদ্দিন" {
			t.Errorf("display name = %q, want the Google name", session.Me.DisplayName)
		}

		me := env.do(t, http.MethodGet, "/v1/me", nil, bearer(session.Tokens.AccessToken))
		if me.status != http.StatusOK {
			t.Errorf("new access token: status = %d", me.status)
		}
	})

	t.Run("the same Google account gets its player back on another phone", func(t *testing.T) {
		token := env.google.idToken(t, now, "return-1", nil)
		var first, second GoogleSignInSession
		env.googleSignIn(t, token, nil).decode(t, &first)
		if first.Outcome != Created {
			t.Fatalf("first outcome = %q, want created", first.Outcome)
		}

		// The second phone has its own guest, which must not replace the player.
		guest := env.signInGuest(t)
		res := env.googleSignIn(t, token, bearer(guest.Tokens.AccessToken))
		res.decode(t, &second)
		if second.Outcome != SignedIn {
			t.Errorf("second outcome = %q, want signed_in", second.Outcome)
		}
		if second.Me.Id != first.Me.Id {
			t.Errorf("player = %s, want %s", second.Me.Id, first.Me.Id)
		}
	})

	t.Run("a second Google account cannot take over a linked player", func(t *testing.T) {
		guest := env.signInGuest(t)
		var linked, other GoogleSignInSession
		env.googleSignIn(t, env.google.idToken(t, now, "owner-1", nil), bearer(guest.Tokens.AccessToken)).decode(t, &linked)
		env.googleSignIn(t, env.google.idToken(t, now, "owner-2", nil), bearer(linked.Tokens.AccessToken)).decode(t, &other)

		if other.Outcome != Created {
			t.Errorf("outcome = %q, want created", other.Outcome)
		}
		if other.Me.Id == linked.Me.Id {
			t.Error("the second Google account got the first one's player")
		}
	})

	t.Run("a banned player cannot sign in", func(t *testing.T) {
		token := env.google.idToken(t, now, "banned-1", nil)
		var session GoogleSignInSession
		env.googleSignIn(t, token, nil).decode(t, &session)
		if _, err := env.db.Exec(t.Context(), `UPDATE users SET status = 'banned' WHERE id = $1`, session.Me.Id); err != nil {
			t.Fatalf("ban: %v", err)
		}

		res := env.googleSignIn(t, token, nil)
		if res.status != http.StatusForbidden || res.problemCode(t) != "account_unavailable" {
			t.Errorf("status = %d, code = %q", res.status, res.problemCode(t))
		}
	})

	t.Run("bad tokens are refused", func(t *testing.T) {
		stranger, err := rsa.GenerateKey(rand.Reader, 2048)
		if err != nil {
			t.Fatalf("generate key: %v", err)
		}
		cases := map[string]func(jwt.MapClaims, **rsa.PrivateKey){
			"issued for another app": func(c jwt.MapClaims, _ **rsa.PrivateKey) { c["aud"] = "someone-else.apps.googleusercontent.com" },
			"expired":                func(c jwt.MapClaims, _ **rsa.PrivateKey) { c["exp"] = now.Add(-time.Minute).Unix() },
			"not from Google":        func(c jwt.MapClaims, _ **rsa.PrivateKey) { c["iss"] = "https://accounts.example.com" },
			"no subject":             func(c jwt.MapClaims, _ **rsa.PrivateKey) { delete(c, "sub") },
			"signed by someone else": func(_ jwt.MapClaims, key **rsa.PrivateKey) { *key = stranger },
		}
		for name, change := range cases {
			res := env.googleSignIn(t, env.google.idToken(t, now, "bad-1", change), nil)
			if res.status != http.StatusUnauthorized || res.problemCode(t) != "invalid_google_token" {
				t.Errorf("%s: status = %d, body = %s", name, res.status, res.body)
			}
		}

		res := env.googleSignIn(t, "not-a-token", nil)
		if res.status != http.StatusUnauthorized {
			t.Errorf("garbage token: status = %d", res.status)
		}
		res = env.googleSignIn(t, env.google.idToken(t, now, "bad-2", nil), bearer("broken"))
		if res.status != http.StatusUnauthorized || res.problemCode(t) != "invalid_access_token" {
			t.Errorf("bad access token: status = %d, body = %s", res.status, res.body)
		}
	})
}
