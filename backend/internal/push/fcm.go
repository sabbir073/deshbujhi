// Package push delivers notifications to phones through Firebase Cloud Messaging,
// the one service Android offers for it.
package push

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/golang-jwt/jwt/v5"
)

const (
	messagingScope = "https://www.googleapis.com/auth/firebase.messaging"
	fcmHost        = "https://fcm.googleapis.com"
	// A pass is asked for anew this long before the old one runs out.
	tokenSlack = time.Minute
	// How long the signed request for a pass is good for. Google allows an hour at most.
	assertionLife = 10 * time.Minute
	// Phones are told at this many at a time.
	sendWorkers = 8
	httpTimeout = 15 * time.Second
	// The notification channel of the app that pushes arrive in.
	androidChannel = "messages"
	// A push the app draws itself waits this long for a phone that is off.
	dataLife = "86400s"
)

// serviceAccount is the part of a Firebase service-account file the sender needs.
type serviceAccount struct {
	ProjectID   string `json:"project_id"`
	PrivateKey  string `json:"private_key"`
	ClientEmail string `json:"client_email"`
	TokenURI    string `json:"token_uri"`
}

// FCM sends pushes with the service account of the Firebase project.
type FCM struct {
	account serviceAccount
	key     any
	client  *http.Client
	now     func() time.Time
	// host is where messages are sent; tests point it at their own server.
	host string
	// forget is told each address the push service calls dead, so it is not tried again.
	forget func(ctx context.Context, token string)

	mu      sync.Mutex
	pass    string
	expires time.Time
}

// NewFCM reads the service-account file. forget may be nil.
func NewFCM(credentialsFile string, now func() time.Time, forget func(ctx context.Context, token string)) (*FCM, error) {
	raw, err := os.ReadFile(credentialsFile)
	if err != nil {
		return nil, fmt.Errorf("read push credentials: %w", err)
	}
	return newFCM(raw, now, forget)
}

func newFCM(credentials []byte, now func() time.Time, forget func(ctx context.Context, token string)) (*FCM, error) {
	var account serviceAccount
	if err := json.Unmarshal(credentials, &account); err != nil {
		return nil, fmt.Errorf("parse push credentials: %w", err)
	}
	if account.ProjectID == "" || account.ClientEmail == "" || account.TokenURI == "" {
		return nil, errors.New("push credentials are not a service-account file")
	}
	key, err := jwt.ParseRSAPrivateKeyFromPEM([]byte(account.PrivateKey))
	if err != nil {
		return nil, fmt.Errorf("parse push key: %w", err)
	}
	if forget == nil {
		forget = func(context.Context, string) {}
	}
	return &FCM{account: account, key: key, client: &http.Client{Timeout: httpTimeout}, now: now, host: fcmHost, forget: forget}, nil
}

// accessToken returns the pass Google wants on every message, asking for a new one when needed.
func (f *FCM) accessToken(ctx context.Context) (string, error) {
	f.mu.Lock()
	defer f.mu.Unlock()
	now := f.now()
	if f.pass != "" && now.Before(f.expires.Add(-tokenSlack)) {
		return f.pass, nil
	}

	assertion, err := jwt.NewWithClaims(jwt.SigningMethodRS256, jwt.MapClaims{
		"iss":   f.account.ClientEmail,
		"scope": messagingScope,
		"aud":   f.account.TokenURI,
		"iat":   now.Unix(),
		"exp":   now.Add(assertionLife).Unix(),
	}).SignedString(f.key)
	if err != nil {
		return "", fmt.Errorf("sign push assertion: %w", err)
	}
	form := url.Values{"grant_type": {"urn:ietf:params:oauth:grant-type:jwt-bearer"}, "assertion": {assertion}}
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, f.account.TokenURI, strings.NewReader(form.Encode()))
	if err != nil {
		return "", err
	}
	req.Header.Set("Content-Type", "application/x-www-form-urlencoded")
	res, err := f.client.Do(req)
	if err != nil {
		return "", fmt.Errorf("ask for push pass: %w", err)
	}
	defer res.Body.Close()
	var answer struct {
		AccessToken string `json:"access_token"`
		ExpiresIn   int64  `json:"expires_in"`
	}
	body, _ := io.ReadAll(io.LimitReader(res.Body, 1<<16))
	if res.StatusCode != http.StatusOK || json.Unmarshal(body, &answer) != nil || answer.AccessToken == "" {
		return "", fmt.Errorf("ask for push pass: status %d", res.StatusCode)
	}
	f.pass = answer.AccessToken
	f.expires = now.Add(time.Duration(answer.ExpiresIn) * time.Second)
	return f.pass, nil
}

