package weather

import (
	"context"
	"errors"
	"fmt"
	"math"
	"time"

	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// maxAreas keeps a script from making us ask for the whole world. At one request a second
	// this many areas can just be kept fresh.
	maxAreas = 10_000
	// The time an area was last asked for is written at most this often.
	askedEvery = time.Hour
	// Only areas asked for this recently are kept fresh.
	askedWithin = 24 * time.Hour
	// An area nobody asked for this long is removed.
	forgottenAfter = 7 * 24 * time.Hour
	forgetEvery    = time.Hour
	// The team's limit for a cold wave is made for Bangladesh. Abroad it starts at freezing.
	coldAbroad = 0
)

// Area is a cell of half a degree, about 50 km, somewhere in the world. It is the most exact
// place this package ever knows for a player.
type Area struct {
	// Counted in halves of a degree.
	latHalf, lonHalf int16
}

// AreaAt rounds a position to its area. ok is false when there is no such position.
func AreaAt(latitude, longitude float64) (area Area, ok bool) {
	// Written so that NaN fails as well.
	if !(math.Abs(latitude) <= 90 && math.Abs(longitude) <= 180) {
		return Area{}, false
	}
	area = Area{latHalf: int16(math.Round(latitude * 2)), lonHalf: int16(math.Round(longitude * 2))}
	if area.lonHalf == -360 {
		area.lonHalf = 360 // The same meridian.
	}
	return area, true
}

// position is the point the weather service is asked about.
func (a Area) position() (latitude, longitude float64) {
	return float64(a.latHalf) / 2, float64(a.lonHalf) / 2
}

// NowAt returns the weather of an area, or nil while it is not known. It never waits for the
// weather service: an area seen for the first time is noted down for the updater.
func (s *Service) NowAt(ctx context.Context, area Area) (report *Report, enabled bool, err error) {
	q := store.New(s.db)
	limits, err := loadLimits(ctx, q)
	if err != nil {
		return nil, false, err
	}
	if !limits.Enabled {
		return nil, false, nil
	}
	now := s.now()
	row, err := q.GetWeatherArea(ctx, store.GetWeatherAreaParams{LatHalf: area.latHalf, LonHalf: area.lonHalf})
	if errors.Is(err, pgx.ErrNoRows) {
		err = q.AddWeatherArea(ctx, store.AddWeatherAreaParams{LatHalf: area.latHalf, LonHalf: area.lonHalf, Now: now, MaxAreas: maxAreas})
		if err != nil {
			return nil, true, fmt.Errorf("add weather area: %w", err)
		}
		return nil, true, nil
	}
	if err != nil {
		return nil, true, fmt.Errorf("load weather of an area: %w", err)
	}
	if askedBefore := now.Add(-askedEvery); !row.LastAskedAt.After(askedBefore) {
		err := q.TouchWeatherArea(ctx, store.TouchWeatherAreaParams{LatHalf: area.latHalf, LonHalf: area.lonHalf, Now: now, AskedBefore: askedBefore})
		if err != nil {
			return nil, true, fmt.Errorf("note a weather area: %w", err)
		}
	}
	limits.Cold = coldAbroad
	report, err = reportAt(row.Hours, row.FetchedAt, limits, now)
	return report, true, err
}

// RunAreas keeps the areas abroad fresh until ctx ends, with at least interval between two requests.
func (u *Updater) RunAreas(ctx context.Context, interval time.Duration) {
	u.repeat(ctx, interval, u.updateNextArea)
}

func (u *Updater) updateNextArea(ctx context.Context) error {
	now := u.now()
	q := store.New(u.db)
	// Areas are forgotten on time even while the weather service or the team has us pause.
	if now.Sub(u.forgotAt) >= forgetEvery {
		if err := q.DeleteForgottenWeatherAreas(ctx, now.Add(-forgottenAfter)); err != nil {
			return fmt.Errorf("remove forgotten weather areas: %w", err)
		}
		u.forgotAt = now
	}
	if u.paused(now) {
		return nil
	}
	row, err := q.NextWeatherArea(ctx, store.NextWeatherAreaParams{Now: now, AskedAfter: now.Add(-askedWithin)})
	if errors.Is(err, pgx.ErrNoRows) {
		return nil
	}
	if err != nil {
		return fmt.Errorf("find due weather area: %w", err)
	}

	latitude, longitude := Area{row.LatHalf, row.LonHalf}.position()
	return u.update(ctx, q, duePlace{
		latitude: latitude, longitude: longitude, lastModified: row.LastModified,
		save: func(hours []byte, lastModified string, next time.Time) error {
			return q.SaveWeatherArea(ctx, store.SaveWeatherAreaParams{
				LatHalf: row.LatHalf, LonHalf: row.LonHalf,
				Hours: hours, LastModified: lastModified, FetchedAt: &now, NextFetchAt: next,
			})
		},
		keep: func(next time.Time) error {
			return q.KeepWeatherArea(ctx, store.KeepWeatherAreaParams{LatHalf: row.LatHalf, LonHalf: row.LonHalf, FetchedAt: &now, NextFetchAt: next})
		},
		postpone: func(next time.Time) error {
			return q.PostponeWeatherArea(ctx, store.PostponeWeatherAreaParams{LatHalf: row.LatHalf, LonHalf: row.LonHalf, NextFetchAt: next})
		},
	})
}
