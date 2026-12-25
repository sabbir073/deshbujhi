package httpapi

import (
	"net/http"
	"time"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) GetEvent(w http.ResponseWriter, r *http.Request) {
	event, err := s.game.CurrentEvent(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load event", err)
		return
	}
	leaders := make([]EventLeader, 0, len(event.Leaders))
	for _, l := range event.Leaders {
		leaders = append(leaders, EventLeader{
			Rank:        l.Rank,
			UserId:      l.UserID,
			DisplayName: l.DisplayName,
			Avatar:      l.Avatar,
			DistrictBn:  l.DistrictBn,
			DistrictEn:  l.DistrictEn,
			Score:       l.Score,
		})
	}
	mood, textOnImage := EventMood(event.Mood), EventTextOnImage(event.TextOnImage)
	out := Event{
		Key:              event.Key,
		Theme:            event.Theme,
		Accent:           event.Accent,
		Mood:             &mood,
		FocusX:           &event.FocusX,
		FocusY:           &event.FocusY,
		ShadeColor:       &event.ShadeColor,
		TextOnImage:      &textOnImage,
		TitleBn:          event.TitleBn,
		TitleEn:          event.TitleEn,
		IntroBn:          event.IntroBn,
		IntroEn:          event.IntroEn,
		GreetingBn:       event.GreetingBn,
		GreetingEn:       event.GreetingEn,
		ThemedHome:       event.ThemedHome,
		Date:             event.Day.Format(dayLayout),
		EndsAt:           event.EndsAt,
		QuestionCount:    game.EventSize,
		TimeLimitSeconds: int(game.EventTimeLimit / time.Second),
		BadgeScore:       game.EventBadgeScore,
		Players:          event.Players,
		Badge:            toBadges([]game.Badge{event.Badge})[0],
		Leaders:          leaders,
	}
	if event.ImageID != nil {
		url := mediaPath + event.ImageID.String()
		out.ImageUrl = &url
	}
	if event.FrontImageID != nil {
		url := mediaPath + event.FrontImageID.String()
		out.FrontImageUrl = &url
	}
	if event.Me != nil {
		out.Me = &EventStanding{Rank: event.Me.Rank, Score: event.Me.Score}
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) StartEvent(w http.ResponseWriter, r *http.Request) {
	attempt, err := s.game.StartEvent(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "start event quiz", err)
		return
	}
	writeJSON(w, http.StatusOK, EventAttempt{
		Id:               attempt.ID,
		DeadlineAt:       attempt.DeadlineAt,
		TimeLimitSeconds: int(game.EventTimeLimit / time.Second),
		Questions:        toAttempt(game.Attempt{Questions: attempt.Questions}).Questions,
	})
}

func (s *Server) SubmitEvent(w http.ResponseWriter, r *http.Request) {
	var req PracticeAnswers
	if !decodeJSON(w, r, &req) {
		return
	}
	answers, ok := toGameAnswers(req.Answers)
	if !ok {
		writeProblem(w, http.StatusBadRequest, "invalid_answers", "")
		return
	}
	result, err := s.game.SubmitEvent(r.Context(), identityFrom(r.Context()).UserID, answers)
	if err != nil {
		s.playError(w, r, "submit event quiz", err)
		return
	}
	out := EventResult{
		CorrectCount: result.CorrectCount,
		Total:        result.Total,
		Best:         result.Best,
		Rank:         result.Rank,
		Questions:    toReviewQuestions(result.Questions),
	}
	if result.NewBadge != nil {
		badge := toBadges([]game.Badge{*result.NewBadge})[0]
		out.NewBadge = &badge
	}
	writeJSON(w, http.StatusOK, out)
}
