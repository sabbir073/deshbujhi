// Command api runs the Desh Bujhi HTTP API.
package main

import (
	"context"
	"errors"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/sabbir073/deshbujhi/backend/internal/admin"
	"github.com/sabbir073/deshbujhi/backend/internal/adminapi"
	"github.com/sabbir073/deshbujhi/backend/internal/aidraft"
	"github.com/sabbir073/deshbujhi/backend/internal/auth"
	"github.com/sabbir073/deshbujhi/backend/internal/config"
	"github.com/sabbir073/deshbujhi/backend/internal/database"
	"github.com/sabbir073/deshbujhi/backend/internal/errreport"
	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpapi"
	"github.com/sabbir073/deshbujhi/backend/internal/push"
	"github.com/sabbir073/deshbujhi/backend/internal/weather"
)

const autoSubmitInterval = 5 * time.Second

// How often accounts whose week of grace has run out are looked for.
const purgeInterval = time.Hour

// The monthly tables of the analytics events are made and dropped at this pace.
const usageTablesInterval = 6 * time.Hour

// How often the pushes that are due are looked for.
const pushInterval = 30 * time.Second

// A push about another player leaves within seconds: a friend may be waiting for the answer.
const personalPushInterval = 2 * time.Second

// How often duels whose time ran out and class reminders are looked for.
const notificationsInterval = 5 * time.Second

// One district is asked about at a time, so all 64 take about 20 minutes.
const weatherInterval = 20 * time.Second

// Players abroad wait for the weather of a new area, so those are asked about faster.
const weatherAreaInterval = time.Second

// How often admin sessions that ended are cleared away.
const adminSweepInterval = time.Hour

func main() {
	// The runtime image has no shell or curl, so the container health check calls the binary itself.
	if len(os.Args) > 1 && os.Args[1] == "healthcheck" {
		os.Exit(healthcheck())
	}

	cfg, err := config.Load()
	if err != nil {
		slog.New(slog.NewJSONHandler(os.Stdout, nil)).Error("api stopped", "err", err)
		os.Exit(1)
	}

	// Every error the API logs also goes to the error tracker, when one is set.
	var handler slog.Handler = slog.NewJSONHandler(os.Stdout, nil)
	flushReports := func() {}
	if cfg.ErrorReportsDSN != "" {
		flush, err := errreport.Start(cfg.ErrorReportsDSN, cfg.Environment)
		if err != nil {
			slog.New(handler).Error("api stopped", "err", err)
			os.Exit(1)
		}
		flushReports = flush
		handler = errreport.Wrap(handler)
	}
	logger := slog.New(handler)
	slog.SetDefault(logger)
	if cfg.ErrorReportsDSN == "" {
		logger.Warn("SENTRY_DSN is not set, errors are only logged")
	}

	err = run(logger, cfg)
	if err != nil {
		logger.Error("api stopped", "err", err)
	}
	flushReports()
	if err != nil {
		os.Exit(1)
	}
}

func run(logger *slog.Logger, cfg config.Config) error {

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	db, err := database.Open(ctx, cfg.DatabaseURL, cfg.DatabaseMaxConns)
	if err != nil {
		return err
	}
	defer db.Close()

	if err := database.Migrate(ctx, db); err != nil {
		return err
	}

	issuer, err := auth.NewTokenIssuer(cfg.JWTSigningKey, time.Now)
	if err != nil {
		return err
	}
	var google *auth.GoogleVerifier
	if cfg.GoogleClientID != "" {
		google = auth.NewGoogleVerifier(cfg.GoogleClientID, auth.GoogleKeysURL, time.Now)
	} else {
		logger.Warn("GOOGLE_CLIENT_ID is not set, Google sign-in is off")
	}
	authService := auth.NewService(db, issuer, google, time.Now)
	gameService := game.NewService(db, logger, time.Now)

	secretBox, err := admin.NewSecretBox(cfg.JWTSigningKey)
	if err != nil {
		return err
	}
	adminOptions := adminapi.Options{SecureCookie: !cfg.AdminInsecureCookie, DevLogin: cfg.AdminDevLogin}
	if cfg.AnthropicAPIKey != "" {
		adminOptions.Drafter = aidraft.NewClaude(cfg.AnthropicAPIKey, cfg.AIDraftModel)
	} else {
		logger.Warn("ANTHROPIC_API_KEY is not set, the AI draft tool of the admin panel is off")
	}
	var delivery *push.Delivery
	if cfg.PushCredentialsFile != "" {
		fcm, err := push.NewFCM(cfg.PushCredentialsFile, time.Now, push.Forget(db, logger))
		if err != nil {
			return err
		}
		adminOptions.Push = fcm
		delivery = push.NewDelivery(db, fcm, logger, time.Now)
	} else {
		logger.Warn("FIREBASE_CREDENTIALS_FILE is not set, pushes are saved but not sent")
	}
	adminServer := adminapi.New(logger, db, google, secretBox, time.Now, adminOptions)
	if cfg.AdminOwnerEmail != "" {
		if err := adminapi.EnsureOwner(ctx, db, cfg.AdminOwnerEmail, time.Now()); err != nil {
			return err
		}
	}
	if cfg.AdminDevLogin {
		logger.Warn("ADMIN_DEV_LOGIN is on: the admin panel can be entered without Google")
	}

	// Rounds whose time ran out while the app was closed are marked here.
	go gameService.RunAutoSubmit(ctx, autoSubmitInterval)
	// Accounts deleted more than a week ago are removed for good here.
	go authService.RunPurge(ctx, purgeInterval, logger)
	go gameService.RunUsageTables(ctx, usageTablesInterval)
	go gameService.RunNotifications(ctx, notificationsInterval)
	if delivery != nil {
		// One-off pushes written in the admin panel leave here when their time has come.
		go delivery.Run(ctx, pushInterval)
		go delivery.RunPersonal(ctx, personalPushInterval)
	}
	if cfg.WeatherUserAgent != "" {
		source := weather.NewMETNorway(cfg.WeatherUserAgent)
		updater := weather.NewUpdater(db, source, logger, time.Now)
		go updater.Run(ctx, weatherInterval)
		go updater.RunAreas(ctx, weatherAreaInterval)
	} else {
		logger.Warn("WEATHER_USER_AGENT is not set, the living sky has no weather")
	}
	go adminServer.RunSessionSweep(ctx, adminSweepInterval)

	srv := &http.Server{
		Addr:              cfg.HTTPAddr,
		Handler:           httpapi.NewRouter(logger, db, authService, gameService, adminServer.Mount),
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       15 * time.Second,
		WriteTimeout:      30 * time.Second,
		IdleTimeout:       90 * time.Second,
		MaxHeaderBytes:    1 << 16,
	}

	errCh := make(chan error, 1)
	go func() {
		logger.Info("api listening", "addr", cfg.HTTPAddr)
		if err := srv.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			errCh <- err
		}
		close(errCh)
	}()

	select {
	case err := <-errCh:
		return err
	case <-ctx.Done():
	}

	logger.Info("shutting down")
	shutdownCtx, cancel := context.WithTimeout(context.Background(), 15*time.Second)
	defer cancel()
	err = srv.Shutdown(shutdownCtx)
	// A run of the AI draft tool that is under way may still save its answer.
	adminServer.Wait()
	return err
}

func healthcheck() int {
	client := http.Client{Timeout: 3 * time.Second}
	res, err := client.Get("http://127.0.0.1:8080/health")
	if err != nil {
		return 1
	}
	defer res.Body.Close()
	if res.StatusCode != http.StatusOK {
		return 1
	}
	return 0
}
