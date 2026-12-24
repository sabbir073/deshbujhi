package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"regexp"
	"strconv"
	"strings"
	"time"

	"github.com/google/uuid"
	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	questionPageDefault = 25
	questionPageMax     = 100
	reviewQueueMax      = 200
)

var (
	errQuestionGone       = refusal{http.StatusNotFound, "question_not_found"}
	errInvalidQuestion    = refusal{http.StatusUnprocessableEntity, "invalid_question"}
	errQuestionIncomplete = refusal{http.StatusUnprocessableEntity, "question_incomplete"}
	errQuestionRetired    = refusal{http.StatusConflict, "question_retired"}
	errNotADraft          = refusal{http.StatusConflict, "not_a_draft"}
	errNotInReview        = refusal{http.StatusConflict, "not_in_review"}
	errNotRetired         = refusal{http.StatusConflict, "not_retired"}
	errOwnQuestion        = refusal{http.StatusForbidden, "own_question"}
	errAlreadyApproved    = refusal{http.StatusConflict, "already_approved_by_you"}
	errNoteRequired       = refusal{http.StatusUnprocessableEntity, "note_required"}
)

// A search for "Q-1182", "q1182" or "1182" looks the question up by its number.
var questionNumberSearch = regexp.MustCompile(`^(?i:q)?-?\s*(\d{1,9})$`)

