package auth

import (
	"context"
	"crypto/rsa"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"math/big"
	"net/http"
	"strconv"
	"strings"
	"sync"
	"time"

	"github.com/golang-jwt/jwt/v5"
)

// GoogleKeysURL is where Google publishes the keys that sign its ID tokens.
const GoogleKeysURL = "https://www.googleapis.com/oauth2/v3/certs"

const (
	googleKeysDefaultTTL = time.Hour
	googleKeysTimeout    = 5 * time.Second
	// A token signed with a key we do not know triggers a reload, but not more
	// often than this, so bad tokens cannot make us hammer Google.
	googleKeysMinReload = time.Minute
	googleKeysMaxBytes  = 1 << 20
)

// ErrInvalidGoogleToken covers ID tokens that are malformed, expired, signed by
// someone else or issued for another app.
var ErrInvalidGoogleToken = errors.New("invalid google id token")

// GoogleAccount is what a verified ID token says about its owner.
type GoogleAccount struct {
	Subject string
	Email   string
	Name    string
}

// GoogleVerifier checks Google ID tokens against Google's published keys.
type GoogleVerifier struct {
	clientID string
	keysURL  string
	client   *http.Client
	now      func() time.Time

	mu        sync.Mutex
	keys      map[string]*rsa.PublicKey
	expiresAt time.Time
	loadedAt  time.Time
}

// NewGoogleVerifier accepts tokens issued for clientID, the OAuth "Web
// application" client the app asks Google to sign in for.
func NewGoogleVerifier(clientID, keysURL string, now func() time.Time) *GoogleVerifier {
	return &GoogleVerifier{
		clientID: clientID,
		keysURL:  keysURL,
		client:   &http.Client{Timeout: googleKeysTimeout},
		now:      now,
	}
}

type googleClaims struct {
	Email         string `json:"email"`
	EmailVerified bool   `json:"email_verified"`
	Name          string `json:"name"`
	jwt.RegisteredClaims
}

// Verify returns the account an ID token was issued to. Any problem with the
// token is ErrInvalidGoogleToken; other errors mean Google's keys could not be loaded.
func (v *GoogleVerifier) Verify(ctx context.Context, idToken string) (GoogleAccount, error) {
	var (
		claims  googleClaims
		keysErr error
	)
	_, err := jwt.ParseWithClaims(idToken, &claims,
		func(t *jwt.Token) (any, error) {
			kid, _ := t.Header["kid"].(string)
			key, err := v.key(ctx, kid)
			if err != nil {
				keysErr = err
				return nil, err
			}
			if key == nil {
				return nil, errors.New("unknown signing key")
			}
			return key, nil
		},
		jwt.WithValidMethods([]string{"RS256"}),
		jwt.WithAudience(v.clientID),
		jwt.WithExpirationRequired(),
		jwt.WithTimeFunc(v.now),
	)
	if keysErr != nil {
		return GoogleAccount{}, keysErr
	}
	if err != nil {
		return GoogleAccount{}, ErrInvalidGoogleToken
	}
	if claims.Issuer != "accounts.google.com" && claims.Issuer != "https://accounts.google.com" {
		return GoogleAccount{}, ErrInvalidGoogleToken
	}
	if claims.Subject == "" {
		return GoogleAccount{}, ErrInvalidGoogleToken
	}

	account := GoogleAccount{Subject: claims.Subject, Name: strings.TrimSpace(claims.Name)}
	if claims.EmailVerified {
		account.Email = claims.Email
	}
	return account, nil
}

// key returns the public key with the given id, or nil when Google has no such key.
func (v *GoogleVerifier) key(ctx context.Context, kid string) (*rsa.PublicKey, error) {
	v.mu.Lock()
	defer v.mu.Unlock()

	now := v.now()
	key, known := v.keys[kid]
	stale := now.After(v.expiresAt)
	mayReload := now.Sub(v.loadedAt) >= googleKeysMinReload
	if (known && !stale) || (!known && !stale && !mayReload) {
		return key, nil
	}

	keys, ttl, err := v.fetchKeys(ctx)
	if err != nil {
		if known {
			// Google rotates keys slowly, so an old copy beats refusing every sign-in.
			return key, nil
		}
		return nil, fmt.Errorf("load google keys: %w", err)
	}
	v.keys, v.expiresAt, v.loadedAt = keys, now.Add(ttl), now
	return v.keys[kid], nil
}

func (v *GoogleVerifier) fetchKeys(ctx context.Context) (map[string]*rsa.PublicKey, time.Duration, error) {
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, v.keysURL, nil)
	if err != nil {
		return nil, 0, err
	}
	resp, err := v.client.Do(req)
	if err != nil {
		return nil, 0, err
	}
	defer resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		return nil, 0, fmt.Errorf("unexpected status %d", resp.StatusCode)
	}

	var set struct {
		Keys []struct {
			Kid string `json:"kid"`
			Kty string `json:"kty"`
			N   string `json:"n"`
			E   string `json:"e"`
		} `json:"keys"`
	}
	if err := json.NewDecoder(http.MaxBytesReader(nil, resp.Body, googleKeysMaxBytes)).Decode(&set); err != nil {
		return nil, 0, err
	}

	keys := make(map[string]*rsa.PublicKey, len(set.Keys))
	for _, k := range set.Keys {
		if k.Kty != "RSA" {
			continue
		}
		n, err := base64.RawURLEncoding.DecodeString(k.N)
		if err != nil {
			return nil, 0, fmt.Errorf("key %s: %w", k.Kid, err)
		}
		e, err := base64.RawURLEncoding.DecodeString(k.E)
		if err != nil {
			return nil, 0, fmt.Errorf("key %s: %w", k.Kid, err)
		}
		keys[k.Kid] = &rsa.PublicKey{
			N: new(big.Int).SetBytes(n),
			E: int(new(big.Int).SetBytes(e).Int64()),
		}
	}
	if len(keys) == 0 {
		return nil, 0, errors.New("no usable keys")
	}
	return keys, cacheLifetime(resp.Header.Get("Cache-Control")), nil
}

// cacheLifetime reads max-age from a Cache-Control header.
func cacheLifetime(header string) time.Duration {
	for _, part := range strings.Split(header, ",") {
		value, ok := strings.CutPrefix(strings.TrimSpace(part), "max-age=")
		if !ok {
			continue
		}
		if seconds, err := strconv.Atoi(value); err == nil && seconds > 0 {
			return time.Duration(seconds) * time.Second
		}
	}
	return googleKeysDefaultTTL
}
