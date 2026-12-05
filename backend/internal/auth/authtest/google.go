// Package authtest stands in for Google in tests: it signs ID tokens and serves the
// matching public key, like Google does.
package authtest

import (
	"crypto/rand"
	"crypto/rsa"
	"encoding/base64"
	"encoding/json"
	"math/big"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/golang-jwt/jwt/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/auth"
)

// ClientID is the OAuth client the fake tokens are issued for.
const ClientID = "test-client.apps.googleusercontent.com"

const keyID = "test-key"

type Google struct {
	key     *rsa.PrivateKey
	keysURL string
}

func NewGoogle(t *testing.T) *Google {
	t.Helper()
	key, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatalf("generate key: %v", err)
	}
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		_ = json.NewEncoder(w).Encode(map[string]any{"keys": []map[string]string{{
			"kid": keyID,
			"kty": "RSA",
			"n":   base64.RawURLEncoding.EncodeToString(key.N.Bytes()),
			"e":   base64.RawURLEncoding.EncodeToString(big.NewInt(int64(key.E)).Bytes()),
		}}})
	}))
	t.Cleanup(srv.Close)
	return &Google{key: key, keysURL: srv.URL}
}

// Verifier checks tokens against the fake Google's key.
func (g *Google) Verifier(now func() time.Time) *auth.GoogleVerifier {
	return auth.NewGoogleVerifier(ClientID, g.keysURL, now)
}

// IDToken signs a token for subject, whose e-mail is subject@example.com.
// change may alter the claims or the key used.
func (g *Google) IDToken(t *testing.T, now time.Time, subject string, change func(jwt.MapClaims, **rsa.PrivateKey)) string {
	t.Helper()
	claims := jwt.MapClaims{
		"iss":            "https://accounts.google.com",
		"aud":            ClientID,
		"sub":            subject,
		"email":          subject + "@example.com",
		"email_verified": true,
		"name":           "রহিম উদ্দিন",
		"iat":            now.Unix(),
		"exp":            now.Add(time.Hour).Unix(),
	}
	key := g.key
	if change != nil {
		change(claims, &key)
	}
	token := jwt.NewWithClaims(jwt.SigningMethodRS256, claims)
	token.Header["kid"] = keyID
	signed, err := token.SignedString(key)
	if err != nil {
		t.Fatalf("sign id token: %v", err)
	}
	return signed
}
