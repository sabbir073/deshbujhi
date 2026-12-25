package game

import (
	"context"
	"errors"
	"fmt"
	"slices"
	"strings"
	"unicode/utf8"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// LearnTarget is how many right answers in a row take a question off the mistakes list.
	LearnTarget = 2

	practiceSize    = 10
	maxMistakesList = 200
	maxReportDetail = 500
)

var (
	ErrNoMistakes       = errors.New("no mistakes to practise")
	ErrQuestionNotFound = errors.New("question not found")
	ErrInvalidReport    = errors.New("invalid report")
)

// Mistake is a question the player got wrong and has not learned yet.
type Mistake struct {
	QuestionID   uuid.UUID
	LevelNumber  int
	PromptBn     string
	PromptEn     *string
	TimesWrong   int
	LearnedCount int
}

// MistakeTopic counts the mistakes of one level, for the filter chips.
type MistakeTopic struct {
	LevelNumber int
	TitleBn     string
	TitleEn     string
	Count       int
}

type Mistakes struct {
	Total  int
	Topics []MistakeTopic
	Items  []Mistake
}

// Practice is an untimed set of the player's own mistakes, without the answer key.
type Practice struct {
	ID        uuid.UUID
	Questions []Question
}

type PracticeResult struct {
	CorrectCount int
	Total        int
	// Learned is how many questions left the mistakes list with this practice.
	Learned   int
	Remaining int
	Questions []ReviewQuestion
}

// Mistakes lists what the player still has to learn, the latest mistake first.
func (s *Service) Mistakes(ctx context.Context, userID uuid.UUID) (Mistakes, error) {
	q := store.New(s.db)
	topics, err := q.ListMistakeTopics(ctx, userID)
	if err != nil {
		return Mistakes{}, fmt.Errorf("list mistake topics: %w", err)
	}
	rows, err := q.ListMistakes(ctx, store.ListMistakesParams{UserID: userID, MaxCount: maxMistakesList})
	if err != nil {
		return Mistakes{}, fmt.Errorf("list mistakes: %w", err)
	}

	out := Mistakes{
		Topics: make([]MistakeTopic, 0, len(topics)),
		Items:  make([]Mistake, 0, len(rows)),
	}
	for _, topic := range topics {
		out.Total += int(topic.Mistakes)
		out.Topics = append(out.Topics, MistakeTopic{
			LevelNumber: int(topic.Number),
			TitleBn:     topic.TitleBn,
			TitleEn:     topic.TitleEn,
			Count:       int(topic.Mistakes),
		})
	}
	for _, row := range rows {
		out.Items = append(out.Items, Mistake{
			QuestionID:   row.QuestionID,
			LevelNumber:  int(row.LevelNumber),
			PromptBn:     row.PromptBn,
			PromptEn:     row.PromptEn,
			TimesWrong:   int(row.TimesWrong),
			LearnedCount: int(row.LearnedCount),
		})
	}
	return out, nil
}

// StartPractice draws up to ten of the player's mistakes, from one level or from all.
// Nothing is stored: practice has no timer, no score and no rewards. So the answers come back
// without the practice they belong to, and the ids of the items are made for the player instead.
func (s *Service) StartPractice(ctx context.Context, userID uuid.UUID, levelNumber *int) (Practice, error) {
	q := store.New(s.db)
	params := store.PickMistakesParams{UserID: userID, MaxCount: practiceSize}
	if levelNumber != nil {
		number := int32(*levelNumber)
		params.LevelNumber = &number
	}
	ids, err := q.PickMistakes(ctx, params)
	if err != nil {
		return Practice{}, fmt.Errorf("pick mistakes: %w", err)
	}
	if len(ids) == 0 {
		return Practice{}, ErrNoMistakes
	}
	questions, items, err := loadQuestions(ctx, q, ids)
	if err != nil {
		return Practice{}, err
	}

	practice := Practice{ID: uuid.New(), Questions: make([]Question, 0, len(ids))}
	for _, id := range ids {
		question, ok := questions[id]
		if !ok {
			continue
		}
		practice.Questions = append(practice.Questions, Question{
			ID:       id,
			Type:     question.Type,
			PromptBn: question.PromptBn,
			PromptEn: question.PromptEn,
			Items:    shuffledItems(userID, question.Type, items[id]),
		})
	}
	return practice, nil
}

// CheckPractice marks practice answers and moves the mistakes list on. Only
// questions that are on the player's own list are marked, so this call cannot
// be used to read the answer key of a question the player has not played.
func (s *Service) CheckPractice(ctx context.Context, userID uuid.UUID, answers Answers) (PracticeResult, error) {
	if len(answers) == 0 || len(answers) > practiceSize {
		return PracticeResult{}, ErrInvalidAnswers
	}
	asked := make([]uuid.UUID, 0, len(answers))
	for id := range answers {
		asked = append(asked, id)
	}

	var result PracticeResult
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if _, err := lockProfile(ctx, q, userID); err != nil {
			return err
		}
		ids, err := q.LockMistakes(ctx, store.LockMistakesParams{UserID: userID, QuestionIds: asked})
		if err != nil {
			return fmt.Errorf("load mistakes: %w", err)
		}
		if len(ids) == 0 {
			return ErrNoMistakes
		}
		questions, items, err := loadQuestions(ctx, q, ids)
		if err != nil {
			return err
		}

		answers := storedAnswers(userID, items, answers)
		var right, wrong []uuid.UUID
		for i, id := range ids {
			question, ok := questions[id]
			if !ok {
				continue
			}
			rq := reviewQuestion(userID, i+1, question, items[id], answers[id])
			// As in a round, a question left empty is explained but not counted against the player.
			switch {
			case rq.Correct:
				right = append(right, id)
			case len(answers[id]) > 0:
				wrong = append(wrong, id)
			}
			result.Questions = append(result.Questions, rq)
		}
		result.Total = len(result.Questions)
		result.CorrectCount = len(right)

		if len(right) > 0 {
			err = q.CreditMistakes(ctx, store.CreditMistakesParams{UserID: userID, QuestionIds: right})
			if err != nil {
				return fmt.Errorf("credit mistakes: %w", err)
			}
		}
		if len(wrong) > 0 {
			err = q.RecordMistakes(ctx, store.RecordMistakesParams{UserID: userID, QuestionIds: wrong, WrongAt: s.now()})
			if err != nil {
				return fmt.Errorf("record mistakes: %w", err)
			}
		}
		learned, err := q.DeleteLearnedMistakes(ctx, store.DeleteLearnedMistakesParams{UserID: userID, LearnTarget: LearnTarget})
		if err != nil {
			return fmt.Errorf("clear learned mistakes: %w", err)
		}
		remaining, err := q.CountMistakes(ctx, userID)
		if err != nil {
			return fmt.Errorf("count mistakes: %w", err)
		}
		result.Learned = int(learned)
		result.Remaining = int(remaining)
		return nil
	})
	if err != nil {
		return PracticeResult{}, err
	}
	sortWrongFirst(result.Questions)
	return result, nil
}

