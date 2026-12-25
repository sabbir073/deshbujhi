package weather

import (
	"errors"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"
)

func TestFromSymbol(t *testing.T) {
	for code, want := range map[string]Sky{
		"clearsky_day":                     Clear,
		"fair_night":                       Clear,
		"partlycloudy_polartwilight":       PartlyCloudy,
		"cloudy":                           Cloudy,
		"fog":                              Fog,
		"lightrain":                        Drizzle,
		"lightrainshowers_day":             Drizzle,
		"rain":                             Rain,
		"rainshowers_night":                Rain,
		"heavyrainshowers_day":             HeavyRain,
		"heavyrainandthunder":              Thunderstorm,
		"lightssnowshowersandthunder_day":  Thunderstorm,
		"lightsnow":                        Snow,
		"heavysleetshowers_night":          Snow,
		"something they add in the future": Cloudy,
	} {
		if got := fromSymbol(code); got != want {
			t.Errorf("fromSymbol(%q) = %s, want %s", code, got, want)
		}
	}
}

func TestPicture(t *testing.T) {
	for name, tc := range map[string]struct {
		hour Hour
		want Sky
	}{
		"mild":             {Hour{Sky: PartlyCloudy, Temperature: 27, Wind: 3}, PartlyCloudy},
		"rain in a storm":  {Hour{Sky: Rain, Temperature: 25, Wind: 14}, StormWind},
		"rain on a breeze": {Hour{Sky: Rain, Temperature: 25, Wind: 11}, Rain},
		"dry wind":         {Hour{Sky: Clear, Temperature: 30, Wind: 10}, Windy},
		"heat":             {Hour{Sky: Clear, Temperature: 36, Wind: 2}, Heat},
		"hot rain":         {Hour{Sky: Drizzle, Temperature: 37, Wind: 2}, Drizzle},
		"snow in a storm":  {Hour{Sky: Snow, Temperature: -9, Wind: 15}, Snow},
		"cold fog":         {Hour{Sky: Fog, Temperature: 9.8, Wind: 1}, ColdWave},
	} {
		if got := defaultLimits.picture(tc.hour); got != tc.want {
			t.Errorf("%s: %s, want %s", name, got, tc.want)
		}
	}
}

func TestHourAt(t *testing.T) {
	noon := time.Date(2026, 12, 25, 12, 0, 0, 0, time.UTC)
	hours := []Hour{{At: noon, Temperature: 1}, {At: noon.Add(time.Hour), Temperature: 2}}
	if h := hourAt(hours, noon.Add(40*time.Minute)); h == nil || h.Temperature != 2 {
		t.Errorf("at 12:40 = %+v", h)
	}
	if h := hourAt(hours, noon.Add(4*time.Hour)); h != nil {
		t.Errorf("at 16:00 = %+v", h)
	}
}

func TestForecast(t *testing.T) {
	const modified = "Fri, 25 Dec 2026 06:00:00 GMT"
	status := http.StatusOK
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.UserAgent() != "TestApp/1.0 https://example.test" || r.URL.RawQuery != "lat=23.8103&lon=90.4125" {
			t.Errorf("asked as %q for %q", r.UserAgent(), r.URL.RawQuery)
		}
		w.Header().Set("Expires", "Fri, 25 Dec 2026 06:31:00 GMT")
		w.Header().Set("Last-Modified", modified)
		if r.Header.Get("If-Modified-Since") == modified {
			w.WriteHeader(http.StatusNotModified)
			return
		}
		w.WriteHeader(status)
		_, _ = w.Write([]byte(`{"properties": {"timeseries": [
			{"time": "2026-12-25T06:00:00Z", "data": {"instant": {"details": {"air_temperature": 16.4, "wind_speed": 1.2}},
				"next_1_hours": {"summary": {"symbol_code": "fog"}}, "next_6_hours": {"summary": {"symbol_code": "rain"}}}},
			{"time": "2026-12-25T07:00:00Z", "data": {"instant": {"details": {"air_temperature": 18, "wind_speed": 2}},
				"next_6_hours": {"summary": {"symbol_code": "clearsky_day"}}}},
			{"time": "2026-12-25T08:00:00Z", "data": {"instant": {"details": {"air_temperature": 18, "wind_speed": 2}}}}]}}`))
	}))
	defer srv.Close()
	source := NewMETNorway("TestApp/1.0 https://example.test")
	source.url = srv.URL

	got, err := source.Forecast(t.Context(), 23.81031, 90.41249, "")
	if err != nil {
		t.Fatal(err)
	}
	if len(got.Hours) != 2 || got.Hours[0].Sky != Fog || got.Hours[0].Temperature != 16.4 || got.Hours[1].Sky != Clear {
		t.Errorf("hours = %+v", got.Hours)
	}
	if got.LastModified != modified || got.Expires.Minute() != 31 {
		t.Errorf("forecast = %+v", got)
	}

	if got, err = source.Forecast(t.Context(), 23.8103, 90.4125, modified); err != nil || !got.Unchanged {
		t.Errorf("unchanged = %+v, %v", got, err)
	}
	status = http.StatusTooManyRequests
	if _, err = source.Forecast(t.Context(), 23.8103, 90.4125, ""); !errors.Is(err, errRefused) {
		t.Errorf("err = %v", err)
	}
}
