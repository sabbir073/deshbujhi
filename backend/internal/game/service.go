package game

import (
	"bytes"
	"cmp"
	"context"
	"crypto/sha256"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"math"
	"slices"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

var (
	ErrLevelNotFound     = errors.New("level not found")
	ErrLevelComingSoon   = errors.New("level not published yet")
	ErrLevelLocked       = errors.New("level locked")
	ErrLevelNotReady     = errors.New("level has too few questions")
	ErrRoundNotFound     = errors.New("round not found")
	ErrRoundLocked       = errors.New("round locked")
	ErrAttemptInProgress = errors.New("another round is in progress")
	ErrAttemptNotFound   = errors.New("attempt not found")
	ErrNoActiveAttempt   = errors.New("no round is running")
	ErrAttemptSubmitted  = errors.New("attempt already submitted")
	ErrAttemptRunning    = errors.New("attempt not submitted yet")
	ErrDeadlinePassed    = errors.New("round deadline passed")
	ErrInvalidAnswers    = errors.New("invalid answers")
	ErrPlayerNotFound    = errors.New("player not found")
)

// Level is what a player may see of a level: its rules and their own round states.
type Level struct {
	Number            int
	TitleBn           string
	TitleEn           string
	SubtitleBn        string
	SubtitleEn        string
	TimeLimitSeconds  int
	QuestionsPerRound int
	PassPercent       int
	Passed            bool
	CommentBn         *string
	Rounds            []Round
}

type Round struct {
	RoundNo   int
	Status    store.RoundStatus
	BestScore int
	BestStars int
}

// Attempt is a running round as the player sees it: questions without the answer key.
type Attempt struct {
	ID               uuid.UUID
	LevelNumber      int
	RoundNo          int
	StartedAt        time.Time
	DeadlineAt       time.Time
	TimeLimitSeconds int
	Questions        []Question
	Answers          Answers
	AnswersSeq       int
}

type Question struct {
	ID       uuid.UUID
	Type     store.QuestionType
	PromptBn string
	PromptEn *string
	Items    []Item
}

type Item struct {
	ID     uuid.UUID
	TextBn string
	Side   *store.PairSide
}

// Result is the outcome of a submitted round.
type Result struct {
	AttemptID        uuid.UUID
	LevelNumber      int
	RoundNo          int
	CorrectCount     int
	Total            int
	Passed           bool
	Stars            int
	TimeTakenSeconds int
	AutoSubmitted    bool
	XPAwarded        int
	CoinsAwarded     int
}

// Outcome adds what a submit changed for the player beyond the score.
type Outcome struct {
	Result
	NextRoundUnlocked *int
	LevelPassed       bool
	LevelCommentBn    *string
	// LevelCommentTitleBn is the name the comment gives the player.
	LevelCommentTitleBn *string
	StreakCurrent       int
	// ShieldsUsed is how many streak shields this round spent to cover missed days.
	ShieldsUsed int
	// NewBadges are the badges this round earned.
	NewBadges []Badge
	// NewOffices are the office cards this round won.
	NewOffices []Office
	// Light is what the round gave to the map, or nil when it brought nothing new.
	Light *LightGain
}

// Review is the answer review shown after a round, wrong answers first.
type Review struct {
	Result
	Questions []ReviewQuestion
}

type ReviewQuestion struct {
	ID uuid.UUID
	// Number is the place the question had in the round, counted from one.
	Number        int
	Type          store.QuestionType
	PromptBn      string
	PromptEn      *string
	ExplanationBn string
	// Source is the official law or website the answer rests on.
	Source   QuestionSource
	Correct  bool
	Selected []uuid.UUID
	Items    []ReviewItem
}

// QuestionSource names where an answer can be checked. Title is empty when the question
// names no source, URL when the source is not online, and Ref when no section is given.
type QuestionSource struct {
	TitleBn string
	// Ref is the section or page, such as "ধারা ১২".
	Ref string
	URL string
}

type ReviewItem struct {
	ID              uuid.UUID
	TextBn          string
	Side            *store.PairSide
	IsCorrect       bool
	CorrectPosition *int
	PairKey         *int
}

type Service struct {
	db     *pgxpool.Pool
	logger *slog.Logger
	now    func() time.Time
}

// Now is the clock the rules of the game go by.
func (s *Service) Now() time.Time { return s.now() }

func NewService(db *pgxpool.Pool, logger *slog.Logger, now func() time.Time) *Service {
	return &Service{db: db, logger: logger, now: now}
}

// GetLevel returns a level the player has reached, drawing their question set on first open.
func (s *Service) GetLevel(ctx context.Context, userID uuid.UUID, number int) (Level, error) {
	var level Level
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		row, err := reachableLevel(ctx, q, profile, number)
		if err != nil {
			return err
		}
		set, err := ensureSet(ctx, q, userID, row)
		if err != nil {
			return err
		}
		level, err = levelView(ctx, q, userID, row, set.ID)
		return err
	})
	return level, err
}

