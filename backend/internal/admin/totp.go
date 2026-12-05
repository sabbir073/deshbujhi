// Package admin holds the security pieces of the admin panel: authenticator codes,
// the box that keeps their secrets, and session tokens.
package admin

import (
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha1" //nolint:gosec // RFC 6238 authenticator apps use HMAC-SHA1.
	"crypto/subtle"
	"encoding/base32"
	"encoding/binary"
	"fmt"
	"net/url"
	"time"
)

const (
	totpSecretBytes = 20
	totpPeriod      = 30 * time.Second
	totpDigits      = 6
	// A code of the step before or after the current one is accepted, for clocks that drift.
	totpWindow = 1

	totpIssuer = "Desh Bujhi Admin"
)

var totpEncoding = base32.StdEncoding.WithPadding(base32.NoPadding)

// NewTOTPSecret makes the random secret an authenticator app and the server share.
func NewTOTPSecret() ([]byte, error) {
	secret := make([]byte, totpSecretBytes)
	if _, err := rand.Read(secret); err != nil {
		return nil, fmt.Errorf("make totp secret: %w", err)
	}
	return secret, nil
}

// TOTPSecretText is the secret as a person types it into an authenticator app.
func TOTPSecretText(secret []byte) string {
	return totpEncoding.EncodeToString(secret)
}

// TOTPURI is the link an authenticator app reads from a QR code.
func TOTPURI(secret []byte, email string) string {
	query := url.Values{
		"secret": {TOTPSecretText(secret)},
		"issuer": {totpIssuer},
	}
	label := url.PathEscape(totpIssuer + ":" + email)
	return "otpauth://totp/" + label + "?" + query.Encode()
}

// TOTPStep is the number of the 30-second step an instant falls in.
func TOTPStep(t time.Time) int64 {
	return t.Unix() / int64(totpPeriod/time.Second)
}

// TOTPCode is the six-digit code of a time step (RFC 6238 with HMAC-SHA1).
func TOTPCode(secret []byte, step int64) string {
	var counter [8]byte
	binary.BigEndian.PutUint64(counter[:], uint64(step))
	mac := hmac.New(sha1.New, secret)
	mac.Write(counter[:])
	sum := mac.Sum(nil)

	offset := sum[len(sum)-1] & 0x0f
	value := binary.BigEndian.Uint32(sum[offset:offset+4]) & 0x7fffffff
	return fmt.Sprintf("%0*d", totpDigits, value%1_000_000)
}

// CheckTOTP reports the time step a code belongs to. A code is refused when it is
// wrong, or when its step is not later than lastStep, so no code works twice.
func CheckTOTP(secret []byte, code string, now time.Time, lastStep int64) (step int64, ok bool) {
	if len(code) != totpDigits {
		return 0, false
	}
	current := TOTPStep(now)
	for candidate := current - totpWindow; candidate <= current+totpWindow; candidate++ {
		if candidate <= lastStep {
			continue
		}
		if subtle.ConstantTimeCompare([]byte(TOTPCode(secret, candidate)), []byte(code)) == 1 {
			return candidate, true
		}
	}
	return 0, false
}
