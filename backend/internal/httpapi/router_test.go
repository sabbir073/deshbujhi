package httpapi

import (
	"bytes"
	"context"
	"encoding/base64"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"regexp"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/testcontainers/testcontainers-go/modules/postgres"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/database"
	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

// fakeClock lets tests move time forward to check expiry rules.
type fakeClock struct {
	mu  sync.Mutex
	now time.Time
}

func (c *fakeClock) Now() time.Time {
	c.mu.Lock()
	defer c.mu.Unlock()
	return c.now
}

func (c *fakeClock) Advance(d time.Duration) {
	c.mu.Lock()
	defer c.mu.Unlock()
	c.now = c.now.Add(d)
}

type testEnv struct {
	url    string
	db     *pgxpool.Pool
	clock  *fakeClock
	game   *game.Service
	auth   *auth.Service
	google *fakeGoogle
}

// newTestEnv starts a throwaway PostgreSQL 18, applies all migrations and serves the API.
func newTestEnv(t *testing.T) *testEnv {
	t.Helper()
	ctx := context.Background()

	ctr, err := postgres.Run(ctx, "postgres:18-alpine",
		postgres.WithDatabase("test"),
		postgres.WithUsername("test"),
		postgres.WithPassword("test"),
		postgres.BasicWaitStrategies(),
	)
	if err != nil {
		t.Fatalf("start postgres: %v", err)
	}
	t.Cleanup(func() { _ = ctr.Terminate(context.Background()) })

	url, err := ctr.ConnectionString(ctx, "sslmode=disable")
	if err != nil {
		t.Fatalf("connection string: %v", err)
	}
	db, err := database.Open(ctx, url, 4)
	if err != nil {
		t.Fatalf("open: %v", err)
	}
	t.Cleanup(db.Close)
	if err := database.Migrate(ctx, db); err != nil {
		t.Fatalf("migrate: %v", err)
	}

	clock := &fakeClock{now: time.Now()}
	seed := base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{7}, 32))
	issuer, err := auth.NewTokenIssuer(seed, clock.Now)
	if err != nil {
		t.Fatalf("token issuer: %v", err)
	}
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	google := newFakeGoogle(t)
	gameService := game.NewService(db, logger, clock.Now)
	authService := auth.NewService(db, issuer, google.verifier(clock.Now), clock.Now)
	srv := httptest.NewServer(NewRouter(logger, db, authService, gameService))
	t.Cleanup(srv.Close)

	return &testEnv{url: srv.URL, db: db, clock: clock, game: gameService, auth: authService, google: google}
}

type response struct {
	status int
	header http.Header
	body   []byte
}

func (r response) decode(t *testing.T, dst any) {
	t.Helper()
	if err := json.Unmarshal(r.body, dst); err != nil {
		t.Fatalf("decode %q: %v", r.body, err)
	}
}

func (r response) problemCode(t *testing.T) string {
	t.Helper()
	if ct := r.header.Get("Content-Type"); ct != "application/problem+json" {
		t.Fatalf("content type = %q, body = %s", ct, r.body)
	}
	var p Problem
	r.decode(t, &p)
	if p.Status != r.status {
		t.Fatalf("problem status %d does not match HTTP status %d", p.Status, r.status)
	}
	return p.Code
}

func (e *testEnv) do(t *testing.T, method, path string, body any, headers map[string]string) response {
	t.Helper()
	var reader io.Reader
	switch b := body.(type) {
	case nil:
	case string:
		reader = bytes.NewBufferString(b)
	default:
		raw, err := json.Marshal(b)
		if err != nil {
			t.Fatal(err)
		}
		reader = bytes.NewReader(raw)
	}
	req, err := http.NewRequest(method, e.url+path, reader)
	if err != nil {
		t.Fatal(err)
	}
	for k, v := range headers {
		req.Header.Set(k, v)
	}
	res, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	defer res.Body.Close()
	raw, err := io.ReadAll(res.Body)
	if err != nil {
		t.Fatal(err)
	}
	return response{status: res.StatusCode, header: res.Header, body: raw}
}

func bearer(token string) map[string]string {
	return map[string]string{"Authorization": "Bearer " + token}
}

func guestRequest() GuestSignInRequest {
	return GuestSignInRequest{
		InstallId: uuid.New(),
		Device:    DeviceInfo{AppVersion: 1, OsVersion: "16", Model: "Pixel 9"},
	}
}

