package httpapi

import (
	"net/http"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) RecordEvents(w http.ResponseWriter, r *http.Request) {
	var req EventBatch
	if !decodeJSON(w, r, &req) {
		return
	}
	if req.AppVersion < 1 || len(req.Events) == 0 || len(req.Events) > game.MaxUsageBatch {
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_events", "")
		return
	}
	events := make([]game.UsageEvent, 0, len(req.Events))
	for _, event := range req.Events {
		var props map[string]any
		if event.Props != nil {
			props = *event.Props
		}
		events = append(events, game.UsageEvent{Name: event.Name, OccurredAt: event.OccurredAt, Props: props})
	}
	if _, err := s.game.RecordUsage(r.Context(), identityFrom(r.Context()).UserID, req.AppVersion, events); err != nil {
		s.internalError(w, r, "record events", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
