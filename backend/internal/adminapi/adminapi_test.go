package adminapi

import (
	"bytes"
	"context"
	"crypto/rsa"
	"encoding/base64"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"net/http/cookiejar"
	"net/http/httptest"
	"os"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/golang-jwt/jwt/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/admin"
	"github.com/sabbir073/deshbujhi/backend/internal/auth/authtest"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
	"github.com/sabbir073/deshbujhi/backend/internal/testdb"
)

func TestMain(m *testing.M) {
	os.Exit(testdb.Main(m))
}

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
	google *authtest.Google
	box    *admin.SecretBox
	server *Server
}

func newTestEnv(t *testing.T, opts Options) *testEnv {
	t.Helper()
	db := testdb.New(t)
	clock := &fakeClock{now: time.Date(2026, 12, 4, 6, 0, 0, 0, time.UTC)}
	box, err := admin.NewSecretBox(base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{7}, 32)))
	if err != nil {
		t.Fatal(err)
	}
	google := authtest.NewGoogle(t)
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))

	router := chi.NewRouter()
	server := New(logger, db, google.Verifier(clock.Now), box, clock.Now, opts)
	server.Mount(router)
	srv := httptest.NewServer(router)
	t.Cleanup(srv.Close)
	return &testEnv{url: srv.URL, db: db, clock: clock, google: google, box: box, server: server}
}

// addMember puts a person on the team, as an invitation would. Their e-mail is name@example.com.
func (e *testEnv) addMember(t *testing.T, name string, role store.AdminRole) store.AdminMember {
	t.Helper()
	member, err := store.New(e.db).InsertAdminMember(context.Background(), store.InsertAdminMemberParams{
		Email:     name + "@example.com",
		Name:      name,
		Role:      role,
		CreatedAt: e.clock.Now(),
	})
	if err != nil {
		t.Fatalf("add member: %v", err)
	}
	return member
}

// browser is one member's browser: it keeps the session cookie between requests.
type browser struct {
	env    *testEnv
	client *http.Client
	// noHeader leaves out the header that every change needs.
	noHeader bool
}

func (e *testEnv) browser(t *testing.T) *browser {
	t.Helper()
	jar, err := cookiejar.New(nil)
	if err != nil {
		t.Fatal(err)
	}
	return &browser{env: e, client: &http.Client{Jar: jar}}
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
	var p Problem
	r.decode(t, &p)
	return p.Code
}

