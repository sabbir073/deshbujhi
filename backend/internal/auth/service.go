package auth

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"errors"
	"fmt"
	"math/big"
	"strings"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgconn"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// refreshReuseGrace covers a client that retries a refresh because the response
// was lost on a bad network. Inside this window a rotated token still works;
// after it, reuse is treated as theft and the whole sign-in is revoked.
const refreshReuseGrace = 60 * time.Second

const uniqueViolation = "23505"

// ErrInvalidRefreshToken covers unknown, expired, revoked and reused refresh tokens,
// and tokens of accounts that are no longer active.
var ErrInvalidRefreshToken = errors.New("invalid refresh token")

// Device describes the phone a session belongs to.
type Device struct {
	InstallID  uuid.UUID
	AppVersion int32
	OSVersion  string
	Model      string
}

// Tokens is an access and refresh token pair.
type Tokens struct {
	Access           string
	AccessExpiresAt  time.Time
	Refresh          string
	RefreshExpiresAt time.Time
}

type Service struct {
	db     *pgxpool.Pool
	issuer *TokenIssuer
	google *GoogleVerifier
	now    func() time.Time
}

// NewService takes a nil google verifier when Google sign-in is not set up;
// guests still work then.
func NewService(db *pgxpool.Pool, issuer *TokenIssuer, google *GoogleVerifier, now func() time.Time) *Service {
	return &Service{db: db, issuer: issuer, google: google, now: now}
}

// SignInGuest creates a new guest account with a profile, a device and a first token pair.
func (s *Service) SignInGuest(ctx context.Context, device Device) (uuid.UUID, Tokens, error) {
	var (
		userID uuid.UUID
		tokens Tokens
	)
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)

		id, err := q.CreateUser(ctx, true)
		if err != nil {
			return fmt.Errorf("create user: %w", err)
		}
		userID = id

		if err := createGuestProfile(ctx, tx, userID); err != nil {
			return err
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

		tokens, _, err = s.issueTokens(ctx, q, Identity{UserID: userID, IsGuest: true}, deviceID, uuid.New())
		return err
	})
	if err != nil {
		return uuid.Nil, Tokens{}, err
	}
	return userID, tokens, nil
}

// Refresh rotates a refresh token and returns a new pair.
func (s *Service) Refresh(ctx context.Context, refreshToken string) (Tokens, error) {
	var (
		tokens      Tokens
		reuseDetect bool
	)
	hash := hashRefreshToken(refreshToken)

	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)

		row, err := q.GetRefreshTokenForUpdate(ctx, hash)
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrInvalidRefreshToken
		}
		if err != nil {
			return fmt.Errorf("load refresh token: %w", err)
		}

		now := s.now()
		if row.Status != store.UserStatusActive || !row.ExpiresAt.After(now) {
			return ErrInvalidRefreshToken
		}
		if row.RevokedAt != nil {
			rotatedRecently := row.ReplacedBy != nil && now.Sub(*row.RevokedAt) <= refreshReuseGrace
			if !rotatedRecently {
				// Commit the revocation, then report the token as invalid.
				reuseDetect = true
				return q.RevokeRefreshFamily(ctx, row.FamilyID)
			}
		}

		id := Identity{UserID: row.UserID, IsGuest: row.IsGuest}
		var newID uuid.UUID
		tokens, newID, err = s.issueTokens(ctx, q, id, row.DeviceID, row.FamilyID)
		if err != nil {
			return err
		}
		if row.RevokedAt == nil {
			err = q.MarkRefreshTokenRotated(ctx, store.MarkRefreshTokenRotatedParams{ID: row.ID, RevokedAt: &now, ReplacedBy: &newID})
			if err != nil {
				return fmt.Errorf("rotate refresh token: %w", err)
			}
		}
		return q.TouchDevice(ctx, row.DeviceID)
	})
	if err != nil {
		return Tokens{}, err
	}
	if reuseDetect {
		return Tokens{}, ErrInvalidRefreshToken
	}
	return tokens, nil
}

// Logout revokes every token of the sign-in the given refresh token belongs to.
// An unknown token is not an error: the caller is signed out either way.
func (s *Service) Logout(ctx context.Context, refreshToken string) error {
	if err := store.New(s.db).RevokeRefreshFamilyByTokenHash(ctx, hashRefreshToken(refreshToken)); err != nil {
		return fmt.Errorf("revoke tokens: %w", err)
	}
	return nil
}

// VerifyAccess checks an access token from the Authorization header.
func (s *Service) VerifyAccess(token string) (Identity, error) {
	return s.issuer.VerifyAccess(token)
}

func (s *Service) issueTokens(
	ctx context.Context,
	q *store.Queries,
	id Identity,
	deviceID, familyID uuid.UUID,
) (Tokens, uuid.UUID, error) {
	access, accessExpires, err := s.issuer.IssueAccess(id)
	if err != nil {
		return Tokens{}, uuid.Nil, err
	}
	refresh, hash, err := newRefreshToken()
	if err != nil {
		return Tokens{}, uuid.Nil, err
	}
	refreshExpires := s.now().Add(RefreshTokenTTL)

	tokenID, err := q.InsertRefreshToken(ctx, store.InsertRefreshTokenParams{
		UserID:    id.UserID,
		DeviceID:  deviceID,
		FamilyID:  familyID,
		TokenHash: hash,
		ExpiresAt: refreshExpires,
	})
	if err != nil {
		return Tokens{}, uuid.Nil, fmt.Errorf("save refresh token: %w", err)
	}
	return Tokens{
		Access:           access,
		AccessExpiresAt:  accessExpires,
		Refresh:          refresh,
		RefreshExpiresAt: refreshExpires,
	}, tokenID, nil
}

// createGuestProfile gives a guest a random username and a friendly Bangla name.
// A username clash is retried inside a savepoint so the outer transaction survives.
func createGuestProfile(ctx context.Context, tx pgx.Tx, userID uuid.UUID) error {
	const attempts = 5
	for i := 0; i < attempts; i++ {
		username, displayName, err := guestNames()
		if err != nil {
			return err
		}
		err = pgx.BeginFunc(ctx, tx, func(sp pgx.Tx) error {
			return store.New(sp).CreateProfile(ctx, store.CreateProfileParams{
				UserID:      userID,
				Username:    username,
				DisplayName: displayName,
			})
		})
		if err == nil {
			return nil
		}
		var pgErr *pgconn.PgError
		if !errors.As(err, &pgErr) || pgErr.Code != uniqueViolation {
			return fmt.Errorf("create profile: %w", err)
		}
	}
	return errors.New("create profile: could not find a free username")
}

func guestNames() (username, displayName string, err error) {
	suffix := make([]byte, 5)
	if _, err := rand.Read(suffix); err != nil {
		return "", "", fmt.Errorf("generate username: %w", err)
	}
	n, err := rand.Int(rand.Reader, big.NewInt(9000))
	if err != nil {
		return "", "", fmt.Errorf("generate display name: %w", err)
	}
	return "guest_" + hex.EncodeToString(suffix), "অতিথি " + banglaDigits(n.Int64()+1000), nil
}

func banglaDigits(n int64) string {
	const digits = "০১২৩৪৫৬৭৮৯"
	runes := []rune(digits)
	var b strings.Builder
	for _, c := range fmt.Sprint(n) {
		b.WriteRune(runes[c-'0'])
	}
	return b.String()
}
