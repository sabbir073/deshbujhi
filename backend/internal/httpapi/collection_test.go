package httpapi

import (
	"context"
	"net/http"
	"testing"
)

func (e *testEnv) badges(t *testing.T, token string) BadgeList {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/badges", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("badges: status = %d, body = %s", res.status, res.body)
	}
	var list BadgeList
	res.decode(t, &list)
	return list
}

func badgeKeys(badges []Badge) map[string]bool {
	keys := map[string]bool{}
	for _, b := range badges {
		keys[b.Key] = true
	}
	return keys
}

func TestBadges(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	token := env.signInGuest(t).Tokens.AccessToken
	other := env.signInGuest(t).Tokens.AccessToken

	t.Run("a new player sees the catalogue with every badge locked", func(t *testing.T) {
		list := env.badges(t, token)
		if list.Earned != 0 || len(list.Items) < 5 {
			t.Fatalf("earned = %d, items = %d", list.Earned, len(list.Items))
		}
		for _, b := range list.Items {
			if b.EarnedAt != nil || b.HoldersPercent != 0 {
				t.Errorf("badge %s is not locked: %+v", b.Key, b)
			}
		}
	})

	t.Run("a failed round earns nothing", func(t *testing.T) {
		_, outcome := env.playRound(t, token, 1, 1, 5)
		if len(outcome.NewBadges) != 0 {
			t.Errorf("new badges = %+v", outcome.NewBadges)
		}
	})

	t.Run("the first pass earns the first win, a perfect round its own badge", func(t *testing.T) {
		_, outcome := env.playRound(t, token, 1, 1, 1)
		if got := badgeKeys(outcome.NewBadges); len(got) != 1 || !got["first_win"] {
			t.Fatalf("new badges after a pass = %v", got)
		}
		_, outcome = env.playRound(t, token, 1, 1, 0)
		if got := badgeKeys(outcome.NewBadges); len(got) != 1 || !got["perfect_round"] {
			t.Fatalf("new badges after a perfect round = %v", got)
		}
		_, outcome = env.playRound(t, token, 1, 1, 0)
		if len(outcome.NewBadges) != 0 {
			t.Errorf("a badge was earned twice: %+v", outcome.NewBadges)
		}
	})

	t.Run("passing the level earns the level badge", func(t *testing.T) {
		var last AttemptOutcome
		for round := 2; round <= testRounds; round++ {
			_, last = env.playRound(t, token, 1, round, 1)
		}
		if !last.LevelPassed || !badgeKeys(last.NewBadges)["levels_1"] {
			t.Fatalf("level passed = %v, new badges = %+v", last.LevelPassed, last.NewBadges)
		}
	})

	t.Run("the list shows what was earned and how common it is", func(t *testing.T) {
		list := env.badges(t, token)
		if list.Earned != 3 {
			t.Fatalf("earned = %d, want 3", list.Earned)
		}
		for _, b := range list.Items {
			earned := b.Key == "first_win" || b.Key == "perfect_round" || b.Key == "levels_1"
			if earned != (b.EarnedAt != nil) {
				t.Errorf("badge %s: earned at %v", b.Key, b.EarnedAt)
			}
			// One of the two players holds each earned badge.
			if earned && b.HoldersPercent != 50 {
				t.Errorf("badge %s: holders = %d%%, want 50", b.Key, b.HoldersPercent)
			}
		}
		if got := env.badges(t, other).Earned; got != 0 {
			t.Errorf("the other player has %d badges", got)
		}
	})

	t.Run("the comment card of the passed level is in the collection", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/comment-cards", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var cards []WonComment
		res.decode(t, &cards)
		if len(cards) != 1 || cards[0].LevelNumber != 1 || cards[0].TextBn == "" {
			t.Errorf("cards = %+v", cards)
		}
	})
}

func TestOffices(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	env.seedLevel(t, 2, true)
	for _, office := range []struct {
		key   string
		level int
	}{{"helpline", 1}, {"fire_service", 1}, {"passport", 2}} {
		_, err := env.db.Exec(context.Background(),
			`INSERT INTO offices (key, level_number, name_bn, name_en, summary_bn, summary_en, reach_bn, reach_en,
			                      does_bn, does_en, when_title_bn, when_title_en, source_title_bn, source_title_en)
			 VALUES ($1, $2, 'অফিস', 'Office', 'কাজ', 'Work', 'জাতীয়', 'National',
			         '{"এক", "দুই"}', '{"one", "two"}', 'কখন যাবেন', 'When to go', 'সূত্র', 'Source')`,
			office.key, office.level)
		if err != nil {
			t.Fatalf("seed office: %v", err)
		}
	}
	session := env.signInGuest(t)
	token := session.Tokens.AccessToken

	offices := func(t *testing.T) OfficeList {
		t.Helper()
		res := env.do(t, http.MethodGet, "/v1/offices", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("offices: status = %d, body = %s", res.status, res.body)
		}
		var list OfficeList
		res.decode(t, &list)
		return list
	}

	t.Run("the directory is open to a new player, the cards are not won yet", func(t *testing.T) {
		list := offices(t)
		if list.Owned != 0 || len(list.Items) != 3 {
			t.Fatalf("owned = %d, items = %d", list.Owned, len(list.Items))
		}
		if first := list.Items[0]; first.EarnedAt != nil || len(first.DoesBn) != 2 || first.Rarity != Common {
			t.Errorf("office = %+v", first)
		}
	})

	t.Run("passing a level wins the cards of its offices", func(t *testing.T) {
		var last AttemptOutcome
		for round := 1; round <= testRounds; round++ {
			_, last = env.playRound(t, token, 1, round, 0)
			if round < testRounds && len(last.NewOffices) != 0 {
				t.Fatalf("round %d won cards before the level was passed: %+v", round, last.NewOffices)
			}
		}
		if len(last.NewOffices) != 2 {
			t.Fatalf("new offices = %+v", last.NewOffices)
		}
		for _, office := range last.NewOffices {
			if office.LevelNumber != 1 || office.EarnedAt == nil {
				t.Errorf("won office = %+v", office)
			}
		}
		if _, again := env.playRound(t, token, 1, 1, 0); len(again.NewOffices) != 0 {
			t.Errorf("a card was won twice: %+v", again.NewOffices)
		}
	})

	t.Run("the list and the player card count the cards", func(t *testing.T) {
		if list := offices(t); list.Owned != 2 {
			t.Errorf("owned = %d, want 2", list.Owned)
		}
		res := env.do(t, http.MethodGet, "/v1/players/"+session.Me.Id.String(), nil, bearer(token))
		var card PlayerCard
		res.decode(t, &card)
		if card.Offices != 2 || card.Badges == 0 {
			t.Errorf("card: offices = %d, badges = %d", card.Offices, card.Badges)
		}
	})
}
