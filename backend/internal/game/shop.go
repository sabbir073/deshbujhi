package game

import (
	"context"
	"errors"
	"fmt"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

var (
	ErrItemNotFound   = errors.New("shop item not found")
	ErrNotEnoughCoins = errors.New("not enough coins")
	ErrAlreadyOwned   = errors.New("frame already owned")
	ErrShieldLimit    = errors.New("shield limit reached")
	ErrFrameNotOwned  = errors.New("frame not owned")
)

// MaxShields is the most streak shields a player can hold. A shield is spent
// for every day missed, so a higher number would let a streak sleep for weeks.
const MaxShields = 5

const (
	ItemShield = "shield"
	ItemFrame  = "frame"

	reasonShopPurchase = "shop_purchase"
)

// ShopItem is one thing on sale, as one player sees it.
type ShopItem struct {
	Key   string
	Kind  string
	Price int
	// Quantity is the number of shields in a pack.
	Quantity int
	// Color is the key of the ring a frame draws.
	Color     string
	BestValue bool
	// Owned and Equipped are only ever true for a frame.
	Owned    bool
	Equipped bool
}

// Shop is the shop with the player's wallet.
type Shop struct {
	Coins   int
	Shields int
	Items   []ShopItem
}

// Shop lists what is on sale and what the player holds.
func (s *Service) Shop(ctx context.Context, userID uuid.UUID) (Shop, error) {
	return loadShop(ctx, store.New(s.db), userID)
}

// Buy pays for an item with coins and returns the shop as it is afterwards.
func (s *Service) Buy(ctx context.Context, userID uuid.UUID, itemKey string) (Shop, error) {
	var shop Shop
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		wallet, err := lockWallet(ctx, q, userID)
		if err != nil {
			return err
		}
		item, err := q.GetShopItem(ctx, itemKey)
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrItemNotFound
		}
		if err != nil {
			return fmt.Errorf("load shop item: %w", err)
		}

		// What the player cannot have is refused before what they cannot pay for.
		shields := 0
		if item.Kind == store.ShopItemKindShield {
			shields = int(item.Quantity)
			if int(wallet.Shields)+shields > MaxShields {
				return ErrShieldLimit
			}
		} else {
			owned, err := q.OwnsFrame(ctx, store.OwnsFrameParams{UserID: userID, FrameKey: item.Key})
			if err != nil {
				return fmt.Errorf("check frame: %w", err)
			}
			if owned {
				return ErrAlreadyOwned
			}
		}
		if wallet.Coins < item.Price {
			return ErrNotEnoughCoins
		}

		if item.Kind == store.ShopItemKindFrame {
			_, err := q.AddFrame(ctx, store.AddFrameParams{UserID: userID, FrameKey: item.Key, BoughtAt: s.now()})
			if err != nil {
				return fmt.Errorf("add frame: %w", err)
			}
			// A frame is worn as soon as it is bought.
			if err := q.SetFrame(ctx, store.SetFrameParams{UserID: userID, Frame: &item.Color}); err != nil {
				return fmt.Errorf("wear frame: %w", err)
			}
		}
		err = q.SpendCoins(ctx, store.SpendCoinsParams{UserID: userID, Price: item.Price, Shields: int32(shields)})
		if err != nil {
			return fmt.Errorf("spend coins: %w", err)
		}
		err = q.InsertCoinTransaction(ctx, store.InsertCoinTransactionParams{
			UserID: userID, Amount: -item.Price, Reason: reasonShopPurchase + ":" + item.Key,
		})
		if err != nil {
			return fmt.Errorf("record purchase: %w", err)
		}

		shop, err = loadShop(ctx, q, userID)
		return err
	})
	return shop, err
}

// WearFrame puts on a frame the player owns. A nil key takes the frame off.
func (s *Service) WearFrame(ctx context.Context, userID uuid.UUID, itemKey *string) (Shop, error) {
	var shop Shop
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if _, err := lockWallet(ctx, q, userID); err != nil {
			return err
		}
		var color *string
		if itemKey != nil {
			item, err := q.GetShopItem(ctx, *itemKey)
			if errors.Is(err, pgx.ErrNoRows) || (err == nil && item.Kind != store.ShopItemKindFrame) {
				return ErrItemNotFound
			}
			if err != nil {
				return fmt.Errorf("load shop item: %w", err)
			}
			owned, err := q.OwnsFrame(ctx, store.OwnsFrameParams{UserID: userID, FrameKey: item.Key})
			if err != nil {
				return fmt.Errorf("check frame: %w", err)
			}
			if !owned {
				return ErrFrameNotOwned
			}
			color = &item.Color
		}
		if err := q.SetFrame(ctx, store.SetFrameParams{UserID: userID, Frame: color}); err != nil {
			return fmt.Errorf("wear frame: %w", err)
		}
		var err error
		shop, err = loadShop(ctx, q, userID)
		return err
	})
	return shop, err
}

func lockWallet(ctx context.Context, q *store.Queries, userID uuid.UUID) (store.LockWalletRow, error) {
	wallet, err := q.LockWallet(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return store.LockWalletRow{}, ErrPlayerNotFound
	}
	if err != nil {
		return store.LockWalletRow{}, fmt.Errorf("lock wallet: %w", err)
	}
	return wallet, nil
}

func loadShop(ctx context.Context, q *store.Queries, userID uuid.UUID) (Shop, error) {
	wallet, err := q.GetWallet(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return Shop{}, ErrPlayerNotFound
	}
	if err != nil {
		return Shop{}, fmt.Errorf("load wallet: %w", err)
	}
	rows, err := q.ListShopItems(ctx, userID)
	if err != nil {
		return Shop{}, fmt.Errorf("list shop items: %w", err)
	}
	shop := Shop{Coins: int(wallet.Coins), Shields: int(wallet.Shields), Items: make([]ShopItem, 0, len(rows))}
	for _, row := range rows {
		owned := row.BoughtAt != nil
		shop.Items = append(shop.Items, ShopItem{
			Key:       row.Key,
			Kind:      string(row.Kind),
			Price:     int(row.Price),
			Quantity:  int(row.Quantity),
			Color:     row.Color,
			BestValue: row.BestValue,
			Owned:     owned,
			Equipped:  owned && wallet.Frame != nil && *wallet.Frame == row.Color,
		})
	}
	return shop, nil
}
