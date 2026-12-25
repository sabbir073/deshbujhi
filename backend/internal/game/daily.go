package game

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"slices"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

var (
	ErrDailyNotReady   = errors.New("daily challenge not ready")
	ErrDailyDone       = errors.New("daily challenge already played")
	ErrDailyNotStarted = errors.New("daily challenge not started")
)

const (
	// DailySize is how many questions the daily challenge asks.
	DailySize = 5
	// DailyTimeLimit is the time for the whole challenge.
	DailyTimeLimit = 3 * time.Minute

	// A question comes back to the daily challenge only after this many days,
	// as long as the bank has other questions to offer.
	DailyRepeatAfterDays = 60
	maxDailyAnswerItems  = 8
)

// What the player has done with today's challenge.
const (
	DailyReady   = "ready"
	DailyRunning = "running"
	DailyDone    = "done"
)

// Daily is today's challenge as one player sees it before the answers.
type Daily struct {
	Day           time.Time
	State         string
	QuestionCount int
	// Players is how many players have finished today's challenge.
	Players int
	// NextAt is when the next challenge opens: the coming midnight in Dhaka.
	NextAt time.Time
}

// DailyAttempt is the player's one try of the day, without the answer key.
type DailyAttempt struct {
	ID         uuid.UUID
	DeadlineAt time.Time
	Questions  []Question
}

// DailyQuestion is one marked question with the share of players who got it right.
type DailyQuestion struct {
	ReviewQuestion
	RightPercent int
}

// DailyResult is the player's finished try, compared with everyone else's.
type DailyResult struct {
	Day          time.Time
	CorrectCount int
	Total        int
	Players      int
	// BetterThanPercent is the share of the other players with a lower score.
	// It is nil while nobody else has finished.
	BetterThanPercent *int
	NextAt            time.Time
	// Questions keep the order they were asked in.
	Questions []DailyQuestion
	// Light is what the try gave to the map. It is set only on the submit itself.
	Light *LightGain
}

// Daily returns today's challenge and where the player stands with it.
func (s *Service) Daily(ctx context.Context, userID uuid.UUID) (Daily, error) {
	var daily Daily
	err := s.withDaily(ctx, userID, func(d dailyTurn) error {
		players, err := d.q.CountDailyPlayers(ctx, d.challenge.Day)
		if err != nil {
			return fmt.Errorf("count daily players: %w", err)
		}
		daily = Daily{
			Day:           d.challenge.Day,
			State:         d.state(),
			QuestionCount: len(d.challenge.QuestionIds),
			Players:       int(players),
			NextAt:        nextDhakaMidnight(d.now),
		}
		return nil
	})
	return daily, err
}

// StartDaily starts the player's try of the day, or hands back the one still running.
func (s *Service) StartDaily(ctx context.Context, userID uuid.UUID) (DailyAttempt, error) {
	var out DailyAttempt
	err := s.withDaily(ctx, userID, func(d dailyTurn) error {
		attempt := d.attempt
		switch {
		case attempt == nil:
			created, err := d.q.InsertDailyAttempt(ctx, store.InsertDailyAttemptParams{
				UserID: userID, Day: d.challenge.Day, StartedAt: d.now, DeadlineAt: d.now.Add(DailyTimeLimit),
			})
			if err != nil {
				return fmt.Errorf("start daily attempt: %w", err)
			}
			attempt = &created
		case attempt.SubmittedAt != nil:
			return ErrDailyDone
		}

		questions, items, err := loadQuestions(ctx, d.q, d.challenge.QuestionIds)
		if err != nil {
			return err
		}
		out = DailyAttempt{ID: attempt.ID, DeadlineAt: attempt.DeadlineAt}
		for _, id := range d.challenge.QuestionIds {
			question, ok := questions[id]
			if !ok {
				continue
			}
			out.Questions = append(out.Questions, Question{
				ID:       id,
				Type:     question.Type,
				PromptBn: question.PromptBn,
				PromptEn: question.PromptEn,
				Items:    shuffledItems(attempt.ID, question.Type, items[id]),
			})
		}
		return nil
	})
	return out, err
}

