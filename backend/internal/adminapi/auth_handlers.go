package adminapi

import (
	"errors"
	"net/http"
	"strings"

	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/admin"
	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

func (s *Server) AdminGoogleSignIn(w http.ResponseWriter, r *http.Request) {
	var req GoogleSignInRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	if s.google == nil {
		httpx.WriteProblem(w, http.StatusServiceUnavailable, "google_sign_in_off", "")
		return
	}
	account, err := s.google.Verify(r.Context(), req.IdToken)
	if errors.Is(err, auth.ErrInvalidGoogleToken) {
		httpx.WriteProblem(w, http.StatusUnauthorized, "invalid_google_token", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "verify google token", err)
		return
	}

	q := store.New(s.db)
	// Google leaves the e-mail out of the account when it is not verified, and then nobody matches.
	member, err := q.GetAdminMemberByEmail(r.Context(), normalEmail(account.Email))
	if isNoRows(err) {
		httpx.WriteProblem(w, http.StatusForbidden, "not_on_team", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load admin member", err)
		return
	}
	switch {
	case member.GoogleSubject == nil:
		// The first sign-in ties the invitation to this Google account.
		if err := q.SetAdminMemberGoogle(r.Context(), store.SetAdminMemberGoogleParams{ID: member.ID, GoogleSubject: &account.Subject}); err != nil {
			s.internalError(w, r, "link google account", err)
			return
		}
		member.GoogleSubject = &account.Subject
	case *member.GoogleSubject != account.Subject:
		// The address now belongs to another Google account than the one that was invited.
		httpx.WriteProblem(w, http.StatusForbidden, "not_on_team", "")
		return
	}
	s.signIn(w, r, member)
}

func (s *Server) AdminDevSignIn(w http.ResponseWriter, r *http.Request) {
	if !s.opts.DevLogin {
		httpx.WriteProblem(w, http.StatusNotFound, "not_found", "")
		return
	}
	var req DevSignInRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	member, err := store.New(s.db).GetAdminMemberByEmail(r.Context(), normalEmail(req.Email))
	if isNoRows(err) {
		httpx.WriteProblem(w, http.StatusForbidden, "not_on_team", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load admin member", err)
		return
	}
	s.signIn(w, r, member)
}

// signIn starts a session that still needs the authenticator code.
func (s *Server) signIn(w http.ResponseWriter, r *http.Request, member store.AdminMember) {
	if err := s.startSession(r.Context(), w, member); err != nil {
		s.internalError(w, r, "start admin session", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, toSession(session{member: member}))
}

func (s *Server) AdminGetSession(w http.ResponseWriter, r *http.Request) {
	httpx.WriteJSON(w, http.StatusOK, toSession(sessionFrom(r.Context())))
}

func (s *Server) AdminSetUpTwoStep(w http.ResponseWriter, r *http.Request) {
	member := sessionFrom(r.Context()).member
	if member.TotpConfirmedAt != nil {
		httpx.WriteProblem(w, http.StatusConflict, "two_step_already_set", "")
		return
	}

	// The same secret is shown until a code confirms it, so reloading the page
	// does not break an authenticator app that already scanned it.
	var secret []byte
	if member.TotpSecret != nil {
		opened, err := s.box.Open(member.TotpSecret)
		if err != nil {
			s.internalError(w, r, "open totp secret", err)
			return
		}
		secret = opened
	} else {
		fresh, err := admin.NewTOTPSecret()
		if err != nil {
			s.internalError(w, r, "make totp secret", err)
			return
		}
		sealed, err := s.box.Seal(fresh)
		if err != nil {
			s.internalError(w, r, "seal totp secret", err)
			return
		}
		if err := store.New(s.db).SetAdminTotpSecret(r.Context(), store.SetAdminTotpSecretParams{ID: member.ID, TotpSecret: sealed}); err != nil {
			s.internalError(w, r, "save totp secret", err)
			return
		}
		secret = fresh
	}
	httpx.WriteJSON(w, http.StatusOK, TwoStepSetup{
		Secret: admin.TOTPSecretText(secret),
		Uri:    admin.TOTPURI(secret, member.Email),
	})
}

func (s *Server) AdminVerifyTwoStep(w http.ResponseWriter, r *http.Request) {
	var req TwoStepRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	current := sessionFrom(r.Context())
	now := s.now()

	tx, err := s.db.Begin(r.Context())
	if err != nil {
		s.internalError(w, r, "begin", err)
		return
	}
	defer func() { _ = tx.Rollback(r.Context()) }()
	q := store.New(tx)

	// The row is locked so two requests cannot both use the same code.
	member, err := q.GetAdminMemberForUpdate(r.Context(), current.member.ID)
	if err != nil {
		s.internalError(w, r, "load admin member", err)
		return
	}
	if member.LockedUntil != nil && now.Before(*member.LockedUntil) {
		httpx.WriteProblem(w, http.StatusTooManyRequests, "too_many_wrong_codes", "")
		return
	}
	if member.TotpSecret == nil {
		httpx.WriteProblem(w, http.StatusConflict, "two_step_not_set_up", "")
		return
	}
	secret, err := s.box.Open(member.TotpSecret)
	if err != nil {
		s.internalError(w, r, "open totp secret", err)
		return
	}

	code := strings.ReplaceAll(strings.TrimSpace(req.Code), " ", "")
	step, ok := admin.CheckTOTP(secret, code, now, member.TotpLastStep)
	if !ok {
		err := q.FailAdminCode(r.Context(), store.FailAdminCodeParams{
			ID:        member.ID,
			MaxFails:  admin.MaxWrongCodes,
			LockUntil: now.Add(admin.CodeLock),
		})
		if err == nil {
			err = tx.Commit(r.Context())
		}
		if err != nil {
			s.internalError(w, r, "count wrong code", err)
			return
		}
		httpx.WriteProblem(w, http.StatusUnauthorized, "wrong_code", "")
		return
	}

	firstCode := member.TotpConfirmedAt == nil
	if err := q.AcceptAdminCode(r.Context(), store.AcceptAdminCodeParams{ID: member.ID, Step: step, Now: now}); err != nil {
		s.internalError(w, r, "accept code", err)
		return
	}
	if err := q.VerifyAdminSession(r.Context(), store.VerifyAdminSessionParams{TokenHash: current.tokenHash, VerifiedAt: &now}); err != nil {
		s.internalError(w, r, "verify session", err)
		return
	}
	if firstCode {
		err := s.record(r.Context(), q, member, change{
			action:     "team.two_step_set",
			summary:    "Set up two-step verification",
			targetType: "member",
			targetID:   member.ID.String(),
		})
		if err != nil {
			s.internalError(w, r, "record audit", err)
			return
		}
	}
	if err := tx.Commit(r.Context()); err != nil {
		s.internalError(w, r, "commit", err)
		return
	}

	member.TotpConfirmedAt = &now
	member.LastSeenAt = &now
	httpx.WriteJSON(w, http.StatusOK, toSession(session{member: member, verified: true}))
}

func (s *Server) AdminLogout(w http.ResponseWriter, r *http.Request) {
	if cookie, err := r.Cookie(sessionCookie); err == nil && cookie.Value != "" {
		err := store.New(s.db).DeleteAdminSession(r.Context(), admin.HashSessionToken(cookie.Value))
		if err != nil && !errors.Is(err, pgx.ErrNoRows) {
			s.internalError(w, r, "end admin session", err)
			return
		}
	}
	s.clearCookie(w)
	w.WriteHeader(http.StatusNoContent)
}
