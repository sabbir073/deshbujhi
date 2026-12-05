package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strings"
	"time"

	"github.com/google/uuid"
	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	sourceTitleMax = 200
	sourceTextMax  = 400_000
	// A source nobody compared with its questions for this long is due for a check.
	sourceCheckEvery = 30 * 24 * time.Hour
)

var (
	errSourceGone    = refusal{http.StatusNotFound, "source_not_found"}
	errSourceInUse   = refusal{http.StatusConflict, "source_in_use"}
	errInvalidSource = refusal{http.StatusUnprocessableEntity, "invalid_source"}
)

func (s *Server) AdminListSources(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).AdminListSources(r.Context())
	if err != nil {
		s.internalError(w, r, "list sources", err)
		return
	}
	today := game.DhakaDay(s.now())
	list := SourceList{Items: make([]Source, 0, len(rows))}
	for _, row := range rows {
		source := toSource(row.Source, row.Questions, row.ToRecheck, today)
		// The text can be long, and a list has no use for it.
		source.BodyText = ""
		list.Items = append(list.Items, source)
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func (s *Server) AdminGetSource(w http.ResponseWriter, r *http.Request, sourceId SourceId) {
	s.writeSource(w, r, http.StatusOK, sourceId)
}

func (s *Server) AdminCreateSource(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req SourceInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	input, ok := cleanSource(req)
	if !ok {
		s.refused(w, r, "create source", errInvalidSource)
		return
	}

	var id uuid.UUID
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		now := s.now()
		created, err := q.AdminInsertSource(r.Context(), store.AdminInsertSourceParams{
			TitleBn:       input.title,
			Url:           input.url,
			Kind:          input.kind,
			LastCheckedOn: game.DhakaDay(now),
			BodyText:      input.text,
			Now:           now,
		})
		if err != nil {
			return err
		}
		id = created
		return s.record(r.Context(), q, current.member, change{
			action:     "source.create",
			summary:    fmt.Sprintf("Added the source %q", input.title),
			targetType: "source",
			targetID:   id.String(),
		})
	})
	if s.refused(w, r, "create source", err) {
		return
	}
	s.writeSource(w, r, http.StatusCreated, id)
}

func (s *Server) AdminUpdateSource(w http.ResponseWriter, r *http.Request, sourceId SourceId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req SourceInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	input, ok := cleanSource(req)
	if !ok {
		s.refused(w, r, "update source", errInvalidSource)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		changed, err := q.AdminUpdateSource(r.Context(), store.AdminUpdateSourceParams{
			ID:        sourceId,
			TitleBn:   input.title,
			Url:       input.url,
			Kind:      input.kind,
			BodyText:  input.text,
			UpdatedAt: s.now(),
		})
		if err != nil {
			return err
		}
		if changed == 0 {
			return errSourceGone
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "source.update",
			summary:    fmt.Sprintf("Edited the source %q", input.title),
			targetType: "source",
			targetID:   sourceId.String(),
		})
	})
	if s.refused(w, r, "update source", err) {
		return
	}
	s.writeSource(w, r, http.StatusOK, sourceId)
}

func (s *Server) AdminDeleteSource(w http.ResponseWriter, r *http.Request, sourceId SourceId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		source, err := q.AdminGetSource(r.Context(), sourceId)
		if isNoRows(err) {
			return errSourceGone
		}
		if err != nil {
			return err
		}
		deleted, err := q.AdminDeleteSource(r.Context(), sourceId)
		if err != nil {
			return err
		}
		if deleted == 0 {
			return errSourceInUse
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "source.delete",
			summary:    fmt.Sprintf("Removed the source %q", source.Source.TitleBn),
			targetType: "source",
			targetID:   sourceId.String(),
		})
	})
	if s.refused(w, r, "delete source", err) {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) AdminMarkSourceChecked(w http.ResponseWriter, r *http.Request, sourceId SourceId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		source, err := q.AdminGetSource(r.Context(), sourceId)
		if isNoRows(err) {
			return errSourceGone
		}
		if err != nil {
			return err
		}
		now := s.now()
		if _, err := q.AdminMarkSourceChecked(r.Context(), store.AdminMarkSourceCheckedParams{
			ID:            sourceId,
			LastCheckedOn: game.DhakaDay(now),
			UpdatedAt:     now,
		}); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "source.checked",
			summary:    fmt.Sprintf("Checked the source %q", source.Source.TitleBn),
			targetType: "source",
			targetID:   sourceId.String(),
		})
	})
	if s.refused(w, r, "mark source checked", err) {
		return
	}
	s.writeSource(w, r, http.StatusOK, sourceId)
}