func (b *browser) do(t *testing.T, method, path string, body any) response {
	t.Helper()
	var reader io.Reader
	if body != nil {
		raw, err := json.Marshal(body)
		if err != nil {
			t.Fatal(err)
		}
		reader = bytes.NewReader(raw)
	}
	req, err := http.NewRequest(method, b.env.url+path, reader)
	if err != nil {
		t.Fatal(err)
	}
	if !b.noHeader {
		req.Header.Set(headerAdminRequest, "1")
	}
	res, err := b.client.Do(req)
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

// expect fails the test unless the response has the status and, for errors, the problem code.
func expect(t *testing.T, res response, status int, code string) {
	t.Helper()
	if res.status != status {
		t.Fatalf("status = %d, want %d, body = %s", res.status, status, res.body)
	}
	if code != "" && res.problemCode(t) != code {
		t.Fatalf("code = %s, want %s", res.problemCode(t), code)
	}
}

// signInGoogle takes the browser through Google sign-in, up to the authenticator step.
func (b *browser) signInGoogle(t *testing.T, name string) Session {
	t.Helper()
	token := b.env.google.IDToken(t, b.env.clock.Now(), name, nil)
	res := b.do(t, http.MethodPost, "/admin/v1/auth/google", GoogleSignInRequest{IdToken: token})
	expect(t, res, http.StatusOK, "")
	var session Session
	res.decode(t, &session)
	return session
}

// code is the authenticator code a member's app shows right now.
func (e *testEnv) code(t *testing.T, memberEmail string) string {
	t.Helper()
	member, err := store.New(e.db).GetAdminMemberByEmail(context.Background(), memberEmail)
	if err != nil {
		t.Fatalf("load member: %v", err)
	}
	secret, err := e.box.Open(member.TotpSecret)
	if err != nil {
		t.Fatalf("open secret: %v", err)
	}
	return admin.TOTPCode(secret, admin.TOTPStep(e.clock.Now()))
}

// signIn takes a member all the way in: Google, authenticator set-up when needed, and a code.
func (e *testEnv) signIn(t *testing.T, name string) *browser {
	t.Helper()
	b := e.browser(t)
	session := b.signInGoogle(t, name)
	if session.Step == SessionStepSetUp {
		expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/two-step/setup", nil), http.StatusOK, "")
	}
	// A code works once, so a member who signs in again waits for the next one.
	e.clock.Advance(time.Minute)
	res := b.do(t, http.MethodPost, "/admin/v1/auth/two-step", TwoStepRequest{Code: e.code(t, name+"@example.com")})
	expect(t, res, http.StatusOK, "")
	return b
}

func (e *testEnv) auditSummaries(t *testing.T) []string {
	t.Helper()
	rows, err := store.New(e.db).ListAudit(context.Background(), store.ListAuditParams{RowLimit: 100})
	if err != nil {
		t.Fatal(err)
	}
	summaries := make([]string, 0, len(rows))
	for _, row := range rows {
		summaries = append(summaries, row.Summary)
	}
	return summaries
}

func TestSignIn(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "owner", store.AdminRoleOwner)

	t.Run("a stranger is refused", func(t *testing.T) {
		b := env.browser(t)
		token := env.google.IDToken(t, env.clock.Now(), "stranger", nil)
		res := b.do(t, http.MethodPost, "/admin/v1/auth/google", GoogleSignInRequest{IdToken: token})
		expect(t, res, http.StatusForbidden, "not_on_team")
	})

	t.Run("dev sign-in is off unless switched on", func(t *testing.T) {
		res := env.browser(t).do(t, http.MethodPost, "/admin/v1/auth/dev", DevSignInRequest{Email: "owner@example.com"})
		expect(t, res, http.StatusNotFound, "not_found")
	})

	t.Run("no session, no entry", func(t *testing.T) {
		expect(t, env.browser(t).do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusUnauthorized, "unauthorized")
	})

	t.Run("a change without the admin header is refused", func(t *testing.T) {
		b := env.browser(t)
		b.noHeader = true
		token := env.google.IDToken(t, env.clock.Now(), "owner", nil)
		res := b.do(t, http.MethodPost, "/admin/v1/auth/google", GoogleSignInRequest{IdToken: token})
		expect(t, res, http.StatusForbidden, "missing_admin_header")
	})

	b := env.browser(t)
	t.Run("Google alone is not enough", func(t *testing.T) {
		session := b.signInGoogle(t, "owner")
		if session.Step != SessionStepSetUp || len(session.Permissions) != 0 {
			t.Fatalf("session = %+v", session)
		}
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusForbidden, "two_step_required")
	})

	t.Run("the secret stays the same until it is confirmed", func(t *testing.T) {
		var first, second TwoStepSetup
		b.do(t, http.MethodPost, "/admin/v1/auth/two-step/setup", nil).decode(t, &first)
		b.do(t, http.MethodPost, "/admin/v1/auth/two-step/setup", nil).decode(t, &second)
		if first.Secret == "" || first.Secret != second.Secret {
			t.Fatalf("secrets = %q, %q", first.Secret, second.Secret)
		}
		if !strings.HasPrefix(first.Uri, "otpauth://totp/") || !strings.Contains(first.Uri, first.Secret) {
			t.Fatalf("uri = %s", first.Uri)
		}
	})

	t.Run("a wrong code is refused, the right one signs in", func(t *testing.T) {
		expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/two-step", TwoStepRequest{Code: "000000"}), http.StatusUnauthorized, "wrong_code")

		code := env.code(t, "owner@example.com")
		res := b.do(t, http.MethodPost, "/admin/v1/auth/two-step", TwoStepRequest{Code: code})
		expect(t, res, http.StatusOK, "")
		var session Session
		res.decode(t, &session)
		if session.Step != SessionStepDone || len(session.Permissions) != 6 || !session.Member.TwoStep {
			t.Fatalf("session = %+v", session)
		}
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusOK, "")
		expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/two-step/setup", nil), http.StatusConflict, "two_step_already_set")

		// The same code does not open a second session.
		other := env.browser(t)
		if other.signInGoogle(t, "owner").Step != SessionStepVerify {
			t.Fatalf("a member with an authenticator was asked to set one up")
		}
		expect(t, other.do(t, http.MethodPost, "/admin/v1/auth/two-step", TwoStepRequest{Code: code}), http.StatusUnauthorized, "wrong_code")
	})

	t.Run("another Google account with the same address is refused", func(t *testing.T) {
		token := env.google.IDToken(t, env.clock.Now(), "owner", func(c jwt.MapClaims, _ **rsa.PrivateKey) { c["sub"] = "impostor" })
		res := env.browser(t).do(t, http.MethodPost, "/admin/v1/auth/google", GoogleSignInRequest{IdToken: token})
		expect(t, res, http.StatusForbidden, "not_on_team")
	})

	t.Run("signing out ends the session", func(t *testing.T) {
		expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/logout", nil), http.StatusNoContent, "")
		expect(t, b.do(t, http.MethodGet, "/admin/v1/auth/session", nil), http.StatusUnauthorized, "unauthorized")
	})
}

