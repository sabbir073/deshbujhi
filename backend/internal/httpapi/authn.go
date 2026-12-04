package httpapi

import (
	"context"
	"net/http"
	"strings"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
)

// publicRoutes lists the only operations that work without an access token.
// Anything not listed here needs one, so a new endpoint is protected by default.
var publicRoutes = map[string]bool{
	"GET /health":           true,
	"POST /v1/auth/guest":   true,
	"POST /v1/auth/refresh": true,
	"POST /v1/auth/logout":  true,
}

func (s *Server) authenticate(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if publicRoutes[r.Method+" "+r.URL.Path] {
			next.ServeHTTP(w, r)
			return
		}
		token, ok := strings.CutPrefix(r.Header.Get("Authorization"), "Bearer ")
		if !ok || token == "" {
			writeProblem(w, http.StatusUnauthorized, "unauthorized", "")
			return
		}
		identity, err := s.auth.VerifyAccess(token)
		if err != nil {
			writeProblem(w, http.StatusUnauthorized, "invalid_access_token", "")
			return
		}
		next.ServeHTTP(w, r.WithContext(context.WithValue(r.Context(), identityKey, identity)))
	})
}

// identityFrom returns the signed-in player. It is only called from protected operations.
func identityFrom(ctx context.Context) auth.Identity {
	identity, _ := ctx.Value(identityKey).(auth.Identity)
	return identity
}
