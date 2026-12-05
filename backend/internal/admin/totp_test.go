package admin

import (
	"bytes"
	"encoding/base64"
	"testing"
	"time"
)

// The test vectors of RFC 6238 for HMAC-SHA1, cut to six digits.
func TestTOTPCodeMatchesRFC6238(t *testing.T) {
	secret := []byte("12345678901234567890")
	cases := map[int64]string{
		59:         "287082",
		1111111109: "081804",
		1234567890: "005924",
		2000000000: "279037",
	}
	for unix, want := range cases {
		if got := TOTPCode(secret, TOTPStep(time.Unix(unix, 0))); got != want {
			t.Errorf("code at %d = %s, want %s", unix, got, want)
		}
	}
}

func TestCheckTOTP(t *testing.T) {
	secret := []byte("12345678901234567890")
	now := time.Unix(1234567890, 0)
	step := TOTPStep(now)

	if got, ok := CheckTOTP(secret, TOTPCode(secret, step), now, 0); !ok || got != step {
		t.Fatalf("current code refused")
	}
	if _, ok := CheckTOTP(secret, TOTPCode(secret, step-1), now, 0); !ok {
		t.Fatalf("code of the step before refused")
	}
	if _, ok := CheckTOTP(secret, TOTPCode(secret, step-2), now, 0); ok {
		t.Fatalf("old code accepted")
	}
	if _, ok := CheckTOTP(secret, TOTPCode(secret, step), now, step); ok {
		t.Fatalf("code accepted twice")
	}
	if _, ok := CheckTOTP(secret, "12345", now, 0); ok {
		t.Fatalf("short code accepted")
	}
}

func TestSecretBoxRoundTrip(t *testing.T) {
	box, err := NewSecretBox(base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{7}, 32)))
	if err != nil {
		t.Fatal(err)
	}
	sealed, err := box.Seal([]byte("secret"))
	if err != nil {
		t.Fatal(err)
	}
	if bytes.Contains(sealed, []byte("secret")) {
		t.Fatalf("sealed value shows the secret")
	}
	plain, err := box.Open(sealed)
	if err != nil || string(plain) != "secret" {
		t.Fatalf("open = %q, %v", plain, err)
	}
	sealed[len(sealed)-1] ^= 1
	if _, err := box.Open(sealed); err == nil {
		t.Fatalf("changed value opened")
	}
}
