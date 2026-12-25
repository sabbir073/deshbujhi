package httpapi

import (
	"net/http"
	"time"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) ListDuels(w http.ResponseWriter, r *http.Request) {
	duels, err := s.game.Duels(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list duels", err)
		return
	}
	out := DuelList{Duels: make([]Duel, 0, len(duels)), PaidPerDay: game.DuelPaidPerDay}
	for _, duel := range duels {
		out.Duels = append(out.Duels, toDuel(duel))
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) CreateDuel(w http.ResponseWriter, r *http.Request) {
	var req CreateDuelRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	duel, err := s.game.CreateDuel(r.Context(), identityFrom(r.Context()).UserID, req.OpponentId, req.LevelNumber)
	if err != nil {
		s.playError(w, r, "create duel", err)
		return
	}
	writeJSON(w, http.StatusOK, toDuel(duel))
}

func (s *Server) GetDuelTopics(w http.ResponseWriter, r *http.Request, params GetDuelTopicsParams) {
	topics, err := s.game.DuelTopics(r.Context(), identityFrom(r.Context()).UserID, params.OpponentId)
	if err != nil {
		s.playError(w, r, "load duel topics", err)
		return
	}
	out := DuelTopics{Opponent: toDuelSide(topics.Opponent), Levels: make([]DuelLevel, 0, len(topics.Levels))}
	for _, level := range topics.Levels {
		out.Levels = append(out.Levels, DuelLevel{Number: level.Number, TitleBn: level.TitleBn, TitleEn: level.TitleEn})
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) GetDuel(w http.ResponseWriter, r *http.Request, code DuelCode) {
	duel, err := s.game.Duel(r.Context(), identityFrom(r.Context()).UserID, code)
	if err != nil {
		s.playError(w, r, "load duel", err)
		return
	}
	writeJSON(w, http.StatusOK, toDuel(duel))
}

func (s *Server) AcceptDuel(w http.ResponseWriter, r *http.Request, code DuelCode) {
	duel, err := s.game.AcceptDuel(r.Context(), identityFrom(r.Context()).UserID, code)
	if err != nil {
		s.playError(w, r, "accept duel", err)
		return
	}
	writeJSON(w, http.StatusOK, toDuel(duel))
}

func (s *Server) DeclineDuel(w http.ResponseWriter, r *http.Request, code DuelCode) {
	if err := s.game.DeclineDuel(r.Context(), identityFrom(r.Context()).UserID, code); err != nil {
		s.playError(w, r, "decline duel", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) StartDuel(w http.ResponseWriter, r *http.Request, code DuelCode) {
	play, err := s.game.StartDuel(r.Context(), identityFrom(r.Context()).UserID, code)
	if err != nil {
		s.playError(w, r, "start duel", err)
		return
	}
	writeJSON(w, http.StatusOK, DuelPlay{
		Duel:       toDuel(play.Duel),
		DeadlineAt: play.DeadlineAt.UTC(),
		Questions:  toAttempt(game.Attempt{Questions: play.Questions}).Questions,
	})
}

func (s *Server) AnswerDuel(w http.ResponseWriter, r *http.Request, code DuelCode) {
	var req DuelAnswer
	if !decodeJSON(w, r, &req) {
		return
	}
	duel, err := s.game.AnswerDuel(r.Context(), identityFrom(r.Context()).UserID, code, req.QuestionId, req.ItemIds)
	if err != nil {
		s.playError(w, r, "answer duel", err)
		return
	}
	writeJSON(w, http.StatusOK, toDuel(duel))
}

func toDuel(duel game.Duel) Duel {
	out := Duel{
		Code:             duel.Code,
		LevelNumber:      duel.LevelNumber,
		LevelTitleBn:     duel.LevelTitleBn,
		LevelTitleEn:     duel.LevelTitleEn,
		State:            duel.State,
		Sent:             duel.Sent,
		Accepted:         duel.Accepted,
		Declined:         duel.Declined,
		CreatedAt:        duel.CreatedAt.UTC(),
		ExpiresAt:        duel.ExpiresAt.UTC(),
		QuestionCount:    game.DuelSize,
		TimeLimitSeconds: int(game.DuelTimeLimit / time.Second),
		Me:               toDuelSide(duel.Me),
		Opponent:         toDuelSide(duel.Opponent),
		Wins:             duel.Wins,
		Losses:           duel.Losses,
	}
	if duel.Outcome != "" {
		out.Outcome = &duel.Outcome
	}
	return out
}

func toDuelSide(side game.DuelSide) DuelSide {
	return DuelSide{
		UserId:       side.UserID,
		DisplayName:  side.DisplayName,
		Avatar:       side.Avatar,
		Frame:        side.Frame,
		State:        side.State,
		Marks:        side.Marks,
		CorrectCount: side.CorrectCount,
		Seconds:      side.Seconds,
		Xp:           side.XP,
		Coins:        side.Coins,
	}
}