// trackMistakes keeps the mistakes list in step with a finished round. A question
// the player left empty is not a mistake: they never tried it.
func trackMistakes(
	ctx context.Context,
	q *store.Queries,
	userID uuid.UUID,
	attempt store.RoundAttempt,
	answers Answers,
	correctIDs []uuid.UUID,
) error {
	var wrong []uuid.UUID
	for _, id := range attempt.QuestionIds {
		if len(answers[id]) > 0 && !slices.Contains(correctIDs, id) {
			wrong = append(wrong, id)
		}
	}
	if len(correctIDs) > 0 {
		err := q.CreditMistakes(ctx, store.CreditMistakesParams{UserID: userID, QuestionIds: correctIDs})
		if err != nil {
			return fmt.Errorf("credit mistakes: %w", err)
		}
		_, err = q.DeleteLearnedMistakes(ctx, store.DeleteLearnedMistakesParams{UserID: userID, LearnTarget: LearnTarget})
		if err != nil {
			return fmt.Errorf("clear learned mistakes: %w", err)
		}
	}
	if len(wrong) > 0 {
		submittedAt := attempt.DeadlineAt
		if attempt.SubmittedAt != nil {
			submittedAt = *attempt.SubmittedAt
		}
		err := q.RecordMistakes(ctx, store.RecordMistakesParams{UserID: userID, QuestionIds: wrong, WrongAt: submittedAt})
		if err != nil {
			return fmt.Errorf("record mistakes: %w", err)
		}
	}
	return nil
}

// ReportQuestion files a player's note about a question they have played.
// Reporting the same question again replaces the note that is still open.
func (s *Service) ReportQuestion(
	ctx context.Context,
	userID, questionID uuid.UUID,
	reason store.ReportReason,
	detail string,
) error {
	detail = strings.TrimSpace(detail)
	if utf8.RuneCountInString(detail) > maxReportDetail {
		return ErrInvalidReport
	}
	q := store.New(s.db)
	// A question the player never saw is treated as unknown, so ids cannot be probed.
	seen, err := q.HasSeenQuestion(ctx, store.HasSeenQuestionParams{UserID: userID, QuestionID: questionID})
	if err != nil {
		return fmt.Errorf("check question: %w", err)
	}
	if !seen {
		return ErrQuestionNotFound
	}
	err = q.UpsertQuestionReport(ctx, store.UpsertQuestionReportParams{
		QuestionID: questionID,
		UserID:     userID,
		Reason:     reason,
		Detail:     detail,
	})
	if err != nil {
		return fmt.Errorf("save report: %w", err)
	}
	return nil
}

// reviewQuestion marks one answer and attaches the answer key and the explanation.
// The items carry the same ids as when the question was asked with this seed.
func reviewQuestion(
	seed uuid.UUID,
	number int,
	question store.ListQuestionsByIDsRow,
	items []store.QuestionItem,
	selected []uuid.UUID,
) ReviewQuestion {
	rq := ReviewQuestion{
		ID:            question.ID,
		Number:        number,
		Type:          question.Type,
		PromptBn:      question.PromptBn,
		PromptEn:      question.PromptEn,
		ExplanationBn: question.ExplanationBn,
		Source:        QuestionSource{TitleBn: question.SourceTitleBn, Ref: question.SourceRef, URL: question.SourceUrl},
		Correct:       isCorrect(question.Type, items, selected),
		Selected:      make([]uuid.UUID, 0, len(selected)),
		Items:         make([]ReviewItem, 0, len(items)),
	}
	for _, id := range selected {
		rq.Selected = append(rq.Selected, shownItemID(seed, id))
	}
	for _, item := range items {
		rq.Items = append(rq.Items, ReviewItem{
			ID:              shownItemID(seed, item.ID),
			TextBn:          item.TextBn,
			Side:            item.PairSide,
			IsCorrect:       item.IsCorrect,
			CorrectPosition: intPtr(item.CorrectPosition),
			PairKey:         intPtr(item.PairKey),
		})
	}
	return rq
}

// sortWrongFirst puts wrong answers first and otherwise keeps the order asked.
func sortWrongFirst(questions []ReviewQuestion) {
	slices.SortStableFunc(questions, func(a, b ReviewQuestion) int {
		switch {
		case a.Correct == b.Correct:
			return 0
		case !a.Correct:
			return -1
		default:
			return 1
		}
	})
}