func (e *testEnv) signInGuest(t *testing.T) AuthSession {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/auth/guest", guestRequest(), nil)
	if res.status != http.StatusCreated {
		t.Fatalf("guest sign-in status = %d, body = %s", res.status, res.body)
	}
	var session AuthSession
	res.decode(t, &session)
	return session
}

func (e *testEnv) refresh(t *testing.T, token string) response {
	t.Helper()
	return e.do(t, http.MethodPost, "/v1/auth/refresh", RefreshRequest{RefreshToken: token}, nil)
}

func TestSystemRoutes(t *testing.T) {
	env := newTestEnv(t)

	t.Run("health is up and sends server time and request id", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/health", nil, nil)
		if res.status != http.StatusOK {
			t.Fatalf("status = %d", res.status)
		}
		var body Health
		res.decode(t, &body)
		if body.Status != HealthStatusUp || body.Database != HealthDatabaseUp {
			t.Fatalf("body = %+v", body)
		}
		if _, err := time.Parse(time.RFC3339Nano, res.header.Get(headerServerTime)); err != nil {
			t.Fatalf("bad %s header: %v", headerServerTime, err)
		}
	})

	t.Run("valid client request id is echoed, bad one is replaced", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/health", nil, map[string]string{headerRequestID: "abc-12345"})
		if got := res.header.Get(headerRequestID); got != "abc-12345" {
			t.Fatalf("request id = %q", got)
		}
		const bad = "bad id <script>"
		res = env.do(t, http.MethodGet, "/health", nil, map[string]string{headerRequestID: bad})
		if got := res.header.Get(headerRequestID); got == bad || len(got) != 32 {
			t.Fatalf("request id = %q", got)
		}
	})

	t.Run("unknown path and wrong method return problem json", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/nope", nil, nil)
		if res.status != http.StatusNotFound || res.problemCode(t) != "not_found" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodGet, "/v1/auth/guest", nil, nil)
		if res.status != http.StatusMethodNotAllowed || res.problemCode(t) != "method_not_allowed" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("all 64 districts are seeded", func(t *testing.T) {
		var districts, divisions int
		err := env.db.QueryRow(context.Background(),
			"SELECT count(*), count(DISTINCT division_en) FROM districts").Scan(&districts, &divisions)
		if err != nil {
			t.Fatal(err)
		}
		if districts != 64 || divisions != 8 {
			t.Fatalf("districts = %d, divisions = %d", districts, divisions)
		}
	})
}

func TestGuestSignIn(t *testing.T) {
	env := newTestEnv(t)

	t.Run("creates a guest with a profile and working tokens", func(t *testing.T) {
		session := env.signInGuest(t)

		me := session.Me
		if !me.IsGuest || me.CurrentLevel != 1 || me.Language != Bn || me.Coins != 0 {
			t.Fatalf("me = %+v", me)
		}
		if !regexp.MustCompile(`^guest_[0-9a-f]{10}$`).MatchString(me.Username) {
			t.Fatalf("username = %q", me.Username)
		}
		if !regexp.MustCompile(`^অতিথি [০-৯]{4}$`).MatchString(me.DisplayName) {
			t.Fatalf("display name = %q", me.DisplayName)
		}

		res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(session.Tokens.AccessToken))
		if res.status != http.StatusOK {
			t.Fatalf("me status = %d, body = %s", res.status, res.body)
		}
		var fetched Me
		res.decode(t, &fetched)
		if fetched.Id != me.Id || fetched.Username != me.Username {
			t.Fatalf("fetched = %+v, want %+v", fetched, me)
		}
	})

	t.Run("two installs get two separate accounts", func(t *testing.T) {
		a, b := env.signInGuest(t), env.signInGuest(t)
		if a.Me.Id == b.Me.Id || a.Me.Username == b.Me.Username {
			t.Fatal("guests share an account")
		}
	})

	t.Run("only the token hash is stored", func(t *testing.T) {
		session := env.signInGuest(t)
		var n int
		err := env.db.QueryRow(context.Background(),
			"SELECT count(*) FROM refresh_tokens WHERE token_hash = convert_to($1, 'UTF8')",
			session.Tokens.RefreshToken).Scan(&n)
		if err != nil {
			t.Fatal(err)
		}
		if n != 0 {
			t.Fatal("raw refresh token found in the database")
		}
	})

	t.Run("rejects bad input", func(t *testing.T) {
		valid := guestRequest()
		noInstall := valid
		noInstall.InstallId = uuid.Nil
		badVersion := valid
		badVersion.Device.AppVersion = 0
		longModel := valid
		longModel.Device.Model = string(bytes.Repeat([]byte("x"), 65))

		cases := []struct {
			name string
			body any
			code string
		}{
			{"not json", "{", "invalid_json"},
			{"two json values", `{"a":1}{"b":2}`, "invalid_json"},
			{"nil install id", noInstall, "invalid_install_id"},
			{"app version zero", badVersion, "invalid_device"},
			{"model too long", longModel, "invalid_device"},
		}
		for _, tc := range cases {
			res := env.do(t, http.MethodPost, "/v1/auth/guest", tc.body, nil)
			if res.status != http.StatusBadRequest || res.problemCode(t) != tc.code {
				t.Errorf("%s: status = %d, body = %s", tc.name, res.status, res.body)
			}
		}
	})

	t.Run("refuses an oversized body", func(t *testing.T) {
		big := `{"pad":"` + string(bytes.Repeat([]byte("a"), maxBodyBytes+1)) + `"}`
		res := env.do(t, http.MethodPost, "/v1/auth/guest", big, nil)
		if res.status != http.StatusRequestEntityTooLarge {
			t.Fatalf("status = %d", res.status)
		}
	})
}

