// Package game runs levels and rounds: drawing questions, timing, marking and rewards.
// Every rule is enforced here on the server; the app only displays the outcome.
package game

import (
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// deadlineGrace lets an answer or a submit that left the phone just before the
	// deadline still count on a slow network.
	deadlineGrace = 15 * time.Second

	xpFirstPass          = 100
	xpPerImprovedAnswer  = 10
	coinsPerNewStar      = 5
	maxItemsPerAnswer    = 24
	coinReasonRoundStars = "round_stars"
)

// dhaka is the time zone for "today" in streaks and the daily rule.
// Bangladesh has no daylight saving time, so a fixed offset is exact.
var dhaka = time.FixedZone("Asia/Dhaka", 6*60*60)

// Answers maps a question to the item ids the player picked:
// one id for a single choice, the ids in order for an ordering question,
// and left, right, left, right... for match pairs.
type Answers map[uuid.UUID][]uuid.UUID

// isCorrect marks one question against its answer key.
func isCorrect(kind store.QuestionType, items []store.QuestionItem, selected []uuid.UUID) bool {
	switch kind {
	case store.QuestionTypeMcq, store.QuestionTypeTrueFalse, store.QuestionTypeScenario,
		store.QuestionTypeGap, store.QuestionTypeOddOneOut, store.QuestionTypeNumber:
		if len(selected) != 1 {
			return false
		}
		for _, item := range items {
			if item.ID == selected[0] {
				return item.IsCorrect
			}
		}
		return false

	case store.QuestionTypeOrder:
		steps := 0
		position := make(map[uuid.UUID]int16, len(items))
		for _, item := range items {
			if item.CorrectPosition != nil {
				position[item.ID] = *item.CorrectPosition
				steps++
			}
		}
		if steps == 0 || len(selected) != steps {
			return false
		}
		for i, id := range selected {
			if position[id] != int16(i+1) {
				return false
			}
		}
		return true

	case store.QuestionTypeMatch:
		type half struct {
			key  int16
			side store.PairSide
		}
		halves := make(map[uuid.UUID]half, len(items))
		pairs := 0
		for _, item := range items {
			if item.PairKey == nil || item.PairSide == nil {
				continue
			}
			halves[item.ID] = half{key: *item.PairKey, side: *item.PairSide}
			if *item.PairSide == store.PairSideLeft {
				pairs++
			}
		}
		if pairs == 0 || len(selected) != pairs*2 {
			return false
		}
		used := make(map[int16]bool, pairs)
		for i := 0; i < len(selected); i += 2 {
			left, okLeft := halves[selected[i]]
			right, okRight := halves[selected[i+1]]
			if !okLeft || !okRight ||
				left.side != store.PairSideLeft || right.side != store.PairSideRight ||
				left.key != right.key || used[left.key] {
				return false
			}
			used[left.key] = true
		}
		return true
	}
	return false
}

// hasPassed applies the level's pass mark, for example 9 of 10 at 90%.
func hasPassed(correct, total, passPercent int) bool {
	return total > 0 && correct*100 >= passPercent*total
}

// starsFor gives 1 star for a pass, 2 for a perfect round and 3 for a perfect
// round finished in under half the time limit.
func starsFor(passed bool, correct, total int, elapsed, timeLimit time.Duration) int {
	switch {
	case !passed:
		return 0
	case correct < total:
		return 1
	case elapsed < timeLimit/2:
		return 3
	default:
		return 2
	}
}

// rewardsFor pays XP only for a first pass and for beating the player's own best
// score, and coins only for stars not earned before. Replays and resets cannot be farmed.
func rewardsFor(passed bool, score, stars, bestScore, bestStars int, passedBefore bool) (xp, coins int) {
	if passed && !passedBefore {
		xp += xpFirstPass
	}
	if score > bestScore {
		xp += (score - bestScore) * xpPerImprovedAnswer
	}
	if stars > bestStars {
		coins = (stars - bestStars) * coinsPerNewStar
	}
	return xp, coins
}

// nextStreak returns the streak after finishing a round on the given Dhaka day,
// and how many shields it took to keep it. A shield covers one missed day; a gap
// the player's shields cannot cover in full breaks the streak and costs none.
func nextStreak(current int, lastPlayed *time.Time, today time.Time, shields int) (streak, shieldsUsed int) {
	if lastPlayed == nil {
		return 1, 0
	}
	last := dateOnly(*lastPlayed)
	if !last.Before(today) {
		return max(current, 1), 0
	}
	missed := int(today.Sub(last).Hours()/24) - 1
	if missed > shields {
		return 1, 0
	}
	return current + 1, missed
}

// dhakaDay returns the Dhaka calendar day of an instant as a UTC midnight date.
func dhakaDay(t time.Time) time.Time {
	y, m, d := t.In(dhaka).Date()
	return time.Date(y, m, d, 0, 0, 0, 0, time.UTC)
}

func dateOnly(t time.Time) time.Time {
	y, m, d := t.Date()
	return time.Date(y, m, d, 0, 0, 0, 0, time.UTC)
}

// DhakaHour returns the hour of the day in Dhaka, 0 to 23.
func DhakaHour(t time.Time) int { return t.In(dhaka).Hour() }

// DhakaDay returns the Dhaka calendar day of an instant as a UTC midnight date.
// The admin panel counts its days the way the game does.
func DhakaDay(t time.Time) time.Time { return dhakaDay(t) }

// WeekStart returns the Sunday that opens the week of a Dhaka day. Weekly XP is kept by it.
func WeekStart(day time.Time) time.Time { return weekStart(day) }

// DhakaMidnight is the moment the Dhaka day of a time began.
func DhakaMidnight(t time.Time) time.Time { return dhakaMidnight(t) }