func TestSessionEnds(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "owner", store.AdminRoleOwner)

	t.Run("after twelve idle hours", func(t *testing.T) {
		b := env.signIn(t, "owner")
		env.clock.Advance(admin.SessionIdle - time.Minute)
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusOK, "")
		env.clock.Advance(admin.SessionIdle + time.Minute)
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusUnauthorized, "unauthorized")
	})

	t.Run("after a week, however much it is used", func(t *testing.T) {
		b := env.signIn(t, "owner")
		for used := 6 * time.Hour; used < admin.SessionLife; used += 6 * time.Hour {
			env.clock.Advance(6 * time.Hour)
			expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusOK, "")
		}
		env.clock.Advance(6 * time.Hour)
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusUnauthorized, "unauthorized")
	})
}

func TestWrongCodesLockTheMember(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "owner", store.AdminRoleOwner)
	env.signIn(t, "owner")

	b := env.browser(t)
	b.signInGoogle(t, "owner")
	for range admin.MaxWrongCodes {
		expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/two-step", TwoStepRequest{Code: "000000"}), http.StatusUnauthorized, "wrong_code")
	}
	env.clock.Advance(time.Minute)
	right := TwoStepRequest{Code: env.code(t, "owner@example.com")}
	expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/two-step", right), http.StatusTooManyRequests, "too_many_wrong_codes")

	env.clock.Advance(admin.CodeLock)
	right = TwoStepRequest{Code: env.code(t, "owner@example.com")}
	expect(t, b.do(t, http.MethodPost, "/admin/v1/auth/two-step", right), http.StatusOK, "")
}

func TestDevSignIn(t *testing.T) {
	env := newTestEnv(t, Options{DevLogin: true})
	env.addMember(t, "owner", store.AdminRoleOwner)

	b := env.browser(t)
	res := b.do(t, http.MethodPost, "/admin/v1/auth/dev", DevSignInRequest{Email: " Owner@Example.com "})
	expect(t, res, http.StatusOK, "")
	// The authenticator step is not skipped.
	expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusForbidden, "two_step_required")
	expect(t, env.browser(t).do(t, http.MethodPost, "/admin/v1/auth/dev", DevSignInRequest{Email: "nobody@example.com"}), http.StatusForbidden, "not_on_team")
}

