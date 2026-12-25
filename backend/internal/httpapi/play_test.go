package httpapi

import (
	"context"
	"fmt"
	"net/http"
	"slices"
	"strings"
	"testing"
	"time"

	"github.com/google/uuid"
)

const (
	testRounds   = 2
	testBankSize = 40
)

var testQuestionTypes = []string{"mcq", "true_false", "scenario", "order", "match"}

// seedLevel creates a level with a published bank that mixes all five question types.
func (e *testEnv) seedLevel(t *testing.T, number int, published bool) {
	t.Helper()
	ctx := context.Background()
	exec := func(sql string, args ...any) {
		t.Helper()
		if _, err := e.db.Exec(ctx, sql, args...); err != nil {
			t.Fatalf("seed: %v", err)
		}
	}

	var levelID int
	err := e.db.QueryRow(ctx,
		`INSERT INTO levels (number, title_bn, title_en, rounds, min_to_publish, is_published)
		 VALUES ($1, $2, $3, $4, $5, $6) RETURNING id`,
		number, fmt.Sprintf("স্তর %d", number), fmt.Sprintf("Level %d", number), testRounds, testBankSize, published,
	).Scan(&levelID)
	if err != nil {
		t.Fatalf("seed level: %v", err)
	}
	exec(`INSERT INTO level_comments (level_id, text_bn) VALUES ($1, 'দারুণ! আপনি দেশ বুঝছেন।')`, levelID)

	// Every question rests on one official source, as the review has to show.
	var sourceID uuid.UUID
	err = e.db.QueryRow(ctx,
		`INSERT INTO sources (title_bn, url, kind, last_checked_on)
		 VALUES ('গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-367.html', 'act', CURRENT_DATE) RETURNING id`,
	).Scan(&sourceID)
	if err != nil {
		t.Fatalf("seed source: %v", err)
	}

	for i := range testBankSize {
		kind := testQuestionTypes[i%len(testQuestionTypes)]
		var questionID uuid.UUID
		err := e.db.QueryRow(ctx,
			`INSERT INTO questions (level_id, type, prompt_bn, explanation_bn, status, source_id, source_ref)
			 VALUES ($1, $2::question_type, $3, 'ব্যাখ্যা', 'published', $4, 'অনুচ্ছেদ ৪') RETURNING id`,
			levelID, kind, fmt.Sprintf("প্রশ্ন %d", i+1), sourceID,
		).Scan(&questionID)
		if err != nil {
			t.Fatalf("seed question: %v", err)
		}
		switch kind {
		case "order":
			// Authored out of order on purpose: sort_order is not the answer.
			for sortOrder, position := range []int{2, 3, 1} {
				exec(`INSERT INTO question_items (question_id, text_bn, sort_order, correct_position) VALUES ($1, $2, $3, $4)`,
					questionID, fmt.Sprintf("ধাপ %d", position), sortOrder, position)
			}
		case "match":
			for key := 1; key <= 3; key++ {
				exec(`INSERT INTO question_items (question_id, text_bn, sort_order, pair_key, pair_side) VALUES ($1, $2, $3, $3, 'left')`,
					questionID, fmt.Sprintf("অফিস %d", key), key)
				exec(`INSERT INTO question_items (question_id, text_bn, sort_order, pair_key, pair_side) VALUES ($1, $2, $3, $3, 'right')`,
					questionID, fmt.Sprintf("কাজ %d", key), key)
			}
		default:
			options := 4
			if kind == "true_false" {
				options = 2
			}
			for n := range options {
				exec(`INSERT INTO question_items (question_id, text_bn, sort_order, is_correct) VALUES ($1, $2, $3, $4)`,
					questionID, fmt.Sprintf("উত্তর %d", n+1), n, n == 1)
			}
		}
	}
}