// SubmitDaily marks the player's try. Answers that arrive after the time is up are not counted.
func (s *Service) SubmitDaily(ctx context.Context, userID uuid.UUID, answers Answers) (DailyResult, error) {
	var result DailyResult
	err := s.withDaily(ctx, userID, func(d dailyTurn) error {
		switch {
		case d.attempt == nil:
			return ErrDailyNotStarted
		case d.attempt.SubmittedAt != nil:
			return ErrDailyDone
		}
		for questionID, itemIDs := range answers {
			if !slices.Contains(d.challenge.QuestionIds, questionID) || len(itemIDs) > maxDailyAnswerItems {
				return ErrInvalidAnswers
			}
		}
		if err := d.finish(ctx, answers, d.now); err != nil {
			return err
		}
		var err error
		result, err = d.result(ctx)
		return err
	})
	return result, err
}

// DailyResult returns the player's finished try of today.
func (s *Service) DailyResult(ctx context.Context, userID uuid.UUID) (DailyResult, error) {
	var result DailyResult
	err := s.withDaily(ctx, userID, func(d dailyTurn) error {
		if d.attempt == nil || d.attempt.SubmittedAt == nil {
			return ErrDailyNotStarted
		}
		var err error
		result, err = d.result(ctx)
		return err
	})
	return result, err
}

// dailyTurn is one request about today's challenge, inside its transaction.
type dailyTurn struct {
	q         *store.Queries
	userID    uuid.UUID
	now       time.Time
	profile   store.LockProfileRow
	challenge store.GetDailyChallengeRow
	// attempt is nil until the player starts.
	attempt *store.DailyAttempt
	// light is what a try finished in this turn gave to the map.
	light *LightGain
}

func (d dailyTurn) state() string {
	switch {
	case d.attempt == nil:
		return DailyReady
	case d.attempt.SubmittedAt == nil:
		return DailyRunning
	default:
		return DailyDone
	}
}

// withDaily loads today's challenge and the player's try, and closes a try
// whose time ran out while the app was away.
func (s *Service) withDaily(ctx context.Context, userID uuid.UUID, fn func(dailyTurn) error) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		d := dailyTurn{q: store.New(tx), userID: userID, now: s.now()}
		var err error
		if d.profile, err = lockProfile(ctx, d.q, userID); err != nil {
			return err
		}
		if d.challenge, err = todaysChallenge(ctx, d.q, dhakaDay(d.now)); err != nil {
			return err
		}
		attempt, err := d.q.LockDailyAttempt(ctx, store.LockDailyAttemptParams{UserID: userID, Day: d.challenge.Day})
		switch {
		case errors.Is(err, pgx.ErrNoRows):
		case err != nil:
			return fmt.Errorf("load daily attempt: %w", err)
		default:
			d.attempt = &attempt
		}
		if d.attempt != nil && d.attempt.SubmittedAt == nil && d.now.After(d.attempt.DeadlineAt.Add(deadlineGrace)) {
			if err := d.finish(ctx, Answers{}, d.attempt.DeadlineAt); err != nil {
				return err
			}
		}
		return fn(d)
	})
}

// todaysChallenge returns the day's questions and picks them when nobody has yet.
func todaysChallenge(ctx context.Context, q *store.Queries, day time.Time) (store.GetDailyChallengeRow, error) {
	err := q.CreateDailyChallenge(ctx, store.CreateDailyChallengeParams{
		Day: day, RepeatAfterDays: DailyRepeatAfterDays, Size: DailySize,
	})
	if err != nil {
		return store.GetDailyChallengeRow{}, fmt.Errorf("pick daily questions: %w", err)
	}
	challenge, err := q.GetDailyChallenge(ctx, day)
	if errors.Is(err, pgx.ErrNoRows) {
		// The bank does not hold enough published questions yet.
		return store.GetDailyChallengeRow{}, ErrDailyNotReady
	}
	if err != nil {
		return store.GetDailyChallengeRow{}, fmt.Errorf("load daily challenge: %w", err)
	}
	return challenge, nil
}

