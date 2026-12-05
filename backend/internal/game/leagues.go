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
	// LeagueTiers is how many leagues there are, from Shapla (1) to Surma (5).
	LeagueTiers = 5
	// LeagueGroupSize is how many players compete in one group for a week.
	LeagueGroupSize = 30
	// LeaguePromotePlaces is how many of a group move up when the week ends.
	LeaguePromotePlaces = 7
	// LeagueDemoteFrom is the place from which a full group's players move down.
	LeagueDemoteFrom = LeagueGroupSize - 5 + 1

	leagueCoinsPromoted = 50
	leagueCoinsStayed   = 20
	leagueCoinsDemoted  = 10
)

type LeagueOutcome string

const (
	LeaguePromoted LeagueOutcome = "promoted"
	LeagueStayed   LeagueOutcome = "stayed"
	LeagueDemoted  LeagueOutcome = "demoted"
)

// League is the player's league of this week, as the weekly board shows it.
type League struct {
	Tier int
	// PromotePlaces is how many places at the top move up; 0 in the highest league.
	PromotePlaces int
	// DemoteFrom is the first place that moves down; 0 in the lowest league.
	DemoteFrom int
}

// LeagueResult is how a finished week ended for the player.
type LeagueResult struct {
	WeekStart  time.Time
	TierBefore int
	TierAfter  int
	Outcome    LeagueOutcome
	Rank       int
	XP         int
	Coins      int
	GroupSize  int
}

func leagueOf(tier int) League {
	league := League{Tier: tier}
	if tier < LeagueTiers {
		league.PromotePlaces = LeaguePromotePlaces
	}
	if tier > 1 {
		league.DemoteFrom = LeagueDemoteFrom
	}
	return league
}

// leagueEnding decides how a week ends for a player in a place of their group.
// Only a player who earned XP moves up or wins coins.
func leagueEnding(tier, rank, xp int) (outcome LeagueOutcome, tierAfter, coins int) {
	league := leagueOf(tier)
	switch {
	case xp > 0 && rank <= league.PromotePlaces:
		return LeaguePromoted, tier + 1, leagueCoinsPromoted
	case league.DemoteFrom > 0 && rank >= league.DemoteFrom:
		outcome, tierAfter, coins = LeagueDemoted, tier-1, leagueCoinsDemoted
	default:
		outcome, tierAfter, coins = LeagueStayed, tier, leagueCoinsStayed
	}
	if xp == 0 {
		coins = 0
	}
	return outcome, tierAfter, coins
}

// joinLeague puts the player into a group of their league for the week, after
// closing the weeks of theirs that are over. It returns the group and its tier.
// It must run inside a transaction.
func joinLeague(ctx context.Context, q *store.Queries, userID uuid.UUID, week, now time.Time) (uuid.UUID, int, error) {
	tier, err := q.LockLeaguePlayer(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return uuid.Nil, 0, ErrPlayerNotFound
	}
	if err != nil {
		return uuid.Nil, 0, fmt.Errorf("lock league player: %w", err)
	}
	member, err := q.GetLeagueMember(ctx, store.GetLeagueMemberParams{WeekStart: week, UserID: userID})
	if err == nil {
		return member.GroupID, int(member.Tier), nil
	}
	if !errors.Is(err, pgx.ErrNoRows) {
		return uuid.Nil, 0, fmt.Errorf("load league member: %w", err)
	}

	open, err := q.ListUnsettledLeagues(ctx, store.ListUnsettledLeaguesParams{UserID: userID, Before: week})
	if err != nil {
		return uuid.Nil, 0, fmt.Errorf("list unsettled leagues: %w", err)
	}
	for _, past := range open {
		standing, err := q.GetLeagueStanding(ctx, store.GetLeagueStandingParams{
			WeekStart: past.WeekStart, UserID: userID, GroupID: past.GroupID,
		})
		if err != nil {
			return uuid.Nil, 0, fmt.Errorf("load final standing: %w", err)
		}
		outcome, tierAfter, coins := leagueEnding(int(past.Tier), int(standing.Rank), int(standing.Xp))
		rank, xp, after, won := int16(standing.Rank), standing.Xp, int16(tierAfter), int32(coins)
		ending := store.LeagueOutcome(outcome)
		err = q.SettleLeague(ctx, store.SettleLeagueParams{
			WeekStart: past.WeekStart, UserID: userID,
			FinalRank: &rank, FinalXp: &xp, Outcome: &ending,
			TierAfter: &after, Coins: &won, SettledAt: &now,
		})
		if err != nil {
			return uuid.Nil, 0, fmt.Errorf("settle league: %w", err)
		}
		if err := q.SetLeagueTier(ctx, store.SetLeagueTierParams{UserID: userID, Tier: after, Coins: won}); err != nil {
			return uuid.Nil, 0, fmt.Errorf("set league tier: %w", err)
		}
		tier = after
	}

	// Days since 1970 and the tier make one lock for each league of each week.
	lockKey := week.Unix()/86400*10 + int64(tier)
	if err := q.LockLeagueTier(ctx, lockKey); err != nil {
		return uuid.Nil, 0, fmt.Errorf("lock league tier: %w", err)
	}
	groupID, err := q.PickOpenLeagueGroup(ctx, store.PickOpenLeagueGroupParams{WeekStart: week, Tier: tier})
	if errors.Is(err, pgx.ErrNoRows) {
		groupID, err = q.InsertLeagueGroup(ctx, store.InsertLeagueGroupParams{WeekStart: week, Tier: tier})
	}
	if err != nil {
		return uuid.Nil, 0, fmt.Errorf("pick league group: %w", err)
	}
	err = q.InsertLeagueMember(ctx, store.InsertLeagueMemberParams{WeekStart: week, UserID: userID, GroupID: groupID})
	if err != nil {
		return uuid.Nil, 0, fmt.Errorf("join league group: %w", err)
	}
	return groupID, int(tier), nil
}

