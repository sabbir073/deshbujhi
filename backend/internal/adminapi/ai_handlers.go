package adminapi

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"strings"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/aidraft"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	maxAiDrafts  = 20
	aiSectionMax = 200
	// How long the model gets to answer.
	aiRunTimeout = 5 * time.Minute
	// A run that still says "running" after this long went down with the server that
	// carried it. The panel shows it as failed, and the member can start another.
	aiRunGivenUp = 10 * time.Minute
	// How long saving the answer may take.
	aiSaveTimeout = 30 * time.Second

	aiRunning = "running"
	aiDone    = "done"
	aiFailed  = "failed"
)

var (
	errAiUnavailable    = refusal{http.StatusServiceUnavailable, "ai_unavailable"}
	errInvalidAiRequest = refusal{http.StatusUnprocessableEntity, "invalid_ai_request"}
	errSourceHasNoText  = refusal{http.StatusUnprocessableEntity, "source_has_no_text"}
	errAiDraftRunning   = refusal{http.StatusConflict, "ai_draft_running"}
	errDraftGone        = refusal{http.StatusNotFound, "draft_not_found"}
	errNothingKept      = refusal{http.StatusUnprocessableEntity, "nothing_kept"}
	errDraftIncomplete  = refusal{http.StatusUnprocessableEntity, "draft_incomplete"}
)

// storedDraft is how a draft is kept in the database.
type storedDraft struct {
	Question QuestionInput `json:"question"`
	// QuoteFound tells whether the quoted passage stands in the text of the source.
	QuoteFound bool `json:"quote_found"`
}

// draftJob is everything a run needs once the request that started it is answered.
type draftJob struct {
	memberID  uuid.UUID
	startedAt time.Time
	source    store.Source
	level     store.Level
	request   aidraft.Request
}

func (s *Server) AdminGetAiDrafts(w http.ResponseWriter, r *http.Request) {
	s.writeAiBoard(w, r, http.StatusOK, sessionFrom(r.Context()).member.ID)
}

func (s *Server) AdminStartAiDrafts(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	if s.opts.Drafter == nil {
		s.refused(w, r, "start ai drafts", errAiUnavailable)
		return
	}
	var req AiDraftRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	section := strings.TrimSpace(req.Section)
	types, ok := wantedTypes(req.Types)
	if !ok || req.Count < 1 || req.Count > maxAiDrafts || !within(section, aiSectionMax) {
		s.refused(w, r, "start ai drafts", errInvalidAiRequest)
		return
	}

	ctx := r.Context()
	// The database keeps moments to the microsecond, and the run is found by this one again.
	now := s.now().Truncate(time.Microsecond)
	job := draftJob{memberID: current.member.ID, startedAt: now}
	err := s.inTx(ctx, func(q *store.Queries) error {
		source, err := q.AdminGetSource(ctx, req.SourceId)
		if isNoRows(err) {
			return errInvalidAiRequest.because("This source does not exist any more.")
		}
		if err != nil {
			return err
		}
		if strings.TrimSpace(source.Source.BodyText) == "" {
			return errSourceHasNoText
		}
		level, err := q.GetLevelByNumber(ctx, int32(req.LevelNumber))
		if isNoRows(err) {
			return errInvalidAiRequest.because("This level does not exist.")
		}
		if err != nil {
			return err
		}
		last, err := q.AdminLockAiDraftRun(ctx, current.member.ID)
		if err != nil && !isNoRows(err) {
			return err
		}
		if err == nil && last.Status == aiRunning && now.Sub(last.StartedAt) < aiRunGivenUp {
			return errAiDraftRunning
		}

		err = q.AdminStartAiDraftRun(ctx, store.AdminStartAiDraftRunParams{
			MemberID: current.member.ID,
			SourceID: source.Source.ID,
			LevelID:  level.ID,
			Section:  section,
			Types:    types,
			Wanted:   int16(req.Count),
			Now:      now,
		})
		if err != nil {
			return err
		}
		job.source, job.level = source.Source, level
		job.request = aidraft.Request{
			SourceTitle: source.Source.TitleBn,
			SourceText:  source.Source.BodyText,
			Section:     section,
			LevelTitle:  level.TitleBn,
			Types:       types,
			Count:       req.Count,
		}
		return q.AdminDeleteUndecidedAiDrafts(ctx, current.member.ID)
	})
	if s.refused(w, r, "start ai drafts", err) {
		return
	}

	s.background.Add(1)
	go s.runAiDrafts(job)
	s.writeAiBoard(w, r, http.StatusAccepted, current.member.ID)
}

