package httpapi

import (
	"bytes"
	"fmt"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

func TestSky(t *testing.T) {
	const dhaka = 14
	env := newTestEnv(t)
	token := env.signInGuest(t).Tokens.AccessToken
	sky := func(t *testing.T) Sky {
		t.Helper()
		res := env.do(t, http.MethodGet, fmt.Sprintf("/v1/sky?district_id=%d", dhaka), nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var out Sky
		res.decode(t, &out)
		return out
	}

	if got := sky(t); !got.Enabled || got.Weather != nil {
		t.Errorf("before the first forecast = %+v", got)
	}

	now := time.Now().UTC()
	hours := fmt.Sprintf(`[{"at": %q, "sky": "clear", "temperature": 36.6, "wind": 2}]`, now.Format(time.RFC3339))
	_, err := env.db.Exec(t.Context(),
		"INSERT INTO district_weather (district_id, hours, fetched_at, next_fetch_at) VALUES ($1, $2, $3, $3)", dhaka, hours, now)
	if err != nil {
		t.Fatal(err)
	}
	if got := sky(t); got.Weather == nil || got.Weather.Kind != "heat" || got.Weather.Temperature != 37 {
		t.Errorf("weather = %+v", got.Weather)
	}

	if _, err := env.db.Exec(t.Context(), "UPDATE district_weather SET fetched_at = now() - interval '13 hours'"); err != nil {
		t.Fatal(err)
	}
	if got := sky(t); got.Weather != nil {
		t.Errorf("old weather = %+v", got.Weather)
	}

	if _, err := env.db.Exec(t.Context(), `INSERT INTO app_config (key, value) VALUES ('sky', '{"enabled": false}')`); err != nil {
		t.Fatal(err)
	}
	if got := sky(t); got.Enabled {
		t.Error("the sky is still on")
	}

	res := env.do(t, http.MethodGet, "/v1/sky?district_id=65", nil, bearer(token))
	if res.status != http.StatusNotFound {
		t.Errorf("unknown district: status = %d", res.status)
	}
}

func TestSkyAbroad(t *testing.T) {
	env := newTestEnv(t)
	token := env.signInGuest(t).Tokens.AccessToken
	ask := func(t *testing.T, query string) response {
		t.Helper()
		env.clock.Advance(limitWindow)
		return env.do(t, http.MethodGet, "/v1/sky"+query, nil, bearer(token))
	}

	for _, query := range []string{
		"", "?lat=64", "?lon=-22", "?district_id=14&lat=64&lon=-22", "?district_id=14&lat=64", "?lat=90.5&lon=0", "?lat=0&lon=-180.5", "?lat=NaN&lon=0",
	} {
		if res := ask(t, query); res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "invalid_place" {
			t.Errorf("%q: status = %d, body = %s", query, res.status, res.body)
		}
	}
	if res := env.do(t, http.MethodGet, "/v1/sky?lat=64&lon=-22", nil, nil); res.status != http.StatusUnauthorized {
		t.Errorf("without a player: status = %d", res.status)
	}

	var sky Sky
	res := ask(t, "?lat=64.1466&lon=-21.9426")
	if res.status != http.StatusOK {
		t.Fatalf("status = %d, body = %s", res.status, res.body)
	}
	res.decode(t, &sky)
	if !sky.Enabled || sky.Weather != nil {
		t.Errorf("a new area = %+v", sky)
	}

	now := time.Now().UTC()
	hours := fmt.Sprintf(`[{"at": %q, "sky": "snow", "temperature": -3.2, "wind": 12}]`, now.Format(time.RFC3339))
	tag, err := env.db.Exec(t.Context(),
		"UPDATE weather_areas SET hours = $1, fetched_at = $2 WHERE lat_half = 128 AND lon_half = -44", hours, now)
	if err != nil || tag.RowsAffected() != 1 {
		t.Fatalf("the area is not kept in half degrees: %v, %v", tag, err)
	}
	ask(t, "?lat=64&lon=-22").decode(t, &sky)
	if sky.Weather == nil || sky.Weather.Kind != "snow" || sky.Weather.Temperature != -3 {
		t.Errorf("weather = %+v", sky.Weather)
	}

	env.clock.Advance(limitWindow)
	for range skyPerPlayer {
		env.do(t, http.MethodGet, "/v1/sky?lat=64&lon=-22", nil, bearer(token))
	}
	if res := env.do(t, http.MethodGet, "/v1/sky?lat=10&lon=10", nil, bearer(token)); res.status != http.StatusTooManyRequests {
		t.Errorf("one request too many: status = %d", res.status)
	}
}

func TestAccessLogLeavesOutThePosition(t *testing.T) {
	var out bytes.Buffer
	handler := accessLog(slog.New(slog.NewJSONHandler(&out, nil)))(http.NotFoundHandler())
	handler.ServeHTTP(httptest.NewRecorder(), httptest.NewRequest(http.MethodGet, "/v1/sky?lat=64.5&lon=-21.5", nil))
	if line := out.String(); !strings.Contains(line, "/v1/sky") || strings.Contains(line, "64.5") || strings.Contains(line, "21.5") {
		t.Errorf("log = %s", line)
	}
}
