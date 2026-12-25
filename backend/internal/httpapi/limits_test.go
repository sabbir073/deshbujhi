package httpapi

import (
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/google/uuid"
)

func TestLimits(t *testing.T) {
	env := newTestEnv(t)
	token := env.signInGuest(t).Tokens.AccessToken
	other := env.signInGuest(t).Tokens.AccessToken

	add := func(token string) response {
		id := uuid.New()
		return env.do(t, http.MethodPost, "/v1/friends", AddFriendRequest{UserId: &id}, bearer(token))
	}

	t.Run("a player who asks too often is told to wait", func(t *testing.T) {
		for i := range socialPerPlayer {
			if res := add(token); res.status == http.StatusTooManyRequests {
				t.Fatalf("request %d was refused already", i+1)
			}
		}
		res := add(token)
		if res.status != http.StatusTooManyRequests || res.problemCode(t) != "too_many_requests" || res.header.Get("Retry-After") == "" {
			t.Fatalf("status = %d, headers = %v, body = %s", res.status, res.header, res.body)
		}
		if res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(token)); res.status != http.StatusOK {
			t.Errorf("other requests stop as well: status = %d", res.status)
		}
		if res := add(other); res.status == http.StatusTooManyRequests {
			t.Error("another player is held back too")
		}
		env.clock.Advance(limitWindow)
		if res := add(token); res.status == http.StatusTooManyRequests {
			t.Error("still refused after the wait")
		}
	})

	t.Run("one player cannot flood the server", func(t *testing.T) {
		env.clock.Advance(limitWindow)
		for range requestsPerPlayer {
			env.do(t, http.MethodGet, "/v1/me", nil, bearer(token))
		}
		if res := env.do(t, http.MethodGet, "/v1/me", nil, bearer(token)); res.status != http.StatusTooManyRequests {
			t.Fatalf("status = %d", res.status)
		}
	})

	t.Run("sign-ins are counted by the address, not by what the client claims", func(t *testing.T) {
		env.clock.Advance(limitWindow)
		from := func(claimed, real string) int {
			headers := map[string]string{"X-Forwarded-For": claimed + ", " + real, "True-Client-IP": claimed, "X-Real-IP": claimed}
			return env.do(t, http.MethodPost, "/v1/auth/guest", "{}", headers).status
		}
		for i := range signInsPerAddress {
			if status := from("198.51.100."+string(rune('0'+i%10)), "203.0.113.7"); status == http.StatusTooManyRequests {
				t.Fatalf("sign-in %d was refused already", i+1)
			}
		}
		if status := from("198.51.100.77", "203.0.113.7"); status != http.StatusTooManyRequests {
			t.Errorf("one more: status = %d", status)
		}
		if status := from("203.0.113.7", "203.0.113.8"); status == http.StatusTooManyRequests {
			t.Error("another address is held back too")
		}
	})
}

func TestLimiterForgets(t *testing.T) {
	var l limiter
	now := time.Now()
	for _, key := range []string{"a", "b", "c"} {
		l.take(key, 1, now)
	}
	if _, ok := l.take("a", 1, now); ok {
		t.Error("the second request went through")
	}
	if _, ok := l.take("a", 1, now.Add(limitWindow)); !ok || len(l.counts) != 1 {
		t.Errorf("ok = %v, %d counts are kept", ok, len(l.counts))
	}
}

func TestClientAddress(t *testing.T) {
	for _, c := range []struct{ name, peer, forwarded, want string }{
		{"straight from the internet, the header is ignored", "203.0.113.7:4000", "198.51.100.1", "203.0.113.7"},
		{"behind our web server", "172.18.0.5:4000", "203.0.113.7", "203.0.113.7"},
		{"behind two of our web servers", "172.18.0.5:4000", "203.0.113.7, 172.19.0.2", "203.0.113.7"},
		{"a forged address in front", "172.18.0.5:4000", "198.51.100.1, 203.0.113.7", "203.0.113.7"},
		{"nonsense in the header", "172.18.0.5:4000", "nobody", "172.18.0.5"},
		{"no header", "127.0.0.1:4000", "", "127.0.0.1"},
		{"IPv6 counts by network", "172.18.0.5:4000", "2001:db8:1:2:3:4:5:6", "2001:db8:1:2::/64"},
	} {
		r := httptest.NewRequest(http.MethodGet, "/", nil)
		r.RemoteAddr = c.peer
		if c.forwarded != "" {
			r.Header.Set("X-Forwarded-For", c.forwarded)
		}
		if got := clientAddress(r); got != c.want {
			t.Errorf("%s: got %s, want %s", c.name, got, c.want)
		}
	}
}