func (s *Server) AdminListQuestions(w http.ResponseWriter, r *http.Request, params AdminListQuestionsParams) {
	filter := store.AdminListQuestionsParams{
		OfficeKey:    params.Office,
		SourceID:     params.Source,
		WithAreaNote: params.AreaNote != nil && *params.AreaNote,
		ToRecheck:    params.Recheck != nil && *params.Recheck,
		MaxRows:      questionPageDefault,
	}
	if params.Search != nil {
		search := strings.TrimSpace(*params.Search)
		if found := questionNumberSearch.FindStringSubmatch(search); found != nil {
			number, _ := strconv.Atoi(found[1])
			filter.QuestionNumber = ptr(int32(number))
		} else if search != "" {
			filter.Search = &search
		}
	}
	if params.Level != nil {
		filter.LevelNumber = ptr(int32(*params.Level))
	}
	if params.Event != nil && *params.Event != "" {
		filter.EventKey = params.Event
	}
	if params.Type != nil {
		filter.Type = ptr(store.QuestionType(*params.Type))
	}
	if params.Status != nil {
		filter.Status = ptr(storedStatus(*params.Status))
	}
	if params.Limit != nil {
		filter.MaxRows = int32(min(max(*params.Limit, 1), questionPageMax))
	}
	if params.Offset != nil {
		filter.Skip = int32(max(*params.Offset, 0))
	}

	q := store.New(s.db)
	counts, err := q.AdminCountQuestions(r.Context())
	if err != nil {
		s.internalError(w, r, "count questions", err)
		return
	}
	rows, err := q.AdminListQuestions(r.Context(), filter)
	if err != nil {
		s.internalError(w, r, "list questions", err)
		return
	}

	list := QuestionList{Total: int(counts.Total), Approved: int(counts.Approved), Items: make([]QuestionRow, 0, len(rows))}
	for _, row := range rows {
		list.Matching = int(row.Matching)
		list.Items = append(list.Items, QuestionRow{
			Id:             row.ID,
			Number:         int(row.Number),
			PromptBn:       row.PromptBn,
			LevelNumber:    int(row.LevelNumber),
			EventKey:       row.EventKey,
			Type:           QuestionType(row.Type),
			CorrectPercent: correctPercent(row.TimesCorrect, row.TimesAnswered),
			SourceTitle:    row.SourceTitle,
			Origin:         QuestionOrigin(row.Origin),
			Status:         shownStatus(row.Status),
			NeedsRecheck:   row.NeedsRecheck,
			AreaNote:       row.AreaNote,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func (s *Server) AdminGetQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	s.writeQuestion(w, r, http.StatusOK, questionId)
}

func (s *Server) AdminCreateQuestion(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req QuestionInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	input, ok := cleanQuestion(req)
	if !ok {
		s.refused(w, r, "create question", errInvalidQuestion)
		return
	}

	var id uuid.UUID
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		created, err := s.insertQuestion(r.Context(), q, current.member, input, store.QuestionOriginEditor)
		id = created
		return err
	})
	if s.refused(w, r, "create question", err) {
		return
	}
	s.writeQuestion(w, r, http.StatusCreated, id)
}

// insertQuestion saves a new draft with its rows, its first line of history and its audit entry.
func (s *Server) insertQuestion(
	ctx context.Context, q *store.Queries, by store.AdminMember, input questionInput, origin store.QuestionOrigin,
) (uuid.UUID, error) {
	stored, err := s.addQuestion(ctx, q, by, input, origin)
	if err != nil {
		return uuid.Nil, err
	}
	return stored.ID, s.noteQuestion(ctx, q, by, stored, input.levelNumber, "created", "Wrote", "")
}

// addQuestion saves a new draft with its rows and nothing else. The bulk import and the
// AI draft tool save their questions through it and write their own history.
func (s *Server) addQuestion(
	ctx context.Context, q *store.Queries, by store.AdminMember, input questionInput, origin store.QuestionOrigin,
) (store.Question, error) {
	levelID, err := checkLinks(ctx, q, input)
	if err != nil {
		return store.Question{}, err
	}
	now := s.now()
	created, err := q.AdminInsertQuestion(ctx, store.AdminInsertQuestionParams{
		LevelID:       levelID,
		EventKey:      input.eventKey,
		Type:          input.content.kind,
		PromptBn:      input.promptBn,
		PromptEn:      nilIfEmpty(input.promptEn),
		ExplanationBn: input.explanation,
		ActionCard:    encodeAction(input.action),
		Difficulty:    input.difficulty,
		SourceID:      input.sourceID,
		SourceRef:     input.sourceRef,
		SourceQuote:   input.sourceQuote,
		OfficeKey:     input.officeKey,
		AreaNote:      input.areaNote,
		CheckedOn:     dayOrNil(input.checkedOn),
		Origin:        origin,
		WrittenBy:     &by.ID,
		SubjectKey:    input.subjectKey,
		Now:           now,
	})
	if err != nil {
		return store.Question{}, err
	}
	if err := saveItems(ctx, q, created.ID, nil, input.content.rows()); err != nil {
		return store.Question{}, err
	}
	return store.Question{ID: created.ID, Number: created.Number, Version: 1, EventKey: input.eventKey}, nil
}

func (s *Server) AdminUpdateQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req QuestionInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	input, ok := cleanQuestion(req)
	if !ok {
		s.refused(w, r, "update question", errInvalidQuestion)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		ctx := r.Context()
		locked, err := lockQuestion(ctx, q, questionId)
		if err != nil {
			return err
		}
		question := locked.Question
		if question.Status == store.QuestionStatusRetired {
			return errQuestionRetired
		}
		levelID, err := checkLinks(ctx, q, input)
		if err != nil {
			return err
		}
		// An approved question leaves the rounds until its new version is approved.
		status := question.Status
		if status == store.QuestionStatusPublished {
			status = store.QuestionStatusDraft
		}
		err = q.AdminUpdateQuestion(ctx, store.AdminUpdateQuestionParams{
			ID:            question.ID,
			LevelID:       levelID,
			EventKey:      input.eventKey,
			Type:          input.content.kind,
			PromptBn:      input.promptBn,
			PromptEn:      nilIfEmpty(input.promptEn),
			ExplanationBn: input.explanation,
			ActionCard:    encodeAction(input.action),
			Difficulty:    input.difficulty,
			SourceID:      input.sourceID,
			SourceRef:     input.sourceRef,
			SourceQuote:   input.sourceQuote,
			OfficeKey:     input.officeKey,
			AreaNote:      input.areaNote,
			CheckedOn:     dayOrNil(input.checkedOn),
			Status:        status,
			WrittenBy:     &current.member.ID,
			SubjectKey:    input.subjectKey,
			Now:           s.now(),
		})
		if err != nil {
			return err
		}
		existing, err := q.AdminListQuestionItems(ctx, question.ID)
		if err != nil {
			return err
		}
		if err := saveItems(ctx, q, question.ID, existing, input.content.rows()); err != nil {
			return err
		}
		question.Version++
		question.EventKey = input.eventKey
		return s.noteQuestion(ctx, q, current.member, question, input.levelNumber, "edited", "Edited", "")
	})
	if s.refused(w, r, "update question", err) {
		return
	}
	s.writeQuestion(w, r, http.StatusOK, questionId)
}