// ResetLevel draws a fresh question set and starts the level again from round 1.
// A pass, its comment and all best scores are kept.
func (s *Service) ResetLevel(ctx context.Context, userID uuid.UUID, number int) (Level, error) {
	var level Level
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		row, err := reachableLevel(ctx, q, profile, number)
		if err != nil {
			return err
		}

		// A round still running on this level ends now with the answers saved so far.
		active, err := q.GetActiveAttempt(ctx, userID)
		switch {
		case errors.Is(err, pgx.ErrNoRows):
		case err != nil:
			return fmt.Errorf("load active attempt: %w", err)
		case active.LevelID == row.ID:
			expired := s.now().After(active.DeadlineAt.Add(deadlineGrace))
			if _, err := s.finish(ctx, q, userID, profile, active, expired); err != nil {
				return err
			}
		}

		if err := q.RetireCurrentSet(ctx, store.RetireCurrentSetParams{UserID: userID, LevelID: row.ID}); err != nil {
			return fmt.Errorf("retire set: %w", err)
		}
		set, err := ensureSet(ctx, q, userID, row)
		if err != nil {
			return err
		}
		err = q.IncrementResetCount(ctx, store.IncrementResetCountParams{UserID: userID, LevelID: row.ID})
		if err != nil {
			return fmt.Errorf("count reset: %w", err)
		}
		level, err = levelView(ctx, q, userID, row, set.ID)
		return err
	})
	return level, err
}

// StartAttempt starts a round, or returns the round already running so the app can resume it.
// The first play of a round uses the level set; every replay draws fresh questions.
func (s *Service) StartAttempt(ctx context.Context, userID uuid.UUID, levelNumber, roundNo int) (Attempt, error) {
	var attempt Attempt
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		level, err := reachableLevel(ctx, q, profile, levelNumber)
		if err != nil {
			return err
		}
		set, err := ensureSet(ctx, q, userID, level)
		if err != nil {
			return err
		}
		status, err := q.GetRoundStatus(ctx, store.GetRoundStatusParams{SetID: set.ID, RoundNo: int16(roundNo)})
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrRoundNotFound
		}
		if err != nil {
			return fmt.Errorf("load round: %w", err)
		}
		if status == store.RoundStatusLocked {
			return ErrRoundLocked
		}

		now := s.now()
		active, err := q.GetActiveAttempt(ctx, userID)
		switch {
		case errors.Is(err, pgx.ErrNoRows):
		case err != nil:
			return fmt.Errorf("load active attempt: %w", err)
		case now.After(active.DeadlineAt.Add(deadlineGrace)):
			// Time ran out while the app was away; close it before starting another.
			if _, err := s.finish(ctx, q, userID, profile, active, true); err != nil {
				return err
			}
		case active.SetID == set.ID && int(active.RoundNo) == roundNo:
			attempt, err = attemptView(ctx, q, active, level)
			return err
		default:
			return ErrAttemptInProgress
		}

		questionIDs, err := drawRoundQuestions(ctx, q, userID, level, set, roundNo)
		if err != nil {
			return err
		}
		row, err := q.CreateAttempt(ctx, store.CreateAttemptParams{
			UserID:      userID,
			LevelID:     level.ID,
			SetID:       set.ID,
			RoundNo:     int16(roundNo),
			QuestionIds: questionIDs,
			StartedAt:   now,
			DeadlineAt:  now.Add(time.Duration(level.TimeLimitSeconds) * time.Second),
		})
		if err != nil {
			return fmt.Errorf("create attempt: %w", err)
		}
		err = q.MarkQuestionsSeen(ctx, store.MarkQuestionsSeenParams{UserID: userID, QuestionIds: questionIDs, SeenAt: now})
		if err != nil {
			return fmt.Errorf("mark questions seen: %w", err)
		}
		attempt, err = attemptView(ctx, q, row, level)
		return err
	})
	return attempt, err
}

// ActiveAttempt returns the round whose timer is running, so the app can pick it up
// again after it was closed. A round whose time ran out is submitted here first.
func (s *Service) ActiveAttempt(ctx context.Context, userID uuid.UUID) (Attempt, error) {
	var (
		attempt Attempt
		found   bool
	)
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		active, err := q.GetActiveAttempt(ctx, userID)
		if errors.Is(err, pgx.ErrNoRows) {
			return nil
		}
		if err != nil {
			return fmt.Errorf("load active attempt: %w", err)
		}
		if s.now().After(active.DeadlineAt.Add(deadlineGrace)) {
			// Commit the result, then report that nothing is running.
			_, err := s.finish(ctx, q, userID, profile, active, true)
			return err
		}
		level, err := q.GetLevelByID(ctx, active.LevelID)
		if err != nil {
			return fmt.Errorf("load level: %w", err)
		}
		attempt, err = attemptView(ctx, q, active, level)
		found = err == nil
		return err
	})
	if err != nil {
		return Attempt{}, err
	}
	if !found {
		return Attempt{}, ErrNoActiveAttempt
	}
	return attempt, nil
}

