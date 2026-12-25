package httpapi

import (
	"context"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"sync"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/sharecard"
)

const (
	cardsKept = 100
	// Drawing takes a tenth of a second of one core, so only a few are drawn at a time.
	cardsAtOnce = 2
)

// cardCache keeps the share pictures drawn last. A link that spreads is asked for many times in
// a short while, and every chat app fetches the picture itself.
type cardCache struct {
	mu       sync.Mutex
	pictures map[string][]byte
	order    []string
	drawing  chan struct{}
}

func (c *cardCache) get(ctx context.Context, key string, draw func() ([]byte, error)) ([]byte, error) {
	if picture := c.find(key); picture != nil {
		return picture, nil
	}
	select {
	case c.slots() <- struct{}{}:
		defer func() { <-c.slots() }()
	case <-ctx.Done():
		return nil, ctx.Err()
	}
	// Another request may have drawn it while this one waited.
	if picture := c.find(key); picture != nil {
		return picture, nil
	}
	picture, err := draw()
	if err != nil {
		return nil, err
	}

	c.mu.Lock()
	defer c.mu.Unlock()
	if c.pictures == nil {
		c.pictures = make(map[string][]byte, cardsKept)
	}
	if _, known := c.pictures[key]; !known {
		if len(c.order) == cardsKept {
			delete(c.pictures, c.order[0])
			c.order = c.order[1:]
		}
		c.order = append(c.order, key)
	}
	c.pictures[key] = picture
	return picture, nil
}

func (c *cardCache) find(key string) []byte {
	c.mu.Lock()
	defer c.mu.Unlock()
	return c.pictures[key]
}

func (c *cardCache) slots() chan struct{} {
	c.mu.Lock()
	defer c.mu.Unlock()
	if c.drawing == nil {
		c.drawing = make(chan struct{}, cardsAtOnce)
	}
	return c.drawing
}

// cardKey names a picture by everything that is on it.
func cardKey(card sharecard.Card, photo *uuid.UUID, format sharecard.Format) string {
	raw, _ := json.Marshal([]any{card, photo, format}) // Plain values: this cannot fail.
	sum := sha256.Sum256(raw)
	return hex.EncodeToString(sum[:16])
}