func (s *Server) AdminSubmitQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	s.changeQuestion(w, r, questionId, WriteQuestions, func(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow) error {
		question := locked.Question
		if question.Status != store.QuestionStatusDraft {
			return errNotADraft
		}
		items, err := q.AdminListQuestionItems(ctx, question.ID)
		if err != nil {
			return err
		}
		if missing := missingForReview(question.ExplanationBn, question.SourceID, contentOf(question.Type, items)); missing != "" {
			return errQuestionIncomplete.because(missing)
		}
		if err := q.AdminSendQuestionToReview(ctx, store.AdminSendQuestionToReviewParams{ID: question.ID, Now: s.now()}); err != nil {
			return err
		}
		return s.noteQuestion(ctx, q, by, question, locked.LevelNumber, "sent_to_review", "Sent to review", "")
	})
}

func (s *Server) AdminRetireQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	s.changeQuestion(w, r, questionId, WriteQuestions, func(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow) error {
		if locked.Question.Status == store.QuestionStatusRetired {
			return errQuestionRetired
		}
		if err := s.moveOutOfReview(ctx, q, locked.Question.ID, store.QuestionStatusRetired, ""); err != nil {
			return err
		}
		return s.noteQuestion(ctx, q, by, locked.Question, locked.LevelNumber, "retired", "Retired", "")
	})
}

func (s *Server) AdminRestoreQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	s.changeQuestion(w, r, questionId, WriteQuestions, func(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow) error {
		if locked.Question.Status != store.QuestionStatusRetired {
			return errNotRetired
		}
		if err := s.moveOutOfReview(ctx, q, locked.Question.ID, store.QuestionStatusDraft, ""); err != nil {
			return err
		}
		return s.noteQuestion(ctx, q, by, locked.Question, locked.LevelNumber, "restored", "Restored", "")
	})
}

func (s *Server) AdminAssignQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	s.changeQuestion(w, r, questionId, ApproveQuestions, func(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow) error {
		if locked.Question.Status != store.QuestionStatusInReview {
			return errNotInReview
		}
		// Taking a question from the queue changes nothing a player sees, so it is not logged.
		return q.AdminAssignQuestion(ctx, store.AdminAssignQuestionParams{ID: locked.Question.ID, MemberID: &by.ID, Now: s.now()})
	})
}

func (s *Server) AdminReviewQuestion(w http.ResponseWriter, r *http.Request, questionId QuestionId) {
	var req ReviewDecision
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	note := strings.TrimSpace(req.Note)
	if !req.Decision.Valid() || !within(note, reviewNoteMax) {
		s.refused(w, r, "review question", errInvalidQuestion)
		return
	}

	s.changeQuestion(w, r, questionId, ApproveQuestions, func(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow) error {
		question := locked.Question
		if question.Status != store.QuestionStatusInReview {
			return errNotInReview
		}
		switch req.Decision {
		case SendBack:
			if note == "" {
				return errNoteRequired
			}
			if err := s.moveOutOfReview(ctx, q, question.ID, store.QuestionStatusDraft, note); err != nil {
				return err
			}
			return s.noteQuestion(ctx, q, by, question, locked.LevelNumber, "sent_back", "Sent back", note)
		case Reject:
			if err := s.moveOutOfReview(ctx, q, question.ID, store.QuestionStatusRetired, note); err != nil {
				return err
			}
			return s.noteQuestion(ctx, q, by, question, locked.LevelNumber, "rejected", "Rejected", note)
		default:
			return s.approve(ctx, q, by, locked, note)
		}
	})
}

// approve gives a question one approval. That publishes it, except on a law level,
// where the first approval only sends it on to a second reviewer.
func (s *Server) approve(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow, note string) error {
	question := locked.Question
	if question.WrittenBy != nil && *question.WrittenBy == by.ID {
		return errOwnQuestion
	}
	now := s.now()
	if needsTwoApprovals(locked.LevelTopic) {
		if question.FirstApproval == nil {
			err := q.AdminGiveFirstApproval(ctx, store.AdminGiveFirstApprovalParams{ID: question.ID, MemberID: &by.ID, Now: now})
			if err != nil {
				return err
			}
			return s.noteQuestion(ctx, q, by, question, locked.LevelNumber, "first_approval", "Gave the first approval to", note)
		}
		if *question.FirstApproval == by.ID {
			return errAlreadyApproved
		}
	}
	err := q.AdminApproveQuestion(ctx, store.AdminApproveQuestionParams{ID: question.ID, Now: now, Today: ptr(game.DhakaDay(now))})
	if err != nil {
		return err
	}
	return s.noteQuestion(ctx, q, by, question, locked.LevelNumber, "approved", "Approved", note)
}