// SaveAnswers stores the player's answers so far. The app sends the whole answer
// sheet each time with a rising sequence number; an older sheet never overwrites a newer one.
func (s *Service) SaveAnswers(ctx context.Context, userID, attemptID uuid.UUID, seq int, answers Answers) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		attempt, err := q.GetAttemptForUpdate(ctx, store.GetAttemptForUpdateParams{ID: attemptID, UserID: userID})
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrAttemptNotFound
		}
		if err != nil {
			return fmt.Errorf("load attempt: %w", err)
		}
		if attempt.SubmittedAt != nil {
			return ErrAttemptSubmitted
		}
		if s.now().After(attempt.DeadlineAt.Add(deadlineGrace)) {
			return ErrDeadlinePassed
		}
		return saveAnswers(ctx, q, attempt, seq, answers)
	})
}

// Submit marks the round. It is safe to call twice: the second call returns the stored result.
// Final answers sent with the submit are used when they arrive in time.
func (s *Service) Submit(ctx context.Context, userID, attemptID uuid.UUID, seq int, final Answers) (Outcome, error) {
	var outcome Outcome
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		attempt, err := q.GetAttemptForUpdate(ctx, store.GetAttemptForUpdateParams{ID: attemptID, UserID: userID})
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrAttemptNotFound
		}
		if err != nil {
			return fmt.Errorf("load attempt: %w", err)
		}
		if attempt.SubmittedAt != nil {
			level, err := q.GetLevelByID(ctx, attempt.LevelID)
			if err != nil {
				return fmt.Errorf("load level: %w", err)
			}
			outcome = Outcome{Result: storedResult(attempt, level), StreakCurrent: int(profile.StreakCurrent)}
			return nil
		}

		expired := s.now().After(attempt.DeadlineAt.Add(deadlineGrace))
		if !expired && final != nil {
			if err := saveAnswers(ctx, q, attempt, seq, final); err != nil {
				return err
			}
			attempt, err = q.GetAttemptForUpdate(ctx, store.GetAttemptForUpdateParams{ID: attemptID, UserID: userID})
			if err != nil {
				return fmt.Errorf("reload attempt: %w", err)
			}
		}
		outcome, err = s.finish(ctx, q, userID, profile, attempt, expired)
		return err
	})
	return outcome, err
}

// Review returns every question of a submitted round with the answer key and explanations.
func (s *Service) Review(ctx context.Context, userID, attemptID uuid.UUID) (Review, error) {
	q := store.New(s.db)
	attempt, err := q.GetAttempt(ctx, store.GetAttemptParams{ID: attemptID, UserID: userID})
	if errors.Is(err, pgx.ErrNoRows) {
		return Review{}, ErrAttemptNotFound
	}
	if err != nil {
		return Review{}, fmt.Errorf("load attempt: %w", err)
	}
	if attempt.SubmittedAt == nil {
		return Review{}, ErrAttemptRunning
	}
	level, err := q.GetLevelByID(ctx, attempt.LevelID)
	if err != nil {
		return Review{}, fmt.Errorf("load level: %w", err)
	}
	questions, items, err := loadQuestions(ctx, q, attempt.QuestionIds)
	if err != nil {
		return Review{}, err
	}
	answers, err := decodeAnswers(attempt.Answers)
	if err != nil {
		return Review{}, err
	}

	review := Review{Result: storedResult(attempt, level)}
	for i, id := range attempt.QuestionIds {
		question, ok := questions[id]
		if !ok {
			continue
		}
		review.Questions = append(review.Questions, reviewQuestion(attempt.ID, i+1, question, items[id], answers[id]))
	}
	sortWrongFirst(review.Questions)
	return review, nil
}

// RunAutoSubmit closes rounds whose time ran out, until ctx is cancelled.
// Several API instances can run it at once; the per-player lock keeps each round marked once.
func (s *Service) RunAutoSubmit(ctx context.Context, interval time.Duration) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			if n, err := s.AutoSubmitDue(ctx); err != nil {
				s.logger.ErrorContext(ctx, "auto-submit failed", "err", err)
			} else if n > 0 {
				s.logger.InfoContext(ctx, "auto-submitted rounds", "count", n)
			}
		}
	}
}

