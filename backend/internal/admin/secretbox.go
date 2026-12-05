package admin

import (
	"crypto/aes"
	"crypto/cipher"
	"crypto/hkdf"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"errors"
	"fmt"
)

// The label that separates the key of this box from every other use of the server secret.
const secretBoxInfo = "deshbujhi admin secret box v1"

// SecretBox encrypts the authenticator secrets before they are stored, so a copy of
// the database alone does not let anyone make codes.
type SecretBox struct {
	aead cipher.AEAD
}

// NewSecretBox derives its key from the server's base64-encoded signing secret.
func NewSecretBox(serverSecretBase64 string) (*SecretBox, error) {
	secret, err := base64.StdEncoding.DecodeString(serverSecretBase64)
	if err != nil || len(secret) < 32 {
		return nil, errors.New("server secret must be at least 32 bytes, base64 encoded")
	}
	key, err := hkdf.Key(sha256.New, secret, nil, secretBoxInfo, 32)
	if err != nil {
		return nil, fmt.Errorf("derive key: %w", err)
	}
	block, err := aes.NewCipher(key)
	if err != nil {
		return nil, fmt.Errorf("make cipher: %w", err)
	}
	aead, err := cipher.NewGCM(block)
	if err != nil {
		return nil, fmt.Errorf("make cipher: %w", err)
	}
	return &SecretBox{aead: aead}, nil
}

// Seal encrypts plain. The result starts with the random nonce.
func (b *SecretBox) Seal(plain []byte) ([]byte, error) {
	nonce := make([]byte, b.aead.NonceSize())
	if _, err := rand.Read(nonce); err != nil {
		return nil, fmt.Errorf("make nonce: %w", err)
	}
	return b.aead.Seal(nonce, nonce, plain, nil), nil
}

// Open decrypts what Seal made.
func (b *SecretBox) Open(sealed []byte) ([]byte, error) {
	size := b.aead.NonceSize()
	if len(sealed) < size {
		return nil, errors.New("sealed value is too short")
	}
	plain, err := b.aead.Open(nil, sealed[:size], sealed[size:], nil)
	if err != nil {
		return nil, errors.New("sealed value cannot be opened")
	}
	return plain, nil
}
