package httpapi

import (
	"context"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/testcontainers/testcontainers-go/modules/postgres"

	"github.com/sabbir073/deshbujhi/backend/internal/database"
)

// testDB starts a throwaway PostgreSQL 18 and applies all migrations.
func testDB(t *testing.T) *pgxpool.Pool {
	t.Helper()
	ctx := context.Background()

	ctr, err := postgres.Run(ctx, "postgres:18-alpine",
		postgres.WithDatabase("test"),
		postgres.WithUsername("test"),
		postgres.WithPassword("test"),
		postgres.BasicWaitStrategies(),
	)
	if err != nil {
		t.Fatalf("start postgres: %v", err)
	}
	t.Cleanup(func() { _ = ctr.Terminate(context.Background()) })

	url, err := ctr.ConnectionString(ctx, "sslmode=disable")
	if err != nil {
		t.Fatalf("connection string: %v", err)
	}
	db, err := database.Open(ctx, url, 4)
	if err != nil {
		t.Fatalf("open: %v", err)
	}
	t.Cleanup(db.Close)
	if err := database.Migrate(ctx, db); err != nil {
		t.Fatalf("migrate: %v", err)
	}
	return db
}

func TestRouter(t *testing.T) {
	db := testDB(t)
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	srv := httptest.NewServer(NewRouter(logger, db))
	t.Cleanup(srv.Close)

	t.Run("health is up and sends server time and request id", func(t *testing.T) {
		res := get(t, srv.URL+"/health", nil)
		if res.StatusCode != http.StatusOK {
			t.Fatalf("status = %d, want 200", res.StatusCode)
		}
		var body healthResponse
		if err := json.NewDecoder(res.Body).Decode(&body); err != nil {
			t.Fatal(err)
		}
		if body.Status != "up" || body.Database != "up" {
			t.Fatalf("body = %+v", body)
		}
		if _, err := time.Parse(time.RFC3339Nano, res.Header.Get(headerServerTime)); err != nil {
			t.Fatalf("bad %s header: %v", headerServerTime, err)
		}
		if res.Header.Get(headerRequestID) == "" {
			t.Fatal("missing request id")
		}
	})

	t.Run("valid client request id is echoed, bad one is replaced", func(t *testing.T) {
		res := get(t, srv.URL+"/health", map[string]string{headerRequestID: "abc-12345"})
		if got := res.Header.Get(headerRequestID); got != "abc-12345" {
			t.Fatalf("request id = %q", got)
		}
		const bad = "bad id <script>"
		res = get(t, srv.URL+"/health", map[string]string{headerRequestID: bad})
		if got := res.Header.Get(headerRequestID); got == bad || len(got) != 32 {
			t.Fatalf("request id = %q", got)
		}
	})

	t.Run("unknown path returns problem json", func(t *testing.T) {
		res := get(t, srv.URL+"/nope", nil)
		if res.StatusCode != http.StatusNotFound {
			t.Fatalf("status = %d", res.StatusCode)
		}
		if ct := res.Header.Get("Content-Type"); ct != "application/problem+json" {
			t.Fatalf("content type = %q", ct)
		}
		var p Problem
		if err := json.NewDecoder(res.Body).Decode(&p); err != nil {
			t.Fatal(err)
		}
		if p.Code != "not_found" || p.Status != 404 {
			t.Fatalf("problem = %+v", p)
		}
	})

	t.Run("migrations seeded app config", func(t *testing.T) {
		var n int
		if err := db.QueryRow(context.Background(), "SELECT count(*) FROM app_config").Scan(&n); err != nil {
			t.Fatal(err)
		}
		if n != 2 {
			t.Fatalf("app_config rows = %d, want 2", n)
		}
	})

	t.Run("health is down when the database is closed", func(t *testing.T) {
		db.Close()
		res := get(t, srv.URL+"/health", nil)
		if res.StatusCode != http.StatusServiceUnavailable {
			t.Fatalf("status = %d, want 503", res.StatusCode)
		}
	})
}

func get(t *testing.T, url string, headers map[string]string) *http.Response {
	t.Helper()
	req, err := http.NewRequest(http.MethodGet, url, nil)
	if err != nil {
		t.Fatal(err)
	}
	for k, v := range headers {
		req.Header.Set(k, v)
	}
	res, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = res.Body.Close() })
	return res
}
