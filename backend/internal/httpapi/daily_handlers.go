package httpapi

import (
	"net/http"
	"time"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) GetDaily(w http.ResponseWriter, r *http.Request) {
	daily, err := s.game.Daily(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load daily challenge", err)
		return
	}
	writeJSON(w, http.StatusOK, Daily{
		Date:             daily.Day.Format(dayLayout),
		State:            DailyState(daily.State),
		QuestionCount:    daily.QuestionCount,
		TimeLimitSeconds: int(game.DailyTimeLimit / time.Second),
		Players:          daily.Players,
		NextAt:           daily.NextAt,
	})
}

func (s *Server) StartDaily(w http.ResponseWriter, r *http.Request) {
	attempt, err := s.game.StartDaily(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "start daily challenge", err)
		return
	}
	writeJSON(w, http.StatusOK, DailyAttempt{
		Id:               attempt.ID,
		DeadlineAt:       attempt.DeadlineAt,
		TimeLimitSeconds: int(game.DailyTimeLimit / time.Second),
		Questions:        toAttempt(game.Attempt{Questions: attempt.Questions}).Questions,
	})
}

func (s *Server) SubmitDaily(w http.ResponseWriter, r *http.Request) {
	var req PracticeAnswers
	if !decodeJSON(w, r, &req) {
		return
	}
	answers, ok := toGameAnswers(req.Answers)
	if !ok {
		writeProblem(w, http.StatusBadRequest, "invalid_answers", "")
		return
	}
	result, err := s.game.SubmitDaily(r.Context(), identityFrom(r.Context()).UserID, answers)
	if err != nil {
		s.playError(w, r, "submit daily challenge", err)
		return
	}
	writeJSON(w, http.StatusOK, toDailyResult(result))
}

func (s *Server) GetDailyResult(w http.ResponseWriter, r *http.Request) {
	result, err := s.game.DailyResult(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load daily result", err)
		return
	}
	writeJSON(w, http.StatusOK, toDailyResult(result))
}

func toDailyResult(result game.DailyResult) DailyResult {
	reviews := make([]game.ReviewQuestion, 0, len(result.Questions))
	for _, q := range result.Questions {
		reviews = append(reviews, q.ReviewQuestion)
	}
	questions := make([]DailyQuestion, 0, len(result.Questions))
	for i, review := range toReviewQuestions(reviews) {
		questions = append(questions, DailyQuestion{Question: review, RightPercent: result.Questions[i].RightPercent})
	}
	return DailyResult{
		Date:              result.Day.Format(dayLayout),
		CorrectCount:      result.CorrectCount,
		Total:             result.Total,
		Players:           result.Players,
		BetterThanPercent: result.BetterThanPercent,
		NextAt:            result.NextAt,
		Questions:         questions,
		Light:             toLightGain(result.Light),
	}
}