// finish marks the answers and closes the try. A try with at least one answer
// counts as playing today, so it keeps the streak alive like a round does.
func (d *dailyTurn) finish(ctx context.Context, answers Answers, at time.Time) error {
	if d.now.After(d.attempt.DeadlineAt.Add(deadlineGrace)) {
		answers, at = Answers{}, d.attempt.DeadlineAt
	}
	questions, items, err := loadQuestions(ctx, d.q, d.challenge.QuestionIds)
	if err != nil {
		return err
	}
	answers = storedAnswers(d.attempt.ID, items, answers)
	correctIDs := []uuid.UUID{}
	for _, id := range d.challenge.QuestionIds {
		if question, ok := questions[id]; ok && isCorrect(question.Type, items[id], answers[id]) {
			correctIDs = append(correctIDs, id)
		}
	}
	raw, err := json.Marshal(answers)
	if err != nil {
		return fmt.Errorf("encode answers: %w", err)
	}
	count := int16(len(correctIDs))
	err = d.q.FinishDailyAttempt(ctx, store.FinishDailyAttemptParams{
		ID: d.attempt.ID, SubmittedAt: &at, Answers: raw, CorrectIds: correctIDs, CorrectCount: &count,
	})
	if err != nil {
		return fmt.Errorf("finish daily attempt: %w", err)
	}
	d.attempt.SubmittedAt, d.attempt.Answers = &at, raw
	d.attempt.CorrectIds, d.attempt.CorrectCount = correctIDs, &count
	d.light, err = addLight(ctx, d.q, d.userID, d.challenge.Day, correctIDs)
	if err != nil {
		return err
	}

	if len(answers) == 0 {
		return nil
	}
	streak, _, err := markPlayed(ctx, d.q, d.userID, d.profile, d.challenge.Day)
	if err != nil {
		return err
	}
	_, err = awardBadges(ctx, d.q, d.userID, roundFacts{streak: streak}, at)
	return err
}

// result builds the finished try with the numbers of everyone who has finished today.
func (d dailyTurn) result(ctx context.Context) (DailyResult, error) {
	answers, err := decodeAnswers(d.attempt.Answers)
	if err != nil {
		return DailyResult{}, err
	}
	questions, items, err := loadQuestions(ctx, d.q, d.challenge.QuestionIds)
	if err != nil {
		return DailyResult{}, err
	}
	players, err := d.q.CountDailyPlayers(ctx, d.challenge.Day)
	if err != nil {
		return DailyResult{}, fmt.Errorf("count daily players: %w", err)
	}
	rightRows, err := d.q.CountDailyRightAnswers(ctx, d.challenge.Day)
	if err != nil {
		return DailyResult{}, fmt.Errorf("count right answers: %w", err)
	}
	right := make(map[uuid.UUID]int64, len(rightRows))
	for _, row := range rightRows {
		right[row.QuestionID] = row.Players
	}

	result := DailyResult{
		Day:          d.challenge.Day,
		CorrectCount: len(d.attempt.CorrectIds),
		Total:        len(d.challenge.QuestionIds),
		Players:      int(players),
		NextAt:       nextDhakaMidnight(d.now),
		Light:        d.light,
	}
	if others := players - 1; others > 0 {
		below, err := d.q.CountDailyPlayersBelow(ctx, store.CountDailyPlayersBelowParams{
			Day: d.challenge.Day, CorrectCount: int32(result.CorrectCount),
		})
		if err != nil {
			return DailyResult{}, fmt.Errorf("count lower scores: %w", err)
		}
		percent := int(below * 100 / others)
		result.BetterThanPercent = &percent
	}
	for i, id := range d.challenge.QuestionIds {
		question, ok := questions[id]
		if !ok {
			continue
		}
		rq := reviewQuestion(d.attempt.ID, i+1, question, items[id], answers[id])
		// The stored mark stands even if the question was edited afterwards.
		rq.Correct = slices.Contains(d.attempt.CorrectIds, id)
		percent := 0
		if players > 0 {
			percent = int(right[id] * 100 / players)
		}
		result.Questions = append(result.Questions, DailyQuestion{ReviewQuestion: rq, RightPercent: percent})
	}
	return result, nil
}

// nextDhakaMidnight is the moment the Dhaka calendar moves to the next day.
func nextDhakaMidnight(now time.Time) time.Time {
	y, m, day := now.In(dhaka).Date()
	return time.Date(y, m, day+1, 0, 0, 0, 0, dhaka)
}
