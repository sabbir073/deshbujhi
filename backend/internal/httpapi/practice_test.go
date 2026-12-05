package httpapi

import (
	"context"
	"net/http"
	"strings"
	"testing"

	"github.com/google/uuid"
)

func (e *testEnv) mistakes(t *testing.T, token string) MistakeList {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/mistakes", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("mistakes: status = %d, body = %s", res.status, res.body)
	}
	var list MistakeList
	res.decode(t, &list)
	return list
}

func (e *testEnv) startPractice(t *testing.T, token string, body any) Practice {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/practice/mistakes", body, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("start practice: status = %d, body = %s", res.status, res.body)
	}
	var practice Practice
	res.decode(t, &practice)
	return practice
}

// checkPractice answers every practice question right, except the first `wrong` ones.
func (e *testEnv) checkPractice(t *testing.T, token string, practice Practice, wrong int) PracticeResult {
	t.Helper()
	answers := Answers{}
	for i, q := range practice.Questions {
		answers[q.Id.String()] = e.answerFor(t, q, i >= wrong)
	}
	res := e.do(t, http.MethodPost, "/v1/practice/mistakes/check", PracticeAnswers{Answers: answers}, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("check practice: status = %d, body = %s", res.status, res.body)
	}
	var result PracticeResult
	res.decode(t, &result)
	return result
}

func TestMistakesPractice(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)

	t.Run("wrong answers of a round land on the mistakes list", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		if list := env.mistakes(t, token); list.Total != 0 || len(list.Items) != 0 {
			t.Fatalf("a new player has mistakes: %+v", list)
		}
		attempt, _ := env.playRound(t, token, 1, 1, 3)

		list := env.mistakes(t, token)
		if list.Total != 3 || len(list.Items) != 3 || list.LearnTarget != 2 {
			t.Fatalf("list = %+v", list)
		}
		if len(list.Topics) != 1 || list.Topics[0].LevelNumber != 1 || list.Topics[0].Count != 3 {
			t.Errorf("topics = %+v", list.Topics)
		}
		wrong := questionIDs(attempt)[:3]
		for _, m := range list.Items {
			if m.TimesWrong != 1 || m.LearnedCount != 0 || m.LevelNumber != 1 || m.PromptBn == "" {
				t.Errorf("mistake = %+v", m)
			}
			found := false
			for _, id := range wrong {
				found = found || id == m.QuestionId
			}
			if !found {
				t.Errorf("question %s was answered right but is listed", m.QuestionId)
			}
		}
	})

	t.Run("a question left empty is not a mistake", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		env.submit(t, token, attempt.Id, nil)
		if list := env.mistakes(t, token); list.Total != 0 {
			t.Errorf("total = %d", list.Total)
		}
	})

	t.Run("two right answers in a row take a question off the list", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		env.playRound(t, token, 1, 1, 3)
		before := env.me(t, token)

		res := env.do(t, http.MethodPost, "/v1/practice/mistakes", nil, bearer(token))
		for _, secret := range []string{"is_correct", "correct_position", "pair_key", "explanation"} {
			if strings.Contains(string(res.body), secret) {
				t.Errorf("practice response contains %q", secret)
			}
		}
		practice := env.startPractice(t, token, PracticeRequest{LevelNumber: ptr(1)})
		if len(practice.Questions) != 3 {
			t.Fatalf("questions = %d", len(practice.Questions))
		}

		first := env.checkPractice(t, token, practice, 0)
		if first.CorrectCount != 3 || first.Total != 3 || first.Learned != 0 || first.Remaining != 3 {
			t.Fatalf("first check = %+v", first)
		}
		for _, q := range first.Questions {
			if !q.Correct || q.ExplanationBn == "" || len(q.Items) == 0 {
				t.Errorf("review question = %+v", q)
			}
		}
		for _, m := range env.mistakes(t, token).Items {
			if m.LearnedCount != 1 {
				t.Errorf("learned count = %d", m.LearnedCount)
			}
		}

		// One wrong answer starts that question again; the other two are learned.
		second := env.checkPractice(t, token, practice, 1)
		if second.CorrectCount != 2 || second.Learned != 2 || second.Remaining != 1 {
			t.Fatalf("second check = %+v", second)
		}
		if second.Questions[0].Correct {
			t.Errorf("the wrong answer is not first")
		}
		left := env.mistakes(t, token)
		if left.Total != 1 || left.Items[0].TimesWrong != 2 || left.Items[0].LearnedCount != 0 {
			t.Fatalf("left = %+v", left)
		}

		last := env.startPractice(t, token, nil)
		env.checkPractice(t, token, last, 0)
		done := env.checkPractice(t, token, last, 0)
		if done.Learned != 1 || done.Remaining != 0 {
			t.Fatalf("last check = %+v", done)
		}
		res = env.do(t, http.MethodPost, "/v1/practice/mistakes", nil, bearer(token))
		if res.status != http.StatusNotFound || res.problemCode(t) != "no_mistakes" {
			t.Errorf("practice with nothing left: %d %s", res.status, res.body)
		}

		after := env.me(t, token)
		if after.XpTotal != before.XpTotal || after.Coins != before.Coins {
			t.Errorf("practice changed rewards: %+v, was %+v", after, before)
		}
	})

	t.Run("a level with no mistakes has nothing to practise", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		env.playRound(t, token, 1, 1, 2)
		res := env.do(t, http.MethodPost, "/v1/practice/mistakes", PracticeRequest{LevelNumber: ptr(7)}, bearer(token))
		if res.status != http.StatusNotFound || res.problemCode(t) != "no_mistakes" {
			t.Errorf("got %d %s", res.status, res.body)
		}
	})

	t.Run("only the player's own mistakes are marked", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt, _ := env.playRound(t, token, 1, 1, 1)
		// The last question was answered right, so it is not on the list.
		right := attempt.Questions[len(attempt.Questions)-1]
		tests := []struct {
			name   string
			body   any
			status int
			code   string
		}{
			{"a question answered right", PracticeAnswers{Answers: Answers{right.Id.String(): {}}}, http.StatusNotFound, "no_mistakes"},
			{"an unknown question", PracticeAnswers{Answers: Answers{uuid.NewString(): {}}}, http.StatusNotFound, "no_mistakes"},
			{"no answers", PracticeAnswers{Answers: Answers{}}, http.StatusBadRequest, "invalid_answers"},
			{"key is not an id", `{"answers":{"abc":[]}}`, http.StatusBadRequest, "invalid_answers"},
		}
		for _, tt := range tests {
			res := env.do(t, http.MethodPost, "/v1/practice/mistakes/check", tt.body, bearer(token))
			if res.status != tt.status || res.problemCode(t) != tt.code {
				t.Errorf("%s: got %d %s", tt.name, res.status, res.body)
			}
			if strings.Contains(string(res.body), "is_correct") {
				t.Errorf("%s: the answer key leaked", tt.name)
			}
		}
	})

	t.Run("practice needs a signed-in player", func(t *testing.T) {
		if res := env.do(t, http.MethodGet, "/v1/mistakes", nil, nil); res.status != http.StatusUnauthorized {
			t.Errorf("status = %d", res.status)
		}
	})
}