// needsTwoApprovals reports whether a level teaches rights, laws or the state.
// A wrong answer there does the most harm, so two people check each question.
func needsTwoApprovals(levelTopic string) bool {
	return levelTopic == string(Rights) || levelTopic == string(State)
}

func (s *Server) moveOutOfReview(ctx context.Context, q *store.Queries, id uuid.UUID, status store.QuestionStatus, note string) error {
	return q.AdminMoveQuestionOutOfReview(ctx, store.AdminMoveQuestionOutOfReviewParams{
		ID: id, Status: status, ReviewNote: note, Now: s.now(),
	})
}

// changeQuestion runs one change of a question's state and answers with the question.
func (s *Server) changeQuestion(
	w http.ResponseWriter, r *http.Request, id uuid.UUID, permission Permission,
	change func(ctx context.Context, q *store.Queries, by store.AdminMember, locked store.AdminLockQuestionRow) error,
) {
	current, ok := allow(w, r, permission)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		locked, err := lockQuestion(r.Context(), q, id)
		if err != nil {
			return err
		}
		return change(r.Context(), q, current.member, locked)
	})
	if s.refused(w, r, "change question", err) {
		return
	}
	s.writeQuestion(w, r, http.StatusOK, id)
}

func lockQuestion(ctx context.Context, q *store.Queries, id uuid.UUID) (store.AdminLockQuestionRow, error) {
	locked, err := q.AdminLockQuestion(ctx, id)
	if isNoRows(err) {
		return locked, errQuestionGone
	}
	return locked, err
}

// placeOf finds where a question belongs: it gives the id of its level, or nothing
// for a question of a special day.
func placeOf(ctx context.Context, q *store.Queries, input questionInput) (*int32, error) {
	if input.eventKey != nil {
		_, err := q.GetEvent(ctx, *input.eventKey)
		if isNoRows(err) {
			return nil, errInvalidQuestion.because("This special day does not exist.")
		}
		return nil, err
	}
	level, err := q.GetLevelByNumber(ctx, input.levelNumber)
	if isNoRows(err) {
		return nil, errInvalidQuestion.because("This level does not exist.")
	}
	if err != nil {
		return nil, err
	}
	return &level.ID, nil
}

// checkLinks makes sure the level or special day, the source and the office of a question
// exist, and gives the id of the level.
func checkLinks(ctx context.Context, q *store.Queries, input questionInput) (*int32, error) {
	levelID, err := placeOf(ctx, q, input)
	if err != nil {
		return nil, err
	}
	if input.sourceID != nil {
		exists, err := q.AdminSourceExists(ctx, *input.sourceID)
		if err != nil {
			return nil, err
		}
		if !exists {
			return nil, errInvalidQuestion.because("This source does not exist any more.")
		}
	}
	if input.officeKey != nil {
		exists, err := q.AdminOfficeExists(ctx, *input.officeKey)
		if err != nil {
			return nil, err
		}
		if !exists {
			return nil, errInvalidQuestion.because("This office does not exist any more.")
		}
	}
	if input.subjectKey != nil {
		exists, err := q.AdminSubjectExists(ctx, *input.subjectKey)
		if err != nil {
			return nil, err
		}
		if !exists {
			return nil, errInvalidQuestion.because("There is no subject with this key.")
		}
	}
	return levelID, nil
}

