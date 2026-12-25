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
	ErrNoEvent         = errors.New("no event is running")
	ErrEventNotStarted = errors.New("event quiz not started")
)

const (
	// EventSize is how many questions one try of an event quiz asks.
	EventSize = 10
	// EventTimeLimit is the time for one try, the same as a round of a level.
	EventTimeLimit = 10 * time.Minute
	// EventBadgeScore is the score that earns the event's limited badge.
	EventBadgeScore = 9

	// The event page shows the top of the leaderboard and the player's own row.
	eventLeaderCount = 3
)

// EventLeader is one row of an event's leaderboard.
type EventLeader struct {
	Rank        int
	UserID      uuid.UUID
	DisplayName string
	Avatar      *string
	DistrictBn  *string
	DistrictEn  *string
	// Score is the player's best number of right answers.
	Score int
}

// Event is the running national-day event as one player sees it.
type Event struct {
	Key   string
	Theme string
	// ImageID is the uploaded picture of a day the app has no drawing for.
	ImageID *uuid.UUID
	// Accent is the colour such a day wears, or empty.
	Accent string
	// Mood is festive or calm. A calm day goes without confetti, sound and cheering.
	Mood string
	// FocusX and FocusY are the point of the picture that stays visible, from 0 to 1.
	FocusX float64
	FocusY float64
	// FrontImageID is a see-through picture that stands on the scene.
	FrontImageID *uuid.UUID
	// ShadeColor is the shade behind the texts on the picture. Empty means it is mixed from the accent.
	ShadeColor string
	// TextOnImage is light or dark.
	TextOnImage string
	TitleBn     string
	TitleEn     string
	IntroBn     string
	IntroEn     string
	GreetingBn  string
	GreetingEn  string
	// ThemedHome is true when the home screen wears the colours of the event.
	ThemedHome bool
	// Day is the national day, the last day of the event.
	Day time.Time
	// EndsAt is the midnight in Dhaka that closes the national day.
	EndsAt time.Time
	// Players is how many players have finished the quiz at least once.
	Players int
	// Badge is the limited badge, with the day the player earned it if they did.
	Badge   Badge
	Leaders []EventLeader
	// Me is the player's own row. It is nil until they finish a try.
	Me *EventLeader
}

// EventAttempt is one try of the event quiz, without the answer key.
type EventAttempt struct {
	ID         uuid.UUID
	DeadlineAt time.Time
	Questions  []Question
}

// EventResult is a marked try of the event quiz.
type EventResult struct {
	CorrectCount int
	Total        int
	// Best is the player's best score in this event, this try included.
	Best int
	// Rank is the player's place on the event leaderboard.
	Rank int
	// NewBadge is the limited badge when this try has just earned it.
	NewBadge *Badge
	// Questions keep the order they were asked in.
	Questions []ReviewQuestion
}

// CurrentEvent returns the event that runs today. It gives ErrNoEvent on an
// ordinary day, and while an event has too few questions to be played.
func (s *Service) CurrentEvent(ctx context.Context, userID uuid.UUID) (Event, error) {
	q := store.New(s.db)
	now := s.now()
	row, err := runningEvent(ctx, q, now)
	if err != nil {
		return Event{}, err
	}
	players, err := q.CountEventPlayers(ctx, row.Key)
	if err != nil {
		return Event{}, fmt.Errorf("count event players: %w", err)
	}
	badge, err := eventBadge(ctx, q, userID, row.BadgeKey)
	if err != nil {
		return Event{}, err
	}
	event := Event{
		Key:          row.Key,
		Theme:        row.Theme,
		ImageID:      row.ImageID,
		Accent:       row.Accent,
		Mood:         row.Mood,
		FocusX:       row.FocusX,
		FocusY:       row.FocusY,
		FrontImageID: row.FrontImageID,
		ShadeColor:   row.ShadeColor,
		TextOnImage:  row.TextOnImage,
		TitleBn:      row.TitleBn,
		TitleEn:      row.TitleEn,
		IntroBn:      row.IntroBn,
		IntroEn:      row.IntroEn,
		GreetingBn:   row.GreetingBn,
		GreetingEn:   row.GreetingEn,
		ThemedHome:   row.ThemedHome,
		Day:          row.Day,
		EndsAt:       eventEnd(row.Day),
		Players:      int(players),
		Badge:        badge,
	}

	leaders, err := q.ListEventLeaders(ctx, store.ListEventLeadersParams{EventKey: row.Key, MaxCount: eventLeaderCount})
	if err != nil {
		return Event{}, fmt.Errorf("list event leaders: %w", err)
	}
	for i, leader := range leaders {
		event.Leaders = append(event.Leaders, EventLeader{
			Rank:        i + 1,
			UserID:      leader.UserID,
			DisplayName: leader.DisplayName,
			Avatar:      leader.Avatar,
			DistrictBn:  leader.DistrictBn,
			DistrictEn:  leader.DistrictEn,
			Score:       int(leader.BestCount),
		})
	}
	score, err := q.GetEventScore(ctx, store.GetEventScoreParams{EventKey: row.Key, UserID: userID})
	switch {
	case errors.Is(err, pgx.ErrNoRows):
	case err != nil:
		return Event{}, fmt.Errorf("load event score: %w", err)
	default:
		event.Me = &EventLeader{Rank: int(score.Rank), UserID: userID, Score: int(score.BestCount)}
	}
	return event, nil
}