// AutoSubmitDue submits every round past its deadline and returns how many it closed.
// A round that cannot be marked is reported and left for later, so it never holds up the others.
func (s *Service) AutoSubmitDue(ctx context.Context) (int, error) {
	due, err := store.New(s.db).ListDueAttempts(ctx, s.now().Add(-deadlineGrace))
	if err != nil {
		return 0, fmt.Errorf("list due attempts: %w", err)
	}
	closed := 0
	var failed []error
	for _, row := range due {
		marked := false
		err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
			q := store.New(tx)
			profile, err := lockProfile(ctx, q, row.UserID)
			if err != nil {
				return err
			}
			attempt, err := q.GetAttemptForUpdate(ctx, store.GetAttemptForUpdateParams{ID: row.ID, UserID: row.UserID})
			if err != nil {
				return fmt.Errorf("load attempt: %w", err)
			}
			if attempt.SubmittedAt != nil {
				return nil // The player or another instance got there first.
			}
			_, err = s.finish(ctx, q, row.UserID, profile, attempt, true)
			marked = err == nil
			return err
		})
		if err == nil && marked {
			closed++
		}
		if err != nil {
			failed = append(failed, fmt.Errorf("auto-submit %s: %w", row.ID, err))
		}
	}
	return closed, errors.Join(failed...)
}

// finish marks an attempt and applies everything that follows from the score.
// The caller holds the profile lock and runs inside a transaction.
func (s *Service) finish(
	ctx context.Context,
	q *store.Queries,
	userID uuid.UUID,
	profile store.LockProfileRow,
	attempt store.RoundAttempt,
	auto bool,
) (Outcome, error) {
	level, err := q.GetLevelByID(ctx, attempt.LevelID)
	if err != nil {
		return Outcome{}, fmt.Errorf("load level: %w", err)
	}
	questions, items, err := loadQuestions(ctx, q, attempt.QuestionIds)
	if err != nil {
		return Outcome{}, err
	}
	answers, err := decodeAnswers(attempt.Answers)
	if err != nil {
		return Outcome{}, err
	}

	total := len(attempt.QuestionIds)
	correctIDs := make([]uuid.UUID, 0, total)
	for _, id := range attempt.QuestionIds {
		if question, ok := questions[id]; ok && isCorrect(question.Type, items[id], answers[id]) {
			correctIDs = append(correctIDs, id)
		}
	}
	correct := len(correctIDs)

	// A late or automatic submit is timed at the deadline, never after it.
	now := s.now()
	submittedAt := now
	if submittedAt.After(attempt.DeadlineAt) {
		submittedAt = attempt.DeadlineAt
	}
	elapsed := submittedAt.Sub(attempt.StartedAt)
	timeLimit := time.Duration(level.TimeLimitSeconds) * time.Second
	passed := hasPassed(correct, total, int(level.PassPercent))
	stars := starsFor(passed, correct, total, elapsed, timeLimit)

	bestKey := store.GetRoundBestParams{UserID: userID, LevelID: level.ID, RoundNo: attempt.RoundNo}
	best, err := q.GetRoundBest(ctx, bestKey)
	if err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return Outcome{}, fmt.Errorf("load round best: %w", err)
	}
	xp, coins := rewardsFor(passed, correct, stars, int(best.BestScore), int(best.BestStars), best.FirstPassedAt != nil)

	firstPassedAt := best.FirstPassedAt
	if passed && firstPassedAt == nil {
		firstPassedAt = &submittedAt
	}
	err = q.UpsertRoundBest(ctx, store.UpsertRoundBestParams{
		UserID:        userID,
		LevelID:       level.ID,
		RoundNo:       attempt.RoundNo,
		BestScore:     max(best.BestScore, int16(correct)),
		BestStars:     max(best.BestStars, int16(stars)),
		FirstPassedAt: firstPassedAt,
	})
	if err != nil {
		return Outcome{}, fmt.Errorf("save round best: %w", err)
	}

	correctCount, starCount := int16(correct), int16(stars)
	err = q.FinishAttempt(ctx, store.FinishAttemptParams{
		ID:            attempt.ID,
		SubmittedAt:   &submittedAt,
		AutoSubmitted: auto,
		CorrectCount:  &correctCount,
		Passed:        &passed,
		Stars:         &starCount,
		XpAwarded:     int32(xp),
		CoinsAwarded:  int32(coins),
	})
	if err != nil {
		return Outcome{}, fmt.Errorf("finish attempt: %w", err)
	}
	err = q.SetLastCorrect(ctx, store.SetLastCorrectParams{
		UserID: userID, QuestionIds: attempt.QuestionIds, CorrectIds: correctIDs,
	})
	if err != nil {
		return Outcome{}, fmt.Errorf("save question results: %w", err)
	}
	err = q.CountQuestionAnswers(ctx, store.CountQuestionAnswersParams{
		QuestionIds: attempt.QuestionIds, CorrectIds: correctIDs,
	})
	if err != nil {
		return Outcome{}, fmt.Errorf("count question answers: %w", err)
	}
	attempt.SubmittedAt = &submittedAt
	if err := trackMistakes(ctx, q, userID, attempt, answers, correctIDs); err != nil {
		return Outcome{}, err
	}

	// Only stars above the round's old best are new stars.
	newStars := max(0, stars-int(best.BestStars))
	if xp > 0 || coins > 0 || newStars > 0 {
		err = q.AddRewards(ctx, store.AddRewardsParams{
			UserID: userID, Xp: int32(xp), Coins: int32(coins), Stars: int32(newStars),
		})
		if err != nil {
			return Outcome{}, fmt.Errorf("add rewards: %w", err)
		}
	}
	if xp > 0 {
		// XP counts in the league from the first point, also for a player who never opens the board.
		week := weekStart(dhakaDay(submittedAt))
		if _, _, err := joinLeague(ctx, q, userID, week, submittedAt); err != nil {
			return Outcome{}, err
		}
		err = q.AddWeeklyXp(ctx, store.AddWeeklyXpParams{
			WeekStart: weekStart(dhakaDay(submittedAt)), UserID: userID, Xp: int32(xp),
		})
		if err != nil {
			return Outcome{}, fmt.Errorf("add weekly xp: %w", err)
		}
	}
	if coins > 0 {
		err = q.InsertCoinTransaction(ctx, store.InsertCoinTransactionParams{
			UserID: userID, Amount: int32(coins), Reason: coinReasonRoundStars, RefID: &attempt.ID,
		})
		if err != nil {
			return Outcome{}, fmt.Errorf("log coins: %w", err)
		}
	}
	if err := CheckFairPlay(ctx, q, userID, submittedAt); err != nil {
		return Outcome{}, err
	}

	outcome := Outcome{
		Result: Result{
			AttemptID:        attempt.ID,
			LevelNumber:      int(level.Number),
			RoundNo:          int(attempt.RoundNo),
			CorrectCount:     correct,
			Total:            total,
			Passed:           passed,
			Stars:            stars,
			TimeTakenSeconds: int(elapsed / time.Second),
			AutoSubmitted:    auto,
			XPAwarded:        xp,
			CoinsAwarded:     coins,
		},
		StreakCurrent: int(profile.StreakCurrent),
	}

	if passed {
		if err := s.applyPass(ctx, q, userID, level, attempt, submittedAt, &outcome); err != nil {
			return Outcome{}, err
		}
	}

	// A round the player never touched does not count as playing today.
	if len(answers) > 0 {
		outcome.StreakCurrent, outcome.ShieldsUsed, err = markPlayed(ctx, q, userID, profile, dhakaDay(now))
		if err != nil {
			return Outcome{}, err
		}
	}

	outcome.Light, err = addLight(ctx, q, userID, dhakaDay(submittedAt), correctIDs)
	if err != nil {
		return Outcome{}, err
	}

	facts := roundFacts{passed: passed, perfect: total > 0 && correct == total, streak: outcome.StreakCurrent}
	outcome.NewBadges, err = awardBadges(ctx, q, userID, facts, submittedAt)
	if err != nil {
		return Outcome{}, err
	}
	if passed {
		outcome.NewOffices, err = awardOffices(ctx, q, userID, submittedAt)
		if err != nil {
			return Outcome{}, err
		}
	}
	return outcome, nil
}

