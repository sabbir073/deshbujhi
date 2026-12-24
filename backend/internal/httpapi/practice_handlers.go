package httpapi

import (
	"net/http"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

func (s *Server) ReportQuestion(w http.ResponseWriter, r *http.Request, questionId uuid.UUID) {
	var req QuestionReportRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	if !req.Reason.Valid() {
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_report", "")
		return
	}
	detail := ""
	if req.Detail != nil {
		detail = *req.Detail
	}
	userID := identityFrom(r.Context()).UserID
	err := s.game.ReportQuestion(r.Context(), userID, questionId, store.ReportReason(req.Reason), detail)
	if err != nil {
		s.playError(w, r, "report question", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) ListMistakes(w http.ResponseWriter, r *http.Request) {
	mistakes, err := s.game.Mistakes(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list mistakes", err)
		return
	}
	out := MistakeList{
		Total:       mistakes.Total,
		LearnTarget: game.LearnTarget,
		Topics:      make([]MistakeTopic, 0, len(mistakes.Topics)),
		Items:       make([]Mistake, 0, len(mistakes.Items)),
	}
	for _, topic := range mistakes.Topics {
		out.Topics = append(out.Topics, MistakeTopic{
			LevelNumber: topic.LevelNumber,
			TitleBn:     topic.TitleBn,
			TitleEn:     topic.TitleEn,
			Count:       topic.Count,
		})
	}
	for _, m := range mistakes.Items {
		out.Items = append(out.Items, Mistake{
			QuestionId:   m.QuestionID,
			LevelNumber:  m.LevelNumber,
			PromptBn:     m.PromptBn,
			PromptEn:     m.PromptEn,
			TimesWrong:   m.TimesWrong,
			LearnedCount: m.LearnedCount,
		})
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) StartMistakesPractice(w http.ResponseWriter, r *http.Request) {
	// The body is optional: without one the practice draws from every level.
	var req PracticeRequest
	if r.ContentLength != 0 && !decodeJSON(w, r, &req) {
		return
	}
	practice, err := s.game.StartPractice(r.Context(), identityFrom(r.Context()).UserID, req.LevelNumber)
	if err != nil {
		s.playError(w, r, "start practice", err)
		return
	}
	// A practice has no timer, so the attempt view is reused only for its questions.
	questions := toAttempt(game.Attempt{Questions: practice.Questions}).Questions
	writeJSON(w, http.StatusOK, Practice{Id: practice.ID, Questions: questions})
}

func (s *Server) CheckMistakesPractice(w http.ResponseWriter, r *http.Request) {
	var req PracticeAnswers
	if !decodeJSON(w, r, &req) {
		return
	}
	answers, ok := toGameAnswers(req.Answers)
	if !ok {
		writeProblem(w, http.StatusBadRequest, "invalid_answers", "")
		return
	}
	result, err := s.game.CheckPractice(r.Context(), identityFrom(r.Context()).UserID, answers)
	if err != nil {
		s.playError(w, r, "check practice", err)
		return
	}
	writeJSON(w, http.StatusOK, PracticeResult{
		CorrectCount: result.CorrectCount,
		Total:        result.Total,
		Learned:      result.Learned,
		Remaining:    result.Remaining,
		Questions:    toReviewQuestions(result.Questions),
	})
}

func toReviewQuestions(questions []game.ReviewQuestion) []ReviewQuestion {
	out := make([]ReviewQuestion, 0, len(questions))
	for _, q := range questions {
		items := make([]ReviewItem, 0, len(q.Items))
		for _, item := range q.Items {
			items = append(items, ReviewItem{
				Id:              item.ID,
				TextBn:          item.TextBn,
				Side:            (*PairSide)(item.Side),
				IsCorrect:       item.IsCorrect,
				CorrectPosition: item.CorrectPosition,
				PairKey:         item.PairKey,
			})
		}
		out = append(out, ReviewQuestion{
			Id:            q.ID,
			Number:        q.Number,
			Type:          QuestionType(q.Type),
			PromptBn:      q.PromptBn,
			PromptEn:      q.PromptEn,
			ExplanationBn: q.ExplanationBn,
			SourceTitleBn: q.Source.TitleBn,
			SourceRef:     q.Source.Ref,
			SourceUrl:     q.Source.URL,
			Correct:       q.Correct,
			Selected:      q.Selected,
			Items:         items,
		})
	}
	return out
}
