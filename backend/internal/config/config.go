// Package config reads the API settings from environment variables.
package config

import (
	"errors"
	"fmt"
	"os"
	"strconv"
)

type Config struct {
	HTTPAddr         string
	DatabaseURL      string
	DatabaseMaxConns int32
	// JWTSigningKey is the base64-encoded 32-byte Ed25519 seed that signs access tokens.
	JWTSigningKey string
	// GoogleClientID is the OAuth "Web application" client ID that Google ID tokens
	// must be issued for. Empty turns Google sign-in off.
	GoogleClientID string
}

func Load() (Config, error) {
	cfg := Config{
		HTTPAddr:       getenv("HTTP_ADDR", ":8080"),
		DatabaseURL:    os.Getenv("DATABASE_URL"),
		JWTSigningKey:  os.Getenv("JWT_SIGNING_KEY"),
		GoogleClientID: os.Getenv("GOOGLE_CLIENT_ID"),
	}
	if cfg.DatabaseURL == "" {
		return Config{}, errors.New("DATABASE_URL is required")
	}
	if cfg.JWTSigningKey == "" {
		return Config{}, errors.New("JWT_SIGNING_KEY is required")
	}

	maxConns, err := strconv.ParseInt(getenv("DATABASE_MAX_CONNS", "20"), 10, 32)
	if err != nil || maxConns < 1 {
		return Config{}, fmt.Errorf("DATABASE_MAX_CONNS must be a positive number")
	}
	cfg.DatabaseMaxConns = int32(maxConns)

	return cfg, nil
}

func getenv(key, fallback string) string {
	if v, ok := os.LookupEnv(key); ok && v != "" {
		return v
	}
	return fallback
}