// markPlayed counts today as a day played: it moves the streak on, spends the
// shields that cover missed days and marks the day on the calendar.
func markPlayed(
	ctx context.Context,
	q *store.Queries,
	userID uuid.UUID,
	profile store.LockProfileRow,
	today time.Time,
) (streak, shieldsUsed int, err error) {
	streak, shieldsUsed = nextStreak(int(profile.StreakCurrent), profile.LastPlayedDate, today, int(profile.Shields))
	err = q.UpdateStreak(ctx, store.UpdateStreakParams{
		UserID: userID, Streak: int32(streak), ShieldsUsed: int32(shieldsUsed), Day: &today,
	})
	if err != nil {
		return 0, 0, fmt.Errorf("update streak: %w", err)
	}
	if err := q.BumpDailyActivity(ctx, store.BumpDailyActivityParams{UserID: userID, Day: today}); err != nil {
		return 0, 0, fmt.Errorf("save daily activity: %w", err)
	}
	if shieldsUsed > 0 {
		err = q.MarkShieldedDays(ctx, store.MarkShieldedDaysParams{
			UserID: userID, FirstDay: today.AddDate(0, 0, -shieldsUsed), LastDay: today.AddDate(0, 0, -1),
		})
		if err != nil {
			return 0, 0, fmt.Errorf("mark shielded days: %w", err)
		}
	}
	return streak, shieldsUsed, nil
}

