package weather

import (
	"context"
	"fmt"
	"log/slog"
	"math"
	"net/http"
	"net/http/httptest"
	"os"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/testdb"
)

func TestMain(m *testing.M) { os.Exit(testdb.Main(m)) }

func TestAreaAt(t *testing.T) {
	for _, c := range []struct {
		lat, lon         float64
		wantLat, wantLon float64
	}{
		{25.7617, -80.1918, 26, -80},
		{64.1466, -21.9426, 64, -22},
		{-33.8688, 151.2093, -34, 151},
		{51.5, 0.24, 51.5, 0},
		{90, 180, 90, 180},
		{-90, -180, -90, 180},
		{0.1, -179.9, 0, 180},
	} {
		area, ok := AreaAt(c.lat, c.lon)
		if lat, lon := area.position(); !ok || lat != c.wantLat || lon != c.wantLon {
			t.Errorf("AreaAt(%v, %v) = %v, %v, %v", c.lat, c.lon, lat, lon, ok)
		}
	}
	for _, c := range [][2]float64{{90.1, 0}, {-91, 0}, {0, 180.1}, {0, -181}, {math.NaN(), 0}, {0, math.Inf(1)}} {
		if _, ok := AreaAt(c[0], c[1]); ok {
			t.Errorf("AreaAt(%v) is a place", c)
		}
	}
}

// fakeService stands in for MET Norway and writes down what it was asked.
type fakeService struct {
	mu     sync.Mutex
	asked  []string
	status int
	// What the coming hour is like.
	symbol      string
	temperature float64
	at          time.Time
}

func (f *fakeService) ServeHTTP(w http.ResponseWriter, r *http.Request) {
	f.mu.Lock()
	defer f.mu.Unlock()
	f.asked = append(f.asked, r.URL.RawQuery)
	if f.status != http.StatusOK {
		w.WriteHeader(f.status)
		return
	}
	if r.Header.Get("If-Modified-Since") != "" {
		w.WriteHeader(http.StatusNotModified)
		return
	}
	w.Header().Set("Last-Modified", "Fri, 25 Dec 2026 06:00:00 GMT")
	_, _ = fmt.Fprintf(w, `{"properties": {"timeseries": [{"time": %q, "data": {"instant": {"details": {"air_temperature": %v, "wind_speed": 2}},
		"next_1_hours": {"summary": {"symbol_code": %q}}}}]}}`, f.at.Format(time.RFC3339), f.temperature, f.symbol)
}

type areaEnv struct {
	db      *pgxpool.Pool
	now     time.Time
	fake    *fakeService
	service *Service
	updater *Updater
}

func newAreaEnv(t *testing.T) *areaEnv {
	t.Helper()
	noon := time.Date(2026, 12, 25, 12, 0, 0, 0, time.UTC)
	env := &areaEnv{db: testdb.New(t), now: noon, fake: &fakeService{status: http.StatusOK, symbol: "clearsky_day", temperature: 5, at: noon}}
	srv := httptest.NewServer(env.fake)
	t.Cleanup(srv.Close)
	source := NewMETNorway("TestApp/1.0 https://example.test")
	source.url = srv.URL
	clock := func() time.Time { return env.now }
	env.service = NewService(env.db, clock)
	env.updater = NewUpdater(env.db, source, slog.New(slog.DiscardHandler), clock)
	return env
}

func (e *areaEnv) ask(t *testing.T, lat, lon float64) *Report {
	t.Helper()
	area, ok := AreaAt(lat, lon)
	if !ok {
		t.Fatalf("no area at %v, %v", lat, lon)
	}
	report, enabled, err := e.service.NowAt(t.Context(), area)
	if err != nil || !enabled {
		t.Fatalf("NowAt: enabled = %v, err = %v", enabled, err)
	}
	return report
}

func (e *areaEnv) update(t *testing.T) {
	t.Helper()
	if err := e.updater.updateNextArea(t.Context()); err != nil {
		t.Fatal(err)
	}
}

func (e *areaEnv) count(t *testing.T, query string, args ...any) (n int) {
	t.Helper()
	if err := e.db.QueryRow(t.Context(), query, args...).Scan(&n); err != nil {
		t.Fatal(err)
	}
	return n
}

func TestAreaIsFetchedOnceAskedFor(t *testing.T) {
	env := newAreaEnv(t)
	env.update(t)
	if len(env.fake.asked) != 0 {
		t.Fatalf("asked for %q before any player did", env.fake.asked)
	}

	if report := env.ask(t, 64.1466, -21.9426); report != nil {
		t.Errorf("a new area has weather: %+v", report)
	}
	if len(env.fake.asked) != 0 {
		t.Error("the request itself asked the weather service")
	}
	env.update(t)
	if len(env.fake.asked) != 1 || env.fake.asked[0] != "lat=64.0000&lon=-22.0000" {
		t.Fatalf("asked = %q", env.fake.asked)
	}
	// 5 degrees is a cold wave in Bangladesh and an ordinary day abroad.
	if report := env.ask(t, 63.9, -22.1); report == nil || report.Sky != Clear || report.Temperature != 5 {
		t.Errorf("report = %+v", report)
	}

	env.update(t)
	if len(env.fake.asked) != 1 {
		t.Error("asked again although nothing is due")
	}
	env.now = env.now.Add(minAge + maxJitter)
	env.update(t)
	if len(env.fake.asked) != 2 || env.count(t, "SELECT count(*) FROM weather_areas WHERE fetched_at = $1", env.now) != 1 {
		t.Error("the forecast that still holds was not confirmed")
	}
}

