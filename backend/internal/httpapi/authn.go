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
	"GET /health":                true,
	"GET /v1/app/status":         true,
	"POST /v1/auth/guest":        true,
	"POST /v1/account-deletions": true,
	"POST /v1/auth/refresh":      true,
	"POST /v1/auth/logout":       true,
}

// optionalAuthRoutes work with or without an access token. A valid token is used,
// a missing one is fine, a bad one is still refused.
var optionalAuthRoutes = map[string]bool{
	"POST /v1/auth/google": true,
}

func (s *Server) authenticate(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		// Pictures are shown on the opening screen and behind shared links, where nobody has signed in.
		isPicture := r.Method == http.MethodGet && (strings.HasPrefix(r.URL.Path, mediaPath) || strings.HasPrefix(r.URL.Path, photoPath))
		if isPicture || publicRoutes[r.Method+" "+r.URL.Path] {
			next.ServeHTTP(w, r)
			return
		}
		header := r.Header.Get("Authorization")
		if header == "" && optionalAuthRoutes[r.Method+" "+r.URL.Path] {
			next.ServeHTTP(w, r)
			return
		}
		token, ok := strings.CutPrefix(header, "Bearer ")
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

// optionalIdentity returns the signed-in player of a route that also works without one.
func optionalIdentity(ctx context.Context) *auth.Identity {
	identity, ok := ctx.Value(identityKey).(auth.Identity)
	if !ok {
		return nil
	}
	return &identity
}

// identityFrom returns the signed-in player. It is only called from protected operations.
func identityFrom(ctx context.Context) auth.Identity {
	identity, _ := ctx.Value(identityKey).(auth.Identity)
	return identity
}