// StartEvent starts a try of the running event's quiz, or hands back the one
// still running. Every try draws its questions afresh from the event's bank.
func (s *Service) StartEvent(ctx context.Context, userID uuid.UUID) (EventAttempt, error) {
	var out EventAttempt
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		now := s.now()
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		attempt, err := openEventAttempt(ctx, q, userID)
		if err != nil {
			return err
		}
		// A try whose time ran out while the app was away is closed first.
		if attempt != nil && now.After(attempt.DeadlineAt.Add(deadlineGrace)) {
			if _, err := finishEventAttempt(ctx, q, profile, *attempt, Answers{}, now); err != nil {
				return err
			}
			attempt = nil
		}
		if attempt == nil {
			event, err := runningEvent(ctx, q, now)
			if err != nil {
				return err
			}
			ids, err := q.PickEventQuestions(ctx, store.PickEventQuestionsParams{
				EventKey: event.Key, UserID: userID, Size: EventSize,
			})
			if err != nil {
				return fmt.Errorf("pick event questions: %w", err)
			}
			created, err := q.InsertEventAttempt(ctx, store.InsertEventAttemptParams{
				UserID: userID, EventKey: event.Key, QuestionIds: ids, StartedAt: now, DeadlineAt: now.Add(EventTimeLimit),
			})
			if err != nil {
				return fmt.Errorf("start event attempt: %w", err)
			}
			attempt = &created
		}

		questions, items, err := loadQuestions(ctx, q, attempt.QuestionIds)
		if err != nil {
			return err
		}
		out = EventAttempt{ID: attempt.ID, DeadlineAt: attempt.DeadlineAt}
		for _, id := range attempt.QuestionIds {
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

// SubmitEvent marks the player's running try. Answers that arrive after the
// time is up are not counted.
func (s *Service) SubmitEvent(ctx context.Context, userID uuid.UUID, answers Answers) (EventResult, error) {
	var result EventResult
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		profile, err := lockProfile(ctx, q, userID)
		if err != nil {
			return err
		}
		attempt, err := openEventAttempt(ctx, q, userID)
		if err != nil {
			return err
		}
		if attempt == nil {
			return ErrEventNotStarted
		}
		for questionID, itemIDs := range answers {
			if !slices.Contains(attempt.QuestionIds, questionID) || len(itemIDs) > maxItemsPerAnswer {
				return ErrInvalidAnswers
			}
		}
		result, err = finishEventAttempt(ctx, q, profile, *attempt, answers, s.now())
		return err
	})
	return result, err
}

// runningEvent finds today's event and makes sure its bank can fill a quiz.
func runningEvent(ctx context.Context, q *store.Queries, now time.Time) (store.Event, error) {
	event, err := q.GetCurrentEvent(ctx, dhakaDay(now))
	if errors.Is(err, pgx.ErrNoRows) {
		return store.Event{}, ErrNoEvent
	}
	if err != nil {
		return store.Event{}, fmt.Errorf("load current event: %w", err)
	}
	questions, err := q.CountEventQuestions(ctx, event.Key)
	if err != nil {
		return store.Event{}, fmt.Errorf("count event questions: %w", err)
	}
	if questions < EventSize {
		return store.Event{}, ErrNoEvent
	}
	return event, nil
}

func openEventAttempt(ctx context.Context, q *store.Queries, userID uuid.UUID) (*store.EventAttempt, error) {
	attempt, err := q.LockOpenEventAttempt(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, fmt.Errorf("load event attempt: %w", err)
	}
	return &attempt, nil
}

