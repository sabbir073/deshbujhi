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

// What a day of the streak calendar shows.
const (
	DayPlayed   = "played"
	DayShielded = "shielded"
)

// StreakDay is one day the calendar marks. Days with nothing to show are left out.
type StreakDay struct {
	Date time.Time
	Kind string
}

// StreakCalendar is the player's streak with the marked days of a month.
// Days also holds the week of Today, so the week strip needs no second request.
type StreakCalendar struct {
	StreakCurrent int
	StreakBest    int
	Shields       int
	Today         time.Time
	// Month is the first day of the month the calendar shows.
	Month time.Time
	Days  []StreakDay
}

// Streak returns the calendar of the month that holds the given day. A zero month means this month.
func (s *Service) Streak(ctx context.Context, userID uuid.UUID, month time.Time) (StreakCalendar, error) {
	q := store.New(s.db)
	today := s.Today()
	if month.IsZero() {
		month = today
	}
	month = time.Date(month.Year(), month.Month(), 1, 0, 0, 0, 0, time.UTC)

	profile, err := q.GetStreak(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return StreakCalendar{}, ErrPlayerNotFound
	}
	if err != nil {
		return StreakCalendar{}, fmt.Errorf("load streak: %w", err)
	}

	first, last := month, month.AddDate(0, 1, -1)
	if weekStart := startOfWeek(today); weekStart.Before(first) {
		first = weekStart
	}
	if today.After(last) {
		last = today
	}
	rows, err := q.ListDailyActivity(ctx, store.ListDailyActivityParams{UserID: userID, FirstDay: first, LastDay: last})
	if err != nil {
		return StreakCalendar{}, fmt.Errorf("list daily activity: %w", err)
	}

	calendar := StreakCalendar{
		StreakCurrent: int(profile.StreakCurrent),
		StreakBest:    int(profile.StreakBest),
		Shields:       int(profile.Shields),
		Today:         today,
		Month:         month,
		Days:          make([]StreakDay, 0, len(rows)),
	}
	for _, row := range rows {
		kind := DayPlayed
		if row.RoundsFinished == 0 {
			if !row.Shielded {
				continue
			}
			kind = DayShielded
		}
		calendar.Days = append(calendar.Days, StreakDay{Date: row.Day, Kind: kind})
	}
	return calendar, nil
}

// startOfWeek returns the Saturday that starts the week of a day, as the week runs in Bangladesh.
func startOfWeek(day time.Time) time.Time {
	sinceSaturday := (int(day.Weekday()) + 1) % 7
	return day.AddDate(0, 0, -sinceSaturday)
}
