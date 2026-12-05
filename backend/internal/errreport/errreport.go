// Package errreport sends the errors the API logs to our own error tracker
// (GlitchTip, which speaks the Sentry protocol), so nobody has to read logs to find them.
package errreport

import (
	"context"
	"fmt"
	"log/slog"
	"time"

	"github.com/getsentry/sentry-go"
)

// flushWait is how long a stopping API waits for its last reports to leave.
const flushWait = 2 * time.Second

// Start connects to the tracker behind dsn. The returned function sends what still waits;
// call it before the program ends.
func Start(dsn, environment string) (flush func(), err error) {
	err = sentry.Init(sentry.ClientOptions{
		Dsn:         dsn,
		Environment: environment,
		// Reports carry what went wrong, never who the player is.
		SendDefaultPII: false,
	})
	if err != nil {
		return nil, fmt.Errorf("start error reports: %w", err)
	}
	return func() { sentry.Flush(flushWait) }, nil
}

// Handler passes every log record on to next, and reports those that are errors.
type Handler struct {
	next slog.Handler
	// attrs are the values a logger was given with With; they belong to each of its records.
	attrs []slog.Attr
}

// Wrap makes a handler that reports the errors next is given.
func Wrap(next slog.Handler) *Handler {
	return &Handler{next: next}
}

func (h *Handler) Enabled(ctx context.Context, level slog.Level) bool {
	return h.next.Enabled(ctx, level)
}

func (h *Handler) Handle(ctx context.Context, record slog.Record) error {
	if record.Level >= slog.LevelError {
		h.report(record)
	}
	return h.next.Handle(ctx, record)
}

func (h *Handler) WithAttrs(attrs []slog.Attr) slog.Handler {
	joined := append(append([]slog.Attr{}, h.attrs...), attrs...)
	return &Handler{next: h.next.WithAttrs(attrs), attrs: joined}
}

func (h *Handler) WithGroup(name string) slog.Handler {
	return &Handler{next: h.next.WithGroup(name), attrs: h.attrs}
}

// report sends one error record. The message tells what failed and groups the reports;
// the value logged as "err" is the cause, and the other values travel along as details.
func (h *Handler) report(record slog.Record) {
	var cause error
	details := map[string]any{}
	note := func(attr slog.Attr) bool {
		value := attr.Value.Resolve().Any()
		if err, ok := value.(error); ok && attr.Key == "err" {
			cause = err
		} else {
			details[attr.Key] = fmt.Sprint(value)
		}
		return true
	}
	for _, attr := range h.attrs {
		note(attr)
	}
	record.Attrs(note)

	sentry.WithScope(func(scope *sentry.Scope) {
		scope.SetLevel(sentry.LevelError)
		scope.SetContext("details", details)
		// Reports of the same failure belong together, whatever the cause says in detail.
		scope.SetFingerprint([]string{record.Message})
		if cause != nil {
			sentry.CaptureException(fmt.Errorf("%s: %w", record.Message, cause))
		} else {
			sentry.CaptureMessage(record.Message)
		}
	})
}
