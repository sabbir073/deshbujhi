package adminapi

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// Keys of the app_config rows. The player API reads the first two for /v1/app/status.
const (
	configMinAppVersion = "min_app_version"
	configMaintenance   = "maintenance"
	configVersions      = "versions"
	configGame          = "game"
	configFeatures      = "features"
	configLinks         = "links"
	configMap           = "map"
	configSky           = "sky"

	maintenanceMessageMax = 300
	linkMax               = 200
	versionNameMax        = 20
)

// storedMaintenance is the shape of the maintenance row the player API reads:
// a message that is not set is null there.
type storedMaintenance struct {
	Enabled   bool    `json:"enabled"`
	MessageBn *string `json:"message_bn"`
	MessageEn *string `json:"message_en"`
}

// storedVersions is the versions row. The minimum version has a row of its own.
type storedVersions struct {
	LatestName  string `json:"latest_name"`
	LatestCode  int    `json:"latest_code"`
	SuggestCode int    `json:"suggest_code"`
}

// defaultSettings is what a fresh installation runs with.
func defaultSettings() AppSettings {
	return AppSettings{
		Versions: VersionSettings{LatestName: "1.0.0", LatestCode: 1, MinCode: 1, SuggestCode: 1},
		Game: GameSettings{
			ReminderHour:       20,
			StreakWarningHour:  22,
			FreeShieldsPerWeek: 1,
			ReportRewardCoins:  20,
		},
		Features: FeatureSettings{
			Duels:         true,
			Classroom:     true,
			DistrictBoard: true,
			DailyPercent:  true,
			ReviewPrompt:  true,
			English:       true,
		},
		Map: MapSettings{PerMillion: 5000, Least: 5000, Step: 4},
		Sky: SkySettings{Enabled: true, StormWind: 14, Windy: 10, Heat: 36, Cold: 10},
	}
}

// loadSettings reads the settings rows over the defaults, so a missing or broken row
// never breaks the screen.
func loadSettings(ctx context.Context, q *store.Queries) (AppSettings, error) {
	rows, err := q.ListAppConfig(ctx)
	if err != nil {
		return AppSettings{}, err
	}
	settings := defaultSettings()
	for _, row := range rows {
		switch row.Key {
		case configMinAppVersion:
			var minCode int
			if json.Unmarshal(row.Value, &minCode) == nil && minCode > 0 {
				settings.Versions.MinCode = minCode
			}
		case configVersions:
			var v storedVersions
			if json.Unmarshal(row.Value, &v) == nil && v.LatestCode > 0 && v.SuggestCode > 0 {
				settings.Versions.LatestName = v.LatestName
				settings.Versions.LatestCode = v.LatestCode
				settings.Versions.SuggestCode = v.SuggestCode
			}
		case configMaintenance:
			var m storedMaintenance
			if json.Unmarshal(row.Value, &m) == nil {
				settings.Maintenance.Enabled = m.Enabled
				if m.MessageBn != nil {
					settings.Maintenance.MessageBn = *m.MessageBn
				}
				if m.MessageEn != nil {
					settings.Maintenance.MessageEn = *m.MessageEn
				}
			}
		case configGame:
			var g GameSettings
			if json.Unmarshal(row.Value, &g) == nil {
				settings.Game = g
			}
		case configFeatures:
			var f FeatureSettings
			if json.Unmarshal(row.Value, &f) == nil {
				settings.Features = f
			}
		case configLinks:
			var l LinkSettings
			if json.Unmarshal(row.Value, &l) == nil {
				settings.Links = l
			}
		case configMap:
			var m MapSettings
			if json.Unmarshal(row.Value, &m) == nil {
				settings.Map = m
			}
		case configSky:
			var sky SkySettings
			if json.Unmarshal(row.Value, &sky) == nil {
				settings.Sky = sky
			}
		}
	}
	return settings, nil
}

func (s *Server) AdminGetSettings(w http.ResponseWriter, r *http.Request) {
	settings, err := loadSettings(r.Context(), store.New(s.db))
	if err != nil {
		s.internalError(w, r, "load settings", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, settings)
}

func (s *Server) AdminSaveSettings(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, TeamSettings)
	if !ok {
		return
	}
	var req AppSettings
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	reason := ""
	if req.Reason != nil {
		reason = *req.Reason
	}
	reason, ok = cleanReason(w, reason)
	if !ok {
		return
	}
	req.Reason = nil
	trimSettings(&req)
	if field := invalidSetting(req); field != "" {
		httpx.WriteProblem(w, http.StatusUnprocessableEntity, "invalid_settings", field)
		return
	}

	rows := map[string]any{
		configMinAppVersion: req.Versions.MinCode,
		configVersions: storedVersions{
			LatestName:  req.Versions.LatestName,
			LatestCode:  req.Versions.LatestCode,
			SuggestCode: req.Versions.SuggestCode,
		},
		configMaintenance: storedMaintenance{
			Enabled:   req.Maintenance.Enabled,
			MessageBn: nilIfEmpty(req.Maintenance.MessageBn),
			MessageEn: nilIfEmpty(req.Maintenance.MessageEn),
		},
		configGame:     req.Game,
		configFeatures: req.Features,
		configLinks:    req.Links,
		configMap:      req.Map,
		configSky:      req.Sky,
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		before, err := loadSettings(r.Context(), q)
		if err != nil {
			return err
		}
		now := s.now()
		for key, value := range rows {
			raw, err := json.Marshal(value)
			if err != nil {
				return err
			}
			err = q.UpsertAppConfig(r.Context(), store.UpsertAppConfigParams{Key: key, Value: raw, UpdatedAt: now, UpdatedBy: &current.member.ID})
			if err != nil {
				return err
			}
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "settings.save",
			summary:    settingsSummary(before, req),
			reason:     reason,
			targetType: "settings",
		})
	})
	if s.refused(w, r, "save settings", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, req)
}

