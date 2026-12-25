package game

import (
	"context"
	"crypto/sha256"
	"fmt"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// The ids of question items in the database are time ordered, and the steps of an ordering
// question are saved in the right order. Sent as they are, sorting them would solve the question.
// So the app only ever sees ids made for one round, one duel or one player's practice (the seed).

// shownItemID is the id an item wears for the app.
func shownItemID(seed, itemID uuid.UUID) uuid.UUID {
	raw := append([]byte("shown item"), seed[:]...)
	sum := sha256.Sum256(append(raw, itemID[:]...))
	var id uuid.UUID
	copy(id[:], sum[:])
	id[6] = id[6]&0x0f | 0x80 // Version 8: made by the application.
	id[8] = id[8]&0x3f | 0x80
	return id
}

// storedAnswers turns the ids the app sent back into those of the database. The ids of the
// database are taken too: a round that was running before the app got ids of its own holds them.
// An unknown id stays as it is and marks the answer wrong.
func storedAnswers(seed uuid.UUID, items map[uuid.UUID][]store.QuestionItem, answers Answers) Answers {
	return translate(answers, items, func(item store.QuestionItem) (from, to uuid.UUID) {
		return shownItemID(seed, item.ID), item.ID
	})
}

// shownAnswers turns saved answers into the ids the app knows.
func shownAnswers(seed uuid.UUID, items map[uuid.UUID][]store.QuestionItem, answers Answers) Answers {
	return translate(answers, items, func(item store.QuestionItem) (from, to uuid.UUID) {
		return item.ID, shownItemID(seed, item.ID)
	})
}

func translate(answers Answers, items map[uuid.UUID][]store.QuestionItem, pair func(store.QuestionItem) (from, to uuid.UUID)) Answers {
	out := make(Answers, len(answers))
	for questionID, picked := range answers {
		names := make(map[uuid.UUID]uuid.UUID, len(items[questionID]))
		for _, item := range items[questionID] {
			from, to := pair(item)
			names[from] = to
		}
		translated := make([]uuid.UUID, len(picked))
		for i, id := range picked {
			if known, ok := names[id]; ok {
				id = known
			}
			translated[i] = id
		}
		out[questionID] = translated
	}
	return out
}

// itemsOfAnswers loads the items of the questions an answer sheet speaks about.
func itemsOfAnswers(ctx context.Context, q *store.Queries, answers Answers) (map[uuid.UUID][]store.QuestionItem, error) {
	ids := make([]uuid.UUID, 0, len(answers))
	for id := range answers {
		ids = append(ids, id)
	}
	rows, err := q.ListItemsByQuestionIDs(ctx, ids)
	if err != nil {
		return nil, fmt.Errorf("load question items: %w", err)
	}
	items := make(map[uuid.UUID][]store.QuestionItem, len(ids))
	for _, row := range rows {
		items[row.QuestionID] = append(items[row.QuestionID], row)
	}
	return items, nil
}