func TestEnsureOwner(t *testing.T) {
	env := newTestEnv(t, Options{})
	ctx := context.Background()
	for range 2 {
		if err := EnsureOwner(ctx, env.db, " Boss@Example.com ", env.clock.Now()); err != nil {
			t.Fatal(err)
		}
	}
	members, err := store.New(env.db).ListAdminMembers(ctx)
	if err != nil {
		t.Fatal(err)
	}
	if len(members) != 1 || members[0].Email != "boss@example.com" || members[0].Role != store.AdminRoleOwner {
		t.Fatalf("members = %+v", members)
	}
	if err := EnsureOwner(ctx, env.db, "not an address", env.clock.Now()); err == nil {
		t.Fatalf("a bad address was accepted")
	}
}

func TestTeam(t *testing.T) {
	env := newTestEnv(t, Options{})
	owner := env.addMember(t, "owner", store.AdminRoleOwner)
	env.addMember(t, "editor", store.AdminRoleEditor)
	ownerBrowser := env.signIn(t, "owner")
	editorBrowser := env.signIn(t, "editor")

	invite := InviteRequest{Email: "Reviewer@Example.com", Name: "Reviewer R", Role: RoleReviewer}

	t.Run("only an owner manages the team", func(t *testing.T) {
		expect(t, editorBrowser.do(t, http.MethodPost, "/admin/v1/team", invite), http.StatusForbidden, "not_allowed")
		expect(t, editorBrowser.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusOK, "")
	})

	var reviewer Member
	t.Run("an invited person can sign in", func(t *testing.T) {
		res := ownerBrowser.do(t, http.MethodPost, "/admin/v1/team", invite)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &reviewer)
		if reviewer.Email != "reviewer@example.com" || reviewer.Joined || reviewer.TwoStep {
			t.Fatalf("member = %+v", reviewer)
		}
		expect(t, ownerBrowser.do(t, http.MethodPost, "/admin/v1/team", invite), http.StatusConflict, "member_exists")
		bad := invite
		bad.Email = "nobody"
		expect(t, ownerBrowser.do(t, http.MethodPost, "/admin/v1/team", bad), http.StatusUnprocessableEntity, "invalid_member")

		env.signIn(t, "reviewer")
		var list MemberList
		ownerBrowser.do(t, http.MethodGet, "/admin/v1/team", nil).decode(t, &list)
		if len(list.Items) != 3 || !list.Items[2].Joined || !list.Items[2].TwoStep {
			t.Fatalf("team = %+v", list.Items)
		}
	})

	t.Run("a change needs a reason", func(t *testing.T) {
		role := RoleEditor
		path := "/admin/v1/team/" + reviewer.Id.String()
		expect(t, ownerBrowser.do(t, http.MethodPatch, path, MemberUpdate{Role: &role, Reason: " "}), http.StatusUnprocessableEntity, "reason_required")
		res := ownerBrowser.do(t, http.MethodPatch, path, MemberUpdate{Role: &role, Reason: "Now writes questions"})
		expect(t, res, http.StatusOK, "")
		var changed Member
		res.decode(t, &changed)
		if changed.Role != RoleEditor || changed.Name != "Reviewer R" {
			t.Fatalf("member = %+v", changed)
		}
	})

	t.Run("the team always keeps an owner", func(t *testing.T) {
		role := RoleSupport
		path := "/admin/v1/team/" + owner.ID.String()
		expect(t, ownerBrowser.do(t, http.MethodPatch, path, MemberUpdate{Role: &role, Reason: "Stepping down"}), http.StatusConflict, "last_owner")
		expect(t, ownerBrowser.do(t, http.MethodPost, path+"/remove", ReasonRequest{Reason: "Leaving"}), http.StatusConflict, "cannot_remove_self")
	})

	t.Run("resetting two-step signs the member out and asks for a new set-up", func(t *testing.T) {
		b := env.signIn(t, "reviewer")
		path := "/admin/v1/team/" + reviewer.Id.String() + "/reset-two-step"
		expect(t, ownerBrowser.do(t, http.MethodPost, path, ReasonRequest{Reason: "Lost phone"}), http.StatusNoContent, "")
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusUnauthorized, "unauthorized")
		if step := env.browser(t).signInGoogle(t, "reviewer").Step; step != SessionStepSetUp {
			t.Fatalf("step = %s", step)
		}
	})

	t.Run("a removed member is out at once and can be invited again", func(t *testing.T) {
		b := env.signIn(t, "reviewer")
		path := "/admin/v1/team/" + reviewer.Id.String() + "/remove"
		expect(t, ownerBrowser.do(t, http.MethodPost, path, ReasonRequest{Reason: "Contract ended"}), http.StatusNoContent, "")
		expect(t, b.do(t, http.MethodGet, "/admin/v1/team", nil), http.StatusUnauthorized, "unauthorized")
		token := env.google.IDToken(t, env.clock.Now(), "reviewer", nil)
		expect(t, env.browser(t).do(t, http.MethodPost, "/admin/v1/auth/google", GoogleSignInRequest{IdToken: token}), http.StatusForbidden, "not_on_team")
		expect(t, ownerBrowser.do(t, http.MethodPost, path, ReasonRequest{Reason: "Again"}), http.StatusNotFound, "member_not_found")
		expect(t, ownerBrowser.do(t, http.MethodPost, "/admin/v1/team", invite), http.StatusCreated, "")
	})

	t.Run("every change is in the audit log", func(t *testing.T) {
		var page AuditPage
		res := editorBrowser.do(t, http.MethodGet, "/admin/v1/audit?limit=3", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &page)
		if len(page.Items) != 3 || page.NextBefore == nil {
			t.Fatalf("page = %+v", page)
		}
		if page.Items[0].Summary != "Invited Reviewer R as reviewer" || page.Items[1].Summary != "Removed Reviewer R from the team" || page.Items[1].Reason != "Contract ended" {
			t.Fatalf("items = %+v", page.Items)
		}
		res = editorBrowser.do(t, http.MethodGet, "/admin/v1/audit?before="+page.NextBefore.String(), nil)
		var rest AuditPage
		res.decode(t, &rest)
		if len(rest.Items) == 0 || rest.NextBefore != nil || rest.Items[0].Id == page.Items[2].Id {
			t.Fatalf("second page = %+v", rest)
		}

		expect(t, editorBrowser.do(t, http.MethodGet, "/admin/v1/audit/export", nil), http.StatusForbidden, "not_allowed")
		export := ownerBrowser.do(t, http.MethodGet, "/admin/v1/audit/export", nil)
		expect(t, export, http.StatusOK, "")
		if !strings.Contains(string(export.body), "Removed Reviewer R from the team,Contract ended") {
			t.Fatalf("export = %s", export.body)
		}
	})
}

