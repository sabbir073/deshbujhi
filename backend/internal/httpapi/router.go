// Package httpapi holds the HTTP router, middleware and handlers.
// Request and response types and the ServerInterface are generated from api/openapi.yaml.
package httpapi

import (
	"log/slog"
	"net/http"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/go-chi/chi/v5/middleware"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/weather"
)

const (
	headerServerTime = "X-Server-Time"
	headerRequestID  = "X-Request-Id"
	maxBodyBytes     = 1 << 20
)

// Server implements the generated ServerInterface.
type Server struct {
	logger  *slog.Logger
	db      *pgxpool.Pool
	auth    *auth.Service
	game    *game.Service
	weather *weather.Service
	cards   cardCache
	limits  limiter
}

var _ ServerInterface = (*Server)(nil)

// NewRouter builds the full HTTP handler for the API.
// Each mount adds the routes of another API, such as the admin API, behind the same middleware.
func NewRouter(logger *slog.Logger, db *pgxpool.Pool, authService *auth.Service, gameService *game.Service, mounts ...func(chi.Router)) http.Handler {
	srv := &Server{logger: logger, db: db, auth: authService, game: gameService, weather: weather.NewService(db, time.Now)}

	r := chi.NewRouter()
	r.Use(requestID)
	r.Use(serverTime)
	r.Use(securityHeaders)
	r.Use(accessLog(logger))
	r.Use(recoverer(logger))
	r.Use(middleware.RequestSize(maxBodyBytes))

	r.NotFound(func(w http.ResponseWriter, r *http.Request) {
		writeProblem(w, http.StatusNotFound, "not_found", "")
	})
	r.MethodNotAllowed(func(w http.ResponseWriter, r *http.Request) {
		writeProblem(w, http.StatusMethodNotAllowed, "method_not_allowed", "")
	})

	srv.mountSharePages(r)
	for _, mount := range mounts {
		mount(r)
	}

	return HandlerWithOptions(srv, ChiServerOptions{
		BaseRouter: r,
		// The last one runs first: who asks is known before their requests are counted.
		Middlewares: []MiddlewareFunc{srv.limit, srv.authenticate},
		ErrorHandlerFunc: func(w http.ResponseWriter, r *http.Request, err error) {
			writeProblem(w, http.StatusBadRequest, "invalid_parameter", err.Error())
		},
	})
}

// serverTime tells clients the server's clock, so round timers never trust the phone's clock.
func serverTime(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set(headerServerTime, time.Now().UTC().Format(time.RFC3339Nano))
		next.ServeHTTP(w, r)
	})
}

func securityHeaders(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		h := w.Header()
		h.Set("X-Content-Type-Options", "nosniff")
		h.Set("Cache-Control", "no-store")
		next.ServeHTTP(w, r)
	})
}
