// Package httpx holds the JSON helpers shared by the player API and the admin API.
package httpx

import (
	"encoding/json"
	"errors"
	"io"
	"net/http"
)

// Problem is an RFC 9457 error body. Both APIs describe the same shape in their OpenAPI files.
type Problem struct {
	Type   string  `json:"type"`
	Title  string  `json:"title"`
	Status int     `json:"status"`
	Code   string  `json:"code"`
	Detail *string `json:"detail,omitempty"`
}

func WriteJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(body)
}

// WriteProblem sends an RFC 9457 error. The code is stable; clients map it to a translated message.
func WriteProblem(w http.ResponseWriter, status int, code, detail string) {
	problem := Problem{
		Type:   "about:blank",
		Title:  http.StatusText(status),
		Status: status,
		Code:   code,
	}
	if detail != "" {
		problem.Detail = &detail
	}
	w.Header().Set("Content-Type", "application/problem+json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(problem)
}

// DecodeJSON reads exactly one JSON value into dst and writes a 400 problem when it can't.
func DecodeJSON(w http.ResponseWriter, r *http.Request, dst any) bool {
	dec := json.NewDecoder(r.Body)
	if err := dec.Decode(dst); err != nil {
		var tooLarge *http.MaxBytesError
		if errors.As(err, &tooLarge) {
			WriteProblem(w, http.StatusRequestEntityTooLarge, "body_too_large", "")
			return false
		}
		WriteProblem(w, http.StatusBadRequest, "invalid_json", "")
		return false
	}
	if _, err := dec.Token(); !errors.Is(err, io.EOF) {
		WriteProblem(w, http.StatusBadRequest, "invalid_json", "")
		return false
	}
	return true
}
