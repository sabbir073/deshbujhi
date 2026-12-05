package admin

import (
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"fmt"
	"time"
)

const (
	// SessionIdle is how long a session lasts without being used.
	SessionIdle = 12 * time.Hour
	// SessionLife is how long a session lasts at most, however much it is used.
	SessionLife = 7 * 24 * time.Hour

	// MaxWrongCodes wrong authenticator codes in a row lock a member out for CodeLock.
	MaxWrongCodes = 5
	CodeLock      = 15 * time.Minute

	sessionTokenBytes = 32
)

// NewSessionToken makes the random value of a session cookie and the hash that is stored for it.
func NewSessionToken() (token string, hash []byte, err error) {
	raw := make([]byte, sessionTokenBytes)
	if _, err := rand.Read(raw); err != nil {
		return "", nil, fmt.Errorf("make session token: %w", err)
	}
	token = base64.RawURLEncoding.EncodeToString(raw)
	return token, HashSessionToken(token), nil
}

// HashSessionToken is what the database keeps of a session cookie.
func HashSessionToken(token string) []byte {
	sum := sha256.Sum256([]byte(token))
	return sum[:]
}
