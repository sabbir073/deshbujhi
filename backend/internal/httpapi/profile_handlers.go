package httpapi

import (
	"errors"
	"net/http"
	"regexp"
	"strings"
	"unicode/utf8"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgconn"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	maxDisplayNameLen = 40

	pgUniqueViolation     = "23505"
	pgForeignKeyViolation = "23503"
)

var (
	usernamePattern = regexp.MustCompile(`^[a-z0-9_]{3,20}$`)
	avatarPattern   = regexp.MustCompile(`^[a-z0-9_]{1,32}$`)
)

// UpdateMe changes the parts of the profile that the request names and leaves the rest.
func (s *Server) UpdateMe(w http.ResponseWriter, r *http.Request) {
	var req UpdateProfileRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	userID := identityFrom(r.Context()).UserID

	params := store.UpdateProfileParams{UserID: userID, Avatar: req.Avatar}
	if req.DisplayName != nil {
		name := strings.TrimSpace(*req.DisplayName)
		if name == "" || utf8.RuneCountInString(name) > maxDisplayNameLen {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_display_name", "")
			return
		}
		params.DisplayName = &name
	}
	if req.Username != nil {
		username := normalizeUsername(*req.Username)
		if !usernamePattern.MatchString(username) {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_username", "")
			return
		}
		params.Username = &username
	}
	if req.Avatar != nil {
		known := avatarPattern.MatchString(*req.Avatar)
		if photo := photoID(*req.Avatar); photo != nil {
			var err error
			known, err = store.New(s.db).OwnsPhoto(r.Context(), store.OwnsPhotoParams{ID: *photo, UserID: userID})
			if err != nil {
				s.internalError(w, r, "look up photo", err)
				return
			}
		}
		if !known {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_avatar", "")
			return
		}
	}
	if req.DistrictId != nil {
		id := int16(*req.DistrictId)
		if int(id) != *req.DistrictId {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_district", "")
			return
		}
		params.DistrictID = &id
	}
	if req.AreaType != nil {
		if !req.AreaType.Valid() {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_area_type", "")
			return
		}
		area := store.AreaType(*req.AreaType)
		params.AreaType = &area
	}
	if req.Language != nil {
		if !req.Language.Valid() {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_language", "")
			return
		}
		language := store.AppLanguage(*req.Language)
		params.Language = &language
	}
	params.CompleteSetup = req.CompleteSetup != nil && *req.CompleteSetup

	err := store.New(s.db).UpdateProfile(r.Context(), params)
	var pgErr *pgconn.PgError
	switch {
	case errors.As(err, &pgErr) && pgErr.Code == pgUniqueViolation:
		writeProblem(w, http.StatusConflict, "username_taken", "")
		return
	case errors.As(err, &pgErr) && pgErr.Code == pgForeignKeyViolation:
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_district", "")
		return
	case err != nil:
		s.internalError(w, r, "update profile", err)
		return
	}

	if req.Avatar != nil {
		err := store.New(s.db).DeleteUnusedPhotos(r.Context(), store.DeleteUnusedPhotosParams{UserID: userID})
		if err != nil {
			s.internalError(w, r, "delete unused photos", err)
			return
		}
	}

	me, err := s.loadMe(r.Context(), userID)
	if errors.Is(err, pgx.ErrNoRows) {
		writeProblem(w, http.StatusUnauthorized, "account_unavailable", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load profile", err)
		return
	}
	writeJSON(w, http.StatusOK, me)
}

// CheckUsername tells the profile form whether a username is free, before the player saves.
func (s *Server) CheckUsername(w http.ResponseWriter, r *http.Request, username string) {
	username = normalizeUsername(username)
	if !usernamePattern.MatchString(username) {
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_username", "")
		return
	}
	taken, err := store.New(s.db).UsernameTakenByOther(r.Context(), store.UsernameTakenByOtherParams{
		Username: username,
		UserID:   identityFrom(r.Context()).UserID,
	})
	if err != nil {
		s.internalError(w, r, "check username", err)
		return
	}
	writeJSON(w, http.StatusOK, UsernameAvailability{Username: username, Available: !taken})
}

func (s *Server) ListDistricts(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).ListDistricts(r.Context())
	if err != nil {
		s.internalError(w, r, "list districts", err)
		return
	}
	out := make([]District, 0, len(rows))
	for _, row := range rows {
		out = append(out, District{
			Id:         int(row.ID),
			NameBn:     row.NameBn,
			NameEn:     row.NameEn,
			DivisionBn: row.DivisionBn,
			DivisionEn: row.DivisionEn,
			Latitude:   row.Latitude,
			Longitude:  row.Longitude,
		})
	}
	// The list changes only with a release, so the app may keep it for a day.
	w.Header().Set("Cache-Control", "private, max-age=86400")
	writeJSON(w, http.StatusOK, out)
}

// normalizeUsername accepts what people type: capitals, spaces around it and a leading @.
func normalizeUsername(raw string) string {
	return strings.ToLower(strings.TrimPrefix(strings.TrimSpace(raw), "@"))
}
