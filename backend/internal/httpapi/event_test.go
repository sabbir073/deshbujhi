package httpapi

import (
	"context"
	"fmt"
	"net/http"
	"testing"
	"time"

	"github.com/google/uuid"
)

const testEventKey = "victory_day_2026"

// openEvent makes the seeded Victory Day event the one that runs now, ending in two days.
func (e *testEnv) openEvent(t *testing.T) {
	t.Helper()
	today := e.clock.Now().In(time.FixedZone("Asia/Dhaka", 6*60*60)).Format(dayLayout)
	_, err := e.db.Exec(context.Background(),
		`UPDATE events
		 SET is_active = key = $1,
		     day       = CASE WHEN key = $1 THEN $2::date + 2 ELSE day END,
		     starts_on = CASE WHEN key = $1 THEN $2::date - 5 ELSE starts_on END`, testEventKey, today)
	if err != nil {
		t.Fatalf("open event: %v", err)
	}
}

// seedEventQuestions adds single choice questions to the event's bank. The second option is the right one.
func (e *testEnv) seedEventQuestions(t *testing.T, count int) {
	t.Helper()
	ctx := context.Background()
	for i := range count {
		var questionID uuid.UUID
		err := e.db.QueryRow(ctx,
			`INSERT INTO questions (event_key, type, prompt_bn, explanation_bn, status)
			 VALUES ($1, 'mcq', $2, 'ব্যাখ্যা', 'published') RETURNING id`,
			testEventKey, fmt.Sprintf("ইভেন্ট প্রশ্ন %d", i+1),
		).Scan(&questionID)
		if err != nil {
			t.Fatalf("seed event question: %v", err)
		}
		for n := range 4 {
			_, err := e.db.Exec(ctx,
				`INSERT INTO question_items (question_id, text_bn, sort_order, is_correct) VALUES ($1, $2, $3, $4)`,
				questionID, fmt.Sprintf("উত্তর %d", n+1), n, n == 1)
			if err != nil {
				t.Fatalf("seed event option: %v", err)
			}
		}
	}
}

func (e *testEnv) startEvent(t *testing.T, token string) EventAttempt {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/event/attempt", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("start event: status = %d, body = %s", res.status, res.body)
	}
	var attempt EventAttempt
	res.decode(t, &attempt)
	return attempt
}

// playEvent plays one try of the event quiz with the first `wrong` questions answered wrongly.
func (e *testEnv) playEvent(t *testing.T, token string, wrong int) EventResult {
	t.Helper()
	attempt := e.startEvent(t, token)
	answers := Answers{}
	for i, q := range attempt.Questions {
		answers[q.Id.String()] = e.answerFor(t, q, i >= wrong)
	}
	res := e.do(t, http.MethodPost, "/v1/event/submit", PracticeAnswers{Answers: answers}, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("submit event: status = %d, body = %s", res.status, res.body)
	}
	var result EventResult
	res.decode(t, &result)
	return result
}

func (e *testEnv) event(t *testing.T, token string) Event {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/event", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("event: status = %d, body = %s", res.status, res.body)
	}
	var event Event
	res.decode(t, &event)
	return event
}