type fcmMessage struct {
	Message struct {
		Token        string            `json:"token"`
		Notification map[string]string `json:"notification,omitempty"`
		Data         map[string]string `json:"data"`
		Android      struct {
			Notification map[string]string `json:"notification,omitempty"`
			Priority     string            `json:"priority,omitempty"`
			TTL          string            `json:"ttl,omitempty"`
		} `json:"android"`
	} `json:"message"`
}

// Send delivers one push to the phones behind the tokens. opens names the screen a tap opens.
// A phone that cannot be reached does not fail the others; only when none could be reached
// is that an error.
func (f *FCM) Send(ctx context.Context, tokens []string, title, opens string) error {
	var message fcmMessage
	message.Message.Notification = map[string]string{"title": title}
	message.Message.Data = map[string]string{"opens": opens}
	message.Message.Android.Notification = map[string]string{"channel_id": androidChannel}
	return f.sendAll(ctx, tokens, message)
}

// SendData delivers a push the app draws itself. Its priority wakes a sleeping phone, so a
// friend request does not wait until the screen is on.
func (f *FCM) SendData(ctx context.Context, tokens []string, data map[string]string) error {
	var message fcmMessage
	message.Message.Data = data
	message.Message.Android.Priority = "high"
	message.Message.Android.TTL = dataLife
	return f.sendAll(ctx, tokens, message)
}

// sendAll sends the message to each of the phones.
func (f *FCM) sendAll(ctx context.Context, tokens []string, message fcmMessage) error {
	if len(tokens) == 0 {
		return nil
	}
	pass, err := f.accessToken(ctx)
	if err != nil {
		return err
	}

	var (
		wg       sync.WaitGroup
		mu       sync.Mutex
		failed   int
		lastErr  error
		queue    = make(chan string)
		endpoint = fmt.Sprintf("%s/v1/projects/%s/messages:send", f.host, f.account.ProjectID)
	)
	for range min(sendWorkers, len(tokens)) {
		wg.Add(1)
		go func() {
			defer wg.Done()
			for token := range queue {
				if err := f.sendOne(ctx, endpoint, pass, token, message); err != nil {
					mu.Lock()
					failed++
					lastErr = err
					mu.Unlock()
				}
			}
		}()
	}
	for _, token := range tokens {
		queue <- token
	}
	close(queue)
	wg.Wait()

	if failed == len(tokens) {
		return fmt.Errorf("no phone could be reached: %w", lastErr)
	}
	return nil
}

func (f *FCM) sendOne(ctx context.Context, endpoint, pass, token string, message fcmMessage) error {
	message.Message.Token = token
	body, err := json.Marshal(message)
	if err != nil {
		return err
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, endpoint, bytes.NewReader(body))
	if err != nil {
		return err
	}
	req.Header.Set("Authorization", "Bearer "+pass)
	req.Header.Set("Content-Type", "application/json")
	res, err := f.client.Do(req)
	if err != nil {
		return fmt.Errorf("send push: %w", err)
	}
	defer res.Body.Close()
	_, _ = io.Copy(io.Discard, io.LimitReader(res.Body, 1<<16))
	switch res.StatusCode {
	case http.StatusOK:
		return nil
	case http.StatusNotFound, http.StatusBadRequest:
		// The app was removed from that phone, or the address was never a real one.
		f.forget(ctx, token)
		return fmt.Errorf("send push: the phone is gone (status %d)", res.StatusCode)
	default:
		return fmt.Errorf("send push: status %d", res.StatusCode)
	}
}