// saveItems makes the stored rows of a question equal to the wanted ones. Rows that
// exist are changed in place, so a round that is being played keeps its answers.
func saveItems(ctx context.Context, q *store.Queries, questionID uuid.UUID, existing []store.QuestionItem, wanted []itemRow) error {
	for i, row := range wanted {
		var err error
		if i < len(existing) {
			err = q.AdminUpdateQuestionItem(ctx, store.AdminUpdateQuestionItemParams{
				ID: existing[i].ID, TextBn: row.text, SortOrder: row.sortOrder, IsCorrect: row.isCorrect,
				CorrectPosition: row.correctPosition, PairKey: row.pairKey, PairSide: row.pairSide,
			})
		} else {
			err = q.AdminInsertQuestionItem(ctx, store.AdminInsertQuestionItemParams{
				QuestionID: questionID, TextBn: row.text, SortOrder: row.sortOrder, IsCorrect: row.isCorrect,
				CorrectPosition: row.correctPosition, PairKey: row.pairKey, PairSide: row.pairSide,
			})
		}
		if err != nil {
			return err
		}
	}
	if len(existing) <= len(wanted) {
		return nil
	}
	surplus := make([]uuid.UUID, 0, len(existing)-len(wanted))
	for _, item := range existing[len(wanted):] {
		surplus = append(surplus, item.ID)
	}
	return q.AdminDeleteQuestionItems(ctx, surplus)
}

// noteQuestion writes one step of a question to its history and to the audit log.
// verb starts the audit line, such as "Approved" in "Approved question Q-12 of level 4".
// A question of a special day names its day instead of a level.
func (s *Server) noteQuestion(
	ctx context.Context, q *store.Queries, by store.AdminMember, question store.Question, levelNumber int32, action, verb, note string,
) error {
	if err := s.addHistory(ctx, q, by, question, action, note); err != nil {
		return err
	}
	place := fmt.Sprintf("level %d", levelNumber)
	if question.EventKey != nil {
		place = "special day " + *question.EventKey
	}
	return s.record(ctx, q, by, change{
		action:     "question." + action,
		summary:    fmt.Sprintf("%s question Q-%d of %s", verb, question.Number, place),
		reason:     note,
		targetType: "question",
		targetID:   question.ID.String(),
	})
}

// sendNewToReview saves a finished question that did not come from the editor and puts
// it in the review queue. The caller writes one audit entry for the whole batch.
func (s *Server) sendNewToReview(
	ctx context.Context, q *store.Queries, by store.AdminMember, input questionInput, origin store.QuestionOrigin,
) error {
	question, err := s.addQuestion(ctx, q, by, input, origin)
	if err != nil {
		return err
	}
	if err := s.addHistory(ctx, q, by, question, "created", ""); err != nil {
		return err
	}
	if err := q.AdminSendQuestionToReview(ctx, store.AdminSendQuestionToReviewParams{ID: question.ID, Now: s.now()}); err != nil {
		return err
	}
	return s.addHistory(ctx, q, by, question, "sent_to_review", "")
}

// addHistory writes one line of the history of a question.
func (s *Server) addHistory(
	ctx context.Context, q *store.Queries, by store.AdminMember, question store.Question, action, note string,
) error {
	return q.AdminInsertQuestionHistory(ctx, store.AdminInsertQuestionHistoryParams{
		QuestionID: question.ID,
		Version:    question.Version,
		Action:     action,
		MemberID:   &by.ID,
		MemberName: by.Name,
		MemberRole: by.Role,
		Note:       note,
		CreatedAt:  s.now(),
	})
}

func (s *Server) writeQuestion(w http.ResponseWriter, r *http.Request, status int, id uuid.UUID) {
	q := store.New(s.db)
	row, err := q.AdminGetQuestion(r.Context(), id)
	if isNoRows(err) {
		s.refused(w, r, "load question", errQuestionGone)
		return
	}
	if err != nil {
		s.internalError(w, r, "load question", err)
		return
	}
	items, err := q.AdminListQuestionItems(r.Context(), id)
	if err != nil {
		s.internalError(w, r, "load question items", err)
		return
	}
	history, err := q.AdminListQuestionHistory(r.Context(), id)
	if err != nil {
		s.internalError(w, r, "load question history", err)
		return
	}
	httpx.WriteJSON(w, status, toQuestion(row, items, history))
}

