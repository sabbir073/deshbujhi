package auth

import (
	"context"
	"errors"
	"fmt"
	"log/slog"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// DeletedAccountGrace is how long a deleted account can still be brought back
// by signing in again with the same Google account.
const DeletedAccountGrace = 7 * 24 * time.Hour

// DeleteAccount hides the account and signs it out on every phone.
//
// A Google player keeps the data for [DeletedAccountGrace] in case they change
// their mind. A guest has no way to sign in again, so a guest is removed at once.
// Deleting an account that is already gone is not an error.
func (s *Service) DeleteAccount(ctx context.Context, userID uuid.UUID) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		now := s.now()

		isGuest, err := q.MarkUserDeleted(ctx, store.MarkUserDeletedParams{ID: userID, DeletedAt: &now})
		if errors.Is(err, pgx.ErrNoRows) {
			return nil
		}
		if err != nil {
			return fmt.Errorf("mark user deleted: %w", err)
		}
		if isGuest {
			if err := q.DeleteUser(ctx, userID); err != nil {
				return fmt.Errorf("remove guest: %w", err)
			}
			return nil
		}
		if err := q.RevokeUserTokens(ctx, userID); err != nil {
			return fmt.Errorf("revoke tokens: %w", err)
		}
		return nil
	})
}

// PurgeDeleted removes the accounts whose week of grace is over and returns how many went.
func (s *Service) PurgeDeleted(ctx context.Context) (int64, error) {
	cutoff := s.now().Add(-DeletedAccountGrace)
	n, err := store.New(s.db).PurgeDeletedUsers(ctx, &cutoff)
	if err != nil {
		return 0, fmt.Errorf("purge deleted users: %w", err)
	}
	return n, nil
}

// RunPurge removes deleted accounts for good once their grace is over, until ctx is cancelled.
func (s *Service) RunPurge(ctx context.Context, interval time.Duration, logger *slog.Logger) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			if n, err := s.PurgeDeleted(ctx); err != nil {
				logger.ErrorContext(ctx, "purge of deleted accounts failed", "err", err)
			} else if n > 0 {
				logger.InfoContext(ctx, "removed deleted accounts", "count", n)
			}
		}
	}
}