// WeeklyLeaderboard ranks the players of the player's league group by the XP
// they earned this week.
func (s *Service) WeeklyLeaderboard(ctx context.Context, userID uuid.UUID) (Leaderboard, error) {
	now := s.now()
	week := weekStart(dhakaDay(now))
	ends := weekEnd(week)
	board := Leaderboard{WeekEndsAt: &ends}

	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		me, err := playerCard(ctx, q, userID)
		if err != nil {
			return err
		}
		groupID, tier, err := joinLeague(ctx, q, userID, week, now)
		if err != nil {
			return err
		}
		rows, err := q.ListLeagueLeaders(ctx, store.ListLeagueLeadersParams{GroupID: groupID, Viewer: userID})
		if err != nil {
			return fmt.Errorf("list league leaders: %w", err)
		}
		standing, err := q.GetLeagueStanding(ctx, store.GetLeagueStandingParams{WeekStart: week, UserID: userID, GroupID: groupID})
		if err != nil {
			return fmt.Errorf("load league standing: %w", err)
		}

		league := leagueOf(tier)
		board.League = &league
		board.Entries = make([]Leader, 0, len(rows))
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
		return nil
	})
	if err != nil {
		return Leaderboard{}, err
	}
	return board, nil
}

// LeagueResult returns how the player's last finished week ended, once: nil
// when there is nothing new to show.
func (s *Service) LeagueResult(ctx context.Context, userID uuid.UUID) (*LeagueResult, error) {
	now := s.now()
	week := weekStart(dhakaDay(now))
	var result *LeagueResult
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if _, _, err := joinLeague(ctx, q, userID, week, now); err != nil {
			return err
		}
		row, err := q.GetUnseenLeagueResult(ctx, userID)
		if errors.Is(err, pgx.ErrNoRows) {
			return nil
		}
		if err != nil {
			return fmt.Errorf("load league result: %w", err)
		}
		result = &LeagueResult{
			WeekStart:  row.WeekStart,
			TierBefore: int(row.Tier),
			TierAfter:  int(*row.TierAfter),
			Outcome:    LeagueOutcome(*row.Outcome),
			Rank:       int(*row.FinalRank),
			XP:         int(*row.FinalXp),
			Coins:      int(*row.Coins),
			GroupSize:  int(row.Members),
		}
		return nil
	})
	return result, err
}

// MarkLeagueResultSeen records that the player has been shown how their weeks ended.
func (s *Service) MarkLeagueResultSeen(ctx context.Context, userID uuid.UUID) error {
	now := s.now()
	err := store.New(s.db).MarkLeagueResultsSeen(ctx, store.MarkLeagueResultsSeenParams{UserID: userID, SeenAt: &now})
	if err != nil {
		return fmt.Errorf("mark league result seen: %w", err)
	}
	return nil
}