func toQuestion(row store.AdminGetQuestionRow, items []store.QuestionItem, history []store.AdminListQuestionHistoryRow) Question {
	stored := row.Question
	content := contentOf(stored.Type, items)
	question := Question{
		Id:                stored.ID,
		Number:            int(stored.Number),
		Type:              QuestionType(stored.Type),
		Status:            shownStatus(stored.Status),
		Origin:            QuestionOrigin(stored.Origin),
		Version:           int(stored.Version),
		LevelNumber:       int(row.LevelNumber),
		EventKey:          stored.EventKey,
		LevelTitleBn:      row.LevelTitleBn,
		PromptBn:          stored.PromptBn,
		ExplanationBn:     stored.ExplanationBn,
		ActionBn:          decodeAction(stored.ActionCard),
		Options:           content.options,
		Steps:             content.steps,
		Pairs:             content.pairs,
		Difficulty:        int(min(stored.Difficulty, maxQuestionDifficulty)),
		SourceId:          stored.SourceID,
		SourceRef:         stored.SourceRef,
		SourceQuote:       stored.SourceQuote,
		SourceTitle:       row.SourceTitle,
		SourceUrl:         row.SourceUrl,
		OfficeKey:         stored.OfficeKey,
		AreaNote:          stored.AreaNote,
		NeedsRecheck:      stored.NeedsRecheck,
		ReviewNote:        stored.ReviewNote,
		WrittenBy:         memberRef(stored.WrittenBy, row.WrittenByName),
		AssignedTo:        memberRef(stored.AssignedTo, row.AssignedToName),
		FirstApproval:     memberRef(stored.FirstApproval, row.FirstApprovalName),
		NeedsTwoApprovals: needsTwoApprovals(row.LevelTopic),
		CorrectPercent:    correctPercent(stored.TimesCorrect, stored.TimesAnswered),
		TimesAnswered:     int(stored.TimesAnswered),
		UpdatedAt:         stored.UpdatedAt,
		History:           make([]QuestionEvent, 0, len(history)),
	}
	if stored.PromptEn != nil {
		question.PromptEn = *stored.PromptEn
	}
	if stored.CheckedOn != nil {
		question.CheckedOn = &openapi_types.Date{Time: *stored.CheckedOn}
	}
	for _, step := range history {
		question.History = append(question.History, QuestionEvent{
			Version: int(step.Version), Action: step.Action, MemberName: step.MemberName, Note: step.Note, At: step.CreatedAt,
		})
	}
	return question
}

func (s *Server) AdminGetReviewQueue(w http.ResponseWriter, r *http.Request) {
	q := store.New(s.db)
	waiting, err := q.AdminCountReviewQueue(r.Context())
	if err != nil {
		s.internalError(w, r, "count review queue", err)
		return
	}
	rows, err := q.AdminListReviewQueue(r.Context(), reviewQueueMax)
	if err != nil {
		s.internalError(w, r, "list review queue", err)
		return
	}
	queue := ReviewQueue{Waiting: int(waiting), Items: make([]ReviewItem, 0, len(rows))}
	for i, row := range rows {
		if i == 0 {
			// The list starts with the question that waits longest.
			queue.OldestAt = &row.SubmittedAt
		}
		queue.Items = append(queue.Items, ReviewItem{
			Id:            row.ID,
			PromptBn:      row.PromptBn,
			LevelNumber:   int(row.LevelNumber),
			EventKey:      row.EventKey,
			Origin:        QuestionOrigin(row.Origin),
			SubmittedAt:   row.SubmittedAt,
			AssignedTo:    memberRef(row.AssignedTo, row.AssignedToName),
			FirstApproved: row.FirstApproved,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, queue)
}

// The panel calls a published question "approved": it is in the game once its level is live.
func shownStatus(status store.QuestionStatus) QuestionStatus {
	if status == store.QuestionStatusPublished {
		return QuestionStatusApproved
	}
	return QuestionStatus(status)
}

func storedStatus(status QuestionStatus) store.QuestionStatus {
	if status == QuestionStatusApproved {
		return store.QuestionStatusPublished
	}
	return store.QuestionStatus(status)
}

// correctPercent is how often a question was answered right, or nil while nobody answered it.
func correctPercent(correct, answered int32) *int {
	if answered == 0 {
		return nil
	}
	return ptr(percent(correct, answered))
}

func memberRef(id *uuid.UUID, name string) *MemberRef {
	if id == nil {
		return nil
	}
	return &MemberRef{Id: *id, Name: name}
}

func dayOrNil(day *openapi_types.Date) *time.Time {
	if day == nil {
		return nil
	}
	return &day.Time
}
