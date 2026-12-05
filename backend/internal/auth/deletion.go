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

// IdleGuestLife is how long a guest account is kept after the app was last opened with it.
// The privacy policy promises this.
const IdleGuestLife = 180 * 24 * time.Hour

// ErrNoAccount means a Google account has no player to delete.
var ErrNoAccount = errors.New("auth: this Google account has no player")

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

// DeleteGoogleAccount deletes the player of a Google account for someone who proves the
// account with an ID token, such as on the website. No session is started.
func (s *Service) DeleteGoogleAccount(ctx context.Context, idToken string) error {
	if s.google == nil {
		return ErrGoogleSignInOff
	}
	account, err := s.google.Verify(ctx, idToken)
	if err != nil {
		return err
	}
	owner, err := store.New(s.db).GetUserByIdentity(ctx, store.GetUserByIdentityParams{Provider: providerGoogle, Subject: account.Subject})
	if errors.Is(err, pgx.ErrNoRows) {
		return ErrNoAccount
	}
	if err != nil {
		return fmt.Errorf("find player of google account: %w", err)
	}
	// An account that is already deleted stays deleted, and its week of grace is not started again.
	return s.DeleteAccount(ctx, owner.ID)
}

// PurgeIdleGuests removes the guests who have not opened the app for [IdleGuestLife] and returns how many went.
func (s *Service) PurgeIdleGuests(ctx context.Context) (int64, error) {
	n, err := store.New(s.db).PurgeIdleGuests(ctx, s.now().Add(-IdleGuestLife))
	if err != nil {
		return 0, fmt.Errorf("purge idle guests: %w", err)
	}
	return n, nil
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

// RunPurge removes deleted accounts for good once their grace is over, and guests nobody
// came back to, until ctx is cancelled.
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
			if n, err := s.PurgeIdleGuests(ctx); err != nil {
				logger.ErrorContext(ctx, "purge of idle guests failed", "err", err)
			} else if n > 0 {
				logger.InfoContext(ctx, "removed idle guests", "count", n)
			}
		}
	}
}
