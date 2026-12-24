package adminapi

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"regexp"
	"strings"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// The whole request may be 1 MB, so a picture has to stay under that with room for the form around it.
	mediaMaxBytes = 900 << 10
	splashLineMax = 60

	// configSplash is the app_config row the player API reads for /v1/app/status.
	configSplash = "splash"
)

var (
	errInvalidMedia  = refusal{http.StatusUnprocessableEntity, "invalid_media"}
	errInvalidSplash = refusal{http.StatusUnprocessableEntity, "invalid_splash"}

	hexColour = regexp.MustCompile(`^#[0-9a-f]{6}$`)
)

// storedSplash is the splash row. The player API reads the same shape.
type storedSplash struct {
	Enabled    bool       `json:"enabled"`
	ImageID    *uuid.UUID `json:"image_id"`
	Background string     `json:"background"`
	LineBn     string     `json:"line_bn"`
	LineEn     string     `json:"line_en"`
	// Version changes with every save, so the app knows to fetch the picture again.
	Version string `json:"version"`
}

// mediaURL is where the player API serves an uploaded picture.
func mediaURL(id uuid.UUID) string {
	return "/v1/media/" + id.String()
}

func mediaURLOrNil(id *uuid.UUID) *string {
	if id == nil {
		return nil
	}
	url := mediaURL(*id)
	return &url
}

func (s *Server) AdminUploadMedia(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	_, data, err := uploadedFile(r)
	var tooLarge *http.MaxBytesError
	switch {
	case errors.As(err, &tooLarge) || len(data) > mediaMaxBytes:
		s.refused(w, r, "upload media", errInvalidMedia.because("The picture is too large. Keep it under 900 KB."))
		return
	case err != nil || len(data) == 0:
		s.refused(w, r, "upload media", errInvalidMedia.because("No file arrived. Choose the picture again."))
		return
	}
	// The kind is read from the bytes themselves, never from the name or what the browser said.
	contentType := http.DetectContentType(data)
	switch contentType {
	case "image/png", "image/jpeg", "image/webp":
	default:
		s.refused(w, r, "upload media", errInvalidMedia.because("The file must be a PNG, JPEG or WebP picture."))
		return
	}

	var id uuid.UUID
	err = s.inTx(r.Context(), func(q *store.Queries) error {
		var err error
		id, err = q.InsertMedia(r.Context(), store.InsertMediaParams{ContentType: contentType, Bytes: data})
		if err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action: "media.upload", summary: fmt.Sprintf("Uploaded a picture of %d KB", (len(data)+1023)/1024),
			targetType: "media", targetID: id.String(),
		})
	})
	if s.refused(w, r, "save media", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusCreated, Media{Id: id, Url: mediaURL(id)})
}

// loadSplash reads the saved opening screen, or the one a fresh installation has: none.
func loadSplash(ctx context.Context, q *store.Queries) (storedSplash, error) {
	splash := storedSplash{Background: "#3d1fe0"}
	raw, err := q.GetAppConfig(ctx, configSplash)
	if isNoRows(err) {
		return splash, nil
	}
	if err != nil {
		return splash, err
	}
	var saved storedSplash
	if json.Unmarshal(raw, &saved) == nil && hexColour.MatchString(saved.Background) {
		splash = saved
	}
	return splash, nil
}

func toSplash(saved storedSplash) Splash {
	return Splash{
		Enabled:    saved.Enabled,
		ImageId:    saved.ImageID,
		ImageUrl:   mediaURLOrNil(saved.ImageID),
		Background: saved.Background,
		LineBn:     saved.LineBn,
		LineEn:     saved.LineEn,
	}
}

func (s *Server) AdminGetSplash(w http.ResponseWriter, r *http.Request) {
	saved, err := loadSplash(r.Context(), store.New(s.db))
	if err != nil {
		s.internalError(w, r, "load splash", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, toSplash(saved))
}

func (s *Server) AdminSaveSplash(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req Splash
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	next := storedSplash{
		Enabled:    req.Enabled,
		ImageID:    req.ImageId,
		Background: strings.ToLower(strings.TrimSpace(req.Background)),
		LineBn:     strings.TrimSpace(req.LineBn),
		LineEn:     strings.TrimSpace(req.LineEn),
	}
	fits := hexColour.MatchString(next.Background) &&
		len([]rune(next.LineBn)) <= splashLineMax && len([]rune(next.LineEn)) <= splashLineMax &&
		(!next.Enabled || next.ImageID != nil)
	if !fits {
		s.refused(w, r, "read splash", errInvalidSplash)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		if next.ImageID != nil {
			if known, err := q.MediaExists(r.Context(), *next.ImageID); err != nil {
				return err
			} else if !known {
				return errInvalidSplash
			}
		}
		now := s.now()
		next.Version = fmt.Sprintf("%d", now.UnixMilli())
		raw, err := json.Marshal(next)
		if err != nil {
			return err
		}
		err = q.UpsertAppConfig(r.Context(), store.UpsertAppConfigParams{Key: configSplash, Value: raw, UpdatedAt: now, UpdatedBy: &current.member.ID})
		if err != nil {
			return err
		}
		summary := "Turned the custom opening screen off"
		if next.Enabled {
			summary = "Changed the opening screen of the app"
		}
		return s.record(r.Context(), q, current.member, change{action: "splash.save", summary: summary, targetType: "settings"})
	})
	if s.refused(w, r, "save splash", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, toSplash(next))
}
