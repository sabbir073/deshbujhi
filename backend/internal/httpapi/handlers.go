package httpapi

import (
	"context"
	"errors"
	"net/http"
	"strings"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	maxOSVersionLen    = 32
	maxModelLen        = 64
	maxRefreshTokenLen = 128
	maxIDTokenLen      = 4096
)

func (s *Server) GetHealth(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 2*time.Second)
	defer cancel()

	if err := s.db.Ping(ctx); err != nil {
		writeJSON(w, http.StatusServiceUnavailable, Health{Status: HealthStatusDown, Database: HealthDatabaseDown})
		return
	}
	writeJSON(w, http.StatusOK, Health{Status: HealthStatusUp, Database: HealthDatabaseUp})
}

func (s *Server) GuestSignIn(w http.ResponseWriter, r *http.Request) {
	var req GuestSignInRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	device, ok := readDevice(w, req.InstallId, req.Device)
	if !ok {
		return
	}

	userID, tokens, err := s.auth.SignInGuest(r.Context(), device)
	if err != nil {
		s.internalError(w, r, "guest sign-in", err)
		return
	}
	me, err := s.loadMe(r.Context(), userID)
	if err != nil {
		s.internalError(w, r, "load profile", err)
		return
	}
	writeJSON(w, http.StatusCreated, AuthSession{Tokens: toAuthTokens(tokens), Me: me})
}

func (s *Server) GoogleSignIn(w http.ResponseWriter, r *http.Request) {
	var req GoogleSignInRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	if req.IdToken == "" || len(req.IdToken) > maxIDTokenLen {
		writeProblem(w, http.StatusBadRequest, "invalid_id_token", "")
		return
	}
	device, ok := readDevice(w, req.InstallId, req.Device)
	if !ok {
		return
	}

	userID, tokens, outcome, err := s.auth.SignInGoogle(r.Context(), req.IdToken, device, optionalIdentity(r.Context()))
	switch {
	case errors.Is(err, auth.ErrInvalidGoogleToken):
		writeProblem(w, http.StatusUnauthorized, "invalid_google_token", "")
		return
	case errors.Is(err, auth.ErrAccountUnavailable):
		writeProblem(w, http.StatusForbidden, "account_unavailable", "")
		return
	case errors.Is(err, auth.ErrGoogleSignInOff):
		writeProblem(w, http.StatusServiceUnavailable, "google_sign_in_unavailable", "")
		return
	case err != nil:
		s.internalError(w, r, "google sign-in", err)
		return
	}
	me, err := s.loadMe(r.Context(), userID)
	if err != nil {
		s.internalError(w, r, "load profile", err)
		return
	}
	writeJSON(w, http.StatusOK, GoogleSignInSession{
		Tokens:  toAuthTokens(tokens),
		Me:      me,
		Outcome: GoogleSignInSessionOutcome(outcome),
	})
}

// readDevice checks the device part of a sign-in request and writes the problem when it is bad.
func readDevice(w http.ResponseWriter, installID uuid.UUID, info DeviceInfo) (auth.Device, bool) {
	osVersion := strings.TrimSpace(info.OsVersion)
	model := strings.TrimSpace(info.Model)
	switch {
	case installID == uuid.Nil:
		writeProblem(w, http.StatusBadRequest, "invalid_install_id", "")
		return auth.Device{}, false
	case info.AppVersion < 1,
		osVersion == "" || len(osVersion) > maxOSVersionLen,
		model == "" || len(model) > maxModelLen:
		writeProblem(w, http.StatusBadRequest, "invalid_device", "")
		return auth.Device{}, false
	}
	return auth.Device{
		InstallID:  installID,
		AppVersion: int32(info.AppVersion),
		OSVersion:  osVersion,
		Model:      model,
	}, true
}

func (s *Server) RefreshTokens(w http.ResponseWriter, r *http.Request) {
	token, ok := readRefreshToken(w, r)
	if !ok {
		return
	}
	tokens, err := s.auth.Refresh(r.Context(), token)
	if errors.Is(err, auth.ErrInvalidRefreshToken) {
		writeProblem(w, http.StatusUnauthorized, "invalid_refresh_token", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "refresh", err)
		return
	}
	writeJSON(w, http.StatusOK, toAuthTokens(tokens))
}

func (s *Server) Logout(w http.ResponseWriter, r *http.Request) {
	token, ok := readRefreshToken(w, r)
	if !ok {
		return
	}
	if err := s.auth.Logout(r.Context(), token); err != nil {
		s.internalError(w, r, "logout", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) GetMe(w http.ResponseWriter, r *http.Request) {
	me, err := s.loadMe(r.Context(), identityFrom(r.Context()).UserID)
	if errors.Is(err, pgx.ErrNoRows) {
		// The account was banned or deleted after the access token was issued.
		writeProblem(w, http.StatusUnauthorized, "account_unavailable", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load profile", err)
		return
	}
	writeJSON(w, http.StatusOK, me)
}

func (s *Server) loadMe(ctx context.Context, userID uuid.UUID) (Me, error) {
	row, err := store.New(s.db).GetMe(ctx, userID)
	if err != nil {
		return Me{}, err
	}
	me := Me{
		Id:              row.ID,
		IsGuest:         row.IsGuest,
		Username:        row.Username,
		DisplayName:     row.DisplayName,
		Email:           row.Email,
		Avatar:          row.Avatar,
		ProfileComplete: row.ProfileCompletedAt != nil,
		PlayedToday:     row.LastPlayedDate != nil && row.LastPlayedDate.Equal(s.game.Today()),
		Language:        Language(row.Language),
		XpTotal:         row.XpTotal,
		Coins:           int(row.Coins),
		CurrentLevel:    int(row.CurrentLevel),
		StreakCurrent:   int(row.StreakCurrent),
		StreakBest:      int(row.StreakBest),
		Shields:         int(row.Shields),
		Frame:           row.Frame,
	}
	if row.DistrictID != nil {
		id := int(*row.DistrictID)
		me.DistrictId = &id
	}
	if row.AreaType != nil {
		area := AreaType(*row.AreaType)
		me.AreaType = &area
	}
	return me, nil
}

func (s *Server) internalError(w http.ResponseWriter, r *http.Request, what string, err error) {
	// The app went away before the answer was ready: it closed, or lost its connection.
	// Nobody waits for an answer, and nothing is broken on our side.
	if errors.Is(err, context.Canceled) && r.Context().Err() != nil {
		s.logger.InfoContext(r.Context(), what+" stopped, the client left", "request_id", requestIDFrom(r.Context()))
		return
	}
	s.logger.ErrorContext(r.Context(), what+" failed", "err", err, "request_id", requestIDFrom(r.Context()))
	writeProblem(w, http.StatusInternalServerError, "internal_error", "")
}

func readRefreshToken(w http.ResponseWriter, r *http.Request) (string, bool) {
	var req RefreshRequest
	if !decodeJSON(w, r, &req) {
		return "", false
	}
	if req.RefreshToken == "" || len(req.RefreshToken) > maxRefreshTokenLen {
		writeProblem(w, http.StatusBadRequest, "invalid_refresh_token", "")
		return "", false
	}
	return req.RefreshToken, true
}

func toAuthTokens(t auth.Tokens) AuthTokens {
	return AuthTokens{
		AccessToken:      t.Access,
		AccessExpiresAt:  t.AccessExpiresAt.UTC(),
		RefreshToken:     t.Refresh,
		RefreshExpiresAt: t.RefreshExpiresAt.UTC(),
	}
}
