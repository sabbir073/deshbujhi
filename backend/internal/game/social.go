package game

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	leaderboardSize = 50
	topDistricts    = 3
)

var (
	ErrDistrictNotFound = errors.New("district not found")
	ErrPlayerHidden     = errors.New("player not found")
)

// Leader is one row of a leaderboard. Which numbers matter depends on the board:
// the weekly and district boards rank by XP, the all-time board by level and stars.
type Leader struct {
	Rank        int
	UserID      uuid.UUID
	DisplayName string
	Avatar      *string
	DistrictBn  *string
	DistrictEn  *string
	XP          int64
	Level       int
	Stars       int
}

type DistrictSummary struct {
	ID      int
	NameBn  string
	NameEn  string
	Players int
}

// DistrictAverage is a district's place in "which district knows the country best".
type DistrictAverage struct {
	Rank    int
	ID      int
	NameBn  string
	NameEn  string
	Average float64
}

type Leaderboard struct {
	Entries []Leader
	// Me is the player's own row. It is nil on the board of a district they do not live in.
	Me *Leader
	// XPToNextRank is what the player still needs to pass the one just ahead, weekly only.
	XPToNextRank int
	// WeekEndsAt is set on the weekly board.
	WeekEndsAt *time.Time
	// District and Districts are set on the district board.
	District  *DistrictSummary
	Districts []DistrictAverage
}

// PlayerCard is what one player's profile shows to themselves and to others.
type PlayerCard struct {
	UserID      uuid.UUID
	Username    string
	DisplayName string
	Avatar      *string
	// Frame is the colour key of the ring the player wears around the avatar.
	Frame         *string
	DistrictBn    *string
	DistrictEn    *string
	Level         int
	XP            int64
	Stars         int
	StreakCurrent int
	StreakBest    int
	Badges        int
	Offices       int
	LatestComment *CommentCard
	// Relation is how the player who looks at the card stands to its owner.
	Relation Relation
}

type CommentCard struct {
	LevelNumber int
	TitleBn     string
	TextBn      string
}

// weekStart returns the Sunday that opens the Dhaka week of a day.
func weekStart(day time.Time) time.Time {
	return day.AddDate(0, 0, -int(day.Weekday()))
}

// weekEnd returns the instant the Dhaka week that opens on start is over.
func weekEnd(start time.Time) time.Time {
	y, m, d := start.AddDate(0, 0, 7).Date()
	return time.Date(y, m, d, 0, 0, 0, 0, dhaka)
}

// WeeklyLeaderboard ranks everyone by the XP they earned this week.
func (s *Service) WeeklyLeaderboard(ctx context.Context, userID uuid.UUID) (Leaderboard, error) {
	q := store.New(s.db)
	me, err := playerCard(ctx, q, userID)
	if err != nil {
		return Leaderboard{}, err
	}
	week := weekStart(dhakaDay(s.now()))
	rows, err := q.ListWeeklyLeaders(ctx, store.ListWeeklyLeadersParams{WeekStart: week, MaxCount: leaderboardSize})
	if err != nil {
		return Leaderboard{}, fmt.Errorf("list weekly leaders: %w", err)
	}
	standing, err := q.GetWeeklyStanding(ctx, store.GetWeeklyStandingParams{WeekStart: week, UserID: userID})
	if err != nil {
		return Leaderboard{}, fmt.Errorf("load weekly standing: %w", err)
	}

	ends := weekEnd(week)
	board := Leaderboard{Entries: make([]Leader, 0, len(rows)), WeekEndsAt: &ends}
	for i, row := range rows {
		board.Entries = append(board.Entries, Leader{
			Rank:        i + 1,
			UserID:      row.UserID,
			DisplayName: row.DisplayName,
			Avatar:      row.Avatar,
			DistrictBn:  row.DistrictBn,
			DistrictEn:  row.DistrictEn,
			XP:          int64(row.Xp),
		})
	}
	mine := me.leader(int(standing.Rank))
	mine.XP = int64(standing.Xp)
	board.Me = &mine
	if standing.NextXp > standing.Xp {
		// One more than the gap: a tie goes to the player who was there first.
		board.XPToNextRank = int(standing.NextXp-standing.Xp) + 1
	}
	return board, nil
}

// AllTimeLeaderboard ranks everyone by the level they reached, then by their stars.
func (s *Service) AllTimeLeaderboard(ctx context.Context, userID uuid.UUID) (Leaderboard, error) {
	q := store.New(s.db)
	me, err := playerCard(ctx, q, userID)
	if err != nil {
		return Leaderboard{}, err
	}
	rows, err := q.ListAllTimeLeaders(ctx, leaderboardSize)
	if err != nil {
		return Leaderboard{}, fmt.Errorf("list all-time leaders: %w", err)
	}
	rank, err := q.GetAllTimeRank(ctx, userID)
	if err != nil {
		return Leaderboard{}, fmt.Errorf("load all-time rank: %w", err)
	}

	board := Leaderboard{Entries: make([]Leader, 0, len(rows))}
	for i, row := range rows {
		board.Entries = append(board.Entries, Leader{
			Rank:        i + 1,
			UserID:      row.UserID,
			DisplayName: row.DisplayName,
			Avatar:      row.Avatar,
			DistrictBn:  row.DistrictBn,
			DistrictEn:  row.DistrictEn,
			XP:          row.XpTotal,
			Level:       int(row.CurrentLevel),
			Stars:       int(row.StarsTotal),
		})
	}
	mine := me.leader(int(rank))
	board.Me = &mine
	return board, nil
}

