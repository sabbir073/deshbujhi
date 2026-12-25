package httpapi

import (
	"net/http"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) ListFriends(w http.ResponseWriter, r *http.Request) {
	list, err := s.game.Friends(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list friends", err)
		return
	}
	writeJSON(w, http.StatusOK, FriendList{
		FriendCode: list.Code,
		MaxFriends: game.MaxFriends,
		Requests:   toFriends(list.Requests),
		Sent:       toFriends(list.Sent),
		Friends:    toFriends(list.Friends),
	})
}

func (s *Server) AddFriend(w http.ResponseWriter, r *http.Request) {
	var req AddFriendRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	code := ""
	if req.Code != nil {
		code = *req.Code
	}
	// Exactly one of the two names the player to add.
	if (req.UserId == nil) == (code == "") {
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_friend_request", "")
		return
	}
	relation, err := s.game.AddFriend(r.Context(), identityFrom(r.Context()).UserID, req.UserId, code)
	if err != nil {
		s.playError(w, r, "add friend", err)
		return
	}
	writeJSON(w, http.StatusOK, FriendStatus{Relation: string(relation)})
}

func (s *Server) AcceptFriend(w http.ResponseWriter, r *http.Request, userId uuid.UUID) {
	if err := s.game.AcceptFriend(r.Context(), identityFrom(r.Context()).UserID, userId); err != nil {
		s.playError(w, r, "accept friend", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) RemoveFriend(w http.ResponseWriter, r *http.Request, userId uuid.UUID) {
	if err := s.game.RemoveFriend(r.Context(), identityFrom(r.Context()).UserID, userId); err != nil {
		s.playError(w, r, "remove friend", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) SearchPlayers(w http.ResponseWriter, r *http.Request, params SearchPlayersParams) {
	found, err := s.game.SearchPlayers(r.Context(), identityFrom(r.Context()).UserID, params.Q)
	if err != nil {
		s.playError(w, r, "search players", err)
		return
	}
	writeJSON(w, http.StatusOK, PlayerSearch{Players: toFriends(found)})
}

func (s *Server) BlockPlayer(w http.ResponseWriter, r *http.Request, userId uuid.UUID) {
	if err := s.game.BlockPlayer(r.Context(), identityFrom(r.Context()).UserID, userId); err != nil {
		s.playError(w, r, "block player", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) UnblockPlayer(w http.ResponseWriter, r *http.Request, userId uuid.UUID) {
	if err := s.game.UnblockPlayer(r.Context(), identityFrom(r.Context()).UserID, userId); err != nil {
		s.playError(w, r, "unblock player", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) ReportPlayer(w http.ResponseWriter, r *http.Request, userId uuid.UUID) {
	var req PlayerReportRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	note := ""
	if req.Note != nil {
		note = *req.Note
	}
	err := s.game.ReportPlayer(r.Context(), identityFrom(r.Context()).UserID, userId, req.Reason, note)
	if err != nil {
		s.playError(w, r, "report player", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func toFriends(friends []game.Friend) []Friend {
	out := make([]Friend, 0, len(friends))
	for _, f := range friends {
		out = append(out, Friend{
			UserId:        f.UserID,
			Username:      f.Username,
			DisplayName:   f.DisplayName,
			Avatar:        f.Avatar,
			Frame:         f.Frame,
			DistrictBn:    f.DistrictBn,
			DistrictEn:    f.DistrictEn,
			Level:         f.Level,
			StreakCurrent: f.StreakCurrent,
			WeekXp:        f.WeekXP,
			PlayedToday:   f.PlayedToday,
			Relation:      string(f.Relation),
		})
	}
	return out
}
