package httpapi

import (
	"context"
	"net/http"
	"testing"

	"github.com/google/uuid"
)

func (e *testEnv) friends(t *testing.T, token string) FriendList {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/friends", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("friends: status = %d, body = %s", res.status, res.body)
	}
	var list FriendList
	res.decode(t, &list)
	return list
}

func (e *testEnv) addFriend(t *testing.T, token string, body AddFriendRequest) response {
	t.Helper()
	return e.do(t, http.MethodPost, "/v1/friends", body, bearer(token))
}

func (e *testEnv) relation(t *testing.T, res response) string {
	t.Helper()
	if res.status != http.StatusOK {
		t.Fatalf("add friend: status = %d, body = %s", res.status, res.body)
	}
	var status FriendStatus
	res.decode(t, &status)
	return status.Relation
}

func (e *testEnv) player(t *testing.T, token string, id uuid.UUID) response {
	t.Helper()
	return e.do(t, http.MethodGet, "/v1/players/"+id.String(), nil, bearer(token))
}

func (e *testEnv) relationOn(t *testing.T, token string, id uuid.UUID) string {
	t.Helper()
	res := e.player(t, token, id)
	if res.status != http.StatusOK {
		t.Fatalf("player: status = %d, body = %s", res.status, res.body)
	}
	var card PlayerCard
	res.decode(t, &card)
	return card.Relation
}

