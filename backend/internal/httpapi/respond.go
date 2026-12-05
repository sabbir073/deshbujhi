package httpapi

import (
	"net/http"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
)

func writeJSON(w http.ResponseWriter, status int, body any) {
	httpx.WriteJSON(w, status, body)
}

// writeProblem sends an RFC 9457 error. The code is stable; the app maps it to a translated message.
func writeProblem(w http.ResponseWriter, status int, code, detail string) {
	httpx.WriteProblem(w, status, code, detail)
}

// decodeJSON reads exactly one JSON value into dst and writes a 400 problem when it can't.
func decodeJSON(w http.ResponseWriter, r *http.Request, dst any) bool {
	return httpx.DecodeJSON(w, r, dst)
}
