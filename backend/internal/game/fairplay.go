package game

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// A round with every answer right that took less than this is faster than a careful reader.
	fastRoundSeconds = 90
	// One fast round is a good player. This many in a week is worth a look.
	fastRoundsToFlag = 20
	// Nobody reads a question and answers it right in less than this.
	instantSecondsPerQuestion = 1
	// A family shares a phone. More accounts than this on one device is worth a look.
	sharedAccountsToFlag = 3
)

// CheckFairPlay looks at the finished rounds and the devices of a player and raises a flag
// for the team when they look unfair. It runs after every finished round. The player is
// never told, and nothing is taken from them: a team member decides what the flag means.
func CheckFairPlay(ctx context.Context, q *store.Queries, userID uuid.UUID, now time.Time) error {
	// The rounds of this week count, or the rounds since a team member cleared the last flag.
	since := dhakaMidnight(now).AddDate(0, 0, -int(dhakaDay(now).Weekday()))
	sharedBefore := 0
	cleared, err := q.GetFlagClearance(ctx, userID)
	switch {
	case err == nil:
		if cleared.ClearedAt.After(since) {
			since = cleared.ClearedAt
		}
		sharedBefore = int(cleared.SharedAccounts)
	case !errors.Is(err, pgx.ErrNoRows):
		return fmt.Errorf("load flag clearance: %w", err)
	}

	signs, err := q.GetFairPlaySigns(ctx, store.GetFairPlaySignsParams{
		UserID:                    userID,
		Since:                     since,
		FastSeconds:               fastRoundSeconds,
		InstantSecondsPerQuestion: instantSecondsPerQuestion,
	})
	if err != nil {
		return fmt.Errorf("load fair-play signs: %w", err)
	}

	signal := fairPlaySignal(int(signs.FastPerfect), int(signs.Instant), int(signs.SharedAccounts), sharedBefore)
	if signal == "" {
		return nil
	}
	if err := q.RaiseFlag(ctx, store.RaiseFlagParams{UserID: userID, Signal: signal, Now: now}); err != nil {
		return fmt.Errorf("raise flag: %w", err)
	}
	return nil
}

// fairPlaySignal says in words what looks unfair, the surest sign first. It is empty for
// a player who looks fair. sharedBefore is how many accounts shared a device with the
// player when a team member last cleared them.
func fairPlaySignal(fastPerfect, instant, shared, sharedBefore int) string {
	switch {
	case instant > 0:
		return "Answers arrive faster than the questions load"
	case fastPerfect >= fastRoundsToFlag:
		return fmt.Sprintf("%s rounds with every answer right in under %d seconds each", bnDigits(fastPerfect), fastRoundSeconds)
	case shared >= sharedAccountsToFlag && shared > sharedBefore:
		return fmt.Sprintf("Same device as %d other accounts", shared)
	}
	return ""
}

// bnDigits writes a count with Bangla digits: 40 becomes "৪০".
func bnDigits(n int) string {
	digits := []rune("০১২৩৪৫৬৭৮৯")
	var out strings.Builder
	for _, c := range fmt.Sprint(n) {
		if c < '0' || c > '9' {
			out.WriteRune(c)
			continue
		}
		out.WriteRune(digits[c-'0'])
	}
	return out.String()
}
