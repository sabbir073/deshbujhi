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
	// AdminOwnerEmail is the Google address of the person who runs the project. They are
	// added to the admin team as an owner when the team does not have them yet.
	AdminOwnerEmail string
	// AdminInsecureCookie lets the admin session cookie travel over plain HTTP.
	// Only for local development, where there is no HTTPS.
	AdminInsecureCookie bool
	// AdminDevLogin lets a team member sign in to the admin panel by e-mail alone,
	// without Google. Only for local development.
	AdminDevLogin bool
	// AnthropicAPIKey lets the AI draft tool of the admin panel ask Claude for question
	// drafts. Empty turns the tool off.
	AnthropicAPIKey string
	// AIDraftModel is the Claude model that writes the drafts. Empty means the default.
	AIDraftModel string
	// PushCredentialsFile is the service-account file of the Firebase project that delivers
	// pushes. Empty sends no pushes: they are saved and wait.
	PushCredentialsFile string
	// WeatherUserAgent names the app and its public website to the weather service, which
	// answers nobody without a name. Empty asks for no weather: the sky then shows only the time.
	WeatherUserAgent string
	// ErrorReportsDSN is the address of our error tracker for this API. Empty sends no reports.
	ErrorReportsDSN string
	// Environment names where this API runs, such as production, in the error reports.
	Environment string
}

func Load() (Config, error) {
	cfg := Config{
		HTTPAddr:       getenv("HTTP_ADDR", ":8080"),
		DatabaseURL:    os.Getenv("DATABASE_URL"),
		JWTSigningKey:  os.Getenv("JWT_SIGNING_KEY"),
		GoogleClientID: os.Getenv("GOOGLE_CLIENT_ID"),

		AdminOwnerEmail:     os.Getenv("ADMIN_OWNER_EMAIL"),
		AdminInsecureCookie: os.Getenv("ADMIN_INSECURE_COOKIE") == "true",
		AdminDevLogin:       os.Getenv("ADMIN_DEV_LOGIN") == "true",

		AnthropicAPIKey: os.Getenv("ANTHROPIC_API_KEY"),
		AIDraftModel:    os.Getenv("AI_DRAFT_MODEL"),

		PushCredentialsFile: os.Getenv("FIREBASE_CREDENTIALS_FILE"),

		WeatherUserAgent: os.Getenv("WEATHER_USER_AGENT"),

		ErrorReportsDSN: os.Getenv("SENTRY_DSN"),
		Environment:     getenv("ENVIRONMENT", "development"),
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
