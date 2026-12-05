package auth

import (
	"context"
	"errors"
	"fmt"
	"time"
	"unicode/utf8"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	providerGoogle    = "google"
	maxDisplayNameLen = 40
)

var (
	// ErrGoogleSignInOff means the server has no Google client ID configured.
	ErrGoogleSignInOff = errors.New("google sign-in is not configured")
	// ErrAccountUnavailable means the account is suspended or deleted.
	ErrAccountUnavailable = errors.New("account is not active")
)

// GoogleOutcome says what a Google sign-in did.
type GoogleOutcome string

const (
	// GoogleLinked: the guest account the caller was using now belongs to the Google account.
	GoogleLinked GoogleOutcome = "linked"
	// GoogleSignedIn: the Google account already had a player, and that player is signed in.
	GoogleSignedIn GoogleOutcome = "signed_in"
	// GoogleCreated: a new player was made for the Google account.
	GoogleCreated GoogleOutcome = "created"
	// GoogleRestored: the player had deleted the account and got it back within the grace period.
	GoogleRestored GoogleOutcome = "restored"
)

// SignInGoogle signs a player in with a Google ID token.
//
// A Google account that already has a player gets that player back, on any phone.
// Otherwise a guest who signs in keeps everything: the guest account itself becomes
// the Google player. With no guest to keep, a new player is made.
func (s *Service) SignInGoogle(
	ctx context.Context,
	idToken string,
	device Device,
	current *Identity,
) (uuid.UUID, Tokens, GoogleOutcome, error) {
	if s.google == nil {
		return uuid.Nil, Tokens{}, "", ErrGoogleSignInOff
	}
	account, err := s.google.Verify(ctx, idToken)
	if err != nil {
		return uuid.Nil, Tokens{}, "", err
	}

	var (
		userID  uuid.UUID
		tokens  Tokens
		outcome GoogleOutcome
	)
	err = pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		var email *string
		if account.Email != "" {
			email = &account.Email
		}

		owner, err := q.GetUserByIdentity(ctx, store.GetUserByIdentityParams{Provider: providerGoogle, Subject: account.Subject})
		if err == nil && owner.Status == store.UserStatusDeleted && !s.canRestore(owner.DeletedAt) {
			// The week of grace is over. The old player goes now, and the Google account starts afresh.
			if err := q.DeleteUser(ctx, owner.ID); err != nil {
				return fmt.Errorf("remove deleted user: %w", err)
			}
			err = pgx.ErrNoRows
		}
		switch {
		case err == nil:
			switch owner.Status {
			case store.UserStatusActive:
				outcome = GoogleSignedIn
			case store.UserStatusDeleted:
				if err := q.RestoreUser(ctx, owner.ID); err != nil {
					return fmt.Errorf("restore user: %w", err)
				}
				outcome = GoogleRestored
			default:
				return ErrAccountUnavailable
			}
			userID = owner.ID
			err = q.TouchIdentityEmail(ctx, store.TouchIdentityEmailParams{Provider: providerGoogle, Subject: account.Subject, Email: email})
			if err != nil {
				return fmt.Errorf("update identity: %w", err)
			}

		case !errors.Is(err, pgx.ErrNoRows):
			return fmt.Errorf("find identity: %w", err)

		default:
			userID, outcome, err = s.playerForNewIdentity(ctx, tx, current)
			if err != nil {
				return err
			}
			err = q.LinkIdentity(ctx, store.LinkIdentityParams{
				UserID: userID, Provider: providerGoogle, Subject: account.Subject, Email: email,
			})
			if err != nil {
				return fmt.Errorf("link identity: %w", err)
			}
			if name := displayNameFrom(account.Name); name != "" {
				if err := q.SetDisplayName(ctx, store.SetDisplayNameParams{UserID: userID, DisplayName: name}); err != nil {
					return fmt.Errorf("set display name: %w", err)
				}
			}
		}

		deviceID, err := q.UpsertDevice(ctx, store.UpsertDeviceParams{
			UserID:     userID,
			InstallID:  device.InstallID,
			AppVersion: device.AppVersion,
			OsVersion:  device.OSVersion,
			Model:      device.Model,
		})
		if err != nil {
			return fmt.Errorf("save device: %w", err)
		}
		tokens, _, err = s.issueTokens(ctx, q, Identity{UserID: userID, IsGuest: false}, deviceID, uuid.New())
		return err
	})
	if err != nil {
		return uuid.Nil, Tokens{}, "", err
	}
	return userID, tokens, outcome, nil
}

// canRestore tells whether an account deleted at the given time can still be brought back.
func (s *Service) canRestore(deletedAt *time.Time) bool {
	return deletedAt != nil && s.now().Sub(*deletedAt) < DeletedAccountGrace
}

// playerForNewIdentity picks the player a Google account seen for the first time
// gets: the caller's guest account when there is one, otherwise a new player.
func (s *Service) playerForNewIdentity(ctx context.Context, tx pgx.Tx, current *Identity) (uuid.UUID, GoogleOutcome, error) {
	q := store.New(tx)

	if current != nil {
		// The row is locked so two sign-ins cannot link the same guest twice.
		user, err := q.GetUserForLink(ctx, current.UserID)
		if err != nil && !errors.Is(err, pgx.ErrNoRows) {
			return uuid.Nil, "", fmt.Errorf("load user: %w", err)
		}
		if err == nil && user.Status == store.UserStatusActive && user.IsGuest {
			if err := q.MarkUserRegistered(ctx, current.UserID); err != nil {
				return uuid.Nil, "", fmt.Errorf("register user: %w", err)
			}
			return current.UserID, GoogleLinked, nil
		}
	}

	userID, err := q.CreateUser(ctx, false)
	if err != nil {
		return uuid.Nil, "", fmt.Errorf("create user: %w", err)
	}
	if err := createGuestProfile(ctx, tx, userID); err != nil {
		return uuid.Nil, "", err
	}
	return userID, GoogleCreated, nil
}

// displayNameFrom fits a Google name into the profile's name limit.
func displayNameFrom(name string) string {
	if utf8.RuneCountInString(name) <= maxDisplayNameLen {
		return name
	}
	return string([]rune(name)[:maxDisplayNameLen])
}
