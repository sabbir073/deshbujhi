package httpapi

import (
	"net/http"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) GetLeaderboard(w http.ResponseWriter, r *http.Request, scope LeaderboardScope, params GetLeaderboardParams) {
	userID := identityFrom(r.Context()).UserID
	var (
		board game.Leaderboard
		err   error
	)
	switch scope {
	case LeaderboardScopeWeekly:
		board, err = s.game.WeeklyLeaderboard(r.Context(), userID)
	case LeaderboardScopeAllTime:
		board, err = s.game.AllTimeLeaderboard(r.Context(), userID)
	case LeaderboardScopeFriends:
		board, err = s.game.FriendsLeaderboard(r.Context(), userID)
	case LeaderboardScopeDistrict:
		board, err = s.game.DistrictLeaderboard(r.Context(), userID, params.DistrictId)
	default:
		writeProblem(w, http.StatusNotFound, "leaderboard_not_found", "")
		return
	}
	if err != nil {
		s.playError(w, r, "load leaderboard", err)
		return
	}

	out := Leaderboard{
		Scope:        scope,
		Entries:      make([]Leader, 0, len(board.Entries)),
		XpToNextRank: board.XPToNextRank,
		WeekEndsAt:   board.WeekEndsAt,
		Districts:    make([]DistrictAverage, 0, len(board.Districts)),
	}
	for _, entry := range board.Entries {
		out.Entries = append(out.Entries, toLeader(entry))
	}
	if board.Me != nil {
		me := toLeader(*board.Me)
		out.Me = &me
	}
	if board.League != nil {
		out.League = &League{
			Tier:          board.League.Tier,
			PromotePlaces: board.League.PromotePlaces,
			DemoteFrom:    board.League.DemoteFrom,
		}
	}
	if board.District != nil {
		out.District = &DistrictSummary{
			Id:      board.District.ID,
			NameBn:  board.District.NameBn,
			NameEn:  board.District.NameEn,
			Players: board.District.Players,
		}
	}
	for _, d := range board.Districts {
		out.Districts = append(out.Districts, DistrictAverage{
			Rank:    d.Rank,
			Id:      d.ID,
			NameBn:  d.NameBn,
			NameEn:  d.NameEn,
			Average: d.Average,
		})
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) GetPlayer(w http.ResponseWriter, r *http.Request, userId uuid.UUID) {
	card, err := s.game.Player(r.Context(), identityFrom(r.Context()).UserID, userId)
	if err != nil {
		s.playError(w, r, "load player", err)
		return
	}
	out := PlayerCard{
		UserId:        card.UserID,
		Username:      card.Username,
		DisplayName:   card.DisplayName,
		Avatar:        card.Avatar,
		Frame:         card.Frame,
		DistrictBn:    card.DistrictBn,
		DistrictEn:    card.DistrictEn,
		Level:         card.Level,
		Xp:            card.XP,
		Stars:         card.Stars,
		StreakCurrent: card.StreakCurrent,
		StreakBest:    card.StreakBest,
		Badges:        card.Badges,
		Offices:       card.Offices,
		Relation:      string(card.Relation),
	}
	if c := card.LatestComment; c != nil {
		out.LatestComment = &CommentCard{LevelNumber: c.LevelNumber, TitleBn: c.TitleBn, TextBn: c.TextBn}
	}
	writeJSON(w, http.StatusOK, out)
}

func toLeader(l game.Leader) Leader {
	return Leader{
		Rank:        l.Rank,
		UserId:      l.UserID,
		DisplayName: l.DisplayName,
		Avatar:      l.Avatar,
		DistrictBn:  l.DistrictBn,
		DistrictEn:  l.DistrictEn,
		Xp:          l.XP,
		Level:       l.Level,
		Stars:       l.Stars,
	}
}