func TestAccessToken(t *testing.T) {
	env := newTestEnv(t)
	session := env.signInGuest(t)

	t.Run("missing, malformed and tampered tokens are refused", func(t *testing.T) {
		// The first character of the signature is swapped for one that is surely different.
		token := session.Tokens.AccessToken
		dot := strings.LastIndex(token, ".")
		swapped := "A"
		if token[dot+1] == 'A' {
			swapped = "B"
		}
		tampered := token[:dot+1] + swapped + token[dot+2:]
		cases := map[string]map[string]string{
			"unauthorized":         nil,
			"invalid_access_token": bearer("not-a-jwt"),
		}
		for code, headers := range cases {
			res := env.do(t, http.MethodGet, "/v1/me", nil, headers)
			if res.status != http.StatusUnauthorized || res.problemCode(t) != code {
				t.Errorf("want %s: status = %d, body = %s", code, res.status, res.body)
			}
		}
		res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(tampered))
		if res.status != http.StatusUnauthorized {
			t.Fatalf("tampered token accepted: %d", res.status)
		}
	})

	t.Run("unsigned token is refused", func(t *testing.T) {
		header := base64.RawURLEncoding.EncodeToString([]byte(`{"alg":"none","typ":"JWT"}`))
		payload := base64.RawURLEncoding.EncodeToString(
			[]byte(`{"iss":"deshbujhi","sub":"` + session.Me.Id.String() + `","exp":99999999999}`))
		res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(header+"."+payload+"."))
		if res.status != http.StatusUnauthorized {
			t.Fatalf("alg none accepted: %d", res.status)
		}
	})

	t.Run("expires after 15 minutes", func(t *testing.T) {
		env.clock.Advance(auth.AccessTokenTTL - time.Second)
		if res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(session.Tokens.AccessToken)); res.status != http.StatusOK {
			t.Fatalf("status before expiry = %d", res.status)
		}
		env.clock.Advance(2 * time.Second)
		res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(session.Tokens.AccessToken))
		if res.status != http.StatusUnauthorized || res.problemCode(t) != "invalid_access_token" {
			t.Fatalf("status after expiry = %d", res.status)
		}
	})

	t.Run("banned account loses access", func(t *testing.T) {
		fresh := env.signInGuest(t)
		_, err := env.db.Exec(context.Background(), "UPDATE users SET status = 'banned' WHERE id = $1", fresh.Me.Id)
		if err != nil {
			t.Fatal(err)
		}
		res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(fresh.Tokens.AccessToken))
		if res.status != http.StatusUnauthorized || res.problemCode(t) != "account_unavailable" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		if res := env.refresh(t, fresh.Tokens.RefreshToken); res.status != http.StatusUnauthorized {
			t.Fatalf("banned account refreshed: %d", res.status)
		}
	})
}

