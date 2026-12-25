package adminapi

import (
	"net/http"
	"strings"
	"testing"

	"github.com/go-chi/chi/v5"
	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// Every route of the panel needs a signed-in member, and every change a permission.
func TestRoutesNeedAMemberAndPermission(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "rina", store.AdminRoleOwner)
	member := env.signIn(t, "rina")
	stranger := env.browser(t)

	// A role that may change nothing, so whatever goes through is not guarded.
	kept := rolePermissions[store.AdminRoleOwner]
	rolePermissions[store.AdminRoleOwner] = nil
	t.Cleanup(func() { rolePermissions[store.AdminRoleOwner] = kept })

	router := chi.NewRouter()
	env.server.Mount(router)
	checked := 0
	err := chi.Walk(router, func(method, route string, _ http.Handler, _ ...func(http.Handler) http.Handler) error {
		if strings.HasPrefix(route, "/admin/v1/auth/") {
			return nil
		}
		path := strings.NewReplacer("{day}", "2026-12-20", "{levelId}", "1", "/push/reach", "/push/reach?audience=all").Replace(route)
		for strings.Contains(path, "{") {
			start, end := strings.Index(path, "{"), strings.Index(path, "}")
			path = path[:start] + uuid.NewString() + path[end+1:]
		}
		if res := stranger.do(t, method, path, map[string]any{}); res.status != http.StatusUnauthorized {
			t.Errorf("%s %s without a session: status = %d, body = %s", method, route, res.status, res.body)
		}
		if method != http.MethodGet {
			if res := member.do(t, method, path, map[string]any{}); res.status != http.StatusForbidden {
				t.Errorf("%s %s without permission: status = %d, body = %s", method, route, res.status, res.body)
			}
		}
		checked++
		return nil
	})
	if err != nil || checked < 40 {
		t.Fatalf("checked %d routes, err = %v", checked, err)
	}
}