// applyPass unlocks the next round, and on the last round passes the level:
// the player wins one of the level's comments for good and the next level opens.
func (s *Service) applyPass(
	ctx context.Context,
	q *store.Queries,
	userID uuid.UUID,
	level store.Level,
	attempt store.RoundAttempt,
	passedAt time.Time,
	outcome *Outcome,
) error {
	err := q.MarkRoundPassed(ctx, store.MarkRoundPassedParams{SetID: attempt.SetID, RoundNo: attempt.RoundNo})
	if err != nil {
		return fmt.Errorf("mark round passed: %w", err)
	}
	next := attempt.RoundNo + 1
	opened, err := q.OpenRoundIfLocked(ctx, store.OpenRoundIfLockedParams{SetID: attempt.SetID, RoundNo: next})
	if err != nil {
		return fmt.Errorf("open next round: %w", err)
	}
	if opened > 0 {
		n := int(next)
		outcome.NextRoundUnlocked = &n
	}

	left, err := q.CountUnpassedRounds(ctx, attempt.SetID)
	if err != nil {
		return fmt.Errorf("count rounds: %w", err)
	}
	if left > 0 {
		return nil
	}

	before, err := q.GetLevelProgress(ctx, store.GetLevelProgressParams{UserID: userID, LevelID: level.ID})
	if err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return fmt.Errorf("load level progress: %w", err)
	}
	var commentID *uuid.UUID
	if id, err := q.PickLevelComment(ctx, level.ID); err == nil {
		commentID = &id
	} else if !errors.Is(err, pgx.ErrNoRows) {
		return fmt.Errorf("pick level comment: %w", err)
	}
	err = q.MarkLevelPassed(ctx, store.MarkLevelPassedParams{
		UserID: userID, LevelID: level.ID, PassedAt: &passedAt, CommentID: commentID,
	})
	if err != nil {
		return fmt.Errorf("mark level passed: %w", err)
	}
	err = q.AdvanceCurrentLevel(ctx, store.AdvanceCurrentLevelParams{UserID: userID, LevelNumber: level.Number})
	if err != nil {
		return fmt.Errorf("advance level: %w", err)
	}

	after, err := q.GetLevelProgress(ctx, store.GetLevelProgressParams{UserID: userID, LevelID: level.ID})
	if err != nil {
		return fmt.Errorf("reload level progress: %w", err)
	}
	// The celebration is shown once, the first time the level is passed.
	outcome.LevelPassed = before.PassedAt == nil
	outcome.LevelCommentBn = after.CommentBn
	outcome.LevelCommentTitleBn = after.CommentTitleBn
	return nil
}

// reachableLevel loads a published level the player has unlocked.
func reachableLevel(ctx context.Context, q *store.Queries, profile store.LockProfileRow, number int) (store.Level, error) {
	if number < 1 {
		return store.Level{}, ErrLevelNotFound
	}
	if number > int(profile.CurrentLevel) {
		return store.Level{}, ErrLevelLocked
	}
	level, err := q.GetLevelByNumber(ctx, int32(number))
	if err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return store.Level{}, fmt.Errorf("load level: %w", err)
	}
	if err != nil || !level.IsPublished {
		// The player finished everything published so far.
		if number == int(profile.CurrentLevel) {
			return store.Level{}, ErrLevelComingSoon
		}
		return store.Level{}, ErrLevelNotFound
	}
	return level, nil
}

// ensureSet returns the player's current question set for a level, drawing it on first use.
func ensureSet(ctx context.Context, q *store.Queries, userID uuid.UUID, level store.Level) (store.GetCurrentSetRow, error) {
	set, err := q.GetCurrentSet(ctx, store.GetCurrentSetParams{UserID: userID, LevelID: level.ID})
	if err == nil {
		return set, nil
	}
	if !errors.Is(err, pgx.ErrNoRows) {
		return store.GetCurrentSetRow{}, fmt.Errorf("load set: %w", err)
	}

	needed := level.Rounds * level.QuestionsPerRound
	ids, err := q.PickQuestions(ctx, store.PickQuestionsParams{
		UserID: userID, LevelID: level.ID, ExcludeIds: []uuid.UUID{}, MaxCount: needed,
	})
	if err != nil {
		return store.GetCurrentSetRow{}, fmt.Errorf("pick questions: %w", err)
	}
	if len(ids) < int(needed) {
		return store.GetCurrentSetRow{}, ErrLevelNotReady
	}
	setID, err := q.CreateSet(ctx, store.CreateSetParams{UserID: userID, LevelID: level.ID, QuestionIds: ids})
	if err != nil {
		return store.GetCurrentSetRow{}, fmt.Errorf("create set: %w", err)
	}
	if err := q.CreateRounds(ctx, store.CreateRoundsParams{SetID: setID, Rounds: level.Rounds}); err != nil {
		return store.GetCurrentSetRow{}, fmt.Errorf("create rounds: %w", err)
	}
	return store.GetCurrentSetRow{ID: setID, QuestionIds: ids}, nil
}

