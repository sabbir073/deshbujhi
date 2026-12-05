package game

import (
	"testing"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

func ids(n int) []uuid.UUID {
	out := make([]uuid.UUID, n)
	for i := range out {
		out[i] = uuid.New()
	}
	return out
}

func ptr[T any](v T) *T { return &v }

func TestIsCorrectSingleChoice(t *testing.T) {
	id := ids(3)
	items := []store.QuestionItem{{ID: id[0]}, {ID: id[1], IsCorrect: true}, {ID: id[2]}}

	tests := []struct {
		name     string
		selected []uuid.UUID
		want     bool
	}{
		{"right option", []uuid.UUID{id[1]}, true},
		{"wrong option", []uuid.UUID{id[0]}, false},
		{"no answer", nil, false},
		{"two options", []uuid.UUID{id[1], id[0]}, false},
		{"option of another question", ids(1), false},
	}
	for _, kind := range []store.QuestionType{store.QuestionTypeMcq, store.QuestionTypeTrueFalse, store.QuestionTypeScenario} {
		for _, tt := range tests {
			if got := isCorrect(kind, items, tt.selected); got != tt.want {
				t.Errorf("%s, %s: got %v, want %v", kind, tt.name, got, tt.want)
			}
		}
	}
}

func TestIsCorrectOrder(t *testing.T) {
	id := ids(3)
	items := []store.QuestionItem{
		{ID: id[0], CorrectPosition: ptr(int16(2))},
		{ID: id[1], CorrectPosition: ptr(int16(1))},
		{ID: id[2], CorrectPosition: ptr(int16(3))},
	}
	tests := []struct {
		name     string
		selected []uuid.UUID
		want     bool
	}{
		{"right order", []uuid.UUID{id[1], id[0], id[2]}, true},
		{"wrong order", []uuid.UUID{id[0], id[1], id[2]}, false},
		{"step missing", []uuid.UUID{id[1], id[0]}, false},
		{"step repeated", []uuid.UUID{id[1], id[1], id[2]}, false},
		{"no answer", nil, false},
	}
	for _, tt := range tests {
		if got := isCorrect(store.QuestionTypeOrder, items, tt.selected); got != tt.want {
			t.Errorf("%s: got %v, want %v", tt.name, got, tt.want)
		}
	}
}

func TestIsCorrectMatch(t *testing.T) {
	left, right := ids(3), ids(3)
	var items []store.QuestionItem
	for i := range left {
		key := int16(i + 1)
		items = append(items,
			store.QuestionItem{ID: left[i], PairKey: &key, PairSide: ptr(store.PairSideLeft)},
			store.QuestionItem{ID: right[i], PairKey: &key, PairSide: ptr(store.PairSideRight)},
		)
	}
	tests := []struct {
		name     string
		selected []uuid.UUID
		want     bool
	}{
		{"all pairs", []uuid.UUID{left[0], right[0], left[1], right[1], left[2], right[2]}, true},
		{"pairs in any order", []uuid.UUID{left[2], right[2], left[0], right[0], left[1], right[1]}, true},
		{"two pairs swapped", []uuid.UUID{left[0], right[1], left[1], right[0], left[2], right[2]}, false},
		{"sides swapped", []uuid.UUID{right[0], left[0], left[1], right[1], left[2], right[2]}, false},
		{"pair missing", []uuid.UUID{left[0], right[0], left[1], right[1]}, false},
		{"same pair three times", []uuid.UUID{left[0], right[0], left[0], right[0], left[0], right[0]}, false},
		{"odd count", []uuid.UUID{left[0], right[0], left[1], right[1], left[2]}, false},
		{"no answer", nil, false},
	}
	for _, tt := range tests {
		if got := isCorrect(store.QuestionTypeMatch, items, tt.selected); got != tt.want {
			t.Errorf("%s: got %v, want %v", tt.name, got, tt.want)
		}
	}
}

func TestHasPassed(t *testing.T) {
	tests := []struct {
		correct, total, percent int
		want                    bool
	}{
		{9, 10, 90, true},
		{10, 10, 90, true},
		{8, 10, 90, false},
		{0, 10, 90, false},
		{0, 0, 90, false},
		{5, 5, 100, true},
		{4, 5, 90, false},
	}
	for _, tt := range tests {
		if got := hasPassed(tt.correct, tt.total, tt.percent); got != tt.want {
			t.Errorf("hasPassed(%d, %d, %d) = %v, want %v", tt.correct, tt.total, tt.percent, got, tt.want)
		}
	}
}

func TestStarsFor(t *testing.T) {
	const limit = 10 * time.Minute
	tests := []struct {
		name    string
		passed  bool
		correct int
		elapsed time.Duration
		want    int
	}{
		{"failed", false, 8, time.Minute, 0},
		{"nine of ten", true, 9, time.Minute, 1},
		{"perfect, slow", true, 10, 7 * time.Minute, 2},
		{"perfect at exactly half time", true, 10, 5 * time.Minute, 2},
		{"perfect, fast", true, 10, 5*time.Minute - time.Second, 3},
	}
	for _, tt := range tests {
		if got := starsFor(tt.passed, tt.correct, 10, tt.elapsed, limit); got != tt.want {
			t.Errorf("%s: got %d stars, want %d", tt.name, got, tt.want)
		}
	}
}

func TestRewardsFor(t *testing.T) {
	tests := []struct {
		name                 string
		passed               bool
		score, stars         int
		bestScore, bestStars int
		passedBefore         bool
		wantXP, wantCoins    int
	}{
		{"first pass with nine", true, 9, 1, 0, 0, false, 190, 5},
		{"first try failed with six", false, 6, 0, 0, 0, false, 60, 0},
		{"pass after a failed six", true, 9, 1, 6, 0, false, 130, 5},
		{"replay with the same score", true, 9, 1, 9, 1, true, 0, 0},
		{"replay with a worse score", false, 4, 0, 9, 1, true, 0, 0},
		{"replay beats own best", true, 10, 3, 9, 1, true, 10, 10},
		{"perfect again, now fast", true, 10, 3, 10, 2, true, 0, 5},
	}
	for _, tt := range tests {
		xp, coins := rewardsFor(tt.passed, tt.score, tt.stars, tt.bestScore, tt.bestStars, tt.passedBefore)
		if xp != tt.wantXP || coins != tt.wantCoins {
			t.Errorf("%s: got %d XP and %d coins, want %d and %d", tt.name, xp, coins, tt.wantXP, tt.wantCoins)
		}
	}
}

func TestNextStreak(t *testing.T) {
	today := time.Date(2026, 3, 10, 0, 0, 0, 0, time.UTC)
	day := func(offset int) *time.Time {
		d := today.AddDate(0, 0, offset)
		return &d
	}
	tests := []struct {
		name    string
		current int
		last    *time.Time
		shields int
		want    int
		used    int
	}{
		{"never played", 0, nil, 0, 1, 0},
		{"played yesterday", 4, day(-1), 2, 5, 0},
		{"second round today", 4, day(0), 2, 4, 0},
		{"missed a day", 4, day(-2), 0, 1, 0},
		{"a shield covers the missed day", 4, day(-2), 1, 5, 1},
		{"two shields cover two missed days", 4, day(-3), 3, 5, 2},
		{"too few shields break the streak and stay", 4, day(-4), 2, 1, 0},
	}
	for _, tt := range tests {
		got, used := nextStreak(tt.current, tt.last, today, tt.shields)
		if got != tt.want || used != tt.used {
			t.Errorf("%s: got streak %d with %d shields used, want %d with %d", tt.name, got, used, tt.want, tt.used)
		}
	}
}

func TestDhakaDay(t *testing.T) {
	// 19:30 UTC is already 01:30 the next day in Dhaka.
	got := dhakaDay(time.Date(2026, 3, 9, 19, 30, 0, 0, time.UTC))
	want := time.Date(2026, 3, 10, 0, 0, 0, 0, time.UTC)
	if !got.Equal(want) {
		t.Errorf("got %s, want %s", got, want)
	}
}

func TestOrderQuestionNeverArrivesSolved(t *testing.T) {
	steps := make([]store.QuestionItem, 4)
	for i := range steps {
		position := int16(i + 1)
		steps[i] = store.QuestionItem{ID: uuid.New(), CorrectPosition: &position}
	}

	// Many attempts, so the shuffles that land on the right order by chance are covered.
	for range 500 {
		shown := shuffledItems(uuid.New(), store.QuestionTypeOrder, steps)
		if len(shown) != len(steps) {
			t.Fatalf("got %d steps, want %d", len(shown), len(steps))
		}
		solved := true
		for i, item := range shown {
			if item.ID != steps[i].ID {
				solved = false
			}
		}
		if solved {
			t.Fatal("steps were shown in the right order")
		}
	}
}
