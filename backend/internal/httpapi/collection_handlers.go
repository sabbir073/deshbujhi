package httpapi

import (
	"net/http"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) ListBadges(w http.ResponseWriter, r *http.Request) {
	badges, err := s.game.Badges(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list badges", err)
		return
	}
	writeJSON(w, http.StatusOK, BadgeList{Earned: badges.Earned, Items: toBadges(badges.Items)})
}

func (s *Server) ListCommentCards(w http.ResponseWriter, r *http.Request) {
	cards, err := s.game.CommentCards(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list comment cards", err)
		return
	}
	out := make([]WonComment, 0, len(cards))
	for _, card := range cards {
		out = append(out, WonComment{
			LevelNumber:  card.LevelNumber,
			LevelTitleBn: card.LevelTitleBn,
			LevelTitleEn: card.LevelTitleEn,
			TitleBn:      card.TitleBn,
			TextBn:       card.TextBn,
			PassedAt:     card.PassedAt,
		})
	}
	writeJSON(w, http.StatusOK, out)
}

func toBadges(badges []game.Badge) []Badge {
	out := make([]Badge, 0, len(badges))
	for _, b := range badges {
		out = append(out, Badge{
			Key:            b.Key,
			TitleBn:        b.TitleBn,
			TitleEn:        b.TitleEn,
			DescriptionBn:  b.DescriptionBn,
			DescriptionEn:  b.DescriptionEn,
			Icon:           b.Icon,
			Color:          b.Color,
			Limited:        b.Limited,
			EarnedAt:       b.EarnedAt,
			HoldersPercent: b.HoldersPercent,
		})
	}
	return out
}

func (s *Server) ListOffices(w http.ResponseWriter, r *http.Request) {
	offices, err := s.game.Offices(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list offices", err)
		return
	}
	writeJSON(w, http.StatusOK, OfficeList{Owned: offices.Owned, Items: toOffices(offices.Items)})
}

func toOffices(offices []game.Office) []Office {
	out := make([]Office, 0, len(offices))
	for _, o := range offices {
		out = append(out, Office{
			Key:           o.Key,
			LevelNumber:   o.LevelNumber,
			NameBn:        o.NameBn,
			NameEn:        o.NameEn,
			SummaryBn:     o.SummaryBn,
			SummaryEn:     o.SummaryEn,
			ReachBn:       o.ReachBn,
			ReachEn:       o.ReachEn,
			ServesCity:    o.ServesCity,
			ServesUnion:   o.ServesUnion,
			Rarity:        OfficeRarity(o.Rarity),
			DoesBn:        o.DoesBn,
			DoesEn:        o.DoesEn,
			WhenTitleBn:   o.WhenTitleBn,
			WhenTitleEn:   o.WhenTitleEn,
			WhenBn:        o.WhenBn,
			WhenEn:        o.WhenEn,
			SourceTitleBn: o.SourceBn,
			SourceTitleEn: o.SourceEn,
			SourceUrl:     o.SourceURL,
			Hotline:       o.Hotline,
			EarnedAt:      o.EarnedAt,
		})
	}
	return out
}
