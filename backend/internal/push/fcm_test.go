package push

import (
	"context"
	"crypto/rand"
	"crypto/rsa"
	"crypto/x509"
	"encoding/json"
	"encoding/pem"
	"net/http"
	"net/http/httptest"
	"sync"
	"testing"
	"time"

	"github.com/golang-jwt/jwt/v5"
)

// fakeGoogle stands in for the token service and the push service of Google.
type fakeGoogle struct {
	t      *testing.T
	server *httptest.Server
	key    *rsa.PrivateKey

	mu       sync.Mutex
	passes   int
	messages []fcmMessage
	// dead holds the addresses the push service does not know.
	dead map[string]bool
}

func newFakeGoogle(t *testing.T) *fakeGoogle {
	t.Helper()
	key, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatalf("make key: %v", err)
	}
	g := &fakeGoogle{t: t, key: key, dead: map[string]bool{}}
	mux := http.NewServeMux()
	mux.HandleFunc("POST /token", g.token)
	mux.HandleFunc("POST /v1/projects/demo/messages:send", g.send)
	g.server = httptest.NewServer(mux)
	t.Cleanup(g.server.Close)
	return g
}

func (g *fakeGoogle) token(w http.ResponseWriter, r *http.Request) {
	claims := jwt.MapClaims{}
	_, err := jwt.ParseWithClaims(r.FormValue("assertion"), claims, func(*jwt.Token) (any, error) { return &g.key.PublicKey, nil },
		jwt.WithValidMethods([]string{"RS256"}), jwt.WithoutClaimsValidation())
	if err != nil || claims["scope"] != messagingScope || claims["iss"] != "sender@demo.test" {
		w.WriteHeader(http.StatusBadRequest)
		return
	}
	g.mu.Lock()
	g.passes++
	g.mu.Unlock()
	_ = json.NewEncoder(w).Encode(map[string]any{"access_token": "pass-1", "expires_in": 3600})
}

func (g *fakeGoogle) send(w http.ResponseWriter, r *http.Request) {
	if r.Header.Get("Authorization") != "Bearer pass-1" {
		w.WriteHeader(http.StatusUnauthorized)
		return
	}
	var message fcmMessage
	if err := json.NewDecoder(r.Body).Decode(&message); err != nil {
		w.WriteHeader(http.StatusBadRequest)
		return
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	if g.dead[message.Message.Token] {
		w.WriteHeader(http.StatusNotFound)
		return
	}
	g.messages = append(g.messages, message)
	_, _ = w.Write([]byte(`{"name":"projects/demo/messages/1"}`))
}

// sender builds an FCM that talks to the fake and remembers the addresses it is told to forget.
func (g *fakeGoogle) sender(now func() time.Time, forgotten *[]string) *FCM {
	g.t.Helper()
	keyPEM := pem.EncodeToMemory(&pem.Block{Type: "RSA PRIVATE KEY", Bytes: x509.MarshalPKCS1PrivateKey(g.key)})
	credentials, _ := json.Marshal(serviceAccount{ProjectID: "demo", PrivateKey: string(keyPEM), ClientEmail: "sender@demo.test", TokenURI: g.server.URL + "/token"})
	var mu sync.Mutex
	fcm, err := newFCM(credentials, now, func(_ context.Context, token string) {
		mu.Lock()
		defer mu.Unlock()
		*forgotten = append(*forgotten, token)
	})
	if err != nil {
		g.t.Fatalf("new sender: %v", err)
	}
	fcm.host = g.server.URL
	return fcm
}

func TestFCMSend(t *testing.T) {
	google := newFakeGoogle(t)
	now := time.Now()
	var forgotten []string
	fcm := google.sender(func() time.Time { return now }, &forgotten)
	ctx := context.Background()

	if err := fcm.Send(ctx, []string{"phone-a", "phone-b"}, "আজকের চ্যালেঞ্জ", "daily"); err != nil {
		t.Fatalf("send: %v", err)
	}
	if len(google.messages) != 2 {
		t.Fatalf("messages = %d", len(google.messages))
	}
	message := google.messages[0].Message
	if message.Notification["title"] != "আজকের চ্যালেঞ্জ" || message.Data["opens"] != "daily" || message.Android.Notification["channel_id"] != androidChannel {
		t.Fatalf("message = %+v", message)
	}

	t.Run("a push the app draws itself carries data only", func(t *testing.T) {
		before := len(google.messages)
		if err := fcm.SendData(ctx, []string{"phone-a"}, map[string]string{"kind": "friend_request"}); err != nil {
			t.Fatalf("send: %v", err)
		}
		got := google.messages[before].Message
		if got.Notification != nil || got.Android.Notification != nil || got.Data["kind"] != "friend_request" ||
			got.Android.Priority != "high" || got.Android.TTL != "86400s" {
			t.Fatalf("message = %+v", got)
		}
		if first := google.messages[0].Message; first.Android.Priority != "" || first.Android.TTL != "" {
			t.Fatalf("a push of the team changed its form: %+v", first)
		}
	})

	t.Run("the pass is used again until it is about to run out", func(t *testing.T) {
		if err := fcm.Send(ctx, []string{"phone-a"}, "x", "home"); err != nil {
			t.Fatalf("send: %v", err)
		}
		if google.passes != 1 {
			t.Fatalf("passes = %d, want 1", google.passes)
		}
		now = now.Add(time.Hour)
		if err := fcm.Send(ctx, []string{"phone-a"}, "x", "home"); err != nil {
			t.Fatalf("send: %v", err)
		}
		if google.passes != 2 {
			t.Fatalf("passes = %d, want 2", google.passes)
		}
	})

	t.Run("a dead phone is forgotten and does not fail the others", func(t *testing.T) {
		google.dead["phone-gone"] = true
		if err := fcm.Send(ctx, []string{"phone-a", "phone-gone"}, "x", "home"); err != nil {
			t.Fatalf("send: %v", err)
		}
		if len(forgotten) != 1 || forgotten[0] != "phone-gone" {
			t.Fatalf("forgotten = %v", forgotten)
		}
	})

	t.Run("it is an error when no phone could be reached", func(t *testing.T) {
		if err := fcm.Send(ctx, []string{"phone-gone"}, "x", "home"); err == nil {
			t.Fatal("want an error")
		}
	})

	t.Run("no phones is no work", func(t *testing.T) {
		if err := fcm.Send(ctx, nil, "x", "home"); err != nil {
			t.Fatalf("send: %v", err)
		}
	})
}

func TestNewFCMRefusesOtherFiles(t *testing.T) {
	if _, err := newFCM([]byte(`{"type":"authorized_user"}`), time.Now, nil); err == nil {
		t.Fatal("want an error")
	}
}
