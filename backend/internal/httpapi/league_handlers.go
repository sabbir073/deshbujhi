package httpapi

import "net/http"

func (s *Server) GetLeagueResult(w http.ResponseWriter, r *http.Request) {
	result, err := s.game.LeagueResult(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load league result", err)
		return
	}
	if result == nil {
		w.WriteHeader(http.StatusNoContent)
		return
	}
	writeJSON(w, http.StatusOK, LeagueResult{
		WeekStart:  result.WeekStart.Format(dayLayout),
		TierBefore: result.TierBefore,
		TierAfter:  result.TierAfter,
		Outcome:    string(result.Outcome),
		Rank:       result.Rank,
		Xp:         result.XP,
		Coins:      result.Coins,
		GroupSize:  result.GroupSize,
	})
}

func (s *Server) MarkLeagueResultSeen(w http.ResponseWriter, r *http.Request) {
	if err := s.game.MarkLeagueResultSeen(r.Context(), identityFrom(r.Context()).UserID); err != nil {
		s.playError(w, r, "mark league result seen", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
