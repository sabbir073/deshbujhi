// Package weather keeps the weather for the living sky of the app: of the 64 districts, and
// of the rough areas abroad that players ask for.
//
// The forecasts come from the Norwegian Meteorological Institute (MET Norway), which wants
// apps to ask through one server that caches: https://api.met.no/doc/TermsOfService
package weather

import (
	"strings"
	"time"
)

// Sky is a kind of weather the app can draw.
type Sky string

const (
	Clear        Sky = "clear"
	PartlyCloudy Sky = "partly_cloudy"
	Cloudy       Sky = "cloudy"
	Fog          Sky = "fog"
	Drizzle      Sky = "drizzle"
	Rain         Sky = "rain"
	HeavyRain    Sky = "heavy_rain"
	Thunderstorm Sky = "thunderstorm"
	StormWind    Sky = "storm_wind"
	Windy        Sky = "windy"
	Heat         Sky = "heat"
	ColdWave     Sky = "cold_wave"
	Snow         Sky = "snow"
)

// Hour is the forecast of one hour.
type Hour struct {
	At          time.Time `json:"at"`
	Sky         Sky       `json:"sky"`
	Temperature float64   `json:"temperature"`
	Wind        float64   `json:"wind"`
}

// Limits say from where wind and temperature change the picture. The team sets them.
type Limits struct {
	Enabled   bool    `json:"enabled"`
	StormWind float64 `json:"storm_wind"`
	Windy     float64 `json:"windy"`
	Heat      float64 `json:"heat"`
	Cold      float64 `json:"cold"`
}

var defaultLimits = Limits{Enabled: true, StormWind: 14, Windy: 10, Heat: 36, Cold: 10}

// picture is the most severe weather of the hour.
func (l Limits) picture(h Hour) Sky {
	switch h.Sky {
	case Drizzle, Rain, HeavyRain, Thunderstorm:
		if h.Wind >= l.StormWind {
			return StormWind
		}
		return h.Sky
	case Snow:
		// Snow is cold and often windy anyway, so it is what the player should see.
		return Snow
	}
	switch {
	case h.Wind >= l.Windy:
		return Windy
	case h.Temperature >= l.Heat:
		return Heat
	case h.Temperature <= l.Cold:
		return ColdWave
	}
	return h.Sky
}

// fromSymbol reads a symbol code of MET Norway, such as "lightrainshowersandthunder_night".
func fromSymbol(code string) Sky {
	base, _, _ := strings.Cut(code, "_")
	switch {
	case strings.Contains(base, "thunder"):
		return Thunderstorm
	case strings.Contains(base, "snow"), strings.Contains(base, "sleet"):
		return Snow
	case strings.HasPrefix(base, "heavyrain"):
		return HeavyRain
	case strings.HasPrefix(base, "lightrain"):
		return Drizzle
	case strings.HasPrefix(base, "rain"):
		return Rain
	case base == "fog":
		return Fog
	case base == "partlycloudy":
		return PartlyCloudy
	case base == "clearsky", base == "fair":
		return Clear
	}
	return Cloudy
}