// drawRoundQuestions gives the set's slice on the first play of a round and fresh
// questions from the whole level bank on every replay.
func drawRoundQuestions(
	ctx context.Context,
	q *store.Queries,
	userID uuid.UUID,
	level store.Level,
	set store.GetCurrentSetRow,
	roundNo int,
) ([]uuid.UUID, error) {
	perRound := int(level.QuestionsPerRound)
	previous, err := q.GetLastRoundAttemptQuestions(ctx, store.GetLastRoundAttemptQuestionsParams{
		SetID: set.ID, RoundNo: int16(roundNo),
	})
	if errors.Is(err, pgx.ErrNoRows) {
		start := (roundNo - 1) * perRound
		if start+perRound > len(set.QuestionIds) {
			return nil, ErrLevelNotReady
		}
		return set.QuestionIds[start : start+perRound], nil
	}
	if err != nil {
		return nil, fmt.Errorf("load previous attempt: %w", err)
	}

	pick := store.PickQuestionsParams{
		UserID: userID, LevelID: level.ID, ExcludeIds: previous, MaxCount: level.QuestionsPerRound,
	}
	ids, err := q.PickQuestions(ctx, pick)
	if err != nil {
		return nil, fmt.Errorf("pick questions: %w", err)
	}
	if len(ids) < perRound {
		// A very small bank: allow repeats from the last play rather than block the replay.
		pick.ExcludeIds = []uuid.UUID{}
		if ids, err = q.PickQuestions(ctx, pick); err != nil {
			return nil, fmt.Errorf("pick questions: %w", err)
		}
	}
	if len(ids) < perRound {
		return nil, ErrLevelNotReady
	}
	return ids, nil
}

func saveAnswers(ctx context.Context, q *store.Queries, attempt store.RoundAttempt, seq int, answers Answers) error {
	if seq < 1 || seq > math.MaxInt32 {
		return ErrInvalidAnswers
	}
	if len(answers) > len(attempt.QuestionIds) {
		return ErrInvalidAnswers
	}
	for questionID, itemIDs := range answers {
		if !slices.Contains(attempt.QuestionIds, questionID) || len(itemIDs) > maxItemsPerAnswer {
			return ErrInvalidAnswers
		}
	}
	if seq <= int(attempt.AnswersSeq) {
		return nil // A newer sheet is already saved.
	}
	items, err := itemsOfAnswers(ctx, q, answers)
	if err != nil {
		return err
	}
	raw, err := json.Marshal(storedAnswers(attempt.ID, items, answers))
	if err != nil {
		return fmt.Errorf("encode answers: %w", err)
	}
	err = q.SaveAnswers(ctx, store.SaveAnswersParams{ID: attempt.ID, Answers: raw, AnswersSeq: int32(seq)})
	if err != nil {
		return fmt.Errorf("save answers: %w", err)
	}
	return nil
}

func decodeAnswers(raw []byte) (Answers, error) {
	answers := Answers{}
	if len(raw) == 0 {
		return answers, nil
	}
	if err := json.Unmarshal(raw, &answers); err != nil {
		return nil, fmt.Errorf("decode answers: %w", err)
	}
	return answers, nil
}

func loadQuestions(ctx context.Context, q *store.Queries, ids []uuid.UUID) (
	map[uuid.UUID]store.ListQuestionsByIDsRow,
	map[uuid.UUID][]store.QuestionItem,
	error,
) {
	rows, err := q.ListQuestionsByIDs(ctx, ids)
	if err != nil {
		return nil, nil, fmt.Errorf("load questions: %w", err)
	}
	questions := make(map[uuid.UUID]store.ListQuestionsByIDsRow, len(rows))
	for _, row := range rows {
		questions[row.ID] = row
	}
	itemRows, err := q.ListItemsByQuestionIDs(ctx, ids)
	if err != nil {
		return nil, nil, fmt.Errorf("load question items: %w", err)
	}
	items := make(map[uuid.UUID][]store.QuestionItem, len(rows))
	for _, row := range itemRows {
		items[row.QuestionID] = append(items[row.QuestionID], row)
	}
	return questions, items, nil
}

func levelView(ctx context.Context, q *store.Queries, userID uuid.UUID, level store.Level, setID uuid.UUID) (Level, error) {
	rounds, err := q.ListRounds(ctx, store.ListRoundsParams{UserID: userID, LevelID: level.ID, SetID: setID})
	if err != nil {
		return Level{}, fmt.Errorf("list rounds: %w", err)
	}
	progress, err := q.GetLevelProgress(ctx, store.GetLevelProgressParams{UserID: userID, LevelID: level.ID})
	if err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return Level{}, fmt.Errorf("load level progress: %w", err)
	}
	view := Level{
		Number:            int(level.Number),
		TitleBn:           level.TitleBn,
		TitleEn:           level.TitleEn,
		SubtitleBn:        level.SubtitleBn,
		SubtitleEn:        level.SubtitleEn,
		TimeLimitSeconds:  int(level.TimeLimitSeconds),
		QuestionsPerRound: int(level.QuestionsPerRound),
		PassPercent:       int(level.PassPercent),
		Passed:            progress.PassedAt != nil,
		Rounds:            make([]Round, 0, len(rounds)),
	}
	if view.Passed {
		view.CommentBn = progress.CommentBn
	}
	for _, r := range rounds {
		view.Rounds = append(view.Rounds, Round{
			RoundNo: int(r.RoundNo), Status: r.Status, BestScore: int(r.BestScore), BestStars: int(r.BestStars),
		})
	}
	return view, nil
}

