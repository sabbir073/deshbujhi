package httpapi

import (
	"bytes"
	"net/http"
	"slices"
	"testing"

	"github.com/google/uuid"
)

// storedItems lists the ids of the database for the items of a question.
func (e *testEnv) storedItems(t *testing.T, question uuid.UUID) map[uuid.UUID]bool {
	t.Helper()
	rows, err := e.db.Query(t.Context(), `SELECT id FROM question_items WHERE question_id = $1`, question)
	if err != nil {
		t.Fatal(err)
	}
	defer rows.Close()
	ids := map[uuid.UUID]bool{}
	for rows.Next() {
		var id uuid.UUID
		if err := rows.Scan(&id); err != nil {
			t.Fatal(err)
		}
		ids[id] = true
	}
	return ids
}

func TestItemIDsKeepTheAnswerToThemselves(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	env.openEvent(t)
	env.seedEventQuestions(t, 12)
	asha, babul := env.signInGuest(t), env.signInGuest(t)
	token := asha.Tokens.AccessToken

	hidden := func(t *testing.T, questions []Question) {
		t.Helper()
		if len(questions) == 0 {
			t.Fatal("no questions")
		}
		for _, q := range questions {
			stored := env.storedItems(t, q.Id)
			for _, item := range q.Items {
				if stored[item.Id] {
					t.Fatalf("a %s question was sent with an id of the database", q.Type)
				}
			}
		}
	}

	attempt := env.startRound(t, token, 1, 1)
	path := "/v1/attempts/" + attempt.Id.String()

	t.Run("no way to play sends the ids of the database", func(t *testing.T) {
		hidden(t, attempt.Questions)
		hidden(t, env.startDaily(t, token).Questions)
		hidden(t, env.startEvent(t, token).Questions)
		duel := env.challenge(t, token, babul, nil)
		env.accept(t, babul.Tokens.AccessToken, duel.Code)
		res := env.do(t, http.MethodPost, "/v1/duels/"+duel.Code+"/start", nil, bearer(token))
		var play DuelPlay
		res.decode(t, &play)
		hidden(t, play.Questions)
	})

	t.Run("the ids in order are not the steps in order, whoever plays", func(t *testing.T) {
		solved, asked := 0, 0
		for range 12 {
			other := env.startRound(t, env.signInGuest(t).Tokens.AccessToken, 1, 1)
			for _, q := range other.Questions {
				if q.Type != Order {
					continue
				}
				asked++
				right := env.answerFor(t, q, true)
				if slices.IsSortedFunc(right, func(a, b uuid.UUID) int { return bytes.Compare(a[:], b[:]) }) {
					solved++
				}
			}
		}
		if asked == 0 || solved == asked {
			t.Fatalf("sorting the ids solves %d of %d questions", solved, asked)
		}
	})

	t.Run("a round picked up again and its review speak the same ids", func(t *testing.T) {
		sheet := env.sheet(t, attempt, 1, 2)
		if res := env.do(t, http.MethodPut, path+"/answers", sheet, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("save: status = %d, body = %s", res.status, res.body)
		}
		var active Attempt
		env.do(t, http.MethodGet, "/v1/attempts/active", nil, bearer(token)).decode(t, &active)
		for id, picked := range sheet.Answers {
			if !slices.Equal(active.Answers[id], picked) {
				t.Fatalf("question %s: saved %v, got back %v", id, picked, active.Answers[id])
			}
		}
		if outcome := env.submit(t, token, attempt.Id, nil); outcome.Result.CorrectCount != 8 {
			t.Fatalf("result = %+v", outcome.Result)
		}
		var review AttemptReview
		env.do(t, http.MethodGet, path+"/review", nil, bearer(token)).decode(t, &review)
		for _, q := range review.Questions {
			if !slices.Equal(q.Selected, sheet.Answers[q.Id.String()]) {
				t.Errorf("question %s: picked %v, review says %v", q.Id, sheet.Answers[q.Id.String()], q.Selected)
			}
			for _, id := range q.Selected {
				if !slices.ContainsFunc(q.Items, func(item ReviewItem) bool { return item.Id == id }) {
					t.Errorf("question %s: the picked item %s is not among its items", q.Id, id)
				}
			}
		}
	})

	t.Run("a round that began with the ids of the database can be finished", func(t *testing.T) {
		later := env.startRound(t, babul.Tokens.AccessToken, 1, 1)
		answers := Answers{}
		for _, q := range later.Questions {
			answers[q.Id.String()] = env.storedAnswerFor(t, q, true)
		}
		outcome := env.submit(t, babul.Tokens.AccessToken, later.Id, AnswerSheet{Seq: 1, Answers: answers})
		if outcome.Result.CorrectCount != 10 {
			t.Fatalf("result = %+v", outcome.Result)
		}
	})
}