func (s *Server) AdminMarkSourceChanged(w http.ResponseWriter, r *http.Request, sourceId SourceId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req SourceChangedRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		source, err := q.AdminGetSource(r.Context(), sourceId)
		if isNoRows(err) {
			return errSourceGone
		}
		if err != nil {
			return err
		}
		now := s.now()
		if _, err := q.AdminMarkSourceChanged(r.Context(), store.AdminMarkSourceChangedParams{ID: sourceId, ChangedAt: &now}); err != nil {
			return err
		}
		flagged, err := q.AdminFlagQuestionsOfSource(r.Context(), &sourceId)
		if err != nil {
			return err
		}
		summary := fmt.Sprintf("Marked the source %q as changed, %d questions to recheck", source.Source.TitleBn, flagged)
		if req.PullQuestions {
			pulled, err := q.AdminPullQuestionsOfSource(r.Context(), store.AdminPullQuestionsOfSourceParams{SourceID: &sourceId, Now: now})
			if err != nil {
				return err
			}
			summary += fmt.Sprintf(", %d pulled from rounds", pulled)
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "source.changed",
			summary:    summary,
			targetType: "source",
			targetID:   sourceId.String(),
		})
	})
	if s.refused(w, r, "mark source changed", err) {
		return
	}
	s.writeSource(w, r, http.StatusOK, sourceId)
}

// writeSource answers with a source as it stands now.
func (s *Server) writeSource(w http.ResponseWriter, r *http.Request, status int, id uuid.UUID) {
	source, err := loadSource(r.Context(), store.New(s.db), id, game.DhakaDay(s.now()))
	if s.refused(w, r, "load source", err) {
		return
	}
	httpx.WriteJSON(w, status, source)
}

func loadSource(ctx context.Context, q *store.Queries, id uuid.UUID, today time.Time) (Source, error) {
	row, err := q.AdminGetSource(ctx, id)
	if isNoRows(err) {
		return Source{}, errSourceGone
	}
	if err != nil {
		return Source{}, err
	}
	return toSource(row.Source, row.Questions, row.ToRecheck, today), nil
}

func toSource(row store.Source, questions, toRecheck int32, today time.Time) Source {
	return Source{
		Id:            row.ID,
		TitleBn:       row.TitleBn,
		Url:           row.Url,
		Kind:          SourceKind(row.Kind),
		LastCheckedOn: openapi_types.Date{Time: row.LastCheckedOn},
		Status:        sourceStatus(row, today),
		Questions:     int(questions),
		ToRecheck:     int(toRecheck),
		BodyText:      row.BodyText,
	}
}

func sourceStatus(row store.Source, today time.Time) SourceStatus {
	switch {
	case row.ChangedAt != nil:
		return Changed
	case today.Sub(row.LastCheckedOn) >= sourceCheckEvery:
		return CheckDue
	default:
		return UpToDate
	}
}

// sourceInput is a source as a member typed it, trimmed and checked.
type sourceInput struct {
	title string
	url   string
	kind  store.SourceKind
	text  string
}

func cleanSource(req SourceInput) (sourceInput, bool) {
	input := sourceInput{
		title: strings.TrimSpace(req.TitleBn),
		url:   strings.TrimSpace(req.Url),
		kind:  store.SourceKind(req.Kind),
	}
	if req.BodyText != nil {
		input.text = strings.TrimSpace(*req.BodyText)
	}
	ok := validMemberText(input.title, 1, sourceTitleMax) &&
		validLink(input.url) &&
		req.Kind.Valid() &&
		len([]rune(input.text)) <= sourceTextMax
	return input, ok
}