// DistrictLeaderboard ranks the players of one district by their total XP.
// Without a district it shows the player's own; a player who has not chosen
// one gets only the comparison of districts.
func (s *Service) DistrictLeaderboard(ctx context.Context, userID uuid.UUID, districtID *int) (Leaderboard, error) {
	q := store.New(s.db)
	me, err := playerCard(ctx, q, userID)
	if err != nil {
		return Leaderboard{}, err
	}
	shown := me.districtID
	if districtID != nil {
		id := int16(*districtID)
		if int(id) != *districtID {
			return Leaderboard{}, ErrDistrictNotFound
		}
		shown = &id
	}

	board := Leaderboard{Entries: []Leader{}}
	if shown != nil {
		summary, err := q.GetDistrictSummary(ctx, *shown)
		if errors.Is(err, pgx.ErrNoRows) {
			return Leaderboard{}, ErrDistrictNotFound
		}
		if err != nil {
			return Leaderboard{}, fmt.Errorf("load district: %w", err)
		}
		board.District = &DistrictSummary{
			ID:      int(summary.ID),
			NameBn:  summary.NameBn,
			NameEn:  summary.NameEn,
			Players: int(summary.Players),
		}
		rows, err := q.ListDistrictLeaders(ctx, store.ListDistrictLeadersParams{DistrictID: shown, MaxCount: leaderboardSize})
		if err != nil {
			return Leaderboard{}, fmt.Errorf("list district leaders: %w", err)
		}
		for i, row := range rows {
			board.Entries = append(board.Entries, Leader{
				Rank:        i + 1,
				UserID:      row.UserID,
				DisplayName: row.DisplayName,
				Avatar:      row.Avatar,
				XP:          row.XpTotal,
			})
		}
		if me.districtID != nil && *me.districtID == *shown {
			rank, err := q.GetDistrictRank(ctx, userID)
			if err != nil {
				return Leaderboard{}, fmt.Errorf("load district rank: %w", err)
			}
			mine := me.leader(int(rank))
			board.Me = &mine
		}
	}

	averages, err := q.ListDistrictAverages(ctx)
	if err != nil {
		return Leaderboard{}, fmt.Errorf("list district averages: %w", err)
	}
	// The best three, and the district on screen when it is further down.
	for i, row := range averages {
		if i < topDistricts || (shown != nil && row.ID == *shown) {
			board.Districts = append(board.Districts, DistrictAverage{
				Rank:    i + 1,
				ID:      int(row.ID),
				NameBn:  row.NameBn,
				NameEn:  row.NameEn,
				Average: row.Average,
			})
		}
	}
	return board, nil
}

// Player returns the profile card of any active player.
// A player who has blocked the viewer is hidden from them.
func (s *Service) Player(ctx context.Context, viewerID, userID uuid.UUID) (PlayerCard, error) {
	q := store.New(s.db)
	card, err := playerCard(ctx, q, userID)
	if err != nil {
		return PlayerCard{}, err
	}
	blocks, err := q.GetBlocks(ctx, store.GetBlocksParams{UserID: viewerID, OtherID: userID})
	if err != nil {
		return PlayerCard{}, fmt.Errorf("load blocks: %w", err)
	}
	switch {
	case blocks.ByThem:
		return PlayerCard{}, ErrPlayerHidden
	case blocks.ByMe:
		card.Relation = RelationBlocked
	default:
		if card.Relation, err = relationTo(ctx, q, viewerID, userID); err != nil {
			return PlayerCard{}, err
		}
	}
	badges, err := q.CountBadges(ctx, userID)
	if err != nil {
		return PlayerCard{}, fmt.Errorf("count badges: %w", err)
	}
	card.Badges = int(badges)
	offices, err := q.CountOfficeCards(ctx, userID)
	if err != nil {
		return PlayerCard{}, fmt.Errorf("count office cards: %w", err)
	}
	card.Offices = int(offices)
	comment, err := q.GetLatestComment(ctx, userID)
	switch {
	case errors.Is(err, pgx.ErrNoRows):
	case err != nil:
		return PlayerCard{}, fmt.Errorf("load latest comment: %w", err)
	default:
		card.LatestComment = &CommentCard{
			LevelNumber: int(comment.LevelNumber),
			TitleBn:     comment.TitleBn,
			TextBn:      comment.TextBn,
		}
	}
	return card.PlayerCard, nil
}

// cardRow is a player card together with the district id the boards need.
type cardRow struct {
	PlayerCard
	districtID *int16
}

func (c cardRow) leader(rank int) Leader {
	return Leader{
		Rank:        rank,
		UserID:      c.UserID,
		DisplayName: c.DisplayName,
		Avatar:      c.Avatar,
		DistrictBn:  c.DistrictBn,
		DistrictEn:  c.DistrictEn,
		XP:          c.XP,
		Level:       c.Level,
		Stars:       c.Stars,
	}
}

func playerCard(ctx context.Context, q *store.Queries, userID uuid.UUID) (cardRow, error) {
	row, err := q.GetPlayerCard(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return cardRow{}, ErrPlayerHidden
	}
	if err != nil {
		return cardRow{}, fmt.Errorf("load player: %w", err)
	}
	return cardRow{
		PlayerCard: PlayerCard{
			UserID:        row.UserID,
			Username:      row.Username,
			DisplayName:   row.DisplayName,
			Avatar:        row.Avatar,
			Frame:         row.Frame,
			DistrictBn:    row.DistrictBn,
			DistrictEn:    row.DistrictEn,
			Level:         int(row.CurrentLevel),
			XP:            row.XpTotal,
			Stars:         int(row.StarsTotal),
			StreakCurrent: int(row.StreakCurrent),
			StreakBest:    int(row.StreakBest),
		},
		districtID: row.DistrictID,
	}, nil
}
