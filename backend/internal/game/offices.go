package game

import (
	"context"
	"fmt"
	"slices"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// Office is an office or helpline: a card of the collection and an entry of the directory.
type Office struct {
	Key         string
	LevelNumber int
	NameBn      string
	NameEn      string
	SummaryBn   string
	SummaryEn   string
	ReachBn     string
	ReachEn     string
	ServesCity  bool
	ServesUnion bool
	Rarity      string
	DoesBn      []string
	DoesEn      []string
	WhenTitleBn string
	WhenTitleEn string
	WhenBn      []string
	WhenEn      []string
	SourceBn    string
	SourceEn    string
	SourceURL   string
	Hotline     string
	// EarnedAt is nil until the player wins the card.
	EarnedAt *time.Time
}

type Offices struct {
	Owned int
	Items []Office
}

// Offices lists every office with the cards the player has won.
func (s *Service) Offices(ctx context.Context, userID uuid.UUID) (Offices, error) {
	return listOffices(ctx, store.New(s.db), userID)
}

func listOffices(ctx context.Context, q *store.Queries, userID uuid.UUID) (Offices, error) {
	rows, err := q.ListOffices(ctx, userID)
	if err != nil {
		return Offices{}, fmt.Errorf("list offices: %w", err)
	}
	out := Offices{Items: make([]Office, 0, len(rows))}
	for _, row := range rows {
		if row.EarnedAt != nil {
			out.Owned++
		}
		out.Items = append(out.Items, Office{
			Key:         row.Key,
			LevelNumber: int(row.LevelNumber),
			NameBn:      row.NameBn,
			NameEn:      row.NameEn,
			SummaryBn:   row.SummaryBn,
			SummaryEn:   row.SummaryEn,
			ReachBn:     row.ReachBn,
			ReachEn:     row.ReachEn,
			ServesCity:  row.ServesCity,
			ServesUnion: row.ServesUnion,
			Rarity:      string(row.Rarity),
			DoesBn:      row.DoesBn,
			DoesEn:      row.DoesEn,
			WhenTitleBn: row.WhenTitleBn,
			WhenTitleEn: row.WhenTitleEn,
			WhenBn:      row.WhenBn,
			WhenEn:      row.WhenEn,
			SourceBn:    row.SourceTitleBn,
			SourceEn:    row.SourceTitleEn,
			SourceURL:   row.SourceUrl,
			Hotline:     row.Hotline,
			EarnedAt:    row.EarnedAt,
		})
	}
	return out, nil
}

// awardOffices gives the player the card of every office whose level they have
// passed, and returns the new cards. It also catches up on offices that were
// added to a level the player passed earlier.
func awardOffices(ctx context.Context, q *store.Queries, userID uuid.UUID, at time.Time) ([]Office, error) {
	keys, err := q.AwardOfficeCards(ctx, store.AwardOfficeCardsParams{UserID: userID, EarnedAt: at})
	if err != nil {
		return nil, fmt.Errorf("award office cards: %w", err)
	}
	if len(keys) == 0 {
		return nil, nil
	}
	all, err := listOffices(ctx, q, userID)
	if err != nil {
		return nil, err
	}
	won := make([]Office, 0, len(keys))
	for _, office := range all.Items {
		if slices.Contains(keys, office.Key) {
			won = append(won, office)
		}
	}
	return won, nil
}
