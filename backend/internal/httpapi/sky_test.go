package httpapi

import (
	"fmt"
	"net/http"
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
