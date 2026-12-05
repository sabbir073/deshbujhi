package errreport

import (
	"context"
	"errors"
	"io"
	"log/slog"
	"sync"
	"testing"
	"time"

	"github.com/getsentry/sentry-go"
)

// transport keeps the reports instead of sending them.
type transport struct {
	mu     sync.Mutex
	events []*sentry.Event
}

func (t *transport) Configure(sentry.ClientOptions) {}
func (t *transport) SendEvent(event *sentry.Event) {
	t.mu.Lock()
	defer t.mu.Unlock()
	t.events = append(t.events, event)
}
func (t *transport) Flush(_ time.Duration) bool              { return true }
func (t *transport) FlushWithContext(_ context.Context) bool { return true }
func (t *transport) Close()                                  {}

func TestErrorsAreReportedAndStillLogged(t *testing.T) {
	sent := &transport{}
	if err := sentry.Init(sentry.ClientOptions{Dsn: "http://key@localhost/1", Transport: sent}); err != nil {
		t.Fatalf("init: %v", err)
	}
	logger := slog.New(Wrap(slog.NewTextHandler(io.Discard, nil))).With("service", "api")

	logger.Info("started")
	logger.Warn("slow")
	logger.Error("load streak failed", "err", errors.New("connection refused"), "request_id", "r-1")
	logger.Error("panic", "err", "index out of range")

	if len(sent.events) != 2 {
		t.Fatalf("reported %d records, want the 2 errors", len(sent.events))
	}
	first := sent.events[0]
	if len(first.Exception) == 0 || first.Exception[len(first.Exception)-1].Value != "load streak failed: connection refused" {
		t.Fatalf("exception = %+v", first.Exception)
	}
	if first.Contexts["details"]["request_id"] != "r-1" || first.Contexts["details"]["service"] != "api" {
		t.Fatalf("details = %v", first.Contexts["details"])
	}
	if first.Fingerprint[0] != "load streak failed" {
		t.Fatalf("fingerprint = %v", first.Fingerprint)
	}
	second := sent.events[1]
	if second.Message != "panic" || second.Contexts["details"]["err"] != "index out of range" {
		t.Fatalf("second report = %q, %v", second.Message, second.Contexts["details"])
	}
}