// runAiDrafts asks the model and saves what it wrote. It runs after the request that
// started it was answered, so it has its own time limits.
func (s *Server) runAiDrafts(job draftJob) {
	defer s.background.Done()
	ctx, cancel := context.WithTimeout(context.Background(), aiRunTimeout)
	written, err := s.opts.Drafter.Draft(ctx, job.request)
	cancel()

	var drafts []storedDraft
	failure := ""
	switch {
	case errors.Is(err, aidraft.ErrRefused):
		failure = "refused"
	case errors.Is(err, aidraft.ErrCutOff):
		failure = "cut_off"
	case errors.Is(err, context.DeadlineExceeded):
		failure = "timed_out"
	case err != nil:
		failure = "failed"
		s.logger.Error("draft questions with ai", "err", err)
	default:
		if drafts = usableDrafts(written, job); len(drafts) == 0 {
			failure = "nothing_usable"
		}
	}

	ctx, cancel = context.WithTimeout(context.Background(), aiSaveTimeout)
	defer cancel()
	err = s.inTx(ctx, func(q *store.Queries) error {
		status := aiDone
		if failure != "" {
			status = aiFailed
		}
		finished, err := q.AdminFinishAiDraftRun(ctx, store.AdminFinishAiDraftRunParams{
			MemberID:  job.memberID,
			StartedAt: job.startedAt,
			Status:    status,
			Failure:   failure,
			Now:       s.now(),
		})
		// The member started another run in the meantime. This answer is not wanted any more.
		if err != nil || finished == 0 {
			return err
		}
		for _, draft := range drafts {
			packed, err := json.Marshal(draft)
			if err != nil {
				return err
			}
			err = q.AdminInsertAiDraft(ctx, store.AdminInsertAiDraftParams{
				MemberID: job.memberID, SourceID: job.source.ID, LevelID: job.level.ID, Draft: packed, Now: s.now(),
			})
			if err != nil {
				return err
			}
		}
		return nil
	})
	if err != nil {
		s.logger.Error("save ai drafts", "err", err)
	}
}

// usableDrafts turns what the model wrote into drafts the editor can open. A draft that
// breaks a rule of its type is left out, and so is anything beyond the number asked for.
func usableDrafts(written []aidraft.Draft, job draftJob) []storedDraft {
	drafts := make([]storedDraft, 0, len(written))
	for _, draft := range written {
		if len(drafts) == job.request.Count {
			break
		}
		question := QuestionInput{
			Type:          QuestionType(draft.Type),
			LevelNumber:   int(job.level.Number),
			PromptBn:      draft.PromptBn,
			ExplanationBn: draft.ExplanationBn,
			ActionBn:      draft.ActionBn,
			Options:       make([]QuestionOption, 0, len(draft.Options)),
			Steps:         append([]string{}, draft.Steps...),
			Pairs:         make([]QuestionPair, 0, len(draft.Pairs)),
			Difficulty:    min(max(draft.Difficulty, 1), maxQuestionDifficulty),
			SourceId:      &job.source.ID,
			SourceRef:     draft.SourceRef,
			SourceQuote:   draft.SourceQuote,
		}
		for _, option := range draft.Options {
			question.Options = append(question.Options, QuestionOption{TextBn: option.TextBn, Correct: option.Correct})
		}
		for _, pair := range draft.Pairs {
			question.Pairs = append(question.Pairs, QuestionPair{LeftBn: pair.LeftBn, RightBn: pair.RightBn})
		}
		if _, ok := cleanQuestion(question); !ok {
			continue
		}
		drafts = append(drafts, storedDraft{Question: question, QuoteFound: quoteStands(job.source.BodyText, draft.SourceQuote)})
	}
	return drafts
}

func (s *Server) AdminUpdateAiDraft(w http.ResponseWriter, r *http.Request, draftId DraftId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req AiDraftUpdate
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	if !req.Decision.Valid() {
		s.refused(w, r, "update ai draft", errInvalidQuestion)
		return
	}

	ctx := r.Context()
	var answer AiDraft
	err := s.inTx(ctx, func(q *store.Queries) error {
		saved, err := q.AdminLockAiDraft(ctx, store.AdminLockAiDraftParams{ID: draftId, MemberID: current.member.ID})
		if isNoRows(err) {
			return errDraftGone
		}
		if err != nil {
			return err
		}
		var before storedDraft
		if err := json.Unmarshal(saved.Draft, &before); err != nil {
			return err
		}
		// A draft stays with the level and the source it was written for.
		question := req.Question
		question.LevelNumber, question.SourceId = before.Question.LevelNumber, before.Question.SourceId
		input, ok := cleanQuestion(question)
		if !ok {
			return errInvalidQuestion
		}
		if _, err := checkLinks(ctx, q, input); err != nil {
			return err
		}
		source, err := q.AdminGetSource(ctx, saved.SourceID)
		if err != nil {
			return err
		}
		after := storedDraft{Question: question, QuoteFound: quoteStands(source.Source.BodyText, question.SourceQuote)}
		packed, err := json.Marshal(after)
		if err != nil {
			return err
		}
		answer = AiDraft{Id: saved.ID, Decision: req.Decision, Question: after.Question, QuoteFound: after.QuoteFound}
		return q.AdminUpdateAiDraft(ctx, store.AdminUpdateAiDraftParams{ID: saved.ID, Draft: packed, Decision: string(req.Decision)})
	})
	if s.refused(w, r, "update ai draft", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, answer)
}

