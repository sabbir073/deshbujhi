package push

import (
	"context"
	"fmt"
	"sync"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// personalPush is a push about another player that is marked as sent and now has to leave.
type personalPush struct {
	tokens []string
	data   map[string]string
}

// RunPersonal sends the pushes about other players until ctx is cancelled. It runs beside Run,
// so a friend request does not wait behind a push to every player.
func (d *Delivery) RunPersonal(ctx context.Context, interval time.Duration) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			if n, err := d.DeliverPersonal(ctx); err != nil {
				d.logger.ErrorContext(ctx, "personal push delivery failed", "err", err)
			} else if n > 0 {
				d.logger.InfoContext(ctx, "sent personal pushes", "count", n)
			}
		}
	}
}

// DeliverPersonal sends the waiting pushes of notifications and returns how many it sent.
// Like DeliverDue it marks them as sent first.
func (d *Delivery) DeliverPersonal(ctx context.Context) (int, error) {
	now := d.now()
	today := game.DhakaDay(now)
	var batch []personalPush
	err := pgx.BeginFunc(ctx, d.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		waiting, err := q.LockPersonalPushes(ctx, personalBatch)
		if err != nil {
			return fmt.Errorf("read personal pushes: %w", err)
		}
		if len(waiting) == 0 {
			return nil
		}
		settings, err := loadSettings(ctx, q)
		if err != nil {
			return err
		}
		ids := make([]uuid.UUID, 0, len(waiting))
		for _, push := range waiting {
			ids = append(ids, push.OutboxID)
			// What the player has read in the app already needs no push.
			if !settings.allows(push.PushSwitch) || push.ReadAt != nil || now.Sub(push.CreatedAt) > personalLife {
				continue
			}
			tokens, err := q.ListPersonalPushTokens(ctx, store.ListPersonalPushTokensParams{
				UserID: push.UserID, Today: today, DailyLimit: PersonalLimit,
			})
			if err != nil {
				return fmt.Errorf("list push tokens: %w", err)
			}
			if len(tokens) == 0 {
				continue
			}
			if err := q.CountPersonalPush(ctx, store.CountPersonalPushParams{UserID: push.UserID, Today: today}); err != nil {
				return fmt.Errorf("count push: %w", err)
			}
			batch = append(batch, personalPush{tokens: tokens, data: personalData(push)})
		}
		if err := q.DeletePushOutbox(ctx, ids); err != nil {
			return fmt.Errorf("clear personal pushes: %w", err)
		}
		return nil
	})
	if err != nil {
		return 0, err
	}

	// Several leave at once, so one slow phone does not hold up a whole class.
	var wg sync.WaitGroup
	slots := make(chan struct{}, sendWorkers)
	for _, push := range batch {
		slots <- struct{}{}
		wg.Add(1)
		go func() {
			defer func() { <-slots; wg.Done() }()
			if err := d.sender.SendData(ctx, push.tokens, push.data); err != nil {
				d.logger.ErrorContext(ctx, "push did not go out", "err", err, "kind", push.data["kind"])
			}
		}()
	}
	wg.Wait()
	return len(batch), nil
}

// personalData is what the app needs to draw the push. A field without a value is left out.
func personalData(push store.LockPersonalPushesRow) map[string]string {
	data := map[string]string{
		"kind":            push.Kind,
		"notification_id": push.ID.String(),
		"title_bn":        push.TitleBn,
		"title_en":        push.TitleEn,
		"opens":           push.Opens,
	}
	if push.BodyBn != "" {
		data["body_bn"] = push.BodyBn
	}
	if push.BodyEn != "" {
		data["body_en"] = push.BodyEn
	}
	if push.Ref != nil {
		data["ref"] = *push.Ref
	}
	if push.ActorID != nil {
		data["actor_id"] = push.ActorID.String()
	}
	return data
}
