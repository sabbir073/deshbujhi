package game

import (
	"context"
	"encoding/json"
	"fmt"
	"regexp"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// MaxUsageBatch is how many events the app may send in one request.
	MaxUsageBatch = 50
	// Raw events are kept this many months, the running one included.
	usageMonthsKept = 13
	// An event older than this, or from the future, gets the time it arrived:
	// the clock of the phone is not to be trusted that far.
	usageMaxAge   = 7 * 24 * time.Hour
	usageMaxAhead = 5 * time.Minute

	usageMaxProps     = 8
	usageMaxTextValue = 64

	usagePartitionPrefix = "analytics_events_"
	usagePartitionLayout = "2006_01"
)

// usageNames are the events the server keeps. An event with another name is dropped
// without an error, so an older or newer app never fails on it.
var usageNames = map[string]bool{
	"app_open":            true,
	"screen_view":         true,
	"onboarding_finished": true,
	"sign_in_started":     true,
	"sign_in_finished":    true,
	"link_opened":         true,
	"share_tapped":        true,
	"notification_opened": true,
	"reminder_set":        true,
	"language_changed":    true,
	"theme_changed":       true,
}

var usagePropKey = regexp.MustCompile(`^[a-z][a-z0-9_]{0,31}$`)

// UsageEvent is one thing a player did in the app.
type UsageEvent struct {
	Name       string
	OccurredAt time.Time
	// Props are a few short facts about the event, such as the name of the screen.
	Props map[string]any
}

// RecordUsage stores the events of a batch that the server knows and returns how many it kept.
func (s *Service) RecordUsage(ctx context.Context, userID uuid.UUID, appVersion int, events []UsageEvent) (int, error) {
	now := s.now()
	var (
		names    []string
		props    [][]byte
		occurred []time.Time
	)
	for _, event := range events {
		if !usageNames[event.Name] {
			continue
		}
		encoded, err := json.Marshal(plainProps(event.Props))
		if err != nil {
			return 0, fmt.Errorf("encode props: %w", err)
		}
		at := event.OccurredAt
		if at.Before(now.Add(-usageMaxAge)) || at.After(now.Add(usageMaxAhead)) {
			at = now
		}
		names = append(names, event.Name)
		props = append(props, encoded)
		occurred = append(occurred, at)
	}
	if len(names) == 0 {
		return 0, nil
	}
	err := store.New(s.db).InsertAnalyticsEvents(ctx, store.InsertAnalyticsEventsParams{
		UserID:     userID,
		AppVersion: int32(appVersion),
		Names:      names,
		Props:      props,
		OccurredAt: occurred,
	})
	if err != nil {
		return 0, fmt.Errorf("insert analytics events: %w", err)
	}
	return len(names), nil
}

// plainProps keeps the props that are short and simple: a few texts, numbers and yes-or-no values.
// Whatever else the app sent is left out, so free text can never end up in the table.
func plainProps(props map[string]any) map[string]any {
	kept := make(map[string]any, len(props))
	for key, value := range props {
		if len(kept) == usageMaxProps {
			break
		}
		if !usagePropKey.MatchString(key) {
			continue
		}
		switch v := value.(type) {
		case string:
			if len(v) <= usageMaxTextValue {
				kept[key] = v
			}
		case float64, bool:
			kept[key] = v
		}
	}
	return kept
}

// RunUsageTables keeps the monthly tables of the events in order until ctx is cancelled.
func (s *Service) RunUsageTables(ctx context.Context, interval time.Duration) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		if err := s.TendUsageTables(ctx); err != nil {
			s.logger.ErrorContext(ctx, "tending the analytics tables failed", "err", err)
		}
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
		}
	}
}

// TendUsageTables makes the tables of this month and the next, and drops the months that are too old.
func (s *Service) TendUsageTables(ctx context.Context) error {
	now := s.now().UTC()
	thisMonth := time.Date(now.Year(), now.Month(), 1, 0, 0, 0, 0, time.UTC)

	existing, err := s.usageTables(ctx)
	if err != nil {
		return err
	}
	have := make(map[string]bool, len(existing))
	for _, name := range existing {
		have[name] = true
	}

	for _, month := range []time.Time{thisMonth, thisMonth.AddDate(0, 1, 0)} {
		name := usagePartitionPrefix + month.Format(usagePartitionLayout)
		if have[name] {
			continue
		}
		// The name and the dates come from the clock, never from a request.
		statement := fmt.Sprintf(
			"CREATE TABLE IF NOT EXISTS %s PARTITION OF analytics_events FOR VALUES FROM ('%s') TO ('%s')",
			name, month.Format(time.RFC3339), month.AddDate(0, 1, 0).Format(time.RFC3339),
		)
		if _, err := s.db.Exec(ctx, statement); err != nil {
			return fmt.Errorf("create %s: %w", name, err)
		}
	}

	oldest := thisMonth.AddDate(0, -(usageMonthsKept - 1), 0)
	for _, name := range existing {
		month, err := time.Parse(usagePartitionPrefix+usagePartitionLayout, name)
		if err != nil || !month.Before(oldest) {
			// Not a monthly table, such as the catch-all, or still young enough.
			continue
		}
		if _, err := s.db.Exec(ctx, "DROP TABLE "+name); err != nil {
			return fmt.Errorf("drop %s: %w", name, err)
		}
	}
	return nil
}

// usageTables lists the tables the events are spread over, such as analytics_events_2026_12.
// The catalogue of PostgreSQL is asked directly; sqlc does not know its tables.
func (s *Service) usageTables(ctx context.Context) ([]string, error) {
	rows, err := s.db.Query(ctx, `
		SELECT child.relname::text
		FROM pg_inherits
		JOIN pg_class parent ON parent.oid = pg_inherits.inhparent
		JOIN pg_class child ON child.oid = pg_inherits.inhrelid
		WHERE parent.relname = 'analytics_events'
		ORDER BY child.relname`)
	if err != nil {
		return nil, fmt.Errorf("list analytics tables: %w", err)
	}
	names, err := pgx.CollectRows(rows, pgx.RowTo[string])
	if err != nil {
		return nil, fmt.Errorf("read analytics tables: %w", err)
	}
	return names, nil
}