func TestSettings(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "owner", store.AdminRoleOwner)
	env.addMember(t, "support", store.AdminRoleSupport)
	ownerBrowser := env.signIn(t, "owner")

	var settings AppSettings
	res := ownerBrowser.do(t, http.MethodGet, "/admin/v1/settings", nil)
	expect(t, res, http.StatusOK, "")
	res.decode(t, &settings)
	if settings.Versions.MinCode != 1 || settings.Maintenance.Enabled || !settings.Features.Duels || settings.Game.ReportRewardCoins != 20 {
		t.Fatalf("defaults = %+v", settings)
	}

	reason := "Release 1.0.4"
	settings.Reason = &reason
	settings.Versions = VersionSettings{LatestName: "1.0.4", LatestCode: 14, MinCode: 12, SuggestCode: 14}
	settings.Maintenance = MaintenanceSettings{Enabled: true, MessageBn: " একটু বিশ্রাম নিচ্ছি। "}
	settings.Features.Duels = false
	settings.Links.PrivacyUrl = "https://deshbujhi.app/privacy"

	t.Run("only an owner saves", func(t *testing.T) {
		expect(t, env.signIn(t, "support").do(t, http.MethodPut, "/admin/v1/settings", settings), http.StatusForbidden, "not_allowed")
	})

	t.Run("settings that cannot work are refused", func(t *testing.T) {
		bad := settings
		bad.Versions.MinCode = 15
		expect(t, ownerBrowser.do(t, http.MethodPut, "/admin/v1/settings", bad), http.StatusUnprocessableEntity, "invalid_settings")
		bad = settings
		bad.Links.PrivacyUrl = "http://deshbujhi.app/privacy"
		expect(t, ownerBrowser.do(t, http.MethodPut, "/admin/v1/settings", bad), http.StatusUnprocessableEntity, "invalid_settings")
		bad = settings
		bad.Reason = nil
		expect(t, ownerBrowser.do(t, http.MethodPut, "/admin/v1/settings", bad), http.StatusUnprocessableEntity, "reason_required")
	})

	t.Run("saved settings reach the rows the app reads", func(t *testing.T) {
		expect(t, ownerBrowser.do(t, http.MethodPut, "/admin/v1/settings", settings), http.StatusOK, "")

		var saved AppSettings
		ownerBrowser.do(t, http.MethodGet, "/admin/v1/settings", nil).decode(t, &saved)
		if saved.Versions != settings.Versions || saved.Maintenance.MessageBn != "একটু বিশ্রাম নিচ্ছি।" || saved.Features.Duels || saved.Links.PrivacyUrl != settings.Links.PrivacyUrl {
			t.Fatalf("saved = %+v", saved)
		}

		q := store.New(env.db)
		minVersion, err := q.GetAppConfig(context.Background(), configMinAppVersion)
		if err != nil || string(minVersion) != "12" {
			t.Fatalf("min version = %s, %v", minVersion, err)
		}
		raw, err := q.GetAppConfig(context.Background(), configMaintenance)
		if err != nil {
			t.Fatal(err)
		}
		var maintenance storedMaintenance
		if err := json.Unmarshal(raw, &maintenance); err != nil {
			t.Fatal(err)
		}
		if !maintenance.Enabled || maintenance.MessageBn == nil || maintenance.MessageEn != nil {
			t.Fatalf("maintenance = %s", raw)
		}

		got := env.auditSummaries(t)[0]
		if got != "Changed app settings: app versions, maintenance mode on, features, links" {
			t.Fatalf("audit = %s", got)
		}
	})
}