func (s *Server) AdminSendAiDrafts(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	ctx := r.Context()
	sent := 0
	err := s.inTx(ctx, func(q *store.Queries) error {
		kept, err := q.AdminLockKeptAiDrafts(ctx, current.member.ID)
		if err != nil {
			return err
		}
		if len(kept) == 0 {
			return errNothingKept
		}
		ids := make([]uuid.UUID, 0, len(kept))
		for _, saved := range kept {
			var draft storedDraft
			if err := json.Unmarshal(saved.Draft, &draft); err != nil {
				return err
			}
			input, ok := cleanQuestion(draft.Question)
			if !ok {
				return errDraftIncomplete.because(fmt.Sprintf("Open the draft %q and check it.", draft.Question.PromptBn))
			}
			if missing := missingForReview(input.explanation, input.sourceID, input.content); missing != "" {
				return errDraftIncomplete.because(fmt.Sprintf("The draft %q is not finished. %s", input.promptBn, missing))
			}
			if err := s.sendNewToReview(ctx, q, current.member, input, store.QuestionOriginAi); err != nil {
				return err
			}
			ids = append(ids, saved.ID)
		}
		if err := q.AdminDeleteAiDrafts(ctx, ids); err != nil {
			return err
		}
		sent = len(ids)
		return s.record(ctx, q, current.member, change{
			action:  "question.ai_drafts",
			summary: fmt.Sprintf("Sent %d AI drafts to review", sent),
		})
	})
	if s.refused(w, r, "send ai drafts", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, AiDraftsSent{Sent: sent})
}

func (s *Server) writeAiBoard(w http.ResponseWriter, r *http.Request, status int, memberID uuid.UUID) {
	ctx := r.Context()
	q := store.New(s.db)
	board := AiDraftBoard{Available: s.opts.Drafter != nil, Drafts: []AiDraft{}}

	run, err := q.AdminGetAiDraftRun(ctx, memberID)
	if err != nil && !isNoRows(err) {
		s.internalError(w, r, "load ai draft run", err)
		return
	}
	if err == nil {
		shown := AiDraftRun{
			Status:      AiDraftRunStatus(run.Status),
			Failure:     run.Failure,
			SourceId:    run.SourceID,
			Section:     run.Section,
			LevelNumber: int(run.LevelNumber),
			Types:       make([]QuestionType, 0, len(run.Types)),
			Count:       int(run.Wanted),
			StartedAt:   run.StartedAt,
			FinishedAt:  run.FinishedAt,
		}
		for _, kind := range run.Types {
			shown.Types = append(shown.Types, QuestionType(kind))
		}
		if run.Status == aiRunning && s.now().Sub(run.StartedAt) >= aiRunGivenUp {
			shown.Status, shown.Failure = AiDraftRunStatus(aiFailed), "timed_out"
		}
		board.Run = &shown
	}

	saved, err := q.AdminListAiDrafts(ctx, memberID)
	if err != nil {
		s.internalError(w, r, "list ai drafts", err)
		return
	}
	for _, row := range saved {
		var draft storedDraft
		if err := json.Unmarshal(row.Draft, &draft); err != nil {
			s.internalError(w, r, "read ai draft", err)
			return
		}
		board.Drafts = append(board.Drafts, AiDraft{
			Id: row.ID, Decision: AiDraftDecision(row.Decision), Question: draft.Question, QuoteFound: draft.QuoteFound,
		})
	}
	httpx.WriteJSON(w, status, board)
}

// wantedTypes checks the kinds of question of a request and drops the ones named twice.
func wantedTypes(asked []QuestionType) ([]string, bool) {
	types := make([]string, 0, len(asked))
	seen := map[QuestionType]bool{}
	for _, kind := range asked {
		if !kind.Valid() {
			return nil, false
		}
		if !seen[kind] {
			seen[kind] = true
			types = append(types, string(kind))
		}
	}
	return types, len(types) > 0
}

// quoteStands tells whether a quoted passage stands in the text of the source.
// Line breaks and runs of spaces do not count, as pasting changes them.
func quoteStands(sourceText, quote string) bool {
	quote = strings.Join(strings.Fields(quote), " ")
	return quote != "" && strings.Contains(strings.Join(strings.Fields(sourceText), " "), quote)
}