// answerFor builds a right or a wrong answer with the ids the question was sent with.
func (e *testEnv) answerFor(t *testing.T, q Question, right bool) []uuid.UUID {
	t.Helper()
	stored := e.storedAnswerFor(t, q, right)
	shown := make([]uuid.UUID, 0, len(stored))
	for _, id := range stored {
		var text string
		if err := e.db.QueryRow(t.Context(), `SELECT text_bn FROM question_items WHERE id = $1`, id).Scan(&text); err != nil {
			t.Fatal(err)
		}
		// No two items of a seeded question share a text.
		for _, item := range q.Items {
			if item.TextBn == text {
				shown = append(shown, item.Id)
			}
		}
	}
	if len(shown) != len(stored) {
		t.Fatalf("found %d of %d items on question %s", len(shown), len(stored), q.Id)
	}
	return shown
}

// storedAnswerFor reads the answer key from the database, with the ids of the database.
func (e *testEnv) storedAnswerFor(t *testing.T, q Question, right bool) []uuid.UUID {
	t.Helper()
	rows, err := e.db.Query(context.Background(),
		`SELECT id, is_correct, COALESCE(correct_position, 0), COALESCE(pair_key, 0), COALESCE(pair_side::text, '')
		 FROM question_items WHERE question_id = $1 ORDER BY correct_position, pair_key, pair_side`, q.Id)
	if err != nil {
		t.Fatal(err)
	}
	defer rows.Close()

	var correct, incorrect, ordered, pairs []uuid.UUID
	for rows.Next() {
		var (
			id        uuid.UUID
			isCorrect bool
			position  int
			pairKey   int
			side      string
		)
		if err := rows.Scan(&id, &isCorrect, &position, &pairKey, &side); err != nil {
			t.Fatal(err)
		}
		switch {
		case position > 0:
			ordered = append(ordered, id)
		case pairKey > 0:
			pairs = append(pairs, id) // left, right, left, right by key
		case isCorrect:
			correct = append(correct, id)
		default:
			incorrect = append(incorrect, id)
		}
	}
	if err := rows.Err(); err != nil {
		t.Fatal(err)
	}

	answer := correct
	switch q.Type {
	case Order:
		answer = ordered
	case Match:
		answer = pairs
	}
	if right {
		return answer
	}
	if len(incorrect) > 0 {
		return incorrect[:1]
	}
	wrong := slices.Clone(answer)
	slices.Reverse(wrong)
	return wrong
}

func (e *testEnv) sheet(t *testing.T, attempt Attempt, seq, wrong int) AnswerSheet {
	t.Helper()
	answers := Answers{}
	for i, q := range attempt.Questions {
		answers[q.Id.String()] = e.answerFor(t, q, i >= wrong)
	}
	return AnswerSheet{Seq: seq, Answers: answers}
}

func (e *testEnv) startRound(t *testing.T, token string, level, round int) Attempt {
	t.Helper()
	res := e.do(t, http.MethodPost, fmt.Sprintf("/v1/levels/%d/rounds/%d/attempts", level, round), nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("start round %d: status = %d, body = %s", round, res.status, res.body)
	}
	var attempt Attempt
	res.decode(t, &attempt)
	return attempt
}

func (e *testEnv) submit(t *testing.T, token string, attemptID uuid.UUID, body any) AttemptOutcome {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/attempts/"+attemptID.String()+"/submit", body, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("submit: status = %d, body = %s", res.status, res.body)
	}
	var outcome AttemptOutcome
	res.decode(t, &outcome)
	return outcome
}

// playRound starts a round and submits it with the given number of wrong answers.
func (e *testEnv) playRound(t *testing.T, token string, level, round, wrong int) (Attempt, AttemptOutcome) {
	t.Helper()
	attempt := e.startRound(t, token, level, round)
	return attempt, e.submit(t, token, attempt.Id, e.sheet(t, attempt, 1, wrong))
}

func (e *testEnv) level(t *testing.T, token string, number int) Level {
	t.Helper()
	res := e.do(t, http.MethodGet, fmt.Sprintf("/v1/levels/%d", number), nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("level %d: status = %d, body = %s", number, res.status, res.body)
	}
	var level Level
	res.decode(t, &level)
	return level
}

func (e *testEnv) me(t *testing.T, token string) Me {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/me", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("me: status = %d, body = %s", res.status, res.body)
	}
	var me Me
	res.decode(t, &me)
	return me
}

func questionIDs(a Attempt) []uuid.UUID {
	out := make([]uuid.UUID, 0, len(a.Questions))
	for _, q := range a.Questions {
		out = append(out, q.Id)
	}
	return out
}

