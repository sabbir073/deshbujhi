package httpapi

import (
	"net/http"
	"testing"
	"time"
)

func (e *testEnv) duel(t *testing.T, token, code string) Duel {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/duels/"+code, nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("duel: status = %d, body = %s", res.status, res.body)
	}
	var duel Duel
	res.decode(t, &duel)
	return duel
}

func (e *testEnv) challenge(t *testing.T, token string, opponent AuthSession, level *int) Duel {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/duels", CreateDuelRequest{OpponentId: opponent.Me.Id, LevelNumber: level}, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("challenge: status = %d, body = %s", res.status, res.body)
	}
	var duel Duel
	res.decode(t, &duel)
	return duel
}

// accept says yes to a duel as the called player.
func (e *testEnv) accept(t *testing.T, token, code string) Duel {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/duels/"+code+"/accept", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("accept duel: status = %d, body = %s", res.status, res.body)
	}
	var duel Duel
	res.decode(t, &duel)
	return duel
}

// playDuel plays a whole part with the given number of wrong answers and
// lets some time pass first, so that parts can differ in speed.
func (e *testEnv) playDuel(t *testing.T, token, code string, wrong int, took time.Duration) Duel {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/duels/"+code+"/start", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("start duel: status = %d, body = %s", res.status, res.body)
	}
	var play DuelPlay
	res.decode(t, &play)
	e.clock.Advance(took)

	var duel Duel
	for i, q := range play.Questions {
		answer := DuelAnswer{QuestionId: q.Id, ItemIds: e.answerFor(t, q, i >= wrong)}
		res := e.do(t, http.MethodPost, "/v1/duels/"+code+"/answers", answer, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("answer %d: status = %d, body = %s", i+1, res.status, res.body)
		}
		res.decode(t, &duel)
	}
	return duel
}