func attemptView(ctx context.Context, q *store.Queries, attempt store.RoundAttempt, level store.Level) (Attempt, error) {
	questions, items, err := loadQuestions(ctx, q, attempt.QuestionIds)
	if err != nil {
		return Attempt{}, err
	}
	answers, err := decodeAnswers(attempt.Answers)
	if err != nil {
		return Attempt{}, err
	}
	view := Attempt{
		ID:               attempt.ID,
		LevelNumber:      int(level.Number),
		RoundNo:          int(attempt.RoundNo),
		StartedAt:        attempt.StartedAt,
		DeadlineAt:       attempt.DeadlineAt,
		TimeLimitSeconds: int(level.TimeLimitSeconds),
		Answers:          shownAnswers(attempt.ID, items, answers),
		AnswersSeq:       int(attempt.AnswersSeq),
	}
	for _, id := range attempt.QuestionIds {
		question, ok := questions[id]
		if !ok {
			continue
		}
		view.Questions = append(view.Questions, Question{
			ID:       id,
			Type:     question.Type,
			PromptBn: question.PromptBn,
			PromptEn: question.PromptEn,
			Items:    shuffledItems(attempt.ID, question.Type, items[id]),
		})
	}
	return view, nil
}

// shuffledItems orders a question's items for display. The order is random per
// attempt but stable, so resuming a round shows the same layout. The seed is the attempt,
// and the items carry the ids made for it.
func shuffledItems(seed uuid.UUID, kind store.QuestionType, rows []store.QuestionItem) []Item {
	rows = slices.Clone(rows)
	shuffleKey := func(id uuid.UUID) []byte {
		sum := sha256.Sum256(append(seed[:], id[:]...))
		return sum[:]
	}
	byShuffle := func(a, b store.QuestionItem) int {
		return bytes.Compare(shuffleKey(a.ID), shuffleKey(b.ID))
	}
	switch kind {
	case store.QuestionTypeTrueFalse:
		// Always in the authored order.
	case store.QuestionTypeMatch:
		// Left column in the authored order, right column shuffled.
		slices.SortStableFunc(rows, func(a, b store.QuestionItem) int {
			aRight := a.PairSide != nil && *a.PairSide == store.PairSideRight
			bRight := b.PairSide != nil && *b.PairSide == store.PairSideRight
			switch {
			case aRight && bRight:
				return byShuffle(a, b)
			case aRight:
				return 1
			case bRight:
				return -1
			default:
				return 0
			}
		})
	case store.QuestionTypeOrder:
		slices.SortFunc(rows, byShuffle)
		// A shuffle can land on the right order by chance, which would give the
		// answer away. Moving the first step to the end breaks it.
		inOrder := slices.IsSortedFunc(rows, func(a, b store.QuestionItem) int {
			return cmp.Compare(derefPosition(a.CorrectPosition), derefPosition(b.CorrectPosition))
		})
		if inOrder && len(rows) > 1 {
			rows = append(rows[1:], rows[0])
		}
	default:
		slices.SortFunc(rows, byShuffle)
	}
	items := make([]Item, 0, len(rows))
	for _, row := range rows {
		items = append(items, Item{ID: shownItemID(seed, row.ID), TextBn: row.TextBn, Side: row.PairSide})
	}
	return items
}

func derefPosition(position *int16) int16 {
	if position == nil {
		return 0
	}
	return *position
}

func storedResult(attempt store.RoundAttempt, level store.Level) Result {
	result := Result{
		AttemptID:     attempt.ID,
		LevelNumber:   int(level.Number),
		RoundNo:       int(attempt.RoundNo),
		Total:         len(attempt.QuestionIds),
		AutoSubmitted: attempt.AutoSubmitted,
		XPAwarded:     int(attempt.XpAwarded),
		CoinsAwarded:  int(attempt.CoinsAwarded),
	}
	if attempt.CorrectCount != nil {
		result.CorrectCount = int(*attempt.CorrectCount)
	}
	if attempt.Passed != nil {
		result.Passed = *attempt.Passed
	}
	if attempt.Stars != nil {
		result.Stars = int(*attempt.Stars)
	}
	if attempt.SubmittedAt != nil {
		result.TimeTakenSeconds = int(attempt.SubmittedAt.Sub(attempt.StartedAt) / time.Second)
	}
	return result
}

func intPtr(v *int16) *int {
	if v == nil {
		return nil
	}
	n := int(*v)
	return &n
}

// lockProfile takes the player's row lock, so two requests of the same player
// (a double tap, a retry, the auto-submit job) never change their progress at once.
func lockProfile(ctx context.Context, q *store.Queries, userID uuid.UUID) (store.LockProfileRow, error) {
	profile, err := q.LockProfile(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return store.LockProfileRow{}, ErrPlayerNotFound
	}
	if err != nil {
		return store.LockProfileRow{}, fmt.Errorf("lock profile: %w", err)
	}
	return profile, nil
}

// Today returns the current Dhaka calendar day, in the form the streak columns store it.
func (s *Service) Today() time.Time {
	return dhakaDay(s.now())
}