func TestEvent(t *testing.T) {
	env := newTestEnv(t)
	first := env.signInGuest(t).Tokens.AccessToken
	second := env.signInGuest(t).Tokens.AccessToken
	third := env.signInGuest(t).Tokens.AccessToken

	t.Run("an ordinary day has no event", func(t *testing.T) {
		_, err := env.db.Exec(context.Background(), `UPDATE events SET is_active = false`)
		if err != nil {
			t.Fatal(err)
		}
		res := env.do(t, http.MethodGet, "/v1/event", nil, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "no_event" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	env.openEvent(t)

	t.Run("an event without enough questions stays closed", func(t *testing.T) {
		env.seedEventQuestions(t, 9)
		res := env.do(t, http.MethodGet, "/v1/event", nil, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "no_event" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPost, "/v1/event/attempt", nil, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "no_event" {
			t.Fatalf("start: status = %d, body = %s", res.status, res.body)
		}
	})

	env.seedEventQuestions(t, 11)

	t.Run("the scene of the day is always sent", func(t *testing.T) {
		event := env.event(t, first)
		if *event.Mood != MoodFestive || *event.FocusX != 0.5 || *event.FocusY != 0.5 || event.FrontImageUrl != nil ||
			*event.ShadeColor != "" || *event.TextOnImage != TextLight {
			t.Fatalf("untouched scene = %+v", event)
		}

		var front uuid.UUID
		err := env.db.QueryRow(context.Background(),
			`INSERT INTO media (content_type, bytes) VALUES ('image/webp', 'front') RETURNING id`).Scan(&front)
		if err != nil {
			t.Fatal(err)
		}
		_, err = env.db.Exec(context.Background(),
			`UPDATE events
			 SET mood = 'calm', focus_x = 0, focus_y = 0.25, front_image_id = $2, shade_color = '#0b3d2c', text_on_image = 'dark'
			 WHERE key = $1`, testEventKey, front)
		if err != nil {
			t.Fatal(err)
		}
		event = env.event(t, first)
		if *event.Mood != MoodCalm || *event.FocusX != 0 || *event.FocusY != 0.25 || *event.ShadeColor != "#0b3d2c" ||
			*event.TextOnImage != TextDark || event.FrontImageUrl == nil || *event.FrontImageUrl != "/v1/media/"+front.String() {
			t.Fatalf("scene = %+v", event)
		}
		if res := env.do(t, http.MethodGet, *event.FrontImageUrl, nil, nil); res.status != http.StatusOK || string(res.body) != "front" {
			t.Errorf("front picture: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the event is open until the end of the national day", func(t *testing.T) {
		event := env.event(t, first)
		if event.Key != testEventKey || event.Theme != "victory_day" || event.QuestionCount != 10 ||
			event.TimeLimitSeconds != 600 || event.BadgeScore != 9 {
			t.Fatalf("event = %+v", event)
		}
		left := event.EndsAt.Sub(env.clock.Now())
		if left <= 48*time.Hour || left > 72*time.Hour {
			t.Errorf("ends in %s", left)
		}
		if event.Players != 0 || len(event.Leaders) != 0 || event.Me != nil {
			t.Errorf("players = %d, leaders = %d, me = %v", event.Players, len(event.Leaders), event.Me)
		}
		if event.Badge.Key != testEventKey || !event.Badge.Limited || event.Badge.EarnedAt != nil {
			t.Errorf("badge = %+v", event.Badge)
		}
	})

	t.Run("a submit needs a running try", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/event/submit", PracticeAnswers{Answers: Answers{}}, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "event_not_started" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("starting again hands back the running try", func(t *testing.T) {
		attempt := env.startEvent(t, first)
		if len(attempt.Questions) != 10 || attempt.TimeLimitSeconds != 600 {
			t.Fatalf("attempt = %+v", attempt)
		}
		again := env.startEvent(t, first)
		if again.Id != attempt.Id {
			t.Fatalf("again = %s, want %s", again.Id, attempt.Id)
		}
		body := PracticeAnswers{Answers: Answers{uuid.NewString(): {uuid.New()}}}
		res := env.do(t, http.MethodPost, "/v1/event/submit", body, bearer(first))
		if res.status != http.StatusBadRequest || res.problemCode(t) != "invalid_answers" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("eight right answers give no badge", func(t *testing.T) {
		result := env.playEvent(t, first, 2)
		if result.CorrectCount != 8 || result.Total != 10 || result.Best != 8 || result.Rank != 1 || result.NewBadge != nil {
			t.Fatalf("result = %+v", result)
		}
		if len(result.Questions) != 10 || result.Questions[0].Correct || !result.Questions[2].Correct {
			t.Fatalf("review = %+v", result.Questions[:3])
		}
		me := env.me(t, first)
		if me.StreakCurrent != 1 || me.XpTotal != 0 || me.Coins != 0 {
			t.Errorf("streak = %d, xp = %d, coins = %d", me.StreakCurrent, me.XpTotal, me.Coins)
		}
	})

	t.Run("a question of the event can be reported", func(t *testing.T) {
		attempt := env.startEvent(t, first)
		path := "/v1/questions/" + attempt.Questions[0].Id.String() + "/reports"
		res := env.do(t, http.MethodPost, path, QuestionReportRequest{Reason: Typo}, bearer(first))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a better try earns the badge once and a worse one keeps the best", func(t *testing.T) {
		// The try started for the report is still running, and playEvent picks it up.
		result := env.playEvent(t, first, 1)
		if result.CorrectCount != 9 || result.Best != 9 || result.NewBadge == nil || result.NewBadge.Key != testEventKey {
			t.Fatalf("result = %+v", result)
		}
		again := env.playEvent(t, first, 0)
		if again.CorrectCount != 10 || again.Best != 10 || again.NewBadge != nil {
			t.Fatalf("again = %+v", again)
		}
		worse := env.playEvent(t, first, 5)
		if worse.CorrectCount != 5 || worse.Best != 10 {
			t.Fatalf("worse = %+v", worse)
		}
		if badge := env.event(t, first).Badge; badge.EarnedAt == nil {
			t.Errorf("badge = %+v", badge)
		}
	})

	t.Run("the leaderboard ranks the best scores and an earlier time wins a tie", func(t *testing.T) {
		env.clock.Advance(time.Minute)
		env.playEvent(t, second, 0)
		env.clock.Advance(time.Minute)
		env.playEvent(t, third, 3)

		event := env.event(t, second)
		if event.Players != 3 || len(event.Leaders) != 3 {
			t.Fatalf("players = %d, leaders = %+v", event.Players, event.Leaders)
		}
		scores := []int{event.Leaders[0].Score, event.Leaders[1].Score, event.Leaders[2].Score}
		if scores[0] != 10 || scores[1] != 10 || scores[2] != 7 {
			t.Errorf("scores = %v", scores)
		}
		if event.Me == nil || event.Me.Rank != 2 || event.Me.Score != 10 {
			t.Errorf("me = %+v", event.Me)
		}
		if event.Leaders[1].Rank != 2 || event.Leaders[1].DisplayName == "" {
			t.Errorf("second row = %+v", event.Leaders[1])
		}
	})

	t.Run("a try left running is closed with no score when its time is up", func(t *testing.T) {
		late := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startEvent(t, late)
		env.clock.Advance(10*time.Minute + 20*time.Second)
		answers := Answers{}
		for _, q := range attempt.Questions {
			answers[q.Id.String()] = env.answerFor(t, q, true)
		}
		res := env.do(t, http.MethodPost, "/v1/event/submit", PracticeAnswers{Answers: answers}, bearer(late))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var result EventResult
		res.decode(t, &result)
		if result.CorrectCount != 0 || result.NewBadge != nil {
			t.Fatalf("result = %+v", result)
		}
		if me := env.me(t, late); me.StreakCurrent != 0 {
			t.Errorf("streak = %d", me.StreakCurrent)
		}
		if next := env.startEvent(t, late); next.Id == attempt.Id {
			t.Error("the next try is the old one")
		}
	})

	t.Run("event questions stay out of the daily challenge", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/daily", nil, bearer(first))
		if res.status != http.StatusNotFound || res.problemCode(t) != "daily_not_ready" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the event closes after the national day", func(t *testing.T) {
		env.clock.Advance(72 * time.Hour)
		// The access tokens of the earlier players have run out by now.
		res := env.do(t, http.MethodGet, "/v1/event", nil, bearer(env.signInGuest(t).Tokens.AccessToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "no_event" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})
}
