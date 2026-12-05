package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strings"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/push"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	levelTitleMax    = 60
	levelSubtitleMax = 120
	// The panel offers five steps of difficulty.
	levelDifficultyMax = 5
	// A level needs this many level-up comments before it can be published.
	minLevelComments = 5
	commentTitleMax  = 60
	commentTextMax   = 200
)

var (
	errLevelGone         = refusal{http.StatusNotFound, "level_not_found"}
	errInvalidLevel      = refusal{http.StatusUnprocessableEntity, "invalid_level"}
	errInvalidComment    = refusal{http.StatusUnprocessableEntity, "invalid_comment"}
	errCommentGone       = refusal{http.StatusNotFound, "comment_not_found"}
	errAlreadyLive       = refusal{http.StatusConflict, "level_already_live"}
	errTooFewQuestions   = refusal{http.StatusConflict, "not_enough_questions"}
	errTooFewComments    = refusal{http.StatusConflict, "not_enough_comments"}
	errEarlierLevelDraft = refusal{http.StatusConflict, "earlier_level_not_live"}
)

func (s *Server) AdminListLevels(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).AdminListLevels(r.Context(), s.now().Add(-passRateSpan))
	if err != nil {
		s.internalError(w, r, "list levels", err)
		return
	}
	list := LevelList{MinComments: minLevelComments, Items: make([]LevelRow, 0, len(rows))}
	next := nextLevelToOpen{}
	for _, row := range rows {
		missing := max(row.MinToPublish-row.Approved, 0)
		item := LevelRow{
			Id:           int(row.ID),
			Number:       int(row.Number),
			TitleBn:      row.TitleBn,
			Approved:     int(row.Approved),
			MinToPublish: int(row.MinToPublish),
			Comments:     int(row.Comments),
			Players:      int(row.Players),
			Status:       levelStatus(row.IsPublished, next.is(row.IsPublished), missing),
			Missing:      int(missing),
		}
		if row.Rounds > 0 {
			rate := percent(row.Passed, row.Rounds)
			item.PassPercent = &rate
		}
		if row.IsPublished {
			list.Live++
		} else {
			list.InProgress++
		}
		list.Items = append(list.Items, item)
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func (s *Server) AdminGetLevel(w http.ResponseWriter, r *http.Request, levelId LevelId) {
	s.writeLevel(w, r, http.StatusOK, int32(levelId))
}

func (s *Server) AdminCreateLevel(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req LevelInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	input, ok := cleanLevel(req)
	if !ok {
		s.refused(w, r, "create level", errInvalidLevel)
		return
	}

	var id int32
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		number, err := q.AdminNextLevelNumber(r.Context())
		if err != nil {
			return err
		}
		id, err = q.AdminInsertLevel(r.Context(), store.AdminInsertLevelParams{
			Number:           number,
			TitleBn:          input.titleBn,
			TitleEn:          input.titleEn,
			SubtitleBn:       input.subtitleBn,
			SubtitleEn:       input.subtitleEn,
			TargetDifficulty: input.difficulty,
			Topic:            input.topic,
			Now:              s.now(),
		})
		if err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "level.create",
			summary:    fmt.Sprintf("Added level %d, %s", number, input.titleBn),
			targetType: "level",
			targetID:   fmt.Sprint(number),
		})
	})
	if s.refused(w, r, "create level", err) {
		return
	}
	s.writeLevel(w, r, http.StatusCreated, id)
}

func (s *Server) AdminUpdateLevel(w http.ResponseWriter, r *http.Request, levelId LevelId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req LevelInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	input, ok := cleanLevel(req)
	if !ok {
		s.refused(w, r, "update level", errInvalidLevel)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		level, err := lockLevel(r.Context(), q, int32(levelId))
		if err != nil {
			return err
		}
		if err := q.AdminUpdateLevel(r.Context(), store.AdminUpdateLevelParams{
			ID:               level.ID,
			TitleBn:          input.titleBn,
			TitleEn:          input.titleEn,
			SubtitleBn:       input.subtitleBn,
			SubtitleEn:       input.subtitleEn,
			TargetDifficulty: input.difficulty,
			Topic:            input.topic,
			UpdatedAt:        s.now(),
		}); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, levelChange(level, "level.update", "Edited the details of level %d"))
	})
	if s.refused(w, r, "update level", err) {
		return
	}
	s.writeLevel(w, r, http.StatusOK, int32(levelId))
}