func TestLevelsAndRounds(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	env.seedLevel(t, 2, false)

	t.Run("a new player sees level 1 with only round 1 open", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		level := env.level(t, token, 1)
		if level.Passed || level.CommentBn != nil {
			t.Errorf("fresh level looks passed: %+v", level)
		}
		if level.TimeLimitSeconds != 600 || level.QuestionsPerRound != 10 || level.PassPercent != 90 {
			t.Errorf("rules = %+v", level)
		}
		if len(level.Rounds) != testRounds {
			t.Fatalf("rounds = %d, want %d", len(level.Rounds), testRounds)
		}
		if level.Rounds[0].Status != Open || level.Rounds[1].Status != Locked {
			t.Errorf("round states = %s, %s", level.Rounds[0].Status, level.Rounds[1].Status)
		}
	})

	t.Run("levels and rounds ahead are refused", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		tests := []struct {
			method, path string
			status       int
			code         string
		}{
			{http.MethodGet, "/v1/levels/2", http.StatusForbidden, "level_locked"},
			{http.MethodPost, "/v1/levels/2/reset", http.StatusForbidden, "level_locked"},
			{http.MethodPost, "/v1/levels/2/rounds/1/attempts", http.StatusForbidden, "level_locked"},
			{http.MethodPost, "/v1/levels/1/rounds/2/attempts", http.StatusForbidden, "round_locked"},
			{http.MethodPost, "/v1/levels/1/rounds/9/attempts", http.StatusNotFound, "round_not_found"},
			{http.MethodGet, "/v1/levels/0", http.StatusNotFound, "level_not_found"},
			{http.MethodGet, "/v1/levels/abc", http.StatusBadRequest, "invalid_parameter"},
		}
		for _, tt := range tests {
			res := env.do(t, tt.method, tt.path, nil, bearer(token))
			if res.status != tt.status || res.problemCode(t) != tt.code {
				t.Errorf("%s %s: got %d %s, want %d %s", tt.method, tt.path, res.status, res.body, tt.status, tt.code)
			}
		}
	})

	t.Run("play needs a signed-in player", func(t *testing.T) {
		for _, path := range []string{"/v1/levels/1", "/v1/attempts/" + uuid.NewString() + "/review"} {
			if res := env.do(t, http.MethodGet, path, nil, nil); res.status != http.StatusUnauthorized {
				t.Errorf("%s: status = %d", path, res.status)
			}
		}
	})

	t.Run("a round never sends the answer key", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		res := env.do(t, http.MethodPost, "/v1/levels/1/rounds/1/attempts", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		for _, secret := range []string{"is_correct", "correct_position", "pair_key", "explanation"} {
			if strings.Contains(string(res.body), secret) {
				t.Errorf("round response contains %q", secret)
			}
		}
		var attempt Attempt
		res.decode(t, &attempt)
		if len(attempt.Questions) != 10 {
			t.Fatalf("questions = %d", len(attempt.Questions))
		}
		if got := attempt.DeadlineAt.Sub(attempt.StartedAt); got != 10*time.Minute {
			t.Errorf("time limit = %s", got)
		}
		env.submit(t, token, attempt.Id, nil)
	})

	t.Run("starting the same round again resumes it with saved answers", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		first := env.startRound(t, token, 1, 1)
		sheet := env.sheet(t, first, 3, 0)
		path := "/v1/attempts/" + first.Id.String() + "/answers"
		if res := env.do(t, http.MethodPut, path, sheet, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("save: status = %d, body = %s", res.status, res.body)
		}
		// An older sheet that arrives late must not wipe the newer one.
		stale := AnswerSheet{Seq: 2, Answers: Answers{}}
		if res := env.do(t, http.MethodPut, path, stale, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("stale save: status = %d, body = %s", res.status, res.body)
		}

		env.clock.Advance(2 * time.Minute)
		again := env.startRound(t, token, 1, 1)
		if again.Id != first.Id || !again.DeadlineAt.Equal(first.DeadlineAt) {
			t.Errorf("resume gave another attempt or a new deadline")
		}
		if again.AnswersSeq != 3 || len(again.Answers) != 10 {
			t.Errorf("resume lost answers: seq = %d, answers = %d", again.AnswersSeq, len(again.Answers))
		}
		if !slices.Equal(questionIDs(again), questionIDs(first)) {
			t.Errorf("resume changed the questions")
		}
		for i := range first.Questions {
			if !slices.EqualFunc(first.Questions[i].Items, again.Questions[i].Items,
				func(a, b QuestionItem) bool { return a.Id == b.Id }) {
				t.Errorf("resume changed the option order of question %d", i)
			}
		}

		outcome := env.submit(t, token, first.Id, nil)
		if outcome.Result.CorrectCount != 10 || outcome.Result.TimeTakenSeconds != 120 {
			t.Errorf("result = %+v", outcome.Result)
		}
	})

	t.Run("bad answer sheets are refused", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		path := "/v1/attempts/" + attempt.Id.String() + "/answers"
		foreign := Answers{uuid.NewString(): {uuid.New()}}
		tests := []struct {
			name string
			body any
		}{
			{"question of another round", AnswerSheet{Seq: 1, Answers: foreign}},
			{"key is not an id", `{"seq":1,"answers":{"abc":[]}}`},
			{"sequence below one", AnswerSheet{Seq: 0, Answers: Answers{}}},
		}
		for _, tt := range tests {
			res := env.do(t, http.MethodPut, path, tt.body, bearer(token))
			if res.status != http.StatusBadRequest {
				t.Errorf("%s: status = %d, body = %s", tt.name, res.status, res.body)
			}
		}
		env.submit(t, token, attempt.Id, nil)
	})

	t.Run("nine right passes with one star and unlocks the next round", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt, outcome := env.playRound(t, token, 1, 1, 1)
		r := outcome.Result
		if !r.Passed || r.CorrectCount != 9 || r.Total != 10 || r.Stars != 1 || r.AutoSubmitted {
			t.Errorf("result = %+v", r)
		}
		if r.XpAwarded != 190 || r.CoinsAwarded != 5 {
			t.Errorf("rewards = %d XP, %d coins", r.XpAwarded, r.CoinsAwarded)
		}
		if outcome.NextRoundUnlocked == nil || *outcome.NextRoundUnlocked != 2 || outcome.LevelPassed {
			t.Errorf("outcome = %+v", outcome)
		}
		if outcome.StreakCurrent != 1 {
			t.Errorf("streak = %d", outcome.StreakCurrent)
		}

		me := env.me(t, token)
		if me.XpTotal != 190 || me.Coins != 5 || me.StreakCurrent != 1 || me.CurrentLevel != 1 {
			t.Errorf("profile = %+v", me)
		}

		// A second submit, for example a retry after a lost response, changes nothing.
		again := env.submit(t, token, attempt.Id, env.sheet(t, attempt, 2, 0))
		if again.Result != r {
			t.Errorf("second submit changed the result: %+v", again.Result)
		}
		if got := env.me(t, token).XpTotal; got != 190 {
			t.Errorf("second submit paid XP again: %d", got)
		}

		save := env.do(t, http.MethodPut, "/v1/attempts/"+attempt.Id.String()+"/answers",
			env.sheet(t, attempt, 3, 0), bearer(token))
		if save.status != http.StatusConflict || save.problemCode(t) != "attempt_submitted" {
			t.Errorf("save after submit: %d %s", save.status, save.body)
		}

		level := env.level(t, token, 1)
		if level.Rounds[0].Status != Passed || level.Rounds[0].BestScore != 9 || level.Rounds[0].BestStars != 1 {
			t.Errorf("round 1 = %+v", level.Rounds[0])
		}
		if level.Rounds[1].Status != Open {
			t.Errorf("round 2 = %+v", level.Rounds[1])
		}
	})

	t.Run("eight right fails and keeps the next round locked", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		_, outcome := env.playRound(t, token, 1, 1, 2)
		r := outcome.Result
		if r.Passed || r.CorrectCount != 8 || r.Stars != 0 || r.XpAwarded != 80 || r.CoinsAwarded != 0 {
			t.Errorf("result = %+v", r)
		}
		if outcome.NextRoundUnlocked != nil {
			t.Errorf("a failed round unlocked round %d", *outcome.NextRoundUnlocked)
		}
		level := env.level(t, token, 1)
		if level.Rounds[0].Status != Open || level.Rounds[1].Status != Locked {
			t.Errorf("round states = %s, %s", level.Rounds[0].Status, level.Rounds[1].Status)
		}
	})

	t.Run("review shows wrong answers first with the answer key", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		path := "/v1/attempts/" + attempt.Id.String() + "/review"

		early := env.do(t, http.MethodGet, path, nil, bearer(token))
		if early.status != http.StatusConflict || early.problemCode(t) != "attempt_not_submitted" {
			t.Fatalf("review before submit: %d %s", early.status, early.body)
		}
		// Wrong answers on the last three questions, so the review has to reorder them.
		answers := Answers{}
		for i, q := range attempt.Questions {
			answers[q.Id.String()] = env.answerFor(t, q, i < 7)
		}
		env.submit(t, token, attempt.Id, AnswerSheet{Seq: 1, Answers: answers})

		res := env.do(t, http.MethodGet, path, nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("review: status = %d, body = %s", res.status, res.body)
		}
		var review AttemptReview
		res.decode(t, &review)
		if review.Result.CorrectCount != 7 || len(review.Questions) != 10 {
			t.Fatalf("review = %d correct of %d", review.Result.CorrectCount, len(review.Questions))
		}
		for i, q := range review.Questions {
			if q.Correct != (i >= 3) {
				t.Errorf("question %d: correct = %v", i, q.Correct)
			}
			if q.ExplanationBn == "" || len(q.Items) == 0 || len(q.Selected) == 0 {
				t.Errorf("question %d misses review data: %+v", i, q)
			}
			if q.SourceTitleBn != "গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান" || q.SourceRef != "অনুচ্ছেদ ৪" ||
				q.SourceUrl != "https://bdlaws.minlaw.gov.bd/act-367.html" {
				t.Errorf("question %d: source = %q, %q, %q", i, q.SourceTitleBn, q.SourceRef, q.SourceUrl)
			}
		}

		other := env.signInGuest(t).Tokens.AccessToken
		if res := env.do(t, http.MethodGet, path, nil, bearer(other)); res.status != http.StatusNotFound {
			t.Errorf("another player's review: status = %d", res.status)
		}
	})

	t.Run("a replay draws fresh questions and pays only for a better score", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		first, _ := env.playRound(t, token, 1, 1, 1)

		second := env.startRound(t, token, 1, 1)
		for _, id := range questionIDs(second) {
			if slices.Contains(questionIDs(first), id) {
				t.Errorf("replay repeated question %s", id)
			}
		}
		same := env.submit(t, token, second.Id, env.sheet(t, second, 1, 1))
		if same.Result.XpAwarded != 0 || same.Result.CoinsAwarded != 0 {
			t.Errorf("same score paid again: %+v", same.Result)
		}

		_, better := env.playRound(t, token, 1, 1, 0)
		r := better.Result
		if r.Stars != 3 || r.XpAwarded != 10 || r.CoinsAwarded != 10 {
			t.Errorf("better replay = %+v", r)
		}
		if me := env.me(t, token); me.XpTotal != 200 || me.Coins != 15 {
			t.Errorf("profile = %d XP, %d coins", me.XpTotal, me.Coins)
		}
	})

	t.Run("a perfect round after half time gets two stars", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		env.clock.Advance(6 * time.Minute)
		outcome := env.submit(t, token, attempt.Id, env.sheet(t, attempt, 1, 0))
		if outcome.Result.Stars != 2 || outcome.Result.TimeTakenSeconds != 360 {
			t.Errorf("result = %+v", outcome.Result)
		}
	})

	t.Run("only one round runs at a time", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		env.playRound(t, token, 1, 1, 0)
		running := env.startRound(t, token, 1, 2)

		res := env.do(t, http.MethodPost, "/v1/levels/1/rounds/1/attempts", nil, bearer(token))
		if res.status != http.StatusConflict || res.problemCode(t) != "attempt_in_progress" {
			t.Errorf("second round: %d %s", res.status, res.body)
		}
		env.submit(t, token, running.Id, nil)
	})

	t.Run("passing every round passes the level once", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		env.playRound(t, token, 1, 1, 0)
		_, outcome := env.playRound(t, token, 1, 2, 1)
		if !outcome.LevelPassed || outcome.LevelCommentBn == nil || outcome.NextRoundUnlocked != nil {
			t.Fatalf("outcome = %+v", outcome)
		}
		if me := env.me(t, token); me.CurrentLevel != 2 {
			t.Errorf("current level = %d", me.CurrentLevel)
		}
		level := env.level(t, token, 1)
		if !level.Passed || level.CommentBn == nil {
			t.Errorf("level = %+v", level)
		}

		// Level 2 exists but is not published yet.
		res := env.do(t, http.MethodGet, "/v1/levels/2", nil, bearer(token))
		if res.status != http.StatusNotFound || res.problemCode(t) != "level_coming_soon" {
			t.Errorf("level 2: %d %s", res.status, res.body)
		}

		_, replay := env.playRound(t, token, 1, 2, 0)
		if replay.LevelPassed {
			t.Errorf("a replay celebrated the level again")
		}
		if me := env.me(t, token); me.CurrentLevel != 2 {
			t.Errorf("current level after replay = %d", me.CurrentLevel)
		}
	})

	t.Run("reset starts again and keeps the pass and best scores", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		env.playRound(t, token, 1, 1, 0)
		env.playRound(t, token, 1, 2, 0)
		running := env.startRound(t, token, 1, 1)
		xpBefore := env.me(t, token).XpTotal

		res := env.do(t, http.MethodPost, "/v1/levels/1/reset", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("reset: status = %d, body = %s", res.status, res.body)
		}
		var level Level
		res.decode(t, &level)
		if !level.Passed || level.CommentBn == nil {
			t.Errorf("reset lost the pass: %+v", level)
		}
		if level.Rounds[0].Status != Open || level.Rounds[1].Status != Locked {
			t.Errorf("round states = %s, %s", level.Rounds[0].Status, level.Rounds[1].Status)
		}
		if level.Rounds[0].BestScore != 10 || level.Rounds[1].BestStars != 3 {
			t.Errorf("reset lost best scores: %+v", level.Rounds)
		}

		// The round that was running ended with the reset.
		review := env.do(t, http.MethodGet, "/v1/attempts/"+running.Id.String()+"/review", nil, bearer(token))
		if review.status != http.StatusOK {
			t.Errorf("running round was not closed: %d %s", review.status, review.body)
		}

		_, outcome := env.playRound(t, token, 1, 1, 0)
		if outcome.Result.XpAwarded != 0 || outcome.Result.CoinsAwarded != 0 || outcome.LevelPassed {
			t.Errorf("playing after a reset paid again: %+v", outcome)
		}
		if got := env.me(t, token).XpTotal; got != xpBefore {
			t.Errorf("XP changed from %d to %d", xpBefore, got)
		}
	})
}

