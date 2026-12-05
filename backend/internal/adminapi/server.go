// Package adminapi serves the admin panel: sign-in, the team, the audit log, app settings
// and every screen that manages content and players.
// Request and response types and the ServerInterface are generated from api/admin.openapi.yaml.
package adminapi

import (
	"context"
	"log/slog"
	"net/http"
	"sync"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/admin"
	"github.com/sabbir073/deshbujhi/backend/internal/aidraft"
	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// Options are the settings of the admin API that come from the environment.
type Options struct {
	// SecureCookie marks the session cookie HTTPS-only. Off only for local development.
	SecureCookie bool
	// DevLogin lets a team member start a session by e-mail alone. Never on in production.
	DevLogin bool
	// Drafter writes the drafts of the AI draft tool. Nil turns the tool off.
	Drafter aidraft.Drafter
	// Push delivers pushes to phones. Nil while the server has no push service: pushes are then saved and wait.
	Push PushSender
}

// Server implements the generated ServerInterface.
type Server struct {
	logger *slog.Logger
	db     *pgxpool.Pool
	google *auth.GoogleVerifier
	box    *admin.SecretBox
	now    func() time.Time
	opts   Options
	// Work that goes on after its request was answered, such as a run of the AI draft tool.
	background sync.WaitGroup
}

var _ ServerInterface = (*Server)(nil)

// New builds the admin API. google may be nil, which turns Google sign-in off.
func New(logger *slog.Logger, db *pgxpool.Pool, google *auth.GoogleVerifier, box *admin.SecretBox, now func() time.Time, opts Options) *Server {
	return &Server{logger: logger, db: db, google: google, box: box, now: now, opts: opts}
}

// Wait returns when the work that outlives its request is done.
func (s *Server) Wait() { s.background.Wait() }

// Mount adds the admin routes to the router of the API.
func (s *Server) Mount(r chi.Router) {
	HandlerWithOptions(s, ChiServerOptions{
		BaseRouter:  r,
		Middlewares: []MiddlewareFunc{s.authenticate},
		ErrorHandlerFunc: func(w http.ResponseWriter, _ *http.Request, err error) {
			httpx.WriteProblem(w, http.StatusBadRequest, "invalid_parameter", err.Error())
		},
	})
}

// EnsureOwner makes sure the person who runs the project can sign in to a fresh
// installation: when nobody with that e-mail is on the team, they are added as an owner.
func EnsureOwner(ctx context.Context, db *pgxpool.Pool, email string, now time.Time) error {
	email = normalEmail(email)
	if !validEmail(email) {
		return errInvalidOwnerEmail
	}
	q := store.New(db)
	if _, err := q.GetAdminMemberByEmail(ctx, email); err == nil {
		return nil
	} else if !isNoRows(err) {
		return err
	}
	_, err := q.InsertAdminMember(ctx, store.InsertAdminMemberParams{
		Email:     email,
		Name:      "Owner",
		Note:      "Owns the project",
		Role:      store.AdminRoleOwner,
		CreatedAt: now,
	})
	return err
}

// RunSessionSweep removes sessions that ended, so the table does not grow forever.
func (s *Server) RunSessionSweep(ctx context.Context, every time.Duration) {
	ticker := time.NewTicker(every)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			now := s.now()
			err := store.New(s.db).DeleteStaleAdminSessions(ctx, store.DeleteStaleAdminSessionsParams{
				Now:        now,
				IdleBefore: now.Add(-admin.SessionIdle),
			})
			if err != nil && ctx.Err() == nil {
				s.logger.Error("sweep admin sessions", "err", err)
			}
		}
	}
}

func (s *Server) internalError(w http.ResponseWriter, r *http.Request, what string, err error) {
	s.logger.Error(what, "err", err, "path", r.URL.Path)
	httpx.WriteProblem(w, http.StatusInternalServerError, "internal_error", "")
}
