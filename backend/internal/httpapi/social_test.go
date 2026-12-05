package httpapi

import (
	"context"
	"net/http"
	"strconv"
	"testing"
	"time"

	"github.com/google/uuid"
)

func (e *testEnv) leaderboard(t *testing.T, token, path string) Leaderboard {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/leaderboards/"+path, nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("leaderboard %s: status = %d, body = %s", path, res.status, res.body)
	}
	var board Leaderboard
	res.decode(t, &board)
	return board
}

// setDistrict moves a player into the first or the second district of the list.
func (e *testEnv) setDistrict(t *testing.T, token string, nth int) int {
	t.Helper()
	var id int
	err := e.db.QueryRow(context.Background(),
		`SELECT id FROM districts ORDER BY id OFFSET $1 LIMIT 1`, nth).Scan(&id)
	if err != nil {
		t.Fatalf("pick district: %v", err)
	}
	res := e.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{DistrictId: &id}, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("set district: status = %d, body = %s", res.status, res.body)
	}
	return id
}

func TestLeaderboards(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)

	// The stronger player answers everything right, the weaker one misses one.
	strong := env.signInGuest(t)
	weak := env.signInGuest(t)
	idle := env.signInGuest(t)
	strongToken, weakToken, idleToken := strong.Tokens.AccessToken, weak.Tokens.AccessToken, idle.Tokens.AccessToken
	env.playRound(t, strongToken, 1, 1, 0)
	env.playRound(t, weakToken, 1, 1, 1)
	strongXP, weakXP := env.me(t, strongToken).XpTotal, env.me(t, weakToken).XpTotal
	if strongXP <= weakXP || weakXP == 0 {
		t.Fatalf("xp: strong = %d, weak = %d", strongXP, weakXP)
	}

	t.Run("the weekly board ranks by the XP of this week", func(t *testing.T) {
		board := env.leaderboard(t, weakToken, "weekly")
		if len(board.Entries) != 2 {
			t.Fatalf("entries = %d, want the 2 players with XP", len(board.Entries))
		}
		first, second := board.Entries[0], board.Entries[1]
		if first.UserId != strong.Me.Id || first.Rank != 1 || first.Xp != strongXP {
			t.Errorf("first = %+v", first)
		}
		if second.UserId != weak.Me.Id || second.Rank != 2 || second.Xp != weakXP {
			t.Errorf("second = %+v", second)
		}
		if board.Me == nil || board.Me.Rank != 2 || board.Me.Xp != weakXP {
			t.Errorf("me = %+v", board.Me)
		}
		if want := int(strongXP-weakXP) + 1; board.XpToNextRank != want {
			t.Errorf("xp to next rank = %d, want %d", board.XpToNextRank, want)
		}
		if board.WeekEndsAt == nil || !board.WeekEndsAt.After(env.clock.Now()) {
			t.Errorf("week ends at %v", board.WeekEndsAt)
		}
	})

	t.Run("a player without XP this week comes after everyone who has some", func(t *testing.T) {
		board := env.leaderboard(t, idleToken, "weekly")
		if board.Me == nil || board.Me.Rank != 3 || board.Me.Xp != 0 {
			t.Errorf("me = %+v", board.Me)
		}
	})

	t.Run("the all-time board ranks by level and then by stars", func(t *testing.T) {
		board := env.leaderboard(t, idleToken, "all_time")
		if len(board.Entries) != 3 {
			t.Fatalf("entries = %d, want 3", len(board.Entries))
		}
		if board.Entries[0].UserId != strong.Me.Id || board.Entries[0].Stars == 0 {
			t.Errorf("first = %+v", board.Entries[0])
		}
		if board.Entries[0].Stars < board.Entries[1].Stars {
			t.Errorf("stars are not in order: %d before %d", board.Entries[0].Stars, board.Entries[1].Stars)
		}
		if board.Me == nil || board.Me.Rank != 3 {
			t.Errorf("me = %+v", board.Me)
		}
	})

	t.Run("replaying a round for the same stars does not add stars", func(t *testing.T) {
		before := env.leaderboard(t, strongToken, "all_time").Me.Stars
		env.playRound(t, strongToken, 1, 1, 0)
		if after := env.leaderboard(t, strongToken, "all_time").Me.Stars; after != before {
			t.Errorf("stars = %d after a replay, want %d", after, before)
		}
	})

	t.Run("the district board shows one district and compares districts", func(t *testing.T) {
		if board := env.leaderboard(t, idleToken, "district"); board.District != nil || len(board.Entries) != 0 {
			t.Fatalf("a player without a district got %+v", board)
		}
		home := env.setDistrict(t, strongToken, 0)
		env.setDistrict(t, weakToken, 0)
		away := env.setDistrict(t, idleToken, 1)

		board := env.leaderboard(t, weakToken, "district")
		if board.District == nil || board.District.Id != home || board.District.Players != 2 {
			t.Fatalf("district = %+v", board.District)
		}
		if len(board.Entries) != 2 || board.Entries[0].UserId != strong.Me.Id {
			t.Errorf("entries = %+v", board.Entries)
		}
		if board.Me == nil || board.Me.Rank != 2 {
			t.Errorf("me = %+v", board.Me)
		}
		if len(board.Districts) != 1 || board.Districts[0].Id != home || board.Districts[0].Average <= 0 {
			t.Errorf("districts = %+v", board.Districts)
		}

		other := env.leaderboard(t, weakToken, "district?district_id="+strconv.Itoa(away))
		if other.District == nil || other.District.Id != away || other.Me != nil {
			t.Errorf("another district: district = %+v, me = %+v", other.District, other.Me)
		}
	})

	t.Run("an unknown district or board is not found", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/leaderboards/district?district_id=9999", nil, bearer(weakToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "district_not_found" {
			t.Errorf("status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodGet, "/v1/leaderboards/monthly", nil, bearer(weakToken))
		if res.status == http.StatusOK {
			t.Errorf("an unknown board answered: %s", res.body)
		}
	})

	t.Run("a new week starts empty", func(t *testing.T) {
		env.clock.Advance(8 * 24 * time.Hour)
		// Access tokens do not live for a week, so a new player looks at the board.
		board := env.leaderboard(t, env.signInGuest(t).Tokens.AccessToken, "weekly")
		if len(board.Entries) != 0 || board.Me == nil || board.Me.Xp != 0 || board.Me.Rank != 1 {
			t.Errorf("entries = %d, me = %+v", len(board.Entries), board.Me)
		}
	})
}

func TestPlayerCard(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	player := env.signInGuest(t)
	viewer := env.signInGuest(t).Tokens.AccessToken

	for round := 1; round <= testRounds; round++ {
		env.playRound(t, player.Tokens.AccessToken, 1, round, 0)
	}

	res := env.do(t, http.MethodGet, "/v1/players/"+player.Me.Id.String(), nil, bearer(viewer))
	if res.status != http.StatusOK {
		t.Fatalf("status = %d, body = %s", res.status, res.body)
	}
	var card PlayerCard
	res.decode(t, &card)
	if card.UserId != player.Me.Id || card.Level != 2 || card.Xp == 0 || card.Stars == 0 || card.StreakCurrent != 1 {
		t.Errorf("card = %+v", card)
	}
	if card.LatestComment == nil || card.LatestComment.LevelNumber != 1 || card.LatestComment.TextBn == "" {
		t.Errorf("latest comment = %+v", card.LatestComment)
	}

	res = env.do(t, http.MethodGet, "/v1/players/"+uuid.NewString(), nil, bearer(viewer))
	if res.status != http.StatusNotFound || res.problemCode(t) != "player_not_found" {
		t.Errorf("unknown player: status = %d, body = %s", res.status, res.body)
	}
}
