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
}

func Load() (Config, error) {
	cfg := Config{
		HTTPAddr:    getenv("HTTP_ADDR", ":8080"),
		DatabaseURL: os.Getenv("DATABASE_URL"),
	}
	if cfg.DatabaseURL == "" {
		return Config{}, errors.New("DATABASE_URL is required")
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
