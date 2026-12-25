package httpapi

import (
	"net"
	"net/http"
	"net/netip"
	"strconv"
	"strings"
	"sync"
	"time"

	"github.com/go-chi/chi/v5"
)

// limitWindow is the time a limit counts over.
const limitWindow = time.Minute

// The limits stop scripts, not people: a fast player stays far below them.
const (
	// requestsPerPlayer covers everything one signed-in player asks for.
	requestsPerPlayer = 300
	// startsPerPlayer covers opening a round, a quiz, a duel or a practice.
	startsPerPlayer = 30
	// socialPerPlayer covers what reaches other players or their reviewers.
	socialPerPlayer = 30
	// skyPerPlayer is far above the app, which asks once in a while and four times a minute at
	// most. It keeps one player from filling the list of weather areas.
	skyPerPlayer = 20
	// signInsPerAddress is high because a mobile network or a school puts many phones behind
	// one address.
	signInsPerAddress = 120
	// refreshesPerAddress is higher still: every phone renews its pass four times an hour.
	refreshesPerAddress = 600
)

type limitRule struct {
	name string
	max  int
}

// playerLimits are the routes with a limit of their own besides requestsPerPlayer.
var playerLimits = map[string]limitRule{
	"POST /v1/levels/{number}/rounds/{round}/attempts": {"start", startsPerPlayer},
	"POST /v1/levels/{number}/reset":                   {"start", startsPerPlayer},
	"POST /v1/practice/mistakes":                       {"start", startsPerPlayer},
	"POST /v1/event/attempt":                           {"start", startsPerPlayer},
	"GET /v1/sky":                                      {"sky", skyPerPlayer},
	"POST /v1/duels":                                   {"social", socialPerPlayer},
	"POST /v1/duels/{code}/accept":                     {"social", socialPerPlayer},
	"POST /v1/duels/{code}/decline":                    {"social", socialPerPlayer},
	"POST /v1/friends":                                 {"social", socialPerPlayer},
	"POST /v1/friends/{userId}/accept":                 {"social", socialPerPlayer},
	"PATCH /v1/classes/{classId}":                      {"social", socialPerPlayer},
	"POST /v1/classes/{classId}/assignments":           {"social", socialPerPlayer},
	"POST /v1/players/{userId}/reports":                {"social", socialPerPlayer},
	"POST /v1/questions/{questionId}/reports":          {"social", socialPerPlayer},
	"POST /v1/shares":                                  {"social", socialPerPlayer},
	"POST /v1/classes":                                 {"social", socialPerPlayer},
	"POST /v1/classes/join":                            {"social", socialPerPlayer},
}

// addressLimits are the routes that write without a signed-in player.
var addressLimits = map[string]limitRule{
	"POST /v1/auth/guest":        {"sign_in", signInsPerAddress},
	"POST /v1/auth/google":       {"sign_in", signInsPerAddress},
	"POST /v1/account-deletions": {"sign_in", signInsPerAddress},
	"POST /v1/auth/refresh":      {"refresh", refreshesPerAddress},
	"POST /v1/auth/logout":       {"refresh", refreshesPerAddress},
}

// limiter counts requests in this process. The API runs as one container; with more of them
// each would count for itself.
type limiter struct {
	mu     sync.Mutex
	since  time.Time
	counts map[string]int
}

// take counts one request and tells how long to wait when there were too many.
func (l *limiter) take(key string, most int, now time.Time) (wait time.Duration, ok bool) {
	l.mu.Lock()
	defer l.mu.Unlock()
	// All counts start anew together, so nothing is kept for longer than a window.
	if passed := now.Sub(l.since); l.counts == nil || passed >= limitWindow || passed < 0 {
		l.since, l.counts = now, make(map[string]int)
	}
	if l.counts[key] >= most {
		return l.since.Add(limitWindow).Sub(now), false
	}
	l.counts[key]++
	return 0, true
}

// limit refuses a player or an address that asks far too often. It runs after authenticate.
func (s *Server) limit(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		route := r.Method + " " + chi.RouteContext(r.Context()).RoutePattern()
		now := s.game.Now()

		if rule, limited := addressLimits[route]; limited {
			if wait, ok := s.limits.take(rule.name+" "+clientAddress(r), rule.max, now); !ok {
				tooManyRequests(w, wait)
				return
			}
		}
		if identity := optionalIdentity(r.Context()); identity != nil {
			player := identity.UserID.String()
			wait, ok := s.limits.take("all "+player, requestsPerPlayer, now)
			if rule, limited := playerLimits[route]; ok && limited {
				wait, ok = s.limits.take(rule.name+" "+player, rule.max, now)
			}
			if !ok {
				tooManyRequests(w, wait)
				return
			}
		}
		next.ServeHTTP(w, r)
	})
}

func tooManyRequests(w http.ResponseWriter, wait time.Duration) {
	w.Header().Set("Retry-After", strconv.Itoa(int(wait/time.Second)+1))
	writeProblem(w, http.StatusTooManyRequests, "too_many_requests", "")
}

// clientAddress is the address a request came from. Only our own web servers, which sit on a
// private network, are believed about whom they pass on, and each adds the address it saw at
// the end of X-Forwarded-For. So the last public address is the real one, whatever the client
// wrote before it.
func clientAddress(r *http.Request) string {
	host, _, err := net.SplitHostPort(r.RemoteAddr)
	if err != nil {
		host = r.RemoteAddr
	}
	peer, err := netip.ParseAddr(host)
	if err != nil {
		return host
	}
	client := peer.Unmap()
	if isOurs(client) {
		hops := strings.Split(strings.Join(r.Header.Values("X-Forwarded-For"), ","), ",")
		for i := len(hops) - 1; i >= 0 && isOurs(client); i-- {
			hop, err := netip.ParseAddr(strings.TrimSpace(hops[i]))
			if err != nil {
				break
			}
			client = hop.Unmap()
		}
	}
	if client.Is6() {
		// One home or phone holds a whole /64 of IPv6 addresses.
		if prefix, err := client.WithZone("").Prefix(64); err == nil {
			return prefix.String()
		}
	}
	return client.String()
}

func isOurs(address netip.Addr) bool {
	return address.IsPrivate() || address.IsLoopback()
}
