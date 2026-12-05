package adminapi

import (
	"errors"
	"fmt"
	"net/http"
	"strings"

	"github.com/jackc/pgx/v5/pgconn"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	memberNameMax = 60
	memberNoteMax = 80

	pgUniqueViolation = "23505"
)

var (
	errMemberGone   = refusal{http.StatusNotFound, "member_not_found"}
	errLastOwner    = refusal{http.StatusConflict, "last_owner"}
	errRemoveSelf   = refusal{http.StatusConflict, "cannot_remove_self"}
	errMemberExists = refusal{http.StatusConflict, "member_exists"}
)

func (s *Server) AdminListTeam(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).ListAdminMembers(r.Context())
	if err != nil {
		s.internalError(w, r, "list team", err)
		return
	}
	list := MemberList{Items: make([]Member, 0, len(rows))}
	for _, row := range rows {
		list.Items = append(list.Items, toMember(row))
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func (s *Server) AdminInviteMember(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, TeamSettings)
	if !ok {
		return
	}
	var req InviteRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	email := normalEmail(req.Email)
	name := strings.TrimSpace(req.Name)
	note := ""
	if req.Note != nil {
		note = strings.TrimSpace(*req.Note)
	}
	if !validEmail(email) || !validMemberText(name, 1, memberNameMax) || !validMemberText(note, 0, memberNoteMax) || !req.Role.Valid() {
		httpx.WriteProblem(w, http.StatusUnprocessableEntity, "invalid_member", "")
		return
	}

	var member store.AdminMember
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		created, err := q.InsertAdminMember(r.Context(), store.InsertAdminMemberParams{
			Email:     email,
			Name:      name,
			Note:      note,
			Role:      store.AdminRole(req.Role),
			InvitedBy: &current.member.ID,
			CreatedAt: s.now(),
		})
		var pgErr *pgconn.PgError
		if errors.As(err, &pgErr) && pgErr.Code == pgUniqueViolation {
			return errMemberExists
		}
		if err != nil {
			return err
		}
		member = created
		return s.record(r.Context(), q, current.member, change{
			action:     "team.invite",
			summary:    fmt.Sprintf("Invited %s as %s", name, req.Role),
			targetType: "member",
			targetID:   created.ID.String(),
		})
	})
	if s.refused(w, r, "invite member", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusCreated, toMember(member))
}

func (s *Server) AdminUpdateMember(w http.ResponseWriter, r *http.Request, memberId MemberId) {
	current, ok := allow(w, r, TeamSettings)
	if !ok {
		return
	}
	var req MemberUpdate
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	reason, ok := cleanReason(w, req.Reason)
	if !ok {
		return
	}

	var member store.AdminMember
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		before, err := q.GetAdminMemberForUpdate(r.Context(), memberId)
		if isNoRows(err) {
			return errMemberGone
		}
		if err != nil {
			return err
		}
		next := store.UpdateAdminMemberParams{ID: before.ID, Name: before.Name, Note: before.Note, Role: before.Role}
		if req.Name != nil {
			next.Name = strings.TrimSpace(*req.Name)
		}
		if req.Note != nil {
			next.Note = strings.TrimSpace(*req.Note)
		}
		if req.Role != nil {
			next.Role = store.AdminRole(*req.Role)
		}
		if !validMemberText(next.Name, 1, memberNameMax) || !validMemberText(next.Note, 0, memberNoteMax) || !Role(next.Role).Valid() {
			return refusal{http.StatusUnprocessableEntity, "invalid_member"}
		}
		if before.Role == store.AdminRoleOwner && next.Role != store.AdminRoleOwner {
			if err := keepAnOwner(r, q); err != nil {
				return err
			}
		}
		member, err = q.UpdateAdminMember(r.Context(), next)
		if err != nil {
			return err
		}
		summary := fmt.Sprintf("Changed the details of %s", member.Name)
		if before.Role != next.Role {
			summary = fmt.Sprintf("Changed %s from %s to %s", member.Name, before.Role, next.Role)
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "team.update",
			summary:    summary,
			reason:     reason,
			targetType: "member",
			targetID:   member.ID.String(),
		})
	})
	if s.refused(w, r, "update member", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, toMember(member))
}

func (s *Server) AdminRemoveMember(w http.ResponseWriter, r *http.Request, memberId MemberId) {
	current, ok := allow(w, r, TeamSettings)
	if !ok {
		return
	}
	var req ReasonRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	reason, ok := cleanReason(w, req.Reason)
	if !ok {
		return
	}
	if memberId == current.member.ID {
		s.refused(w, r, "remove member", errRemoveSelf)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		member, err := q.GetAdminMemberForUpdate(r.Context(), memberId)
		if isNoRows(err) {
			return errMemberGone
		}
		if err != nil {
			return err
		}
		if member.Role == store.AdminRoleOwner {
			if err := keepAnOwner(r, q); err != nil {
				return err
			}
		}
		now := s.now()
		if err := q.RemoveAdminMember(r.Context(), store.RemoveAdminMemberParams{ID: member.ID, RemovedAt: &now}); err != nil {
			return err
		}
		if err := q.DeleteAdminSessionsOfMember(r.Context(), member.ID); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "team.remove",
			summary:    fmt.Sprintf("Removed %s from the team", member.Name),
			reason:     reason,
			targetType: "member",
			targetID:   member.ID.String(),
		})
	})
	if s.refused(w, r, "remove member", err) {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) AdminResetTwoStep(w http.ResponseWriter, r *http.Request, memberId MemberId) {
	current, ok := allow(w, r, TeamSettings)
	if !ok {
		return
	}
	var req ReasonRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	reason, ok := cleanReason(w, req.Reason)
	if !ok {
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		member, err := q.GetAdminMemberForUpdate(r.Context(), memberId)
		if isNoRows(err) {
			return errMemberGone
		}
		if err != nil {
			return err
		}
		if err := q.ResetAdminTotp(r.Context(), member.ID); err != nil {
			return err
		}
		// Whoever holds the old authenticator is signed out everywhere.
		if err := q.DeleteAdminSessionsOfMember(r.Context(), member.ID); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "team.two_step_reset",
			summary:    fmt.Sprintf("Reset two-step verification of %s", member.Name),
			reason:     reason,
			targetType: "member",
			targetID:   member.ID.String(),
		})
	})
	if s.refused(w, r, "reset two-step", err) {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

// keepAnOwner refuses a change that would leave the team without an owner.
func keepAnOwner(r *http.Request, q *store.Queries) error {
	owners, err := q.CountAdminOwners(r.Context())
	if err != nil {
		return err
	}
	if owners <= 1 {
		return errLastOwner
	}
	return nil
}

func validMemberText(text string, minLength, maxLength int) bool {
	n := len([]rune(text))
	return n >= minLength && n <= maxLength
}

// refused answers a failed change and reports whether there was one.
// A refusal is the member's to fix; anything else is a server error.
func (s *Server) refused(w http.ResponseWriter, r *http.Request, what string, err error) bool {
	if err == nil {
		return false
	}
	var explained explainedRefusal
	if errors.As(err, &explained) {
		httpx.WriteProblem(w, explained.status, explained.code, explained.detail)
		return true
	}
	var no refusal
	if errors.As(err, &no) {
		httpx.WriteProblem(w, no.status, no.code, "")
		return true
	}
	s.internalError(w, r, what, err)
	return true
}
