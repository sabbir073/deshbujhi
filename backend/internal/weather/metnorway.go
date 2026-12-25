package weather

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"time"
)

const (
	forecastURL = "https://api.met.no/weatherapi/locationforecast/2.0/compact"
	httpTimeout = 20 * time.Second
	maxBody     = 2 << 20
)

// errRefused means the service wants us to slow down or does not accept us.
var errRefused = errors.New("the weather service refused")

// METNorway asks the Locationforecast service of the Norwegian Meteorological Institute.
type METNorway struct {
	client    *http.Client
	userAgent string
	url       string
}

// NewMETNorway needs a userAgent that names the app and a public website with its contact:
// the service turns everyone else away.
func NewMETNorway(userAgent string) *METNorway {
	return &METNorway{client: &http.Client{Timeout: httpTimeout}, userAgent: userAgent, url: forecastURL}
}

// Forecast is an answer of the service.
type Forecast struct {
	// Unchanged means the forecast we already have still holds. Hours is then empty.
	Unchanged    bool
	Hours        []Hour
	LastModified string
	Expires      time.Time
}

type forecastBody struct {
	Properties struct {
		Timeseries []struct {
			Time time.Time `json:"time"`
			Data struct {
				Instant struct {
					Details struct {
						Temperature *float64 `json:"air_temperature"`
						Wind        *float64 `json:"wind_speed"`
					} `json:"details"`
				} `json:"instant"`
				Next1Hours *period `json:"next_1_hours"`
				Next6Hours *period `json:"next_6_hours"`
			} `json:"data"`
		} `json:"timeseries"`
	} `json:"properties"`
}

type period struct {
	Summary struct {
		SymbolCode string `json:"symbol_code"`
	} `json:"summary"`
}

// Forecast loads the coming hours at a place. lastModified is what the previous answer said, or "".
func (m *METNorway) Forecast(ctx context.Context, latitude, longitude float64, lastModified string) (Forecast, error) {
	// More than four decimals are refused.
	address := fmt.Sprintf("%s?lat=%.4f&lon=%.4f", m.url, latitude, longitude)
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, address, nil)
	if err != nil {
		return Forecast{}, err
	}
	req.Header.Set("User-Agent", m.userAgent)
	if lastModified != "" {
		req.Header.Set("If-Modified-Since", lastModified)
	}
	res, err := m.client.Do(req)
	if err != nil {
		// The error of the client names the address with the position, which must not reach the logs.
		var failed *url.Error
		if errors.As(err, &failed) {
			err = failed.Err
		}
		return Forecast{}, fmt.Errorf("ask for weather: %w", err)
	}
	defer res.Body.Close()

	// Without a readable Expires the caller's own waiting time counts.
	expires, _ := http.ParseTime(res.Header.Get("Expires"))
	switch res.StatusCode {
	case http.StatusNotModified:
		return Forecast{Unchanged: true, Expires: expires}, nil
	case http.StatusOK, http.StatusNonAuthoritativeInfo: // 203: this version of the service ends soon.
	case http.StatusForbidden, http.StatusTooManyRequests:
		return Forecast{}, fmt.Errorf("%w: status %d", errRefused, res.StatusCode)
	default:
		return Forecast{}, fmt.Errorf("ask for weather: status %d", res.StatusCode)
	}

	var body forecastBody
	if err := json.NewDecoder(io.LimitReader(res.Body, maxBody)).Decode(&body); err != nil {
		return Forecast{}, fmt.Errorf("read weather: %w", err)
	}
	out := Forecast{LastModified: res.Header.Get("Last-Modified"), Expires: expires}
	for _, step := range body.Properties.Timeseries {
		details := step.Data.Instant.Details
		ahead := step.Data.Next1Hours
		if ahead == nil {
			ahead = step.Data.Next6Hours
		}
		if details.Temperature == nil || details.Wind == nil || ahead == nil {
			continue
		}
		out.Hours = append(out.Hours, Hour{
			At:          step.Time,
			Sky:         fromSymbol(ahead.Summary.SymbolCode),
			Temperature: *details.Temperature,
			Wind:        *details.Wind,
		})
	}
	if len(out.Hours) == 0 {
		return Forecast{}, errors.New("read weather: the forecast is empty")
	}
	return out, nil
}
