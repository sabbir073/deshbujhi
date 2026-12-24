package httpapi

import (
	"encoding/json"
	"errors"
	"net/http"
	"strconv"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// Keys of the app_config rows the admin panel changes.
const (
	configMinAppVersion = "min_app_version"
	configMaintenance   = "maintenance"
	configSplash        = "splash"

	// mediaPath is where uploaded pictures are served.
	mediaPath = "/v1/media/"
)

func (s *Server) DeleteMe(w http.ResponseWriter, r *http.Request) {
	if err := s.auth.DeleteAccount(r.Context(), identityFrom(r.Context()).UserID); err != nil {
		s.internalError(w, r, "delete account", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) RequestAccountDeletion(w http.ResponseWriter, r *http.Request) {
	var req AccountDeletionRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	if req.IdToken == "" || len(req.IdToken) > maxIDTokenLen {
		writeProblem(w, http.StatusBadRequest, "invalid_id_token", "")
		return
	}
	err := s.auth.DeleteGoogleAccount(r.Context(), req.IdToken)
	switch {
	case errors.Is(err, auth.ErrInvalidGoogleToken):
		writeProblem(w, http.StatusUnauthorized, "invalid_google_token", "")
	case errors.Is(err, auth.ErrNoAccount):
		writeProblem(w, http.StatusNotFound, "account_not_found", "")
	case errors.Is(err, auth.ErrGoogleSignInOff):
		writeProblem(w, http.StatusServiceUnavailable, "google_sign_in_unavailable", "")
	case err != nil:
		s.internalError(w, r, "delete account from the website", err)
	default:
		w.WriteHeader(http.StatusNoContent)
	}
}

// maintenanceConfig is the shape of the maintenance row in app_config.
type maintenanceConfig struct {
	Enabled   bool    `json:"enabled"`
	MessageBn *string `json:"message_bn"`
	MessageEn *string `json:"message_en"`
}

func (s *Server) GetAppStatus(w http.ResponseWriter, r *http.Request) {
	q := store.New(s.db)
	status := AppStatus{MinVersion: 1}

	// A missing or broken row never locks players out: the defaults let everyone in.
	if raw, err := q.GetAppConfig(r.Context(), configMinAppVersion); err == nil {
		var minVersion int
		if json.Unmarshal(raw, &minVersion) == nil && minVersion > 0 {
			status.MinVersion = minVersion
		}
	} else if !errors.Is(err, pgx.ErrNoRows) {
		s.internalError(w, r, "load app config", err)
		return
	}
	if raw, err := q.GetAppConfig(r.Context(), configMaintenance); err == nil {
		var maintenance maintenanceConfig
		if json.Unmarshal(raw, &maintenance) == nil && maintenance.Enabled {
			status.Maintenance = true
			status.MaintenanceMessageBn = maintenance.MessageBn
			status.MaintenanceMessageEn = maintenance.MessageEn
		}
	} else if !errors.Is(err, pgx.ErrNoRows) {
		s.internalError(w, r, "load app config", err)
		return
	}
	if raw, err := q.GetAppConfig(r.Context(), configSplash); err == nil {
		var splash splashConfig
		if json.Unmarshal(raw, &splash) == nil && splash.Enabled && splash.ImageID != nil {
			status.Splash = &Splash{
				Version:    splash.Version,
				ImageUrl:   mediaPath + splash.ImageID.String(),
				Background: splash.Background,
				LineBn:     splash.LineBn,
				LineEn:     splash.LineEn,
			}
		}
	} else if !errors.Is(err, pgx.ErrNoRows) {
		s.internalError(w, r, "load app config", err)
		return
	}
	writeJSON(w, http.StatusOK, status)
}

func (s *Server) ListAnnouncements(w http.ResponseWriter, r *http.Request) {
	rows, err := s.game.Announcements(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list announcements", err)
		return
	}
	list := AnnouncementList{Items: make([]Announcement, 0, len(rows))}
	for _, row := range rows {
		list.Items = append(list.Items, Announcement{
			Id:          row.ID,
			Kind:        row.Kind,
			TitleBn:     row.TitleBn,
			TitleEn:     row.TitleEn,
			SummaryBn:   row.SummaryBn,
			SummaryEn:   row.SummaryEn,
			BodyBn:      row.BodyBn,
			BodyEn:      row.BodyEn,
			Action:      row.Action,
			Popup:       row.Popup,
			PublishedAt: row.PublishAt,
			Read:        row.Read,
		})
		if !row.Read {
			list.Unread++
		}
	}
	writeJSON(w, http.StatusOK, list)
}

func (s *Server) MarkAnnouncementRead(w http.ResponseWriter, r *http.Request, announcementId openapi_types.UUID) {
	if err := s.game.ReadAnnouncement(r.Context(), identityFrom(r.Context()).UserID, announcementId); err != nil {
		s.playError(w, r, "mark announcement read", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

// splashConfig is the opening screen the admin panel saved.
type splashConfig struct {
	Enabled    bool       `json:"enabled"`
	ImageID    *uuid.UUID `json:"image_id"`
	Background string     `json:"background"`
	LineBn     string     `json:"line_bn"`
	LineEn     string     `json:"line_en"`
	Version    string     `json:"version"`
}

func (s *Server) GetMedia(w http.ResponseWriter, r *http.Request, mediaId openapi_types.UUID) {
	media, err := store.New(s.db).GetMedia(r.Context(), mediaId)
	if errors.Is(err, pgx.ErrNoRows) {
		writeProblem(w, http.StatusNotFound, "not_found", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load media", err)
		return
	}
	// A picture never changes under its id, so phones and caches may keep it for good.
	w.Header().Set("Cache-Control", "public, max-age=31536000, immutable")
	w.Header().Set("Content-Type", media.ContentType)
	w.Header().Set("Content-Length", strconv.Itoa(len(media.Bytes)))
	w.WriteHeader(http.StatusOK)
	_, _ = w.Write(media.Bytes)
}
