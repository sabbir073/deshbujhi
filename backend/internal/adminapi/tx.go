package adminapi

import (
	"context"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// inTx runs fn in one transaction: everything it does is saved together, or nothing is.
func (s *Server) inTx(ctx context.Context, fn func(q *store.Queries) error) error {
	tx, err := s.db.Begin(ctx)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	if err := fn(store.New(tx)); err != nil {
		return err
	}
	return tx.Commit(ctx)
}

// refusal is an expected "no" of a change, answered with its status and code.
type refusal struct {
	status int
	code   string
}

func (e refusal) Error() string { return e.code }

// because gives a refusal a sentence that tells the member what to fix.
func (e refusal) because(detail string) error { return explainedRefusal{e, detail} }

type explainedRefusal struct {
	refusal
	detail string
}
