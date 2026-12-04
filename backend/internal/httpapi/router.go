// Package httpapi holds the HTTP router, middleware and handlers.
package httpapi

import (
	"log/slog"
	"net/http"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/go-chi/chi/v5/middleware"
	"github.com/jackc/pgx/v5/pgxpool"
)

const (
	headerServerTime = "X-Server-Time"
	headerRequestID  = "X-Request-Id"
	maxBodyBytes     = 1 << 20
)

// NewRouter builds the full HTTP handler for the API.
func NewRouter(logger *slog.Logger, db *pgxpool.Pool) http.Handler {
	r := chi.NewRouter()
	r.Use(requestID)
	r.Use(middleware.RealIP)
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

	r.Get("/health", healthHandler(db))

	return r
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
