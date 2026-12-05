// Package testdb gives tests a real PostgreSQL database with every migration applied.
// One container serves a whole test binary; each test gets a database of its own,
// copied from a migrated template, so tests stay apart and start fast.
package testdb

import (
	"context"
	"fmt"
	"strings"
	"sync"
	"sync/atomic"
	"testing"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/testcontainers/testcontainers-go/modules/postgres"

	"github.com/sabbir073/deshbujhi/backend/internal/database"
)

const (
	image        = "postgres:18-alpine"
	templateName = "template_migrated"
	maxConns     = 4
)

var (
	start     sync.Once
	startErr  error
	container *postgres.PostgresContainer
	// baseURL connects to the container's default database, from which others are made.
	baseURL string
	counter atomic.Int64
)

// Main runs the tests of a package and stops the container afterwards.
// Call it from TestMain: os.Exit(testdb.Main(m)).
func Main(m *testing.M) int {
	code := m.Run()
	if container != nil {
		_ = container.Terminate(context.Background())
	}
	return code
}

// New returns a pool on a fresh database that has every migration applied.
func New(t *testing.T) *pgxpool.Pool {
	t.Helper()
	ctx := context.Background()
	start.Do(func() { startErr = boot(ctx) })
	if startErr != nil {
		t.Fatalf("start test database: %v", startErr)
	}

	name := fmt.Sprintf("test_%d", counter.Add(1))
	if err := exec(ctx, baseURL, fmt.Sprintf("CREATE DATABASE %s TEMPLATE %s", name, templateName)); err != nil {
		t.Fatalf("create database: %v", err)
	}
	pool, err := database.Open(ctx, urlFor(name), maxConns)
	if err != nil {
		t.Fatalf("open database: %v", err)
	}
	t.Cleanup(pool.Close)
	return pool
}

// boot starts the container and builds the migrated template database.
func boot(ctx context.Context) error {
	ctr, err := postgres.Run(ctx, image,
		postgres.WithDatabase("postgres"),
		postgres.WithUsername("test"),
		postgres.WithPassword("test"),
		postgres.BasicWaitStrategies(),
	)
	if err != nil {
		return fmt.Errorf("start postgres: %w", err)
	}
	container = ctr
	baseURL, err = ctr.ConnectionString(ctx, "sslmode=disable")
	if err != nil {
		return fmt.Errorf("connection string: %w", err)
	}

	if err := exec(ctx, baseURL, "CREATE DATABASE "+templateName); err != nil {
		return fmt.Errorf("create template: %w", err)
	}
	// The pool is closed before the template is copied: PostgreSQL refuses to copy
	// a database that still has connections.
	pool, err := database.Open(ctx, urlFor(templateName), maxConns)
	if err != nil {
		return fmt.Errorf("open template: %w", err)
	}
	defer pool.Close()
	if err := database.Migrate(ctx, pool); err != nil {
		return fmt.Errorf("migrate template: %w", err)
	}
	return nil
}

// urlFor is the connection string of another database in the same container.
func urlFor(name string) string {
	return strings.Replace(baseURL, "/postgres?", "/"+name+"?", 1)
}

func exec(ctx context.Context, url, sql string) error {
	conn, err := pgx.Connect(ctx, url)
	if err != nil {
		return err
	}
	defer conn.Close(ctx)
	_, err = conn.Exec(ctx, sql)
	return err
}