func TestRoundTimer(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)

	t.Run("a late answer inside the grace period still counts", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		env.clock.Advance(10*time.Minute + 5*time.Second)
		outcome := env.submit(t, token, attempt.Id, env.sheet(t, attempt, 1, 0))
		r := outcome.Result
		if r.CorrectCount != 10 || r.AutoSubmitted || r.TimeTakenSeconds != 600 || r.Stars != 2 {
			t.Errorf("result = %+v", r)
		}
	})

	t.Run("after the deadline only saved answers count", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		path := "/v1/attempts/" + attempt.Id.String()
		saved := env.sheet(t, attempt, 1, 1)
		if res := env.do(t, http.MethodPut, path+"/answers", saved, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("save: status = %d, body = %s", res.status, res.body)
		}

		env.clock.Advance(11 * time.Minute)
		late := env.do(t, http.MethodPut, path+"/answers", env.sheet(t, attempt, 2, 0), bearer(token))
		if late.status != http.StatusConflict || late.problemCode(t) != "deadline_passed" {
			t.Errorf("late save: %d %s", late.status, late.body)
		}
		outcome := env.submit(t, token, attempt.Id, env.sheet(t, attempt, 3, 0))
		r := outcome.Result
		if r.CorrectCount != 9 || !r.AutoSubmitted || r.TimeTakenSeconds != 600 || !r.Passed {
			t.Errorf("result = %+v", r)
		}
	})

	t.Run("the server submits a round the player walked away from", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		attempt := env.startRound(t, token, 1, 1)
		path := "/v1/attempts/" + attempt.Id.String()
		if res := env.do(t, http.MethodPut, path+"/answers", env.sheet(t, attempt, 1, 0), bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("save: status = %d, body = %s", res.status, res.body)
		}

		if n, err := env.game.AutoSubmitDue(context.Background()); err != nil || n != 0 {
			t.Fatalf("auto-submit before the deadline closed %d rounds, err = %v", n, err)
		}
		env.clock.Advance(10*time.Minute + 20*time.Second)
		if n, err := env.game.AutoSubmitDue(context.Background()); err != nil || n != 1 {
			t.Fatalf("auto-submit closed %d rounds, err = %v", n, err)
		}

		res := env.do(t, http.MethodGet, path+"/review", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("review: status = %d, body = %s", res.status, res.body)
		}
		var review AttemptReview
		res.decode(t, &review)
		r := review.Result
		if !r.AutoSubmitted || !r.Passed || r.CorrectCount != 10 || r.Stars != 2 || r.XpAwarded != 200 {
			t.Errorf("result = %+v", r)
		}
		if me := env.me(t, token); me.XpTotal != 200 || me.StreakCurrent != 1 {
			t.Errorf("profile = %+v", me)
		}
	})

	t.Run("the running round can be picked up again until its time is over", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		none := env.do(t, http.MethodGet, "/v1/attempts/active", nil, bearer(token))
		if none.status != http.StatusNotFound || none.problemCode(t) != "no_active_attempt" {
			t.Fatalf("before any round: %d %s", none.status, none.body)
		}

		started := env.startRound(t, token, 1, 1)
		res := env.do(t, http.MethodGet, "/v1/attempts/active", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("running round: status = %d, body = %s", res.status, res.body)
		}
		var active Attempt
		res.decode(t, &active)
		if active.Id != started.Id || len(active.Questions) != 10 {
			t.Errorf("active round = %s with %d questions", active.Id, len(active.Questions))
		}

		env.clock.Advance(10*time.Minute + 20*time.Second)
		over := env.do(t, http.MethodGet, "/v1/attempts/active", nil, bearer(token))
		if over.status != http.StatusNotFound {
			t.Fatalf("after the deadline: %d %s", over.status, over.body)
		}
		// Asking closed the round, so its review is ready.
		review := env.do(t, http.MethodGet, "/v1/attempts/"+started.Id.String()+"/review", nil, bearer(token))
		if review.status != http.StatusOK {
			t.Errorf("review of the timed-out round: %d %s", review.status, review.body)
		}
	})

	t.Run("an untouched round that times out does not count as playing", func(t *testing.T) {
		token := env.signInGuest(t).Tokens.AccessToken
		dead := env.startRound(t, token, 1, 1)
		env.clock.Advance(10*time.Minute + 20*time.Second)

		// Starting again closes the dead round and opens a new one.
		fresh := env.startRound(t, token, 1, 1)
		if fresh.Id == dead.Id || !fresh.DeadlineAt.After(dead.DeadlineAt) {
			t.Fatalf("the timed-out round was resumed")
		}
		if me := env.me(t, token); me.StreakCurrent != 0 || me.XpTotal != 0 {
			t.Errorf("an untouched round changed the profile: %+v", me)
		}
		env.submit(t, token, fresh.Id, nil)
	})
}

func TestRoundsFeedTheCorrectRate(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	token := env.signInGuest(t).Tokens.AccessToken
	attempt, _ := env.playRound(t, token, 1, 1, 2)

	var answered, correct int
	err := env.db.QueryRow(t.Context(), `SELECT sum(times_answered), sum(times_correct) FROM questions`).Scan(&answered, &correct)
	if err != nil {
		t.Fatal(err)
	}
	if want := len(attempt.Questions); answered != want || correct != want-2 {
		t.Fatalf("answered %d and correct %d, want %d and %d", answered, correct, want, want-2)
	}
}