func TestReportQuestion(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	token := env.signInGuest(t).Tokens.AccessToken
	attempt, _ := env.playRound(t, token, 1, 1, 0)
	path := "/v1/questions/" + attempt.Questions[0].Id.String() + "/reports"

	reportCount := func() (count int, reason, detail string) {
		t.Helper()
		err := env.db.QueryRow(context.Background(),
			`SELECT count(*), max(reason::text), max(detail) FROM question_reports WHERE question_id = $1`,
			attempt.Questions[0].Id).Scan(&count, &reason, &detail)
		if err != nil {
			t.Fatal(err)
		}
		return count, reason, detail
	}

	t.Run("a played question can be reported, and again", func(t *testing.T) {
		body := QuestionReportRequest{Reason: WrongAnswer, Detail: ptr("  উত্তরটি পুরনো আইনের।  ")}
		if res := env.do(t, http.MethodPost, path, body, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		if res := env.do(t, http.MethodPost, path, QuestionReportRequest{Reason: Typo}, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("second report: status = %d, body = %s", res.status, res.body)
		}
		if count, reason, detail := reportCount(); count != 1 || reason != "typo" || detail != "" {
			t.Errorf("stored %d reports, reason %q, detail %q", count, reason, detail)
		}
	})

	t.Run("another player's report is kept apart", func(t *testing.T) {
		other := env.signInGuest(t).Tokens.AccessToken
		res := env.do(t, http.MethodPost, path, QuestionReportRequest{Reason: Other}, bearer(other))
		if res.status != http.StatusNotFound || res.problemCode(t) != "question_not_found" {
			t.Errorf("a question never played: got %d %s", res.status, res.body)
		}
	})

	t.Run("bad reports are refused", func(t *testing.T) {
		tests := []struct {
			name   string
			path   string
			body   any
			status int
			code   string
		}{
			{"unknown reason", path, `{"reason":"boring"}`, http.StatusUnprocessableEntity, "invalid_report"},
			{"detail too long", path, QuestionReportRequest{Reason: Other, Detail: ptr(strings.Repeat("ক", 501))}, http.StatusUnprocessableEntity, "invalid_report"},
			{"unknown question", "/v1/questions/" + uuid.NewString() + "/reports", QuestionReportRequest{Reason: Other}, http.StatusNotFound, "question_not_found"},
			{"id is not an id", "/v1/questions/abc/reports", QuestionReportRequest{Reason: Other}, http.StatusBadRequest, "invalid_parameter"},
		}
		for _, tt := range tests {
			res := env.do(t, http.MethodPost, tt.path, tt.body, bearer(token))
			if res.status != tt.status || res.problemCode(t) != tt.code {
				t.Errorf("%s: got %d %s", tt.name, res.status, res.body)
			}
		}
		if res := env.do(t, http.MethodPost, path, QuestionReportRequest{Reason: Other}, nil); res.status != http.StatusUnauthorized {
			t.Errorf("without a token: status = %d", res.status)
		}
	})
}
