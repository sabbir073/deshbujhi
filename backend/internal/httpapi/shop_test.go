package httpapi

import (
	"context"
	"net/http"
	"testing"
	"time"

	"github.com/google/uuid"
)

func (e *testEnv) giveCoins(t *testing.T, userID uuid.UUID, coins int) {
	t.Helper()
	_, err := e.db.Exec(context.Background(), `UPDATE profiles SET coins = $2 WHERE user_id = $1`, userID, coins)
	if err != nil {
		t.Fatalf("give coins: %v", err)
	}
}

func (e *testEnv) shop(t *testing.T, res response) Shop {
	t.Helper()
	if res.status != http.StatusOK {
		t.Fatalf("shop: status = %d, body = %s", res.status, res.body)
	}
	var shop Shop
	res.decode(t, &shop)
	return shop
}

func shopItem(t *testing.T, shop Shop, key string) ShopItem {
	t.Helper()
	for _, item := range shop.Items {
		if item.Key == key {
			return item
		}
	}
	t.Fatalf("item %s is not in the shop", key)
	return ShopItem{}
}

func TestShop(t *testing.T) {
	env := newTestEnv(t)
	session := env.signInGuest(t)
	token, userID := session.Tokens.AccessToken, session.Me.Id
	buy := func(key string) response {
		return env.do(t, http.MethodPost, "/v1/shop/items/"+key+"/buy", nil, bearer(token))
	}
	wear := func(key *string) response {
		return env.do(t, http.MethodPut, "/v1/shop/frame", WearFrameRequest{ItemKey: key}, bearer(token))
	}
	gold, green := "frame_gold", "frame_green"

	t.Run("the shop lists shields and frames with an empty wallet", func(t *testing.T) {
		shop := env.shop(t, env.do(t, http.MethodGet, "/v1/shop", nil, bearer(token)))
		if shop.Coins != 0 || shop.Shields != 0 || shop.ShieldLimit != 5 || len(shop.Items) != 5 {
			t.Fatalf("shop = %+v", shop)
		}
		pack := shopItem(t, shop, "shield_3")
		if pack.Kind != Shield || pack.Quantity != 3 || !pack.BestValue || pack.Price != 400 {
			t.Errorf("shield pack = %+v", pack)
		}
		if frame := shopItem(t, shop, gold); frame.Kind != Frame || frame.Color != "gold" || frame.Owned {
			t.Errorf("gold frame = %+v", frame)
		}
	})

	t.Run("an item costs more than an empty wallet holds", func(t *testing.T) {
		if res := buy("shield_1"); res.status != http.StatusConflict || res.problemCode(t) != "not_enough_coins" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("an unknown item is not found", func(t *testing.T) {
		if res := buy("golden_goose"); res.status != http.StatusNotFound || res.problemCode(t) != "item_not_found" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("buying shields takes the coins and records the purchase", func(t *testing.T) {
		env.giveCoins(t, userID, 2000)
		shop := env.shop(t, buy("shield_1"))
		if shop.Coins != 1850 || shop.Shields != 1 {
			t.Fatalf("coins = %d, shields = %d", shop.Coins, shop.Shields)
		}
		shop = env.shop(t, buy("shield_3"))
		if shop.Coins != 1450 || shop.Shields != 4 {
			t.Fatalf("coins = %d, shields = %d", shop.Coins, shop.Shields)
		}
		var spent int
		err := env.db.QueryRow(context.Background(),
			`SELECT COALESCE(SUM(amount), 0) FROM coin_transactions WHERE user_id = $1 AND reason LIKE 'shop_purchase:%'`,
			userID).Scan(&spent)
		if err != nil || spent != -550 {
			t.Errorf("recorded = %d, err = %v", spent, err)
		}
		if me := env.me(t, token); me.Coins != 1450 || me.Shields != 4 {
			t.Errorf("profile = %d coins, %d shields", me.Coins, me.Shields)
		}
	})

	t.Run("a pack that would pass the shield limit is refused and costs nothing", func(t *testing.T) {
		if res := buy("shield_3"); res.status != http.StatusConflict || res.problemCode(t) != "shield_limit" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		if me := env.me(t, token); me.Coins != 1450 || me.Shields != 4 {
			t.Errorf("profile = %d coins, %d shields", me.Coins, me.Shields)
		}
	})

	t.Run("a frame the player does not own cannot be worn", func(t *testing.T) {
		if res := wear(&gold); res.status != http.StatusConflict || res.problemCode(t) != "frame_not_owned" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		shield := "shield_1"
		if res := wear(&shield); res.status != http.StatusNotFound {
			t.Fatalf("wearing a shield: status = %d", res.status)
		}
	})

	t.Run("a bought frame is worn at once and shows on the profile", func(t *testing.T) {
		shop := env.shop(t, buy(gold))
		frame := shopItem(t, shop, gold)
		if shop.Coins != 1150 || !frame.Owned || !frame.Equipped {
			t.Fatalf("coins = %d, frame = %+v", shop.Coins, frame)
		}
		if me := env.me(t, token); me.Frame == nil || *me.Frame != "gold" {
			t.Errorf("profile frame = %v", me.Frame)
		}
	})

	t.Run("a frame is bought once", func(t *testing.T) {
		if res := buy(gold); res.status != http.StatusConflict || res.problemCode(t) != "already_owned" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the player changes the frame and takes it off", func(t *testing.T) {
		shop := env.shop(t, buy(green))
		if !shopItem(t, shop, green).Equipped || shopItem(t, shop, gold).Equipped {
			t.Fatalf("after buying green: %+v", shop.Items)
		}
		shop = env.shop(t, wear(&gold))
		if !shopItem(t, shop, gold).Equipped || shopItem(t, shop, green).Equipped {
			t.Fatalf("after wearing gold: %+v", shop.Items)
		}
		shop = env.shop(t, wear(nil))
		if shopItem(t, shop, gold).Equipped || !shopItem(t, shop, gold).Owned {
			t.Fatalf("after taking it off: %+v", shop.Items)
		}
		if me := env.me(t, token); me.Frame != nil {
			t.Errorf("profile frame = %v", *me.Frame)
		}
	})

	t.Run("the shop needs a signed-in player", func(t *testing.T) {
		if res := env.do(t, http.MethodGet, "/v1/shop", nil, nil); res.status != http.StatusUnauthorized {
			t.Fatalf("status = %d", res.status)
		}
	})
}

func TestStreakShield(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	session := env.signInGuest(t)
	token, userID := session.Tokens.AccessToken, session.Me.Id

	// The player has a streak of 6, last played three days ago and so missed two days.
	setStreak := func(shields int) {
		t.Helper()
		_, err := env.db.Exec(context.Background(),
			`UPDATE profiles SET streak_current = 6, streak_best = 6, shields = $2,
			                     last_played_date = (($3::timestamptz AT TIME ZONE 'Asia/Dhaka')::date - 3)
			 WHERE user_id = $1`, userID, shields, env.clock.Now())
		if err != nil {
			t.Fatalf("set streak: %v", err)
		}
	}

	t.Run("shields cover the missed days and the streak goes on", func(t *testing.T) {
		setStreak(3)
		_, outcome := env.playRound(t, token, 1, 1, 0)
		if outcome.StreakCurrent != 7 || outcome.ShieldsUsed != 2 {
			t.Fatalf("streak = %d, shields used = %d", outcome.StreakCurrent, outcome.ShieldsUsed)
		}
		if me := env.me(t, token); me.Shields != 1 {
			t.Errorf("shields left = %d", me.Shields)
		}
	})

	t.Run("the calendar marks today as played and the two covered days", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/streak", nil, bearer(token))
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var calendar StreakCalendar
		res.decode(t, &calendar)
		kinds := map[string]StreakDayKind{}
		for _, day := range calendar.Days {
			kinds[day.Date] = day.Kind
		}
		today, err := time.Parse("2006-01-02", calendar.Today)
		if err != nil {
			t.Fatalf("today = %q", calendar.Today)
		}
		before := func(days int) string { return today.AddDate(0, 0, -days).Format("2006-01-02") }
		if calendar.StreakCurrent != 7 || calendar.Shields != 1 || calendar.Month != calendar.Today[:7] {
			t.Errorf("calendar = %+v", calendar)
		}
		// The two days before today fall in this response when they are in this month or this week.
		if kinds[calendar.Today] != Played {
			t.Errorf("today = %q", kinds[calendar.Today])
		}
		for _, days := range []int{1, 2} {
			if kind, listed := kinds[before(days)]; listed && kind != Shielded {
				t.Errorf("%d days ago = %q", days, kind)
			}
		}
		var shielded int
		err = env.db.QueryRow(context.Background(),
			`SELECT count(*) FROM daily_activity WHERE user_id = $1 AND shielded`, userID).Scan(&shielded)
		if err != nil || shielded != 2 {
			t.Errorf("shielded days = %d, err = %v", shielded, err)
		}
	})

	t.Run("a month that is not a month is refused", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/streak?month=2026-13", nil, bearer(token))
		if res.status != http.StatusBadRequest {
			t.Fatalf("status = %d", res.status)
		}
	})

	t.Run("too few shields break the streak and are kept", func(t *testing.T) {
		setStreak(1)
		_, outcome := env.playRound(t, token, 1, 2, 0)
		if outcome.StreakCurrent != 1 || outcome.ShieldsUsed != 0 {
			t.Fatalf("streak = %d, shields used = %d", outcome.StreakCurrent, outcome.ShieldsUsed)
		}
		if me := env.me(t, token); me.Shields != 1 {
			t.Errorf("shields left = %d", me.Shields)
		}
	})
}