func eventBadge(ctx context.Context, q *store.Queries, userID uuid.UUID, key string) (Badge, error) {
	row, err := q.GetBadgeFor(ctx, store.GetBadgeForParams{UserID: userID, Key: key})
	if err != nil {
		return Badge{}, fmt.Errorf("load event badge: %w", err)
	}
	return Badge{
		Key:           row.Key,
		TitleBn:       row.TitleBn,
		TitleEn:       row.TitleEn,
		DescriptionBn: row.DescriptionBn,
		DescriptionEn: row.DescriptionEn,
		Icon:          row.Icon,
		Color:         row.Color,
		Limited:       row.IsLimited,
		EarnedAt:      row.EarnedAt,
	}, nil
}

// finishEventAttempt marks the answers, closes the try, keeps the best score
// and gives the limited badge. A try with at least one answer counts as
// playing today, so it keeps the streak alive like a round does.
func finishEventAttempt(
	ctx context.Context,
	q *store.Queries,
	profile store.LockProfileRow,
	attempt store.EventAttempt,
	answers Answers,
	now time.Time,
) (EventResult, error) {
	at := now
	if now.After(attempt.DeadlineAt.Add(deadlineGrace)) {
		answers, at = Answers{}, attempt.DeadlineAt
	}
	questions, items, err := loadQuestions(ctx, q, attempt.QuestionIds)
	if err != nil {
		return EventResult{}, err
	}
	answers = storedAnswers(attempt.ID, items, answers)
	result := EventResult{Total: len(attempt.QuestionIds)}
	correctIDs := []uuid.UUID{}
	for i, id := range attempt.QuestionIds {
		question, ok := questions[id]
		if !ok {
			continue
		}
		review := reviewQuestion(attempt.ID, i+1, question, items[id], answers[id])
		if review.Correct {
			correctIDs = append(correctIDs, id)
		}
		result.Questions = append(result.Questions, review)
	}
	result.CorrectCount = len(correctIDs)

	raw, err := json.Marshal(answers)
	if err != nil {
		return EventResult{}, fmt.Errorf("encode answers: %w", err)
	}
	count := int16(result.CorrectCount)
	err = q.FinishEventAttempt(ctx, store.FinishEventAttemptParams{
		ID: attempt.ID, SubmittedAt: &at, Answers: raw, CorrectIds: correctIDs, CorrectCount: &count,
	})
	if err != nil {
		return EventResult{}, fmt.Errorf("finish event attempt: %w", err)
	}
	err = q.UpsertEventScore(ctx, store.UpsertEventScoreParams{
		EventKey: attempt.EventKey, UserID: attempt.UserID, BestCount: count, BestAt: at,
	})
	if err != nil {
		return EventResult{}, fmt.Errorf("save event score: %w", err)
	}
	score, err := q.GetEventScore(ctx, store.GetEventScoreParams{EventKey: attempt.EventKey, UserID: attempt.UserID})
	if err != nil {
		return EventResult{}, fmt.Errorf("load event score: %w", err)
	}
	result.Best, result.Rank = int(score.BestCount), int(score.Rank)

	if result.CorrectCount >= EventBadgeScore {
		if result.NewBadge, err = awardEventBadge(ctx, q, attempt, at); err != nil {
			return EventResult{}, err
		}
	}
	if len(answers) > 0 {
		streak, _, err := markPlayed(ctx, q, attempt.UserID, profile, dhakaDay(at))
		if err != nil {
			return EventResult{}, err
		}
		if _, err := awardBadges(ctx, q, attempt.UserID, roundFacts{streak: streak}, at); err != nil {
			return EventResult{}, err
		}
	}
	return result, nil
}

// awardEventBadge gives the event's badge and returns it, or nil when the player has it already.
func awardEventBadge(ctx context.Context, q *store.Queries, attempt store.EventAttempt, at time.Time) (*Badge, error) {
	event, err := q.GetEvent(ctx, attempt.EventKey)
	if err != nil {
		return nil, fmt.Errorf("load event: %w", err)
	}
	badge, err := eventBadge(ctx, q, attempt.UserID, event.BadgeKey)
	if err != nil {
		return nil, err
	}
	if badge.EarnedAt != nil {
		return nil, nil
	}
	err = q.AwardBadge(ctx, store.AwardBadgeParams{UserID: attempt.UserID, BadgeKey: badge.Key, EarnedAt: at})
	if err != nil {
		return nil, fmt.Errorf("award badge %s: %w", badge.Key, err)
	}
	badge.EarnedAt = &at
	return &badge, nil
}

// eventEnd is the midnight in Dhaka that closes the event's last day.
func eventEnd(day time.Time) time.Time {
	y, m, d := day.Date()
	return time.Date(y, m, d+1, 0, 0, 0, 0, dhaka)
}
