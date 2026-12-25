package weather

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"math/rand/v2"
	"sync"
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
	// A place that gave an error waits this long.
	retryAfter = 30 * time.Minute
	// After an error the next place waits this long.
	waitAfterError = 30 * time.Second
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
	report, err = reportAt(row.Hours, row.FetchedAt, limits, s.now())
	return report, true, err
}

// reportAt reads the weather now from a saved forecast. It gives nil when the forecast is
// missing or too old.
func reportAt(saved []byte, fetchedAt *time.Time, limits Limits, now time.Time) (*Report, error) {
	if fetchedAt == nil || now.Sub(*fetchedAt) > maxAge {
		return nil, nil
	}
	var hours []Hour
	if err := json.Unmarshal(saved, &hours); err != nil {
		return nil, fmt.Errorf("read saved weather: %w", err)
	}
	hour := hourAt(hours, now)
	if hour == nil {
		return nil, nil
	}
	return &Report{Sky: limits.picture(*hour), Temperature: hour.Temperature, FetchedAt: *fetchedAt}, nil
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

// Updater keeps the forecasts fresh, one place at a time. Run looks after the districts and
// RunAreas after the places abroad; both may run at the same time.
type Updater struct {
	db     *pgxpool.Pool
	source *METNorway
	logger *slog.Logger
	now    func() time.Time

	// asking is held during a request, so that after a refusal the other loop cannot slip in
	// one more. It also guards pausedUntil.
	asking      sync.Mutex
	pausedUntil time.Time
	// forgotAt belongs to RunAreas alone.
	forgotAt time.Time
}

func NewUpdater(db *pgxpool.Pool, source *METNorway, logger *slog.Logger, now func() time.Time) *Updater {
	return &Updater{db: db, source: source, logger: logger, now: now}
}

// Run keeps the districts fresh until ctx ends, with at least interval between two requests.
func (u *Updater) Run(ctx context.Context, interval time.Duration) {
	u.repeat(ctx, interval, u.updateNextDistrict)
}

// repeat runs step until ctx ends. It waits after each step, and longer after an error, so a
// service that is down is not asked every second.
func (u *Updater) repeat(ctx context.Context, interval time.Duration, step func(context.Context) error) {
	for {
		wait := interval
		if err := step(ctx); err != nil && ctx.Err() == nil {
			u.logger.Error("update weather", "err", err)
			wait = max(interval, waitAfterError)
		}
		select {
		case <-ctx.Done():
			return
		case <-time.After(wait):
		}
	}
}

func (u *Updater) updateNextDistrict(ctx context.Context) error {
	now := u.now()
	if u.paused(now) {
		return nil
	}
	q := store.New(u.db)
	district, err := q.NextWeatherDistrict(ctx, now)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil
	}
	if err != nil {
		return fmt.Errorf("find due district: %w", err)
	}
	return u.update(ctx, q, duePlace{
		latitude: district.Latitude, longitude: district.Longitude, lastModified: district.LastModified,
		save: func(hours []byte, lastModified string, next time.Time) error {
			return q.SaveWeather(ctx, store.SaveWeatherParams{
				DistrictID: district.ID, Hours: hours, LastModified: lastModified, FetchedAt: &now, NextFetchAt: next,
			})
		},
		keep: func(next time.Time) error {
			return q.KeepWeather(ctx, store.KeepWeatherParams{DistrictID: district.ID, FetchedAt: &now, NextFetchAt: next})
		},
		postpone: func(next time.Time) error {
			return q.PostponeWeather(ctx, store.PostponeWeatherParams{DistrictID: district.ID, NextFetchAt: next})
		},
	})
}

// duePlace is a district or an area whose forecast is due, with how its row is written.
type duePlace struct {
	latitude, longitude float64
	lastModified        string

	save func(hours []byte, lastModified string, next time.Time) error
	// keep is for a forecast that still holds, postpone for an error.
	keep, postpone func(next time.Time) error
}

func (u *Updater) update(ctx context.Context, q *store.Queries, place duePlace) error {
	limits, err := loadLimits(ctx, q)
	if err != nil || !limits.Enabled {
		return err
	}
	now := u.now()
	forecast, err := u.ask(ctx, place, now)
	if errors.Is(err, errPaused) {
		return nil
	}
	if err != nil {
		return errors.Join(err, place.postpone(now.Add(retryAfter)))
	}

	next := now.Add(minAge)
	if forecast.Expires.After(next) {
		next = forecast.Expires
	}
	next = next.Add(rand.N(maxJitter))
	if forecast.Unchanged {
		return place.keep(next)
	}
	hours, err := json.Marshal(forecast.Hours[:min(len(forecast.Hours), keptHours)])
	if err != nil {
		return fmt.Errorf("write weather: %w", err)
	}
	return place.save(hours, forecast.LastModified, next)
}

// errPaused means the service refused us a short while ago, so it was not asked.
var errPaused = errors.New("the weather service is left alone")

// ask loads one forecast. The loops take turns here, and a refusal stops them both.
func (u *Updater) ask(ctx context.Context, place duePlace, now time.Time) (Forecast, error) {
	u.asking.Lock()
	defer u.asking.Unlock()
	if now.Before(u.pausedUntil) {
		return Forecast{}, errPaused
	}
	forecast, err := u.source.Forecast(ctx, place.latitude, place.longitude, place.lastModified)
	if errors.Is(err, errRefused) {
		u.pausedUntil = now.Add(pauseAfterRefusal)
	}
	return forecast, err
}

func (u *Updater) paused(now time.Time) bool {
	u.asking.Lock()
	defer u.asking.Unlock()
	return now.Before(u.pausedUntil)
}
