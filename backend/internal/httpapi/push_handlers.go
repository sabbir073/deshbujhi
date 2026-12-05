package httpapi

import (
	"net/http"

	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// A push address of Firebase is far shorter than this.
const maxPushTokenLen = 4096

func (s *Server) SetPushToken(w http.ResponseWriter, r *http.Request, installId openapi_types.UUID) {
	var req PushTokenRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	var token *string
	if req.Token != nil && *req.Token != "" {
		if len(*req.Token) > maxPushTokenLen {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_push_token", "")
			return
		}
		token = req.Token
	}
	userID := identityFrom(r.Context()).UserID
	q := store.New(s.db)
	if token != nil {
		err := q.ReleasePushToken(r.Context(), store.ReleasePushTokenParams{Token: *token, UserID: userID, InstallID: installId})
		if err != nil {
			s.internalError(w, r, "release push token", err)
			return
		}
	}
	rows, err := q.SetDevicePushToken(r.Context(), store.SetDevicePushTokenParams{Token: token, UserID: userID, InstallID: installId})
	if err != nil {
		s.internalError(w, r, "set push token", err)
		return
	}
	if rows == 0 {
		writeProblem(w, http.StatusNotFound, "device_not_found", "")
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
