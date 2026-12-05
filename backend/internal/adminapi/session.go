package adminapi

import (
	"context"
	"errors"
	"net/http"
	"regexp"
	"slices"
	"strings"
	"time"

	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/admin"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	sessionCookie = "desh_admin"
	// Browsers never add this header to a request another site makes for the member,
	// so asking for it on every change stops cross-site request forgery.
	headerAdminRequest = "X-Admin-Request"

	// A session's "last used" time is written at most this often.
	sessionTouchEvery = time.Minute

	reasonMinLength = 3
	reasonMaxLength = 300
)

var errInvalidOwnerEmail = errors.New("ADMIN_OWNER_EMAIL is not an e-mail address")

var emailPattern = regexp.MustCompile(`^[^@\s]+@[^@\s]+\.[^@\s]+$`)

// Operations that start or end a session and so cannot ask for one.
var publicRoutes = map[string]bool{
	"POST /admin/v1/auth/google": true,
	"POST /admin/v1/auth/dev":    true,
	"POST /admin/v1/auth/logout": true,
}

// Operations a member may use before the authenticator code was accepted.
var signInRoutes = map[string]bool{
	"GET /admin/v1/auth/session":         true,
	"POST /admin/v1/auth/two-step/setup": true,
	"POST /admin/v1/auth/two-step":       true,
}

// What each role may change. Every member who is fully signed in may read.
var rolePermissions = map[store.AdminRole][]Permission{
	store.AdminRoleOwner:    {WriteQuestions, ApproveQuestions, PublishLevels, Messaging, PlayerSupport, TeamSettings},
	store.AdminRoleEditor:   {WriteQuestions, Messaging},
	store.AdminRoleReviewer: {ApproveQuestions},
	store.AdminRoleSupport:  {PlayerSupport},
}

type ctxKey int

const sessionKey ctxKey = iota

// session is the signed-in member of a request.
type session struct {
	member    store.AdminMember
	tokenHash []byte
	verified  bool
}

func (s session) step() SessionStep {
	switch {
	case s.member.TotpConfirmedAt == nil:
		return SessionStepSetUp
	case !s.verified:
		return SessionStepVerify
	default:
		return SessionStepDone
	}
}

func (s *Server) authenticate(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet && r.Method != http.MethodHead && r.Header.Get(headerAdminRequest) == "" {
			httpx.WriteProblem(w, http.StatusForbidden, "missing_admin_header", "")
			return
		}
		route := r.Method + " " + r.URL.Path
		if publicRoutes[route] {
			next.ServeHTTP(w, r)
			return
		}

		current, err := s.loadSession(r)
		if err != nil {
			s.internalError(w, r, "load admin session", err)
			return
		}
		if current == nil {
			httpx.WriteProblem(w, http.StatusUnauthorized, "unauthorized", "")
			return
		}
		if !current.verified && !signInRoutes[route] {
			httpx.WriteProblem(w, http.StatusForbidden, "two_step_required", "")
			return
		}
		next.ServeHTTP(w, r.WithContext(context.WithValue(r.Context(), sessionKey, *current)))
	})
}

// loadSession returns the session of the request's cookie, or nil when there is none
// or it has ended.
func (s *Server) loadSession(r *http.Request) (*session, error) {
	cookie, err := r.Cookie(sessionCookie)
	if err != nil || cookie.Value == "" {
		return nil, nil
	}
	hash := admin.HashSessionToken(cookie.Value)
	q := store.New(s.db)
	row, err := q.GetAdminSession(r.Context(), hash)
	if isNoRows(err) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	now := s.now()
	if !now.Before(row.ExpiresAt) || now.Sub(row.LastUsedAt) > admin.SessionIdle {
		return nil, nil
	}
	if now.Sub(row.LastUsedAt) > sessionTouchEvery {
		if err := q.TouchAdminSession(r.Context(), store.TouchAdminSessionParams{TokenHash: hash, LastUsedAt: now}); err != nil {
			return nil, err
		}
	}
	return &session{member: row.AdminMember, tokenHash: hash, verified: row.VerifiedAt != nil}, nil
}

// sessionFrom returns the signed-in member. It is only called from protected operations.
func sessionFrom(ctx context.Context) session {
	current, _ := ctx.Value(sessionKey).(session)
	return current
}

// may reports whether the member of a request has a permission.
func may(r *http.Request, permission Permission) bool {
	return slices.Contains(rolePermissions[sessionFrom(r.Context()).member.Role], permission)
}

// allow reports whether the member may make a kind of change, and answers 403 when not.
func allow(w http.ResponseWriter, r *http.Request, permission Permission) (session, bool) {
	current := sessionFrom(r.Context())
	if may(r, permission) {
		return current, true
	}
	httpx.WriteProblem(w, http.StatusForbidden, "not_allowed", "")
	return current, false
}

// startSession signs a member in up to the authenticator step and sets the cookie.
func (s *Server) startSession(ctx context.Context, w http.ResponseWriter, member store.AdminMember) error {
	token, hash, err := admin.NewSessionToken()
	if err != nil {
		return err
	}
	now := s.now()
	err = store.New(s.db).InsertAdminSession(ctx, store.InsertAdminSessionParams{
		TokenHash: hash,
		MemberID:  member.ID,
		ExpiresAt: now.Add(admin.SessionLife),
		Now:       now,
	})
	if err != nil {
		return err
	}
	http.SetCookie(w, &http.Cookie{
		Name:     sessionCookie,
		Value:    token,
		Path:     "/",
		MaxAge:   int(admin.SessionLife / time.Second),
		HttpOnly: true,
		Secure:   s.opts.SecureCookie,
		SameSite: http.SameSiteStrictMode,
	})
	return nil
}

func (s *Server) clearCookie(w http.ResponseWriter) {
	http.SetCookie(w, &http.Cookie{
		Name:     sessionCookie,
		Path:     "/",
		MaxAge:   -1,
		HttpOnly: true,
		Secure:   s.opts.SecureCookie,
		SameSite: http.SameSiteStrictMode,
	})
}

func toSession(current session) Session {
	permissions := rolePermissions[current.member.Role]
	if current.step() != SessionStepDone {
		permissions = nil
	}
	out := Session{Member: toMember(current.member), Step: current.step(), Permissions: make([]Permission, 0, len(permissions))}
	out.Permissions = append(out.Permissions, permissions...)
	return out
}

func toMember(m store.AdminMember) Member {
	return Member{
		Id:         m.ID,
		Email:      m.Email,
		Name:       m.Name,
		Note:       m.Note,
		Role:       Role(m.Role),
		TwoStep:    m.TotpConfirmedAt != nil,
		Joined:     m.GoogleSubject != nil || m.TotpConfirmedAt != nil,
		LastSeenAt: m.LastSeenAt,
	}
}

// cleanReason trims a reason and reports whether it is long enough to explain a change.
func cleanReason(w http.ResponseWriter, reason string) (string, bool) {
	reason = strings.TrimSpace(reason)
	if n := len([]rune(reason)); n < reasonMinLength || n > reasonMaxLength {
		httpx.WriteProblem(w, http.StatusUnprocessableEntity, "reason_required", "")
		return "", false
	}
	return reason, true
}

func normalEmail(email string) string {
	return strings.ToLower(strings.TrimSpace(email))
}

func validEmail(email string) bool {
	return len(email) <= 254 && emailPattern.MatchString(email)
}

func isNoRows(err error) bool {
	return errors.Is(err, pgx.ErrNoRows)
}
