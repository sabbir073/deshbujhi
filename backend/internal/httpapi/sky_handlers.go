package httpapi

import (
	"errors"
	"math"
	"net/http"

	"github.com/sabbir073/deshbujhi/backend/internal/weather"
)

func (s *Server) GetSky(w http.ResponseWriter, r *http.Request, params GetSkyParams) {
	var report *weather.Report
	var enabled bool
	var err error
	switch hasPosition := params.Lat != nil && params.Lon != nil; {
	case params.DistrictId != nil && params.Lat == nil && params.Lon == nil:
		if *params.DistrictId < 1 || *params.DistrictId > math.MaxInt16 {
			writeProblem(w, http.StatusNotFound, "district_not_found", "")
			return
		}
		report, enabled, err = s.weather.Now(r.Context(), int16(*params.DistrictId))
	case params.DistrictId == nil && hasPosition:
		area, ok := weather.AreaAt(*params.Lat, *params.Lon)
		if !ok {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_place", "")
			return
		}
		report, enabled, err = s.weather.NowAt(r.Context(), area)
	default:
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_place", "")
		return
	}
	if errors.Is(err, weather.ErrDistrictNotFound) {
		writeProblem(w, http.StatusNotFound, "district_not_found", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load sky", err)
		return
	}
	out := Sky{Enabled: enabled}
	if report != nil {
		out.Weather = &Weather{
			Kind:        WeatherKind(report.Sky),
			Temperature: int(math.Round(report.Temperature)),
			FetchedAt:   report.FetchedAt,
		}
	}
	writeJSON(w, http.StatusOK, out)
}
