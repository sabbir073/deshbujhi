package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strings"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// How many messages the page lists.
	announcementRows     = 100
	announcementTitleMax = 80
	announcementBodyMax  = 2000
)

var (
	errAnnouncementGone    = refusal{http.StatusNotFound, "announcement_not_found"}
	errAnnouncementSent    = refusal{http.StatusConflict, "announcement_already_sent"}
	errInvalidAnnouncement = refusal{http.StatusUnprocessableEntity, "invalid_announcement"}
)

// announcementText is a message as the composer sends it, checked and ready to save.
type announcementText struct {
	kind, title, body, audience string
	// action is nil for a message without a button.
	action              *string
	popup, push, pinned bool
	draft               bool
	publishAt           time.Time
}

// readAnnouncement checks what the composer sent. A send time that is missing or already
// past becomes now, so a message is never dated before the moment it was written.
func (s *Server) readAnnouncement(req AnnouncementInput) (announcementText, error) {
	text := announcementText{
		title:     strings.TrimSpace(req.TitleBn),
		body:      strings.TrimSpace(req.BodyBn),
		audience:  string(req.Audience),
		popup:     req.Popup,
		push:      req.Push,
		pinned:    req.Pinned,
		draft:     req.Draft,
		publishAt: s.now(),
	}
	if text.title == "" || text.body == "" ||
		len([]rune(text.title)) > announcementTitleMax || len([]rune(text.body)) > announcementBodyMax {
		return text, errInvalidAnnouncement
	}
	switch req.Audience {
	case AudienceAll, AudienceSignedIn, AudienceGuests, AudienceTeachers:
	default:
		return text, errInvalidAnnouncement
	}

	// The kind picks the picture of the message in the app, and the button says what it is about.
	switch req.Button {
	case ButtonNone:
		text.kind = "news"
	case ButtonPlay:
		text.kind = "levels"
	case ButtonEvent:
		text.kind = "event"
	case ButtonReminder:
		text.kind = "news"
	default:
		return text, errInvalidAnnouncement
	}
	if req.Button != ButtonNone {
		text.action = ptr(string(req.Button))
	}
	if req.SendAt != nil && req.SendAt.After(text.publishAt) {
		text.publishAt = *req.SendAt
	}
	return text, nil
}

func (s *Server) toAdminAnnouncement(row store.AdminListAnnouncementsRow) AdminAnnouncement {
	message := AdminAnnouncement{
		Id:        row.ID,
		TitleBn:   row.TitleBn,
		BodyBn:    row.BodyBn,
		Button:    ButtonNone,
		Audience:  Audience(row.Audience),
		SendAt:    row.PublishAt,
		Popup:     row.Popup,
		Push:      row.Push,
		Pinned:    row.Pinned,
		Status:    AnnouncementIsSent,
		WrittenBy: row.WrittenBy,
		Readers:   int(row.Readers),
	}
	if row.Action != nil {
		message.Button = AnnouncementButton(*row.Action)
	}
	if row.Draft {
		message.Status = AnnouncementIsDraft
	} else if row.PublishAt.After(s.now()) {
		message.Status = AnnouncementIsScheduled
	}
	return message
}