func TestOverview(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "owner", store.AdminRoleOwner)
	b := env.signIn(t, "owner")
	ctx := context.Background()

	// Two players played today, one of them finished a round; one played a week ago.
	// The clock stands at noon in Dhaka.
	now := env.clock.Now()
	seed := `
		INSERT INTO levels (number, title_bn, title_en, min_to_publish, is_published) VALUES (1, 'জরুরি সেবা', 'Emergency', 2, true), (2, 'প্রতীক', 'Symbols', 2, false);
		INSERT INTO users (id, is_guest, created_at) VALUES
			('00000000-0000-0000-0000-000000000001', false, $1::timestamptz - interval '2 days'),
			('00000000-0000-0000-0000-000000000002', true, $1::timestamptz - interval '1 hour'),
			('00000000-0000-0000-0000-000000000003', true, $1::timestamptz - interval '30 days');
		INSERT INTO profiles (user_id, username, display_name, current_level) VALUES
			('00000000-0000-0000-0000-000000000001', 'one', 'One', 1),
			('00000000-0000-0000-0000-000000000002', 'two', 'Two', 1),
			('00000000-0000-0000-0000-000000000003', 'three', 'Three', 2);
		INSERT INTO user_level_sets (id, user_id, level_id, set_no, question_ids)
			SELECT u.id, u.id, 1, 1, '{}' FROM users u;
		INSERT INTO round_attempts (user_id, level_id, set_id, round_no, question_ids, started_at, deadline_at, submitted_at, correct_count, passed) VALUES
			('00000000-0000-0000-0000-000000000001', 1, '00000000-0000-0000-0000-000000000001', 1, '{}', $1::timestamptz - interval '1 day', $1, $1::timestamptz - interval '1 day', 10, true),
			('00000000-0000-0000-0000-000000000001', 1, '00000000-0000-0000-0000-000000000001', 2, '{}', $1::timestamptz - interval '2 hours', $1, $1::timestamptz - interval '1 hour', 5, false),
			('00000000-0000-0000-0000-000000000003', 1, '00000000-0000-0000-0000-000000000003', 1, '{}', $1::timestamptz - interval '7 days', $1, $1::timestamptz - interval '7 days', 9, true);
		INSERT INTO round_attempts (user_id, level_id, set_id, round_no, question_ids, started_at, deadline_at) VALUES
			('00000000-0000-0000-0000-000000000002', 1, '00000000-0000-0000-0000-000000000002', 1, '{}', $1::timestamptz - interval '10 minutes', $1);
		INSERT INTO questions (level_id, type, prompt_bn, explanation_bn, status) VALUES (2, 'mcq', 'ক', 'খ', 'published'), (2, 'mcq', 'গ', 'ঘ', 'in_review');
	`
	for _, statement := range strings.Split(seed, ";\n") {
		if strings.TrimSpace(statement) == "" {
			continue
		}
		args := []any{}
		if strings.Contains(statement, "$1") {
			args = append(args, now)
		}
		if _, err := env.db.Exec(ctx, statement, args...); err != nil {
			t.Fatalf("seed: %v\n%s", err, statement)
		}
	}

	var overview Overview
	res := b.do(t, http.MethodGet, "/admin/v1/overview", nil)
	expect(t, res, http.StatusOK, "")
	res.decode(t, &overview)

	if overview.Day.Format("2006-01-02") != "2026-12-04" {
		t.Errorf("day = %s", overview.Day)
	}
	if overview.DailyActive.Value != 2 || overview.DailyActive.ChangePercent == nil || *overview.DailyActive.ChangePercent != 100 {
		t.Errorf("daily active = %+v", overview.DailyActive)
	}
	if overview.RoundsToday.Value != 1 || overview.GoalMetPercent != 50 || overview.GoalMetChange == nil || *overview.GoalMetChange != -50 {
		t.Errorf("rounds = %+v, goal = %d", overview.RoundsToday, overview.GoalMetPercent)
	}
	if len(overview.PlayersPerDay) != 14 || overview.PlayersPerDay[13].Players != 2 || overview.PlayersPerDay[12].Players != 1 || overview.PlayersPerDay[6].Players != 1 {
		t.Errorf("players per day = %+v", overview.PlayersPerDay)
	}
	want := Funnel{Opened: 2, FinishedRound: 1, SignedIn: 1, PlayedDayTwo: 1}
	if overview.Funnel != want {
		t.Errorf("funnel = %+v", overview.Funnel)
	}
	if len(overview.Levels) != 2 {
		t.Fatalf("levels = %+v", overview.Levels)
	}
	live, filling := overview.Levels[0], overview.Levels[1]
	if live.Status != LevelStatusLive || live.Players != 2 || live.PassPercent == nil || *live.PassPercent != 66 || live.Missing != 2 {
		t.Errorf("live level = %+v", live)
	}
	if filling.Status != LevelStatusNeedsQuestions || filling.Missing != 1 || filling.PassPercent != nil || filling.Players != 1 {
		t.Errorf("filling level = %+v", filling)
	}
	if len(overview.Activity) != 1 || overview.Activity[0].Summary != "Set up two-step verification" {
		t.Errorf("activity = %+v", overview.Activity)
	}

	var counts Counts
	b.do(t, http.MethodGet, "/admin/v1/counts", nil).decode(t, &counts)
	if counts.ReviewQueue != 1 || counts.OpenReports != 0 {
		t.Errorf("counts = %+v", counts)
	}
}