func TestFriends(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)

	asha, rafi, sadia := env.signInGuest(t), env.signInGuest(t), env.signInGuest(t)
	ashaToken, rafiToken, sadiaToken := asha.Tokens.AccessToken, rafi.Tokens.AccessToken, sadia.Tokens.AccessToken
	ashaID, rafiID, sadiaID := asha.Me.Id, rafi.Me.Id, sadia.Me.Id

	t.Run("a request waits for the answer", func(t *testing.T) {
		if got := env.relation(t, env.addFriend(t, ashaToken, AddFriendRequest{UserId: &rafiID})); got != "requested" {
			t.Fatalf("relation = %q, want requested", got)
		}
		// Asking twice changes nothing.
		if got := env.relation(t, env.addFriend(t, ashaToken, AddFriendRequest{UserId: &rafiID})); got != "requested" {
			t.Fatalf("relation after asking twice = %q, want requested", got)
		}
		mine, theirs := env.friends(t, ashaToken), env.friends(t, rafiToken)
		if len(mine.Friends) != 0 || len(mine.Requests) != 0 {
			t.Fatalf("asker: friends = %d, requests = %d, want none", len(mine.Friends), len(mine.Requests))
		}
		if len(theirs.Requests) != 1 || theirs.Requests[0].UserId != ashaID || theirs.Requests[0].Relation != "incoming" {
			t.Fatalf("asked: requests = %+v", theirs.Requests)
		}
		if got := env.relationOn(t, ashaToken, rafiID); got != "requested" {
			t.Fatalf("profile relation for the asker = %q", got)
		}
		if got := env.relationOn(t, rafiToken, ashaID); got != "incoming" {
			t.Fatalf("profile relation for the asked = %q", got)
		}
		if got := env.relationOn(t, ashaToken, ashaID); got != "self" {
			t.Fatalf("own profile relation = %q", got)
		}
	})

	t.Run("only the asked player can accept", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/friends/"+rafiID.String()+"/accept", nil, bearer(ashaToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "friend_request_not_found" {
			t.Fatalf("asker accepts: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPost, "/v1/friends/"+sadiaID.String()+"/accept", nil, bearer(ashaToken))
		if res.status != http.StatusNotFound {
			t.Fatalf("accept without a request: status = %d", res.status)
		}
		res = env.do(t, http.MethodPost, "/v1/friends/"+ashaID.String()+"/accept", nil, bearer(rafiToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("accept: status = %d, body = %s", res.status, res.body)
		}
		mine := env.friends(t, ashaToken)
		if len(mine.Friends) != 1 || mine.Friends[0].UserId != rafiID || mine.Friends[0].Relation != "friends" {
			t.Fatalf("friends = %+v", mine.Friends)
		}
		if len(env.friends(t, rafiToken).Requests) != 0 {
			t.Fatal("the request is still waiting")
		}
	})

	t.Run("a friend code makes friends at once", func(t *testing.T) {
		code := env.friends(t, sadiaToken).FriendCode
		if len(code) != 7 {
			t.Fatalf("friend code = %q, want 7 characters", code)
		}
		typed := "db-" + code[:4] + "-" + code[4:]
		if got := env.relation(t, env.addFriend(t, ashaToken, AddFriendRequest{Code: &typed})); got != "friends" {
			t.Fatalf("relation = %q, want friends", got)
		}
		if len(env.friends(t, sadiaToken).Friends) != 1 {
			t.Fatal("the owner of the code has no friend")
		}

		unknown := "ZZZZZZ2"
		res := env.addFriend(t, ashaToken, AddFriendRequest{Code: &unknown})
		if res.status != http.StatusNotFound || res.problemCode(t) != "player_not_found" {
			t.Fatalf("unknown code: status = %d, body = %s", res.status, res.body)
		}
		own := env.friends(t, ashaToken).FriendCode
		res = env.addFriend(t, ashaToken, AddFriendRequest{Code: &own})
		if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "cannot_add_self" {
			t.Fatalf("own code: status = %d, body = %s", res.status, res.body)
		}
		res = env.addFriend(t, ashaToken, AddFriendRequest{})
		if res.status != http.StatusUnprocessableEntity {
			t.Fatalf("empty request: status = %d", res.status)
		}
	})

	t.Run("two players who ask each other become friends", func(t *testing.T) {
		if got := env.relation(t, env.addFriend(t, rafiToken, AddFriendRequest{UserId: &sadiaID})); got != "requested" {
			t.Fatalf("first ask = %q", got)
		}
		if got := env.relation(t, env.addFriend(t, sadiaToken, AddFriendRequest{UserId: &rafiID})); got != "friends" {
			t.Fatalf("second ask = %q, want friends", got)
		}
	})

	t.Run("the friends board ranks the player and their friends", func(t *testing.T) {
		env.playRound(t, rafiToken, 1, 1, 0)
		env.playRound(t, ashaToken, 1, 1, 1)
		board := env.leaderboard(t, ashaToken, "friends")
		if len(board.Entries) != 3 {
			t.Fatalf("entries = %d, want the player and 2 friends", len(board.Entries))
		}
		if board.Entries[0].UserId != rafiID || board.Entries[1].UserId != ashaID {
			t.Fatalf("order = %v, %v", board.Entries[0].UserId, board.Entries[1].UserId)
		}
		if board.Me == nil || board.Me.Rank != 2 || board.XpToNextRank <= 0 {
			t.Fatalf("me = %+v, xp to next = %d", board.Me, board.XpToNextRank)
		}

		list := env.friends(t, ashaToken)
		if list.Friends[0].UserId != rafiID || list.Friends[0].WeekXp == 0 || !list.Friends[0].PlayedToday {
			t.Fatalf("busiest friend = %+v", list.Friends[0])
		}
		if list.Friends[0].StreakCurrent != 1 || list.Friends[1].PlayedToday {
			t.Fatalf("streak = %d, idle friend played today = %v", list.Friends[0].StreakCurrent, list.Friends[1].PlayedToday)
		}
	})

	t.Run("search finds players by username and shows the relation", func(t *testing.T) {
		name := rafi.Me.Username
		res := env.do(t, http.MethodGet, "/v1/players?q=@"+name[:len(name)-1], nil, bearer(ashaToken))
		if res.status != http.StatusOK {
			t.Fatalf("search: status = %d, body = %s", res.status, res.body)
		}
		var found PlayerSearch
		res.decode(t, &found)
		var hit *Friend
		for i := range found.Players {
			if found.Players[i].UserId == rafiID {
				hit = &found.Players[i]
			}
			if found.Players[i].UserId == ashaID {
				t.Fatal("the search found the player themselves")
			}
		}
		if hit == nil || hit.Relation != "friends" {
			t.Fatalf("hit = %+v", hit)
		}
		res = env.do(t, http.MethodGet, "/v1/players?q=a", nil, bearer(ashaToken))
		if res.status != http.StatusUnprocessableEntity && res.status != http.StatusBadRequest {
			t.Fatalf("short search: status = %d", res.status)
		}
		// A percent sign is text, not a wildcard.
		res = env.do(t, http.MethodGet, "/v1/players?q=%25%25", nil, bearer(ashaToken))
		res.decode(t, &found)
		if res.status != http.StatusOK || len(found.Players) != 0 {
			t.Fatalf("wildcard search: status = %d, players = %d", res.status, len(found.Players))
		}
	})

	t.Run("removing a friend unlinks both sides", func(t *testing.T) {
		res := env.do(t, http.MethodDelete, "/v1/friends/"+sadiaID.String(), nil, bearer(ashaToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("remove: status = %d", res.status)
		}
		for _, f := range env.friends(t, sadiaToken).Friends {
			if f.UserId == ashaID {
				t.Fatal("still friends on the other side")
			}
		}
		if got := env.relationOn(t, ashaToken, sadiaID); got != "none" {
			t.Fatalf("relation = %q, want none", got)
		}
	})

	t.Run("a block hides the players from each other", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/players/"+rafiID.String()+"/block", nil, bearer(ashaToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("block: status = %d, body = %s", res.status, res.body)
		}
		if len(env.friends(t, rafiToken).Friends) != 1 {
			t.Fatal("the block did not end the friendship")
		}
		if res := env.player(t, rafiToken, ashaID); res.status != http.StatusNotFound {
			t.Fatalf("blocked player sees the profile: status = %d", res.status)
		}
		if got := env.relationOn(t, ashaToken, rafiID); got != "blocked" {
			t.Fatalf("relation = %q, want blocked", got)
		}
		res = env.addFriend(t, rafiToken, AddFriendRequest{UserId: &ashaID})
		if res.status != http.StatusNotFound || res.problemCode(t) != "player_not_found" {
			t.Fatalf("blocked player adds: status = %d, body = %s", res.status, res.body)
		}
		code := env.friends(t, ashaToken).FriendCode
		if res := env.addFriend(t, rafiToken, AddFriendRequest{Code: &code}); res.status != http.StatusNotFound {
			t.Fatalf("blocked player adds by code: status = %d", res.status)
		}
		res = env.do(t, http.MethodGet, "/v1/players?q="+asha.Me.Username, nil, bearer(rafiToken))
		var found PlayerSearch
		res.decode(t, &found)
		if len(found.Players) != 0 {
			t.Fatalf("blocked player finds %d players", len(found.Players))
		}

		res = env.do(t, http.MethodDelete, "/v1/players/"+rafiID.String()+"/block", nil, bearer(ashaToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("unblock: status = %d", res.status)
		}
		if res := env.player(t, rafiToken, ashaID); res.status != http.StatusOK {
			t.Fatalf("after the unblock: status = %d", res.status)
		}
	})

	t.Run("a report is saved once while it is open", func(t *testing.T) {
		path := "/v1/players/" + rafiID.String() + "/reports"
		note := "rude name"
		for _, reason := range []string{"name", "harassment"} {
			res := env.do(t, http.MethodPost, path, PlayerReportRequest{Reason: reason, Note: &note}, bearer(ashaToken))
			if res.status != http.StatusNoContent {
				t.Fatalf("report: status = %d, body = %s", res.status, res.body)
			}
		}
		var count int
		var reason string
		err := env.db.QueryRow(context.Background(),
			`SELECT count(*), min(reason::text) FROM player_reports WHERE reported_id = $1`, rafiID).Scan(&count, &reason)
		if err != nil || count != 1 || reason != "harassment" {
			t.Fatalf("reports = %d, reason = %q, err = %v", count, reason, err)
		}
		res := env.do(t, http.MethodPost, path, PlayerReportRequest{Reason: "boring"}, bearer(ashaToken))
		if res.status != http.StatusUnprocessableEntity {
			t.Fatalf("unknown reason: status = %d", res.status)
		}
		res = env.do(t, http.MethodPost, "/v1/players/"+ashaID.String()+"/reports", PlayerReportRequest{Reason: "name"}, bearer(ashaToken))
		if res.status != http.StatusUnprocessableEntity {
			t.Fatalf("own report: status = %d", res.status)
		}
	})
}
