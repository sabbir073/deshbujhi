package httpapi

import (
	"net/http"
	"testing"
	"time"
)

type storedEvent struct {
	name  string
	props string
	at    time.Time
}

func (e *testEnv) storedEvents(t *testing.T) []storedEvent {
	t.Helper()
	rows, err := e.db.Query(t.Context(), `SELECT name, props::text, occurred_at FROM analytics_events ORDER BY id`)
	if err != nil {
		t.Fatalf("read events: %v", err)
	}
	defer rows.Close()
	var events []storedEvent
	for rows.Next() {
		var event storedEvent
		if err := rows.Scan(&event.name, &event.props, &event.at); err != nil {
			t.Fatalf("scan event: %v", err)
		}
		events = append(events, event)
	}
	return events
}

func TestEventsAreRecorded(t *testing.T) {
	env := newTestEnv(t)
	guest := env.signInGuest(t)
	now := env.clock.Now()

	batch := map[string]any{
		"app_version": 3,
		"events": []map[string]any{
			{"name": "app_open", "occurred_at": now.Add(-time.Minute)},
			{
				"name":        "screen_view",
				"occurred_at": now,
				"props": map[string]any{
					"screen":    "home",
					"count":     2,
					"first":     true,
					"Bad Key":   "left out",
					"long_text": "this text is far too long to be a plain fact about an event, so it is left out",
					"nested":    map[string]any{"a": 1},
				},
			},
			{"name": "made_up_by_a_newer_app", "occurred_at": now},
			// The clock of this phone is a year behind.
			{"name": "share_tapped", "occurred_at": now.Add(-365 * 24 * time.Hour)},
		},
	}
	if res := env.do(t, http.MethodPost, "/v1/events", batch, bearer(guest.Tokens.AccessToken)); res.status != http.StatusNoContent {
		t.Fatalf("status = %d, body = %s", res.status, res.body)
	}

	events := env.storedEvents(t)
	if len(events) != 3 {
		t.Fatalf("stored %d events, want 3: %+v", len(events), events)
	}
	if events[0].name != "app_open" || events[1].name != "screen_view" || events[2].name != "share_tapped" {
		t.Fatalf("stored %+v", events)
	}
	if want := `{"count": 2, "first": true, "screen": "home"}`; events[1].props != want {
		t.Fatalf("props = %s, want %s", events[1].props, want)
	}
	if got := events[2].at; now.Sub(got).Abs() > time.Second {
		t.Fatalf("an event from a year ago kept its time %v", got)
	}
}

func TestEventsNeedAPlayerAndAShape(t *testing.T) {
	env := newTestEnv(t)
	guest := env.signInGuest(t)
	one := map[string]any{"name": "app_open", "occurred_at": env.clock.Now()}

	if res := env.do(t, http.MethodPost, "/v1/events", map[string]any{"app_version": 1, "events": []any{one}}, nil); res.status != http.StatusUnauthorized {
		t.Fatalf("without a token: status = %d", res.status)
	}
	tooMany := make([]any, 51)
	for i := range tooMany {
		tooMany[i] = one
	}
	for name, body := range map[string]map[string]any{
		"no events":  {"app_version": 1, "events": []any{}},
		"too many":   {"app_version": 1, "events": tooMany},
		"no version": {"events": []any{one}},
	} {
		if res := env.do(t, http.MethodPost, "/v1/events", body, bearer(guest.Tokens.AccessToken)); res.status != http.StatusUnprocessableEntity {
			t.Fatalf("%s: status = %d", name, res.status)
		}
	}
}

func TestEventsOutliveTheirPlayer(t *testing.T) {
	env := newTestEnv(t)
	guest := env.signInGuest(t)
	body := map[string]any{"app_version": 1, "events": []any{map[string]any{"name": "app_open", "occurred_at": env.clock.Now()}}}
	if res := env.do(t, http.MethodPost, "/v1/events", body, bearer(guest.Tokens.AccessToken)); res.status != http.StatusNoContent {
		t.Fatalf("status = %d", res.status)
	}
	if _, err := env.db.Exec(t.Context(), `DELETE FROM users WHERE id = $1`, guest.Me.Id); err != nil {
		t.Fatalf("delete user: %v", err)
	}
	var nameless int
	if err := env.db.QueryRow(t.Context(), `SELECT count(*) FROM analytics_events WHERE user_id IS NULL`).Scan(&nameless); err != nil || nameless != 1 {
		t.Fatalf("events without a player = %d, err = %v", nameless, err)
	}
}

func TestMonthlyEventTables(t *testing.T) {
	env := newTestEnv(t)
	partitions := func() map[string]bool {
		rows, err := env.db.Query(t.Context(), `SELECT inhrelid::regclass::text FROM pg_inherits WHERE inhparent = 'analytics_events'::regclass`)
		if err != nil {
			t.Fatalf("list partitions: %v", err)
		}
		defer rows.Close()
		names := map[string]bool{}
		for rows.Next() {
			var name string
			if err := rows.Scan(&name); err != nil {
				t.Fatalf("scan: %v", err)
			}
			names[name] = true
		}
		return names
	}
	month := func(at time.Time) string { return "analytics_events_" + at.UTC().Format("2006_01") }

	start := time.Date(2026, 12, 6, 10, 0, 0, 0, time.UTC)
	env.clock.now = start
	for range 2 { // The second run finds everything in place.
		if err := env.game.TendUsageTables(t.Context()); err != nil {
			t.Fatalf("tend: %v", err)
		}
	}
	got := partitions()
	if !got[month(start)] || !got["analytics_events_2027_01"] || !got["analytics_events_default"] || len(got) != 3 {
		t.Fatalf("partitions = %v", got)
	}

	// Thirteen months on, the first month is too old and goes; the second is the oldest kept.
	env.clock.now = time.Date(2028, 1, 15, 0, 0, 0, 0, time.UTC)
	if err := env.game.TendUsageTables(t.Context()); err != nil {
		t.Fatalf("tend later: %v", err)
	}
	got = partitions()
	if got["analytics_events_2026_12"] || !got["analytics_events_2027_01"] || !got["analytics_events_2028_01"] || !got["analytics_events_2028_02"] || !got["analytics_events_default"] {
		t.Fatalf("partitions later = %v", got)
	}
}
