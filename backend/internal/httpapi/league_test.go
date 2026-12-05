package httpapi

import (
	"net/http"
	"testing"
	"time"
)

// signInAgain trades a refresh token for a new access token, as the app does
// when the player comes back after the access token has run out.
func (e *testEnv) signInAgain(t *testing.T, session AuthSession) string {
	t.Helper()
	res := e.refresh(t, session.Tokens.RefreshToken)
	if res.status != http.StatusOK {
		t.Fatalf("refresh: status = %d, body = %s", res.status, res.body)
	}
	var fresh AuthTokens
	res.decode(t, &fresh)
	return fresh.AccessToken
}

func (e *testEnv) leagueResult(t *testing.T, token string) (LeagueResult, bool) {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/league/result", nil, bearer(token))
	if res.status == http.StatusNoContent {
		return LeagueResult{}, false
	}
	if res.status != http.StatusOK {
		t.Fatalf("league result: status = %d, body = %s", res.status, res.body)
	}
	var result LeagueResult
	res.decode(t, &result)
	return result, true
}

func TestLeagues(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)

	strong, idle := env.signInGuest(t), env.signInGuest(t)
	strongToken, idleToken := strong.Tokens.AccessToken, idle.Tokens.AccessToken
	env.playRound(t, strongToken, 1, 1, 0)
	weekStart := ""

	t.Run("the weekly board is the group of the lowest league", func(t *testing.T) {
		board := env.leaderboard(t, idleToken, "weekly")
		if board.League == nil || board.League.Tier != 1 || board.League.PromotePlaces != 7 || board.League.DemoteFrom != 0 {
			t.Fatalf("league = %+v", board.League)
		}
		if len(board.Entries) != 1 || board.Entries[0].UserId != strong.Me.Id || board.Me == nil || board.Me.Rank != 2 {
			t.Fatalf("entries = %+v, me = %+v", board.Entries, board.Me)
		}
		if _, ok := env.leagueResult(t, idleToken); ok {
			t.Fatal("a result before the week is over")
		}
	})

	env.clock.Advance(7 * 24 * time.Hour)
	strongToken, idleToken = env.signInAgain(t, strong), env.signInAgain(t, idle)

	t.Run("the best of the group move up and win coins", func(t *testing.T) {
		before := env.me(t, strongToken).Coins
		result, ok := env.leagueResult(t, strongToken)
		if !ok {
			t.Fatal("no result after the week")
		}
		if result.Outcome != "promoted" || result.TierBefore != 1 || result.TierAfter != 2 || result.Rank != 1 {
			t.Fatalf("result = %+v", result)
		}
		if result.Xp == 0 || result.Coins != 50 || result.GroupSize != 2 {
			t.Fatalf("result = %+v", result)
		}
		weekStart = result.WeekStart
		if got := env.me(t, strongToken).Coins; got != before+50 {
			t.Fatalf("coins = %d, want %d", got, before+50)
		}
	})

	t.Run("the result shows until it is marked as seen, and pays once", func(t *testing.T) {
		coins := env.me(t, strongToken).Coins
		again, ok := env.leagueResult(t, strongToken)
		if !ok || again.WeekStart != weekStart {
			t.Fatalf("second look: ok = %v, result = %+v", ok, again)
		}
		res := env.do(t, http.MethodPost, "/v1/league/result/seen", nil, bearer(strongToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("seen: status = %d", res.status)
		}
		if _, ok := env.leagueResult(t, strongToken); ok {
			t.Fatal("the result shows after it was seen")
		}
		if got := env.me(t, strongToken).Coins; got != coins {
			t.Fatalf("coins changed from %d to %d", coins, got)
		}
	})

	t.Run("a player without XP stays and wins nothing", func(t *testing.T) {
		result, ok := env.leagueResult(t, idleToken)
		if !ok || result.Outcome != "stayed" || result.TierAfter != 1 || result.Coins != 0 || result.Xp != 0 {
			t.Fatalf("ok = %v, result = %+v", ok, result)
		}
	})

	t.Run("the new week is played in the new league", func(t *testing.T) {
		board := env.leaderboard(t, strongToken, "weekly")
		if board.League == nil || board.League.Tier != 2 || board.League.DemoteFrom != 26 {
			t.Fatalf("league = %+v", board.League)
		}
		if len(board.Entries) != 0 || board.Me == nil || board.Me.Rank != 1 {
			t.Fatalf("entries = %d, me = %+v", len(board.Entries), board.Me)
		}
		// The two players are in different leagues now, so they do not meet.
		env.playRound(t, strongToken, 1, 2, 0)
		other := env.leaderboard(t, idleToken, "weekly")
		if other.League.Tier != 1 || len(other.Entries) != 0 {
			t.Fatalf("lower league: tier = %d, entries = %d", other.League.Tier, len(other.Entries))
		}
	})
}
