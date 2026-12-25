package httpapi

import (
	"errors"
	"net/http"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

// playProblems maps every rule the game can refuse on to a status and a stable code.
var playProblems = []struct {
	err    error
	status int
	code   string
}{
	{game.ErrPlayerNotFound, http.StatusUnauthorized, "account_unavailable"},
	{game.ErrLevelNotFound, http.StatusNotFound, "level_not_found"},
	{game.ErrLevelComingSoon, http.StatusNotFound, "level_coming_soon"},
	{game.ErrLevelLocked, http.StatusForbidden, "level_locked"},
	{game.ErrLevelNotReady, http.StatusConflict, "level_not_ready"},
	{game.ErrRoundNotFound, http.StatusNotFound, "round_not_found"},
	{game.ErrRoundLocked, http.StatusForbidden, "round_locked"},
	{game.ErrAttemptInProgress, http.StatusConflict, "attempt_in_progress"},
	{game.ErrAttemptNotFound, http.StatusNotFound, "attempt_not_found"},
	{game.ErrNoActiveAttempt, http.StatusNotFound, "no_active_attempt"},
	{game.ErrAttemptSubmitted, http.StatusConflict, "attempt_submitted"},
	{game.ErrAttemptRunning, http.StatusConflict, "attempt_not_submitted"},
	{game.ErrDeadlinePassed, http.StatusConflict, "deadline_passed"},
	{game.ErrInvalidAnswers, http.StatusBadRequest, "invalid_answers"},
	{game.ErrNoMistakes, http.StatusNotFound, "no_mistakes"},
	{game.ErrQuestionNotFound, http.StatusNotFound, "question_not_found"},
	{game.ErrInvalidReport, http.StatusUnprocessableEntity, "invalid_report"},
	{game.ErrDistrictNotFound, http.StatusNotFound, "district_not_found"},
	{game.ErrPlayerHidden, http.StatusNotFound, "player_not_found"},
	{game.ErrCannotAddSelf, http.StatusUnprocessableEntity, "cannot_add_self"},
	{game.ErrFriendLimit, http.StatusConflict, "friend_limit"},
	{game.ErrNoFriendRequest, http.StatusNotFound, "friend_request_not_found"},
	{game.ErrSearchTooShort, http.StatusUnprocessableEntity, "search_too_short"},
	{game.ErrItemNotFound, http.StatusNotFound, "item_not_found"},
	{game.ErrNotEnoughCoins, http.StatusConflict, "not_enough_coins"},
	{game.ErrAlreadyOwned, http.StatusConflict, "already_owned"},
	{game.ErrShieldLimit, http.StatusConflict, "shield_limit"},
	{game.ErrFrameNotOwned, http.StatusConflict, "frame_not_owned"},
	{game.ErrDailyNotReady, http.StatusNotFound, "daily_not_ready"},
	{game.ErrDuelNotFound, http.StatusNotFound, "duel_not_found"},
	{game.ErrAnnouncementNotFound, http.StatusNotFound, "announcement_not_found"},
	{game.ErrDuelSelf, http.StatusUnprocessableEntity, "cannot_duel_self"},
	{game.ErrDuelLevelLocked, http.StatusUnprocessableEntity, "duel_level_locked"},
	{game.ErrDuelNotReady, http.StatusConflict, "duel_not_ready"},
	{game.ErrDuelOver, http.StatusConflict, "duel_over"},
	{game.ErrDuelPartDone, http.StatusConflict, "duel_part_done"},
	{game.ErrDuelNotStarted, http.StatusConflict, "duel_not_started"},
	{game.ErrDuelWrongTurn, http.StatusConflict, "duel_wrong_question"},
	{game.ErrDuelNotAccepted, http.StatusConflict, "duel_not_accepted"},
	{game.ErrDuelNotYours, http.StatusConflict, "duel_not_yours_to_accept"},
	{game.ErrDuelAccepted, http.StatusConflict, "duel_already_accepted"},
	{game.ErrDailyDone, http.StatusConflict, "daily_done"},
	{game.ErrDailyNotStarted, http.StatusNotFound, "daily_not_started"},
	{game.ErrNoEvent, http.StatusNotFound, "no_event"},
	{game.ErrClassNotFound, http.StatusNotFound, "class_not_found"},
	{game.ErrClassClosed, http.StatusConflict, "class_closed"},
	{game.ErrClassFull, http.StatusConflict, "class_full"},
	{game.ErrClassOwn, http.StatusUnprocessableEntity, "class_own"},
	{game.ErrAlreadyInClass, http.StatusConflict, "already_in_class"},
	{game.ErrClassLimit, http.StatusConflict, "class_limit"},
	{game.ErrInvalidClass, http.StatusUnprocessableEntity, "invalid_class"},
	{game.ErrNotClassOwner, http.StatusForbidden, "not_class_teacher"},
	{game.ErrNotInClass, http.StatusForbidden, "not_in_class"},
	{game.ErrEventNotStarted, http.StatusNotFound, "event_not_started"},
}

func (s *Server) playError(w http.ResponseWriter, r *http.Request, what string, err error) {
	for _, p := range playProblems {
		if errors.Is(err, p.err) {
			writeProblem(w, p.status, p.code, "")
			return
		}
	}
	s.internalError(w, r, what, err)
}

func (s *Server) GetLevel(w http.ResponseWriter, r *http.Request, number LevelNumber) {
	level, err := s.game.GetLevel(r.Context(), identityFrom(r.Context()).UserID, number)
	if err != nil {
		s.playError(w, r, "load level", err)
		return
	}
	writeJSON(w, http.StatusOK, toLevel(level))
}

func (s *Server) ResetLevel(w http.ResponseWriter, r *http.Request, number LevelNumber) {
	level, err := s.game.ResetLevel(r.Context(), identityFrom(r.Context()).UserID, number)
	if err != nil {
		s.playError(w, r, "reset level", err)
		return
	}
	writeJSON(w, http.StatusOK, toLevel(level))
}

func (s *Server) StartAttempt(w http.ResponseWriter, r *http.Request, number LevelNumber, round int) {
	attempt, err := s.game.StartAttempt(r.Context(), identityFrom(r.Context()).UserID, number, round)
	if err != nil {
		s.playError(w, r, "start round", err)
		return
	}
	writeJSON(w, http.StatusOK, toAttempt(attempt))
}

func (s *Server) GetActiveAttempt(w http.ResponseWriter, r *http.Request) {
	attempt, err := s.game.ActiveAttempt(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load running round", err)
		return
	}
	writeJSON(w, http.StatusOK, toAttempt(attempt))
}

func (s *Server) SaveAnswers(w http.ResponseWriter, r *http.Request, attemptId AttemptId) {
	var sheet AnswerSheet
	if !decodeJSON(w, r, &sheet) {
		return
	}
	answers, ok := toGameAnswers(sheet.Answers)
	if !ok {
		writeProblem(w, http.StatusBadRequest, "invalid_answers", "")
		return
	}
	err := s.game.SaveAnswers(r.Context(), identityFrom(r.Context()).UserID, attemptId, sheet.Seq, answers)
	if err != nil {
		s.playError(w, r, "save answers", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) SubmitAttempt(w http.ResponseWriter, r *http.Request, attemptId AttemptId) {
	// The final answer sheet is optional: without a body the saved answers are marked.
	var (
		seq   int
		final game.Answers
	)
	if r.ContentLength != 0 {
		var sheet AnswerSheet
		if !decodeJSON(w, r, &sheet) {
			return
		}
		answers, ok := toGameAnswers(sheet.Answers)
		if !ok {
			writeProblem(w, http.StatusBadRequest, "invalid_answers", "")
			return
		}
		seq, final = sheet.Seq, answers
	}
	outcome, err := s.game.Submit(r.Context(), identityFrom(r.Context()).UserID, attemptId, seq, final)
	if err != nil {
		s.playError(w, r, "submit round", err)
		return
	}
	writeJSON(w, http.StatusOK, AttemptOutcome{
		Result:              toResult(outcome.Result),
		NextRoundUnlocked:   outcome.NextRoundUnlocked,
		LevelPassed:         outcome.LevelPassed,
		LevelCommentBn:      outcome.LevelCommentBn,
		LevelCommentTitleBn: outcome.LevelCommentTitleBn,
		StreakCurrent:       outcome.StreakCurrent,
		ShieldsUsed:         outcome.ShieldsUsed,
		NewBadges:           toBadges(outcome.NewBadges),
		NewOffices:          toOffices(outcome.NewOffices),
		Light:               toLightGain(outcome.Light),
	})
}

func (s *Server) GetAttemptReview(w http.ResponseWriter, r *http.Request, attemptId AttemptId) {
	review, err := s.game.Review(r.Context(), identityFrom(r.Context()).UserID, attemptId)
	if err != nil {
		s.playError(w, r, "load review", err)
		return
	}
	writeJSON(w, http.StatusOK, AttemptReview{
		Result:    toResult(review.Result),
		Questions: toReviewQuestions(review.Questions),
	})
}

func toLevel(level game.Level) Level {
	out := Level{
		Number:            level.Number,
		TitleBn:           level.TitleBn,
		TitleEn:           level.TitleEn,
		SubtitleBn:        level.SubtitleBn,
		SubtitleEn:        level.SubtitleEn,
		TimeLimitSeconds:  level.TimeLimitSeconds,
		QuestionsPerRound: level.QuestionsPerRound,
		PassPercent:       level.PassPercent,
		Passed:            level.Passed,
		CommentBn:         level.CommentBn,
		Rounds:            make([]Round, 0, len(level.Rounds)),
	}
	for _, r := range level.Rounds {
		out.Rounds = append(out.Rounds, Round{
			RoundNo:   r.RoundNo,
			Status:    RoundStatus(r.Status),
			BestScore: r.BestScore,
			BestStars: r.BestStars,
		})
	}
	return out
}

func toAttempt(attempt game.Attempt) Attempt {
	out := Attempt{
		Id:               attempt.ID,
		LevelNumber:      attempt.LevelNumber,
		RoundNo:          attempt.RoundNo,
		StartedAt:        attempt.StartedAt.UTC(),
		DeadlineAt:       attempt.DeadlineAt.UTC(),
		TimeLimitSeconds: attempt.TimeLimitSeconds,
		Questions:        make([]Question, 0, len(attempt.Questions)),
		Answers:          make(Answers, len(attempt.Answers)),
		AnswersSeq:       attempt.AnswersSeq,
	}
	for _, q := range attempt.Questions {
		items := make([]QuestionItem, 0, len(q.Items))
		for _, item := range q.Items {
			items = append(items, QuestionItem{Id: item.ID, TextBn: item.TextBn, Side: (*PairSide)(item.Side)})
		}
		out.Questions = append(out.Questions, Question{
			Id:       q.ID,
			Type:     QuestionType(q.Type),
			PromptBn: q.PromptBn,
			PromptEn: q.PromptEn,
			Items:    items,
		})
	}
	for questionID, itemIDs := range attempt.Answers {
		out.Answers[questionID.String()] = itemIDs
	}
	return out
}

func toResult(result game.Result) AttemptResult {
	return AttemptResult{
		AttemptId:        result.AttemptID,
		LevelNumber:      result.LevelNumber,
		RoundNo:          result.RoundNo,
		CorrectCount:     result.CorrectCount,
		Total:            result.Total,
		Passed:           result.Passed,
		Stars:            result.Stars,
		TimeTakenSeconds: result.TimeTakenSeconds,
		AutoSubmitted:    result.AutoSubmitted,
		XpAwarded:        result.XPAwarded,
		CoinsAwarded:     result.CoinsAwarded,
	}
}

// toGameAnswers checks that every key of an answer sheet is a question id.
func toGameAnswers(sheet Answers) (game.Answers, bool) {
	answers := make(game.Answers, len(sheet))
	for key, itemIDs := range sheet {
		questionID, err := uuid.Parse(key)
		if err != nil {
			return nil, false
		}
		if itemIDs == nil {
			itemIDs = []uuid.UUID{}
		}
		answers[questionID] = itemIDs
	}
	return answers, true
}
