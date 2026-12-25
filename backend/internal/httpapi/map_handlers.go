package httpapi

import (
	"net/http"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) GetLightMap(w http.ResponseWriter, r *http.Request) {
	lights, err := s.game.Map(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load map", err)
		return
	}
	out := LightMap{
		MyDistrictId: toInt(lights.DistrictID),
		MyTotal:      lights.MyTotal,
		Districts:    make([]DistrictLight, 0, len(lights.Districts)),
	}
	for _, d := range lights.Districts {
		out.Districts = append(out.Districts, DistrictLight{
			DistrictId: int(d.DistrictID),
			Lights:     d.Lights,
			Progress:   d.Progress,
			Goal:       d.Goal,
			Total:      d.Total,
			Players:    d.Players,
			Reached:    d.Reached,
			ReachedAt:  d.ReachedAt,
			LitToday:   d.LitToday,
		})
	}
	if lights.Day != nil {
		out.Day = &struct {
			TitleBn string `json:"title_bn"`
			TitleEn string `json:"title_en"`
		}{lights.Day.TitleBn, lights.Day.TitleEn}
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) PreviewLightMove(w http.ResponseWriter, r *http.Request, params PreviewLightMoveParams) {
	move, err := s.game.PreviewMove(r.Context(), identityFrom(r.Context()).UserID, params.DistrictId)
	if err != nil {
		s.playError(w, r, "preview move", err)
		return
	}
	writeJSON(w, http.StatusOK, LightMove{
		MyTotal:    move.MyTotal,
		FromId:     toInt(move.FromID),
		FromBefore: toLightState(move.FromBefore),
		FromAfter:  toLightState(move.FromNow),
		ToBefore:   *toLightState(&move.ToBefore),
		ToAfter:    *toLightState(&move.ToNow),
	})
}

func toLightState(state *game.LightState) *LightState {
	if state == nil {
		return nil
	}
	return &LightState{Lights: state.Lights, Progress: state.Progress, Goal: state.Goal, Total: state.Total, Players: state.Players}
}

func toLightGain(gain *game.LightGain) *LightGain {
	if gain == nil {
		return nil
	}
	return &LightGain{Added: gain.Added, Total: gain.Total, FirstToday: gain.FirstToday, DistrictId: toInt(gain.DistrictID)}
}

func toInt(id *int16) *int {
	if id == nil {
		return nil
	}
	n := int(*id)
	return &n
}
