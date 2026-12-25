package weather

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"math/rand/v2"
	"time"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// configSky is the app_config row with the limits of the living sky.
	configSky = "sky"
	// The service allows the same question every third hour outside the Nordic countries.
	minAge = 3 * time.Hour
	// Added at random, so the 64 questions spread out over time.
	maxJitter = 20 * time.Minute
	// A district that gave an error waits this long.
	retryAfter = 30 * time.Minute
	// When the service tells us to slow down or stop, nothing is asked for this long.
	pauseAfterRefusal = 3 * time.Hour
	// A forecast is shown this long after it was last confirmed.
	maxAge = 12 * time.Hour
	// Kept of each forecast. It outlasts maxAge.
	keptHours = 24
)

var ErrDistrictNotFound = errors.New("district not found")

// Report is the weather of a district now.
type Report struct {
	Sky         Sky
	Temperature float64
	FetchedAt   time.Time
}

// Service answers what the weather is, from the saved forecasts alone.
type Service struct {
	db  *pgxpool.Pool
	now func() time.Time
}

func NewService(db *pgxpool.Pool, now func() time.Time) *Service {
	return &Service{db: db, now: now}
}

// Now returns the weather of a district, or nil while it is not known. enabled is false when
// the team switched the living sky off.
func (s *Service) Now(ctx context.Context, districtID int16) (report *Report, enabled bool, err error) {
	q := store.New(s.db)
	limits, err := loadLimits(ctx, q)
	if err != nil {
		return nil, false, err
	}
	row, err := q.GetDistrictWeather(ctx, districtID)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, false, ErrDistrictNotFound
	}
	if err != nil {
		return nil, false, fmt.Errorf("load weather: %w", err)
	}
	if !limits.Enabled {
		return nil, false, nil
	}
	now := s.now()
	if row.FetchedAt == nil || now.Sub(*row.FetchedAt) > maxAge {
		return nil, true, nil
	}
	var hours []Hour
	if err := json.Unmarshal(row.Hours, &hours); err != nil {
		return nil, true, fmt.Errorf("read saved weather: %w", err)
	}
	hour := hourAt(hours, now)
	if hour == nil {
		return nil, true, nil
	}
	return &Report{Sky: limits.picture(*hour), Temperature: hour.Temperature, FetchedAt: *row.FetchedAt}, true, nil
}

// hourAt finds the forecast nearest to now. More than ninety minutes away is no forecast for now.
func hourAt(hours []Hour, now time.Time) *Hour {
	var best *Hour
	nearest := 90 * time.Minute
	for i := range hours {
		if away := hours[i].At.Sub(now).Abs(); away <= nearest {
			best, nearest = &hours[i], away
		}
	}
	return best
}

// loadLimits reads the limits the team set. A missing or broken row never breaks the sky.
func loadLimits(ctx context.Context, q *store.Queries) (Limits, error) {
	raw, err := q.GetAppConfig(ctx, configSky)
	if errors.Is(err, pgx.ErrNoRows) {
		return defaultLimits, nil
	}
	if err != nil {
		return defaultLimits, fmt.Errorf("load sky settings: %w", err)
	}
	limits := defaultLimits
	if json.Unmarshal(raw, &limits) != nil {
		return defaultLimits, nil
	}
	return limits, nil
}

// Updater keeps the forecasts fresh, one district at a time.
type Updater struct {
	db     *pgxpool.Pool
	source *METNorway
	logger *slog.Logger
	now    func() time.Time

	pausedUntil time.Time
}

func NewUpdater(db *pgxpool.Pool, source *METNorway, logger *slog.Logger, now func() time.Time) *Updater {
	return &Updater{db: db, source: source, logger: logger, now: now}
}

// Run asks for at most one district every interval until ctx ends.
func (u *Updater) Run(ctx context.Context, interval time.Duration) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		if err := u.updateNext(ctx); err != nil && ctx.Err() == nil {
			u.logger.Error("update weather", "err", err)
		}
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
		}
	}
}

func (u *Updater) updateNext(ctx context.Context) error {
	now := u.now()
	if now.Before(u.pausedUntil) {
		return nil
	}
	q := store.New(u.db)
	limits, err := loadLimits(ctx, q)
	if err != nil || !limits.Enabled {
		return err
	}
	district, err := q.NextWeatherDistrict(ctx, now)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil
	}
	if err != nil {
		return fmt.Errorf("find due district: %w", err)
	}

	forecast, err := u.source.Forecast(ctx, district.Latitude, district.Longitude, district.LastModified)
	if err != nil {
		if errors.Is(err, errRefused) {
			u.pausedUntil = now.Add(pauseAfterRefusal)
		}
		postponed := q.PostponeWeather(ctx, store.PostponeWeatherParams{DistrictID: district.ID, NextFetchAt: now.Add(retryAfter)})
		return errors.Join(err, postponed)
	}

	next := now.Add(minAge)
	if forecast.Expires.After(next) {
		next = forecast.Expires
	}
	next = next.Add(rand.N(maxJitter))
	if forecast.Unchanged {
		return q.KeepWeather(ctx, store.KeepWeatherParams{DistrictID: district.ID, FetchedAt: &now, NextFetchAt: next})
	}
	hours, err := json.Marshal(forecast.Hours[:min(len(forecast.Hours), keptHours)])
	if err != nil {
		return fmt.Errorf("write weather: %w", err)
	}
	return q.SaveWeather(ctx, store.SaveWeatherParams{
		DistrictID:   district.ID,
		Hours:        hours,
		LastModified: forecast.LastModified,
		FetchedAt:    &now,
		NextFetchAt:  next,
	})
}