func (s *Server) AdminPublishLevel(w http.ResponseWriter, r *http.Request, levelId LevelId) {
	current, ok := allow(w, r, PublishLevels)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		level, err := lockLevel(r.Context(), q, int32(levelId))
		if err != nil {
			return err
		}
		if level.IsPublished {
			return errAlreadyLive
		}
		if err := publishable(r.Context(), q, level); err != nil {
			return err
		}
		if err := q.AdminPublishLevel(r.Context(), store.AdminPublishLevelParams{ID: level.ID, PublishedAt: ptr(s.now())}); err != nil {
			return err
		}
		title := "নতুন লেভেল এসেছে: লেভেল " + bnNumber(int(level.Number))
		if err := push.EnqueueForAll(r.Context(), q, push.KindNewLevels, title, push.OpensNextRound); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, levelChange(level, "level.publish", "Published level %d"))
	})
	if s.refused(w, r, "publish level", err) {
		return
	}
	s.writeLevel(w, r, http.StatusOK, int32(levelId))
}

// publishable says what still keeps a level from the players, if anything.
func publishable(ctx context.Context, q *store.Queries, level store.Level) error {
	withCounts, err := q.AdminGetLevel(ctx, level.ID)
	if err != nil {
		return err
	}
	if withCounts.Approved < level.MinToPublish {
		return errTooFewQuestions
	}
	comments, err := q.AdminCountLevelComments(ctx, level.ID)
	if err != nil {
		return err
	}
	if comments < minLevelComments {
		return errTooFewComments
	}
	earlier, err := q.AdminCountUnpublishedBelow(ctx, level.Number)
	if err != nil {
		return err
	}
	if earlier > 0 {
		return errEarlierLevelDraft
	}
	return nil
}

func (s *Server) AdminAddLevelComment(w http.ResponseWriter, r *http.Request, levelId LevelId) {
	s.changeComments(w, r, levelId, "level.comment_add", "Added a level-up comment to level %d",
		func(ctx context.Context, q *store.Queries, level store.Level, comment commentInput) error {
			_, err := q.AdminInsertLevelComment(ctx, store.AdminInsertLevelCommentParams{
				LevelID:   level.ID,
				TitleBn:   comment.title,
				TextBn:    comment.text,
				CreatedAt: s.now(),
			})
			return err
		})
}

func (s *Server) AdminUpdateLevelComment(w http.ResponseWriter, r *http.Request, levelId LevelId, commentId CommentId) {
	s.changeComments(w, r, levelId, "level.comment_edit", "Edited a level-up comment of level %d",
		func(ctx context.Context, q *store.Queries, level store.Level, comment commentInput) error {
			changed, err := q.AdminUpdateLevelComment(ctx, store.AdminUpdateLevelCommentParams{
				ID:      commentId,
				LevelID: level.ID,
				TitleBn: comment.title,
				TextBn:  comment.text,
			})
			return oneRow(changed, err, errCommentGone)
		})
}

func (s *Server) AdminRemoveLevelComment(w http.ResponseWriter, r *http.Request, levelId LevelId, commentId CommentId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		level, err := lockLevel(r.Context(), q, int32(levelId))
		if err != nil {
			return err
		}
		// A live level keeps its minimum, or passing it could find no comment to hand out.
		if level.IsPublished {
			comments, err := q.AdminCountLevelComments(r.Context(), level.ID)
			if err != nil {
				return err
			}
			if comments <= minLevelComments {
				return errTooFewComments
			}
		}
		changed, err := q.AdminRetireLevelComment(r.Context(), store.AdminRetireLevelCommentParams{ID: commentId, LevelID: level.ID})
		if err := oneRow(changed, err, errCommentGone); err != nil {
			return err
		}
		if err := q.AdminTouchLevel(r.Context(), store.AdminTouchLevelParams{ID: level.ID, UpdatedAt: s.now()}); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, levelChange(level, "level.comment_remove", "Removed a level-up comment from level %d"))
	})
	if s.refused(w, r, "remove level comment", err) {
		return
	}
	s.writeLevel(w, r, http.StatusOK, int32(levelId))
}

// changeComments adds or edits one level-up comment and answers with the level.
func (s *Server) changeComments(
	w http.ResponseWriter, r *http.Request, levelId LevelId, action, summary string,
	save func(ctx context.Context, q *store.Queries, level store.Level, comment commentInput) error,
) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req LevelCommentInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	comment := commentInput{title: strings.TrimSpace(req.TitleBn), text: strings.TrimSpace(req.TextBn)}
	if !validMemberText(comment.title, 1, commentTitleMax) || !validMemberText(comment.text, 1, commentTextMax) {
		s.refused(w, r, action, errInvalidComment)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		level, err := lockLevel(r.Context(), q, int32(levelId))
		if err != nil {
			return err
		}
		if err := save(r.Context(), q, level, comment); err != nil {
			return err
		}
		if err := q.AdminTouchLevel(r.Context(), store.AdminTouchLevelParams{ID: level.ID, UpdatedAt: s.now()}); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, levelChange(level, action, summary))
	})
	if s.refused(w, r, action, err) {
		return
	}
	s.writeLevel(w, r, http.StatusOK, int32(levelId))
}