func trimSettings(s *AppSettings) {
	s.Versions.LatestName = strings.TrimSpace(s.Versions.LatestName)
	s.Maintenance.MessageBn = strings.TrimSpace(s.Maintenance.MessageBn)
	s.Maintenance.MessageEn = strings.TrimSpace(s.Maintenance.MessageEn)
	s.Links.PrivacyUrl = strings.TrimSpace(s.Links.PrivacyUrl)
	s.Links.DeleteUrl = strings.TrimSpace(s.Links.DeleteUrl)
	s.Links.SupportEmail = strings.TrimSpace(s.Links.SupportEmail)
}

// invalidSetting names the first setting that cannot be saved, or "" when all are fine.
func invalidSetting(s AppSettings) string {
	v, g := s.Versions, s.Game
	switch {
	case v.LatestName == "" || len(v.LatestName) > versionNameMax:
		return "versions.latest_name"
	case v.LatestCode < 1:
		return "versions.latest_code"
	// Nobody can be asked for a version that does not exist yet.
	case v.SuggestCode < 1 || v.SuggestCode > v.LatestCode:
		return "versions.suggest_code"
	case v.MinCode < 1 || v.MinCode > v.SuggestCode:
		return "versions.min_code"
	case len([]rune(s.Maintenance.MessageBn)) > maintenanceMessageMax:
		return "maintenance.message_bn"
	case len([]rune(s.Maintenance.MessageEn)) > maintenanceMessageMax:
		return "maintenance.message_en"
	case g.ReminderHour < 0 || g.ReminderHour > 23:
		return "game.reminder_hour"
	case g.StreakWarningHour < 0 || g.StreakWarningHour > 23:
		return "game.streak_warning_hour"
	case g.FreeShieldsPerWeek < 0 || g.FreeShieldsPerWeek > 7:
		return "game.free_shields_per_week"
	case g.ReportRewardCoins < 0 || g.ReportRewardCoins > 1000:
		return "game.report_reward_coins"
	case s.Map.PerMillion < 1 || s.Map.PerMillion > 1_000_000:
		return "map.per_million"
	case s.Map.Least < 1 || s.Map.Least > 1_000_000:
		return "map.least"
	case s.Map.Step < 2 || s.Map.Step > 10:
		return "map.step"
	case s.Sky.StormWind < 1 || s.Sky.StormWind > 60:
		return "sky.storm_wind"
	case s.Sky.Windy < 1 || s.Sky.Windy > 60:
		return "sky.windy"
	case s.Sky.Heat < 20 || s.Sky.Heat > 60:
		return "sky.heat"
	case s.Sky.Cold < -10 || s.Sky.Cold > 25 || s.Sky.Cold >= s.Sky.Heat:
		return "sky.cold"
	case !validLink(s.Links.PrivacyUrl):
		return "links.privacy_url"
	case !validLink(s.Links.DeleteUrl):
		return "links.delete_url"
	case s.Links.SupportEmail != "" && !validEmail(s.Links.SupportEmail):
		return "links.support_email"
	}
	return ""
}

// A link may be empty until the website exists; otherwise it must be an https address.
func validLink(link string) bool {
	return link == "" || (strings.HasPrefix(link, "https://") && len(link) <= linkMax && !strings.ContainsAny(link, " \t\n"))
}

// settingsSummary names what a save changed, for the audit log.
func settingsSummary(before, after AppSettings) string {
	var parts []string
	if before.Versions != after.Versions {
		parts = append(parts, "app versions")
	}
	if before.Maintenance.Enabled != after.Maintenance.Enabled {
		if after.Maintenance.Enabled {
			parts = append(parts, "maintenance mode on")
		} else {
			parts = append(parts, "maintenance mode off")
		}
	} else if before.Maintenance != after.Maintenance {
		parts = append(parts, "maintenance message")
	}
	if before.Game != after.Game {
		parts = append(parts, "game numbers")
	}
	if before.Features != after.Features {
		parts = append(parts, "features")
	}
	if before.Map != after.Map {
		parts = append(parts, "map of light")
	}
	if before.Sky != after.Sky {
		parts = append(parts, "live sky")
	}
	if before.Links != after.Links {
		parts = append(parts, "links")
	}
	if len(parts) == 0 {
		return "Saved app settings without changes"
	}
	return "Changed app settings: " + strings.Join(parts, ", ")
}

func nilIfEmpty(text string) *string {
	if text == "" {
		return nil
	}
	return &text
}
