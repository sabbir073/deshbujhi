// Package auth issues and checks player tokens and runs the sign-in flows.
package auth

import (
	"crypto/ed25519"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"errors"
	"fmt"
	"time"

	"github.com/golang-jwt/jwt/v5"
	"github.com/google/uuid"
)

const (
	AccessTokenTTL  = 15 * time.Minute
	RefreshTokenTTL = 90 * 24 * time.Hour

	issuer            = "deshbujhi"
	refreshTokenBytes = 32
)

// ErrInvalidAccessToken covers every reason an access token is refused.
var ErrInvalidAccessToken = errors.New("invalid access token")

// Identity is what a valid access token says about its bearer.
type Identity struct {
	UserID  uuid.UUID
	IsGuest bool
}

type accessClaims struct {
	Guest bool `json:"guest"`
	jwt.RegisteredClaims
}

// TokenIssuer signs and verifies short-lived access tokens (JWT, EdDSA).
type TokenIssuer struct {
	key    ed25519.PrivateKey
	parser *jwt.Parser
	now    func() time.Time
}

// NewTokenIssuer takes the base64-encoded 32-byte Ed25519 seed from configuration.
func NewTokenIssuer(seedBase64 string, now func() time.Time) (*TokenIssuer, error) {
	seed, err := base64.StdEncoding.DecodeString(seedBase64)
	if err != nil || len(seed) != ed25519.SeedSize {
		return nil, fmt.Errorf("signing key must be %d bytes, base64 encoded", ed25519.SeedSize)
	}
	return &TokenIssuer{
		key: ed25519.NewKeyFromSeed(seed),
		parser: jwt.NewParser(
			jwt.WithValidMethods([]string{jwt.SigningMethodEdDSA.Alg()}),
			jwt.WithIssuer(issuer),
			jwt.WithExpirationRequired(),
			jwt.WithTimeFunc(now),
		),
		now: now,
	}, nil
}

// IssueAccess returns a signed access token and its expiry time.
func (t *TokenIssuer) IssueAccess(id Identity) (string, time.Time, error) {
	now := t.now()
	expires := now.Add(AccessTokenTTL)
	claims := accessClaims{
		Guest: id.IsGuest,
		RegisteredClaims: jwt.RegisteredClaims{
			Issuer:    issuer,
			Subject:   id.UserID.String(),
			IssuedAt:  jwt.NewNumericDate(now),
			ExpiresAt: jwt.NewNumericDate(expires),
		},
	}
	signed, err := jwt.NewWithClaims(jwt.SigningMethodEdDSA, claims).SignedString(t.key)
	if err != nil {
		return "", time.Time{}, fmt.Errorf("sign access token: %w", err)
	}
	return signed, expires, nil
}

// VerifyAccess checks signature, issuer and expiry.
func (t *TokenIssuer) VerifyAccess(token string) (Identity, error) {
	var claims accessClaims
	_, err := t.parser.ParseWithClaims(token, &claims, func(*jwt.Token) (any, error) {
		return t.key.Public(), nil
	})
	if err != nil {
		return Identity{}, ErrInvalidAccessToken
	}
	userID, err := uuid.Parse(claims.Subject)
	if err != nil {
		return Identity{}, ErrInvalidAccessToken
	}
	return Identity{UserID: userID, IsGuest: claims.Guest}, nil
}

// newRefreshToken returns a random opaque token and the hash that is stored for it.
func newRefreshToken() (token string, hash []byte, err error) {
	raw := make([]byte, refreshTokenBytes)
	if _, err := rand.Read(raw); err != nil {
		return "", nil, fmt.Errorf("generate refresh token: %w", err)
	}
	token = base64.RawURLEncoding.EncodeToString(raw)
	return token, hashRefreshToken(token), nil
}

func hashRefreshToken(token string) []byte {
	sum := sha256.Sum256([]byte(token))
	return sum[:]
}
