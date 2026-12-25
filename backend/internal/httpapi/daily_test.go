package httpapi

import (
	"context"
	"net/http"
	"testing"
	"time"

	"github.com/google/uuid"
)

func (e *testEnv) startDaily(t *testing.T, token string) DailyAttempt {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/daily/attempt", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("start daily: status = %d, body = %s", res.status, res.body)
	}
	var attempt DailyAttempt
	res.decode(t, &attempt)
	return attempt
}

// dailyAnswers answers every question, the first `wrong` of them wrongly.
func (e *testEnv) dailyAnswers(t *testing.T, attempt DailyAttempt, wrong int) PracticeAnswers {
	t.Helper()
	answers := Answers{}
	for i, q := range attempt.Questions {
		answers[q.Id.String()] = e.answerFor(t, q, i >= wrong)
	}
	return PracticeAnswers{Answers: answers}
}

func (e *testEnv) submitDaily(t *testing.T, token string, body PracticeAnswers) DailyResult {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/daily/submit", body, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("submit daily: status = %d, body = %s", res.status, res.body)
	}
	var result DailyResult
	res.decode(t, &result)
	return result
}

func TestDailyChallenge(t *testing.T) {
	env := newTestEnv(t)
	first := env.signInGuest(t).Tokens.AccessToken
	second := env.signInGuest(t).Tokens.AccessToken
	third := env.signInGuest(t).Tokens.AccessToken

	t.Run("there is no challenge while the bank is empty", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/daily", nil, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "daily_not_ready" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	env.seedLevel(t, 1, true)

	t.Run("the challenge is open with five questions and three minutes", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/daily", nil, bearer(first))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var daily Daily
		res.decode(t, &daily)
		if daily.State != Ready || daily.QuestionCount != 5 || daily.TimeLimitSeconds != 180 || daily.Players != 0 {
			t.Fatalf("daily = %+v", daily)
		}
		if !daily.NextAt.After(time.Now()) || daily.NextAt.Sub(time.Now()) > 24*time.Hour {
			t.Errorf("next challenge at %s", daily.NextAt)
		}
	})

	t.Run("a result needs a finished try", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/daily/result", nil, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "daily_not_started" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPost, "/v1/daily/submit", PracticeAnswers{Answers: Answers{}}, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "daily_not_started" {
			t.Fatalf("submit: status = %d, body = %s", res.status, res.body)
		}
	})

	attempt := env.startDaily(t, first)

	t.Run("every player gets the same single choice questions", func(t *testing.T) {
		if len(attempt.Questions) != 5 || attempt.TimeLimitSeconds != 180 {
			t.Fatalf("attempt = %+v", attempt)
		}
		other := env.startDaily(t, second)
		for i, q := range attempt.Questions {
			if q.Type != Mcq {
				t.Errorf("question %d is %s", i, q.Type)
			}
			if other.Questions[i].Id != q.Id {
				t.Errorf("question %d differs between players", i)
			}
		}
	})

	t.Run("starting again hands back the running try", func(t *testing.T) {
		again := env.startDaily(t, first)
		if again.Id != attempt.Id || !again.DeadlineAt.Equal(attempt.DeadlineAt) {
			t.Fatalf("again = %+v, want %+v", again, attempt)
		}
		var daily Daily
		env.do(t, http.MethodGet, "/v1/daily", nil, bearer(first)).decode(t, &daily)
		if daily.State != Running {
			t.Errorf("state = %s", daily.State)
		}
	})

	t.Run("answers to other questions are refused", func(t *testing.T) {
		body := PracticeAnswers{Answers: Answers{uuid.NewString(): {uuid.New()}}}
		res := env.do(t, http.MethodPost, "/v1/daily/submit", body, bearer(first))
		if res.status != http.StatusBadRequest || res.problemCode(t) != "invalid_answers" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the first player is marked and keeps the streak alive", func(t *testing.T) {
		result := env.submitDaily(t, first, env.dailyAnswers(t, attempt, 1))
		if result.CorrectCount != 4 || result.Total != 5 || result.Players != 1 || result.BetterThanPercent != nil {
			t.Fatalf("result = %+v", result)
		}
		if len(result.Questions) != 5 || result.Questions[0].Question.Correct || result.Questions[0].RightPercent != 0 {
			t.Fatalf("first question = %+v", result.Questions[0])
		}
		if !result.Questions[1].Question.Correct || result.Questions[1].RightPercent != 100 {
			t.Errorf("second question = %+v", result.Questions[1])
		}
		me := env.me(t, first)
		if me.StreakCurrent != 1 || me.XpTotal != 0 || me.Coins != 0 {
			t.Errorf("streak = %d, xp = %d, coins = %d", me.StreakCurrent, me.XpTotal, me.Coins)
		}
	})

	t.Run("a question of the challenge can be reported", func(t *testing.T) {
		path := "/v1/questions/" + attempt.Questions[0].Id.String() + "/reports"
		res := env.do(t, http.MethodPost, path, QuestionReportRequest{Reason: Typo}, bearer(first))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("there is one try a day", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/daily/attempt", nil, bearer(first))
		if res.status != http.StatusConflict || res.problemCode(t) != "daily_done" {
			t.Fatalf("start: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPost, "/v1/daily/submit", env.dailyAnswers(t, attempt, 0), bearer(first))
		if res.status != http.StatusConflict || res.problemCode(t) != "daily_done" {
			t.Fatalf("submit: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the result compares the player with the others", func(t *testing.T) {
		env.submitDaily(t, second, env.dailyAnswers(t, env.startDaily(t, second), 3))
		perfect := env.submitDaily(t, third, env.dailyAnswers(t, env.startDaily(t, third), 0))
		if perfect.CorrectCount != 5 || perfect.Players != 3 {
			t.Fatalf("perfect = %+v", perfect)
		}
		if perfect.BetterThanPercent == nil || *perfect.BetterThanPercent != 100 {
			t.Errorf("better than = %v", perfect.BetterThanPercent)
		}

		res := env.do(t, http.MethodGet, "/v1/daily/result", nil, bearer(first))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var result DailyResult
		res.decode(t, &result)
		if result.CorrectCount != 4 || result.BetterThanPercent == nil || *result.BetterThanPercent != 50 {
			t.Fatalf("result = %+v", result)
		}
		// Only the third player got the first question right; everyone got the last one.
		if result.Questions[0].RightPercent != 33 || result.Questions[4].RightPercent != 100 {
			t.Errorf("right = %d%% and %d%%", result.Questions[0].RightPercent, result.Questions[4].RightPercent)
		}
		if len(result.Questions[0].Question.Selected) != 1 || result.Questions[0].Question.ExplanationBn == "" {
			t.Errorf("review = %+v", result.Questions[0].Question)
		}

		var daily Daily
		env.do(t, http.MethodGet, "/v1/daily", nil, bearer(first)).decode(t, &daily)
		if daily.State != Done || daily.Players != 3 {
			t.Errorf("daily = %+v", daily)
		}
	})

	t.Run("a try left running is closed with no score when its time is up", func(t *testing.T) {
		late := env.signInGuest(t)
		lateAttempt := env.startDaily(t, late.Tokens.AccessToken)
		_, err := env.db.Exec(context.Background(),
			`UPDATE daily_attempts SET started_at = started_at - interval '10 minutes',
			                           deadline_at = deadline_at - interval '10 minutes'
			 WHERE id = $1`, lateAttempt.Id)
		if err != nil {
			t.Fatal(err)
		}
		res := env.do(t, http.MethodPost, "/v1/daily/submit", env.dailyAnswers(t, lateAttempt, 0), bearer(late.Tokens.AccessToken))
		if res.status != http.StatusConflict || res.problemCode(t) != "daily_done" {
			t.Fatalf("late submit: status = %d, body = %s", res.status, res.body)
		}
		var result DailyResult
		env.do(t, http.MethodGet, "/v1/daily/result", nil, bearer(late.Tokens.AccessToken)).decode(t, &result)
		if result.CorrectCount != 0 || result.Players != 4 {
			t.Fatalf("result = %+v", result)
		}
		if me := env.me(t, late.Tokens.AccessToken); me.StreakCurrent != 0 {
			t.Errorf("streak = %d", me.StreakCurrent)
		}
	})
}