func (s *Server) AdminListAnnouncements(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).AdminListAnnouncements(r.Context(), store.AdminListAnnouncementsParams{MaxRows: announcementRows})
	if err != nil {
		s.internalError(w, r, "list announcements", err)
		return
	}
	list := AnnouncementAdminList{Items: make([]AdminAnnouncement, 0, len(rows))}
	for _, row := range rows {
		list.Items = append(list.Items, s.toAdminAnnouncement(row))
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

// savedLine says for the audit log what happened to a message that was just saved.
func savedLine(text announcementText) (action, summary string) {
	if text.draft {
		return "announcement.save_draft", fmt.Sprintf("Saved the draft announcement %q", text.title)
	}
	return "announcement.schedule", fmt.Sprintf("Scheduled the announcement %q", text.title)
}

// writeAnnouncement answers with a message as it is saved now.
func (s *Server) writeAnnouncement(w http.ResponseWriter, r *http.Request, status int, id uuid.UUID) {
	rows, err := store.New(s.db).AdminListAnnouncements(r.Context(), store.AdminListAnnouncementsParams{AnnouncementID: &id, MaxRows: 1})
	if err != nil || len(rows) == 0 {
		s.internalError(w, r, "read saved announcement", err)
		return
	}
	httpx.WriteJSON(w, status, s.toAdminAnnouncement(rows[0]))
}

func (s *Server) AdminCreateAnnouncement(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req AnnouncementInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	text, err := s.readAnnouncement(req)
	if s.refused(w, r, "read announcement", err) {
		return
	}

	var id uuid.UUID
	err = s.inTx(r.Context(), func(q *store.Queries) error {
		var err error
		id, err = q.AdminInsertAnnouncement(r.Context(), store.AdminInsertAnnouncementParams{
			Kind:      text.kind,
			TitleBn:   text.title,
			SummaryBn: summaryOf(text.body),
			BodyBn:    text.body,
			Action:    text.action,
			Audience:  text.audience,
			Popup:     text.popup,
			Push:      text.push,
			Pinned:    text.pinned,
			Draft:     text.draft,
			PublishAt: text.publishAt,
			WrittenBy: &current.member.ID,
		})
		if err != nil {
			return err
		}
		action, summary := savedLine(text)
		return s.record(r.Context(), q, current.member, change{action: action, summary: summary, targetType: "announcement", targetID: id.String()})
	})
	if s.refused(w, r, "create announcement", err) {
		return
	}
	s.writeAnnouncement(w, r, http.StatusCreated, id)
}

// lockOpenAnnouncement locks a message that players do not have yet: a draft or one that waits for its time.
func (s *Server) lockOpenAnnouncement(ctx context.Context, q *store.Queries, id uuid.UUID) (store.AdminLockAnnouncementRow, error) {
	message, err := q.AdminLockAnnouncement(ctx, id)
	if isNoRows(err) {
		return message, errAnnouncementGone
	}
	if err != nil {
		return message, err
	}
	if !message.Draft && !message.PublishAt.After(s.now()) {
		return message, errAnnouncementSent
	}
	return message, nil
}

func (s *Server) AdminUpdateAnnouncement(w http.ResponseWriter, r *http.Request, announcementId AnnouncementId) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req AnnouncementInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	text, err := s.readAnnouncement(req)
	if s.refused(w, r, "read announcement", err) {
		return
	}

	err = s.inTx(r.Context(), func(q *store.Queries) error {
		if _, err := s.lockOpenAnnouncement(r.Context(), q, announcementId); err != nil {
			return err
		}
		err := q.AdminUpdateAnnouncement(r.Context(), store.AdminUpdateAnnouncementParams{
			ID:        announcementId,
			Kind:      text.kind,
			TitleBn:   text.title,
			SummaryBn: summaryOf(text.body),
			BodyBn:    text.body,
			Action:    text.action,
			Audience:  text.audience,
			Popup:     text.popup,
			Push:      text.push,
			Pinned:    text.pinned,
			Draft:     text.draft,
			PublishAt: text.publishAt,
		})
		if err != nil {
			return err
		}
		action, summary := savedLine(text)
		return s.record(r.Context(), q, current.member, change{action: action, summary: summary, targetType: "announcement", targetID: announcementId.String()})
	})
	if s.refused(w, r, "update announcement", err) {
		return
	}
	s.writeAnnouncement(w, r, http.StatusOK, announcementId)
}

func (s *Server) AdminDeleteAnnouncement(w http.ResponseWriter, r *http.Request, announcementId AnnouncementId) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		message, err := q.AdminLockAnnouncement(r.Context(), announcementId)
		if isNoRows(err) {
			return errAnnouncementGone
		}
		if err != nil {
			return err
		}
		if err := q.AdminDeleteAnnouncement(r.Context(), message.ID); err != nil {
			return err
		}

		done := change{action: "announcement.take_back", summary: fmt.Sprintf("Took the announcement %q out of every inbox", message.TitleBn)}
		if message.Draft {
			done = change{action: "announcement.delete_draft", summary: fmt.Sprintf("Deleted the draft announcement %q", message.TitleBn)}
		} else if message.PublishAt.After(s.now()) {
			done = change{action: "announcement.cancel", summary: fmt.Sprintf("Cancelled the scheduled announcement %q", message.TitleBn)}
		}
		done.targetType = "announcement"
		done.targetID = message.ID.String()
		return s.record(r.Context(), q, current.member, done)
	})
	if !s.refused(w, r, "delete announcement", err) {
		w.WriteHeader(http.StatusNoContent)
	}
}