type commentInput struct {
	title string
	text  string
}

// lockLevel reads a level for a change, so two members cannot change it at once.
func lockLevel(ctx context.Context, q *store.Queries, id int32) (store.Level, error) {
	level, err := q.AdminGetLevelForUpdate(ctx, id)
	if isNoRows(err) {
		return store.Level{}, errLevelGone
	}
	return level, err
}

// levelChange is the audit entry of a change to a level. The summary takes the level's number.
func levelChange(level store.Level, action, summary string) change {
	return change{
		action:     action,
		summary:    fmt.Sprintf(summary, level.Number),
		targetType: "level",
		targetID:   fmt.Sprint(level.Number),
	}
}

// oneRow turns "no row was changed" into the refusal given.
func oneRow(changed int64, err error, missing refusal) error {
	if err != nil {
		return err
	}
	if changed == 0 {
		return missing
	}
	return nil
}

func (s *Server) writeLevel(w http.ResponseWriter, r *http.Request, status int, id int32) {
	q := store.New(s.db)
	row, err := q.AdminGetLevel(r.Context(), id)
	if isNoRows(err) {
		s.refused(w, r, "load level", errLevelGone)
		return
	}
	if err != nil {
		s.internalError(w, r, "load level", err)
		return
	}
	comments, err := q.AdminListLevelComments(r.Context(), id)
	if err != nil {
		s.internalError(w, r, "load level comments", err)
		return
	}

	earlierDrafts, err := q.AdminCountUnpublishedBelow(r.Context(), row.Level.Number)
	if err != nil {
		s.internalError(w, r, "load earlier levels", err)
		return
	}

	level := row.Level
	out := Level{
		Id:                int(level.ID),
		Number:            int(level.Number),
		TitleBn:           level.TitleBn,
		TitleEn:           level.TitleEn,
		SubtitleBn:        level.SubtitleBn,
		SubtitleEn:        level.SubtitleEn,
		Difficulty:        int(level.TargetDifficulty),
		Topic:             LevelTopic(level.Topic),
		Rounds:            int(level.Rounds),
		QuestionsPerRound: int(level.QuestionsPerRound),
		TimeLimitSeconds:  int(level.TimeLimitSeconds),
		PassPercent:       int(level.PassPercent),
		Status:            levelStatus(level.IsPublished, earlierDrafts == 0, max(level.MinToPublish-row.Approved, 0)),
		Approved:          int(row.Approved),
		Questions:         int(row.Questions),
		MinToPublish:      int(level.MinToPublish),
		MinComments:       minLevelComments,
		Comments:          make([]LevelComment, 0, len(comments)),
		UpdatedAt:         level.UpdatedAt,
	}
	for _, comment := range comments {
		out.Comments = append(out.Comments, LevelComment{Id: comment.ID, TitleBn: comment.TitleBn, TextBn: comment.TextBn})
	}
	httpx.WriteJSON(w, status, out)
}

// levelInput is a level as a member typed it, trimmed and checked.
type levelInput struct {
	titleBn, titleEn       string
	subtitleBn, subtitleEn string
	difficulty             int16
	topic                  string
}

func cleanLevel(req LevelInput) (levelInput, bool) {
	input := levelInput{
		titleBn:    strings.TrimSpace(req.TitleBn),
		titleEn:    strings.TrimSpace(req.TitleEn),
		subtitleBn: strings.TrimSpace(req.SubtitleBn),
		subtitleEn: strings.TrimSpace(req.SubtitleEn),
		topic:      string(req.Topic),
	}
	ok := validMemberText(input.titleBn, 1, levelTitleMax) &&
		validMemberText(input.titleEn, 1, levelTitleMax) &&
		validMemberText(input.subtitleBn, 0, levelSubtitleMax) &&
		validMemberText(input.subtitleEn, 0, levelSubtitleMax) &&
		req.Difficulty >= 1 && req.Difficulty <= levelDifficultyMax &&
		req.Topic.Valid()
	if ok {
		input.difficulty = int16(req.Difficulty)
	}
	return input, ok
}

func ptr[T any](value T) *T { return &value }
