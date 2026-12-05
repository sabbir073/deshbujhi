package game

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// announcementsKeptFor is how far back the inbox goes.
	announcementsKeptFor = 90 * 24 * time.Hour
	maxAnnouncements     = 50
)

// ErrAnnouncementNotFound means there is no such message for this player.
var ErrAnnouncementNotFound = errors.New("announcement not found")

// Announcements lists the messages a player can read, newest first.
func (s *Service) Announcements(ctx context.Context, userID uuid.UUID) ([]store.ListAnnouncementsRow, error) {
	now := s.now()
	rows, err := store.New(s.db).ListAnnouncements(ctx, store.ListAnnouncementsParams{
		UserID:  userID,
		Now:     now,
		Since:   now.Add(-announcementsKeptFor),
		MaxRows: maxAnnouncements,
	})
	if err != nil {
		return nil, fmt.Errorf("list announcements: %w", err)
	}
	return rows, nil
}

// ReadAnnouncement records that the player opened a message. Reading it twice changes nothing.
func (s *Service) ReadAnnouncement(ctx context.Context, userID, announcementID uuid.UUID) error {
	q := store.New(s.db)
	now := s.now()

	visible, err := q.CanSeeAnnouncement(ctx, store.CanSeeAnnouncementParams{ID: announcementID, Now: now, UserID: &userID})
	if err != nil {
		return fmt.Errorf("find announcement: %w", err)
	}
	if !visible {
		return ErrAnnouncementNotFound
	}
	err = q.MarkAnnouncementRead(ctx, store.MarkAnnouncementReadParams{UserID: userID, AnnouncementID: announcementID, ReadAt: now})
	if err != nil {
		return fmt.Errorf("mark announcement read: %w", err)
	}
	return nil
}
