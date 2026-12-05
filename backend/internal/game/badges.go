package game

import (
	"context"
	"fmt"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// Badge is one badge of the catalogue as a player sees it.
type Badge struct {
	Key           string
	TitleBn       string
	TitleEn       string
	DescriptionBn string
	DescriptionEn string
	Icon          string
	Color         string
	Limited       bool
	// EarnedAt is nil while the badge is still locked.
	EarnedAt *time.Time
	// HoldersPercent is the share of all players who have the badge.
	HoldersPercent int
}

type Badges struct {
	Earned int
	Items  []Badge
}

// WonComment is a comment card in the player's collection, with the level it came from.
type WonComment struct {
	CommentCard
	LevelTitleBn string
	LevelTitleEn string
	PassedAt     time.Time
}

// roundFacts is what a finished round tells the badge rules.
type roundFacts struct {
	passed  bool
	perfect bool
	streak  int
}

// Badges lists the catalogue, the player's own badges first in catalogue order.
func (s *Service) Badges(ctx context.Context, userID uuid.UUID) (Badges, error) {
	q := store.New(s.db)
	rows, err := q.ListBadges(ctx, userID)
	if err != nil {
		return Badges{}, fmt.Errorf("list badges: %w", err)
	}
	players, err := q.CountActivePlayers(ctx)
	if err != nil {
		return Badges{}, fmt.Errorf("count players: %w", err)
	}
	out := Badges{Items: make([]Badge, 0, len(rows))}
	for _, row := range rows {
		if row.EarnedAt != nil {
			out.Earned++
		}
		out.Items = append(out.Items, Badge{
			Key:            row.Key,
			TitleBn:        row.TitleBn,
			TitleEn:        row.TitleEn,
			DescriptionBn:  row.DescriptionBn,
			DescriptionEn:  row.DescriptionEn,
			Icon:           row.Icon,
			Color:          row.Color,
			Limited:        row.IsLimited,
			EarnedAt:       row.EarnedAt,
			HoldersPercent: percentOf(int(row.Holders), int(players)),
		})
	}
	return out, nil
}

// CommentCards lists the comment cards the player has won, the latest first.
func (s *Service) CommentCards(ctx context.Context, userID uuid.UUID) ([]WonComment, error) {
	rows, err := store.New(s.db).ListCommentCards(ctx, userID)
	if err != nil {
		return nil, fmt.Errorf("list comment cards: %w", err)
	}
	out := make([]WonComment, 0, len(rows))
	for _, row := range rows {
		out = append(out, WonComment{
			CommentCard:  CommentCard{LevelNumber: int(row.LevelNumber), TitleBn: row.TitleBn, TextBn: row.TextBn},
			LevelTitleBn: row.LevelTitleBn,
			LevelTitleEn: row.LevelTitleEn,
			PassedAt:     *row.PassedAt,
		})
	}
	return out, nil
}

// awardBadges gives the player every badge whose rule the finished round fulfils,
// and returns the new ones. The caller runs it last, inside the round's transaction.
func awardBadges(
	ctx context.Context,
	q *store.Queries,
	userID uuid.UUID,
	facts roundFacts,
	at time.Time,
) ([]Badge, error) {
	open, err := q.ListUnearnedBadges(ctx, userID)
	if err != nil {
		return nil, fmt.Errorf("list open badges: %w", err)
	}
	// Counted only when a badge asks for it: most rounds change no level.
	levelsPassed := -1
	var won []Badge
	for _, badge := range open {
		earned := false
		switch badge.Rule {
		case store.BadgeRuleFirstPass:
			earned = facts.passed
		case store.BadgeRulePerfectRound:
			earned = facts.perfect
		case store.BadgeRuleStreak:
			earned = facts.streak >= int(badge.Threshold)
		case store.BadgeRuleLevelsPassed:
			if levelsPassed < 0 {
				count, err := q.CountPassedLevels(ctx, userID)
				if err != nil {
					return nil, fmt.Errorf("count passed levels: %w", err)
				}
				levelsPassed = int(count)
			}
			earned = levelsPassed >= int(badge.Threshold)
		case store.BadgeRuleLevel:
			earned, err = q.HasPassedLevelNumber(ctx, store.HasPassedLevelNumberParams{
				UserID: userID, LevelNumber: badge.Threshold,
			})
			if err != nil {
				return nil, fmt.Errorf("check passed level: %w", err)
			}
		}
		if !earned {
			continue
		}
		err := q.AwardBadge(ctx, store.AwardBadgeParams{UserID: userID, BadgeKey: badge.Key, EarnedAt: at})
		if err != nil {
			return nil, fmt.Errorf("award badge %s: %w", badge.Key, err)
		}
		earnedAt := at
		won = append(won, Badge{
			Key:           badge.Key,
			TitleBn:       badge.TitleBn,
			TitleEn:       badge.TitleEn,
			DescriptionBn: badge.DescriptionBn,
			DescriptionEn: badge.DescriptionEn,
			Icon:          badge.Icon,
			Color:         badge.Color,
			Limited:       badge.IsLimited,
			EarnedAt:      &earnedAt,
		})
	}
	return won, nil
}

// percentOf rounds to whole percent, but never shows 0 for a badge somebody holds.
func percentOf(part, whole int) int {
	if part <= 0 || whole <= 0 {
		return 0
	}
	return max(1, min(100, (part*100+whole/2)/whole))
}