func TestRefreshTokens(t *testing.T) {
	env := newTestEnv(t)

	t.Run("rotation gives a new working pair for the same account", func(t *testing.T) {
		session := env.signInGuest(t)
		res := env.refresh(t, session.Tokens.RefreshToken)
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var tokens AuthTokens
		res.decode(t, &tokens)
		if tokens.RefreshToken == session.Tokens.RefreshToken {
			t.Fatal("refresh token was not rotated")
		}
		meRes := env.do(t, http.MethodGet, "/v1/me", nil, bearer(tokens.AccessToken))
		var me Me
		meRes.decode(t, &me)
		if meRes.status != http.StatusOK || me.Id != session.Me.Id {
			t.Fatalf("status = %d, me = %+v", meRes.status, me)
		}
	})

	t.Run("a retry inside the grace window still works", func(t *testing.T) {
		session := env.signInGuest(t)
		if res := env.refresh(t, session.Tokens.RefreshToken); res.status != http.StatusOK {
			t.Fatalf("first refresh = %d", res.status)
		}
		env.clock.Advance(30 * time.Second)
		if res := env.refresh(t, session.Tokens.RefreshToken); res.status != http.StatusOK {
			t.Fatalf("retry = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("reuse after the grace window revokes the whole sign-in", func(t *testing.T) {
		session := env.signInGuest(t)
		first := env.refresh(t, session.Tokens.RefreshToken)
		var rotated AuthTokens
		first.decode(t, &rotated)

		env.clock.Advance(2 * time.Minute)

		res := env.refresh(t, session.Tokens.RefreshToken)
		if res.status != http.StatusUnauthorized || res.problemCode(t) != "invalid_refresh_token" {
			t.Fatalf("reuse: status = %d, body = %s", res.status, res.body)
		}
		if res := env.refresh(t, rotated.RefreshToken); res.status != http.StatusUnauthorized {
			t.Fatalf("newest token survived reuse detection: %d", res.status)
		}
	})

	t.Run("expires after 90 days", func(t *testing.T) {
		session := env.signInGuest(t)
		env.clock.Advance(auth.RefreshTokenTTL + time.Minute)
		if res := env.refresh(t, session.Tokens.RefreshToken); res.status != http.StatusUnauthorized {
			t.Fatalf("expired token accepted: %d", res.status)
		}
	})

	t.Run("unknown and empty tokens are refused", func(t *testing.T) {
		if res := env.refresh(t, "does-not-exist"); res.status != http.StatusUnauthorized {
			t.Fatalf("unknown token: %d", res.status)
		}
		res := env.refresh(t, "")
		if res.status != http.StatusBadRequest || res.problemCode(t) != "invalid_refresh_token" {
			t.Fatalf("empty token: %d", res.status)
		}
	})

	t.Run("concurrent refreshes never fail the player", func(t *testing.T) {
		session := env.signInGuest(t)
		const calls = 8
		statuses := make(chan int, calls)
		for range calls {
			go func() { statuses <- env.refresh(t, session.Tokens.RefreshToken).status }()
		}
		for range calls {
			if status := <-statuses; status != http.StatusOK {
				t.Fatalf("concurrent refresh status = %d", status)
			}
		}
	})
}

func TestLogout(t *testing.T) {
	env := newTestEnv(t)
	session := env.signInGuest(t)
	body := RefreshRequest{RefreshToken: session.Tokens.RefreshToken}

	if res := env.do(t, http.MethodPost, "/v1/auth/logout", body, nil); res.status != http.StatusNoContent {
		t.Fatalf("logout status = %d, body = %s", res.status, res.body)
	}
	if res := env.refresh(t, session.Tokens.RefreshToken); res.status != http.StatusUnauthorized {
		t.Fatalf("refresh after logout = %d", res.status)
	}
	// Logging out twice, or with a token the server never issued, is still a success.
	if res := env.do(t, http.MethodPost, "/v1/auth/logout", body, nil); res.status != http.StatusNoContent {
		t.Fatalf("second logout = %d", res.status)
	}
	unknown := RefreshRequest{RefreshToken: "never-issued"}
	if res := env.do(t, http.MethodPost, "/v1/auth/logout", unknown, nil); res.status != http.StatusNoContent {
		t.Fatalf("unknown logout = %d", res.status)
	}
}