func TestSnowAndFrostAbroad(t *testing.T) {
	env := newAreaEnv(t)
	env.fake.symbol, env.fake.temperature = "lightsnow", -8
	env.ask(t, 60, 10.5)
	env.update(t)
	if report := env.ask(t, 60, 10.5); report == nil || report.Sky != Snow {
		t.Errorf("snow = %+v", report)
	}
	env.fake.symbol = "cloudy"
	env.ask(t, 61, 10.5)
	env.update(t)
	if report := env.ask(t, 61, 10.5); report == nil || report.Sky != ColdWave {
		t.Errorf("frost = %+v", report)
	}
}

func TestNewAreasGoFirstAndOldOnesRest(t *testing.T) {
	env := newAreaEnv(t)
	insert := func(lat int, fetched *time.Time, due, asked time.Time) {
		t.Helper()
		_, err := env.db.Exec(t.Context(),
			"INSERT INTO weather_areas (lat_half, lon_half, fetched_at, next_fetch_at, last_asked_at) VALUES ($1, 0, $2, $3, $4)", lat, fetched, due, asked)
		if err != nil {
			t.Fatal(err)
		}
	}
	before := env.now.Add(-9 * time.Hour)
	insert(2, &before, env.now.Add(-2*time.Hour), env.now)
	insert(4, &before, env.now.Add(-5*time.Hour), env.now)
	insert(6, nil, env.now, env.now)
	insert(8, nil, before, env.now.Add(-askedWithin-time.Minute)) // Nobody asked today.
	for range 5 {
		env.update(t)
	}
	want := "lat=3.0000&lon=0.0000 lat=2.0000&lon=0.0000 lat=1.0000&lon=0.0000"
	if got := strings.Join(env.fake.asked, " "); got != want {
		t.Errorf("asked = %s, want %s", got, want)
	}
}

func TestForgottenAreasAreRemoved(t *testing.T) {
	env := newAreaEnv(t)
	env.ask(t, 10, 10)
	env.ask(t, 20, 20)
	asked := func(lat int) int {
		return env.count(t, "SELECT count(*) FROM weather_areas WHERE lat_half = $1 AND last_asked_at = $2", lat, env.now)
	}
	env.now = env.now.Add(askedEvery - time.Minute)
	env.ask(t, 10, 10)
	if asked(20) != 0 {
		t.Error("written again within the hour")
	}
	env.now = env.now.Add(time.Minute)
	env.ask(t, 10, 10)
	if asked(20) != 1 {
		t.Error("not written after an hour")
	}

	// The second area was last asked for an hour before the first.
	env.now = env.now.Add(forgottenAfter - time.Minute)
	// A pause does not keep them longer.
	env.updater.pausedUntil = env.now.Add(time.Hour)
	env.update(t)
	if env.count(t, "SELECT count(*) FROM weather_areas") != 1 || env.count(t, "SELECT count(*) FROM weather_areas WHERE lat_half = 20") != 1 {
		t.Error("the area nobody asked for is still there, or the other one is gone")
	}
}

func TestNoMoreAreasThanTheCap(t *testing.T) {
	env := newAreaEnv(t)
	_, err := env.db.Exec(t.Context(), `
		INSERT INTO weather_areas (lat_half, lon_half, next_fetch_at, last_asked_at)
		SELECT n / 700, n % 700 - 350, $1, $1 FROM generate_series(0, $2::int - 2) n`, env.now, maxAreas)
	if err != nil {
		t.Fatal(err)
	}
	for _, lat := range []float64{-40, -50, -60} {
		if report := env.ask(t, lat, 0); report != nil {
			t.Errorf("report = %+v", report)
		}
	}
	if n := env.count(t, "SELECT count(*) FROM weather_areas"); n != maxAreas {
		t.Errorf("%d areas", n)
	}
	if env.count(t, "SELECT count(*) FROM weather_areas WHERE lat_half = -80") != 1 {
		t.Error("the last free place was not used")
	}
}

func TestARefusalPausesBothLoops(t *testing.T) {
	env := newAreaEnv(t)
	env.fake.status = http.StatusTooManyRequests
	env.ask(t, 10, 10)
	env.ask(t, 20, 20)

	// Both loops start at the same moment; whoever is second must find the pause.
	var both sync.WaitGroup
	for _, step := range []func(context.Context) error{env.updater.updateNextArea, env.updater.updateNextDistrict} {
		both.Go(func() { _ = step(t.Context()) })
	}
	both.Wait()
	if len(env.fake.asked) != 1 {
		t.Fatalf("asked %d times", len(env.fake.asked))
	}
	env.fake.status = http.StatusOK
	env.now = env.now.Add(pauseAfterRefusal - time.Minute)
	env.update(t)
	if err := env.updater.updateNextDistrict(t.Context()); err != nil || len(env.fake.asked) != 1 {
		t.Errorf("asked %d times during the pause, err = %v", len(env.fake.asked), err)
	}
	env.now = env.now.Add(time.Minute)
	env.update(t)
	if err := env.updater.updateNextDistrict(t.Context()); err != nil || len(env.fake.asked) != 3 {
		t.Errorf("asked %d times after the pause, err = %v", len(env.fake.asked), err)
	}
}

func TestAnErrorIsTriedLaterAndHidesThePlace(t *testing.T) {
	env := newAreaEnv(t)
	env.updater.source.url = "http://127.0.0.1:1" // Nothing listens there.
	env.ask(t, 64, -22)
	err := env.updater.updateNextArea(t.Context())
	if err == nil || strings.Contains(err.Error(), "64") || strings.Contains(err.Error(), "lat") {
		t.Errorf("err = %v", err)
	}
	if env.count(t, "SELECT count(*) FROM weather_areas WHERE next_fetch_at = $1", env.now.Add(retryAfter)) != 1 {
		t.Error("the area is not put off")
	}
}
