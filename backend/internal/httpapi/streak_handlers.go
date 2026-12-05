package httpapi

import (
	"net/http"
	"time"
)

const (
	monthLayout = "2006-01"
	dayLayout   = "2006-01-02"
)

func (s *Server) GetStreak(w http.ResponseWriter, r *http.Request, params GetStreakParams) {
	var month time.Time
	if params.Month != nil {
		parsed, err := time.Parse(monthLayout, *params.Month)
		if err != nil {
			writeProblem(w, http.StatusBadRequest, "invalid_month", "")
			return
		}
		month = parsed
	}
	calendar, err := s.game.Streak(r.Context(), identityFrom(r.Context()).UserID, month)
	if err != nil {
		s.playError(w, r, "load streak", err)
		return
	}
	days := make([]StreakDay, 0, len(calendar.Days))
	for _, day := range calendar.Days {
		days = append(days, StreakDay{Date: day.Date.Format(dayLayout), Kind: StreakDayKind(day.Kind)})
	}
	writeJSON(w, http.StatusOK, StreakCalendar{
		StreakCurrent: calendar.StreakCurrent,
		StreakBest:    calendar.StreakBest,
		Shields:       calendar.Shields,
		Today:         calendar.Today.Format(dayLayout),
		Month:         calendar.Month.Format(monthLayout),
		Days:          days,
	})
}