func TestDuels(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)

	asha, babul, stranger := env.signInGuest(t), env.signInGuest(t), env.signInGuest(t)
	ashaToken, babulToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken
	levelOne := 1
	var code string

	t.Run("a challenge opens one duel for the pair", func(t *testing.T) {
		duel := env.challenge(t, ashaToken, babul, &levelOne)
		code = duel.Code
		if duel.State != "open" || !duel.Sent || duel.Accepted || duel.Declined || duel.QuestionCount != 5 || duel.TimeLimitSeconds != 120 {
			t.Fatalf("duel = %+v", duel)
		}
		if duel.Me.State != "waiting" || duel.Opponent.State != "waiting" || duel.Opponent.UserId != babul.Me.Id {
			t.Fatalf("sides = %+v / %+v", duel.Me, duel.Opponent)
		}
		// Asking twice hands back the same duel, and is no yes.
		if again := env.challenge(t, ashaToken, babul, nil); again.Code != code || again.Accepted {
			t.Fatalf("challenge sent twice = %+v", again)
		}
		// Challenging the player who already asked is a yes.
		if again := env.challenge(t, babulToken, asha, nil); again.Code != code || again.Sent || !again.Accepted {
			t.Fatalf("second challenge = %+v", again)
		}
	})

	t.Run("the topics are the levels both players have opened", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/duels/topics?opponent_id="+babul.Me.Id.String(), nil, bearer(ashaToken))
		var topics DuelTopics
		res.decode(t, &topics)
		if res.status != http.StatusOK || len(topics.Levels) != 1 || topics.Levels[0].Number != 1 || topics.Opponent.UserId != babul.Me.Id {
			t.Fatalf("topics: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a duel cannot be sent to oneself, into a locked level or read by others", func(t *testing.T) {
		locked := 2
		cases := []struct {
			body   CreateDuelRequest
			status int
			code   string
		}{
			{CreateDuelRequest{OpponentId: asha.Me.Id}, http.StatusUnprocessableEntity, "cannot_duel_self"},
			{CreateDuelRequest{OpponentId: stranger.Me.Id, LevelNumber: &locked}, http.StatusUnprocessableEntity, "duel_level_locked"},
		}
		for _, c := range cases {
			res := env.do(t, http.MethodPost, "/v1/duels", c.body, bearer(ashaToken))
			if res.status != c.status || res.problemCode(t) != c.code {
				t.Errorf("%+v: status = %d, body = %s", c.body, res.status, res.body)
			}
		}
		res := env.do(t, http.MethodGet, "/v1/duels/"+code, nil, bearer(stranger.Tokens.AccessToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "duel_not_found" {
			t.Errorf("stranger: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("answers lock in order and the other side stays hidden while playing", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/duels/"+code+"/start", nil, bearer(ashaToken))
		var play DuelPlay
		res.decode(t, &play)
		if res.status != http.StatusOK || len(play.Questions) != 5 {
			t.Fatalf("start: status = %d, body = %s", res.status, res.body)
		}
		second := DuelAnswer{QuestionId: play.Questions[1].Id, ItemIds: env.answerFor(t, play.Questions[1], true)}
		res = env.do(t, http.MethodPost, "/v1/duels/"+code+"/answers", second, bearer(ashaToken))
		if res.status != http.StatusConflict || res.problemCode(t) != "duel_wrong_question" {
			t.Fatalf("out of order: status = %d, body = %s", res.status, res.body)
		}
		first := DuelAnswer{QuestionId: play.Questions[0].Id, ItemIds: env.answerFor(t, play.Questions[0], true)}
		res = env.do(t, http.MethodPost, "/v1/duels/"+code+"/answers", first, bearer(ashaToken))
		var duel Duel
		res.decode(t, &duel)
		if len(duel.Me.Marks) != 1 || !duel.Me.Marks[0] || duel.Me.State != "playing" {
			t.Fatalf("me = %+v", duel.Me)
		}
		if seen := env.duel(t, babulToken, code).Opponent; seen.State != "playing" || len(seen.Marks) != 0 || seen.CorrectCount != 0 {
			t.Fatalf("the running part shows: %+v", seen)
		}
	})

	t.Run("the better score wins and both are paid", func(t *testing.T) {
		// Asha runs out of time with one right answer; Babul gets four.
		env.clock.Advance(3 * time.Minute)
		if mine := env.duel(t, ashaToken, code).Me; mine.State != "done" || mine.CorrectCount != 1 || mine.Seconds != 120 {
			t.Fatalf("timed out part = %+v", mine)
		}
		before := env.me(t, babulToken)
		duel := env.playDuel(t, babulToken, code, 1, 40*time.Second)
		if duel.State != "settled" || duel.Outcome == nil || *duel.Outcome != "won" || duel.Wins != 1 || duel.Losses != 0 {
			t.Fatalf("duel = %+v", duel)
		}
		if duel.Me.CorrectCount != 4 || duel.Me.Seconds != 40 || duel.Me.Xp != 70 || duel.Me.Coins != 30 {
			t.Fatalf("winner = %+v", duel.Me)
		}
		if duel.Opponent.Xp != 10 || duel.Opponent.Coins != 0 || len(duel.Opponent.Marks) != 1 {
			t.Fatalf("loser = %+v", duel.Opponent)
		}
		after := env.me(t, babulToken)
		if after.XpTotal-before.XpTotal != 70 || after.Coins-before.Coins != 30 {
			t.Fatalf("paid %d XP and %d coins", after.XpTotal-before.XpTotal, after.Coins-before.Coins)
		}
		if lost := env.duel(t, ashaToken, code); lost.Outcome == nil || *lost.Outcome != "lost" || lost.Losses != 1 {
			t.Fatalf("loser's view = %+v", lost)
		}
		res := env.do(t, http.MethodPost, "/v1/duels/"+code+"/start", nil, bearer(babulToken))
		if res.status != http.StatusConflict || res.problemCode(t) != "duel_part_done" {
			t.Fatalf("second start: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the same score goes to the faster player, and only three duels a day pay", func(t *testing.T) {
		for round := 2; round <= 4; round++ {
			duel := env.challenge(t, ashaToken, babul, nil)
			if duel.Code == code {
				t.Fatal("a settled duel was handed back")
			}
			env.accept(t, babulToken, duel.Code)
			env.playDuel(t, ashaToken, duel.Code, 0, 30*time.Second)
			done := env.playDuel(t, babulToken, duel.Code, 0, 50*time.Second)
			if done.Outcome == nil || *done.Outcome != "lost" {
				t.Fatalf("round %d: slower player's duel = %+v", round, done)
			}
			wantXP, wantCoins := 80, 30
			if round == 4 {
				// The fourth duel of the day is played for fun.
				wantXP, wantCoins = 0, 0
			}
			if done.Opponent.Xp != wantXP || done.Opponent.Coins != wantCoins {
				t.Fatalf("round %d: winner paid %d XP and %d coins", round, done.Opponent.Xp, done.Opponent.Coins)
			}
		}
		var list DuelList
		res := env.do(t, http.MethodGet, "/v1/duels", nil, bearer(ashaToken))
		res.decode(t, &list)
		if res.status != http.StatusOK || len(list.Duels) != 4 || list.PaidPerDay != 3 || list.Duels[0].Wins != 3 {
			t.Fatalf("list: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a duel nobody finishes runs out without a winner", func(t *testing.T) {
		duel := env.challenge(t, ashaToken, stranger, nil)
		env.accept(t, stranger.Tokens.AccessToken, duel.Code)
		env.playDuel(t, ashaToken, duel.Code, 0, 10*time.Second)
		env.clock.Advance(25 * time.Hour)
		ashaToken = env.signInAgain(t, asha)
		over := env.duel(t, ashaToken, duel.Code)
		if over.State != "expired" || over.Outcome != nil || over.Me.Xp != 0 {
			t.Fatalf("duel = %+v", over)
		}
		res := env.do(t, http.MethodPost, "/v1/duels/"+duel.Code+"/start", nil, bearer(env.signInAgain(t, stranger)))
		if res.status != http.StatusConflict || res.problemCode(t) != "duel_over" {
			t.Fatalf("late start: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a blocked player cannot be challenged", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/players/"+asha.Me.Id.String()+"/block", nil, bearer(env.signInAgain(t, babul)))
		if res.status != http.StatusNoContent {
			t.Fatalf("block: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPost, "/v1/duels", CreateDuelRequest{OpponentId: babul.Me.Id}, bearer(ashaToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "player_not_found" {
			t.Fatalf("challenge: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a duel that ran out unseen does not stand in the way of a new one", func(t *testing.T) {
		mitu, rafi := env.signInGuest(t), env.signInGuest(t)
		old := env.challenge(t, mitu.Tokens.AccessToken, rafi, nil)
		env.clock.Advance(25 * time.Hour)
		mituToken := env.signInAgain(t, mitu)
		fresh := env.challenge(t, mituToken, rafi, nil)
		if fresh.Code == old.Code || fresh.State != "open" {
			t.Fatalf("new challenge = %+v", fresh)
		}
		if over := env.duel(t, mituToken, old.Code); over.State != "expired" {
			t.Fatalf("old duel = %+v", over)
		}
	})
}
