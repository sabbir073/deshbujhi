-- name: ListShopItems :many
-- Everything on sale, with the day the player bought each frame.
SELECT i.key, i.kind, i.price, i.quantity, i.color, i.best_value, f.bought_at
FROM shop_items i
         LEFT JOIN user_frames f ON f.frame_key = i.key AND f.user_id = $1
WHERE i.is_active
ORDER BY i.sort_order, i.key;

-- name: GetShopItem :one
SELECT key, kind, price, quantity, color
FROM shop_items
WHERE key = $1
  AND is_active;

-- name: GetWallet :one
SELECT coins, shields, frame
FROM profiles
WHERE user_id = $1;

-- name: LockWallet :one
-- Taken first by every purchase, so one player's purchases run one at a time.
SELECT coins, shields, frame
FROM profiles
WHERE user_id = $1
    FOR UPDATE;

-- name: SpendCoins :exec
UPDATE profiles
SET coins      = coins - sqlc.arg(price)::int,
    shields    = shields + sqlc.arg(shields)::int,
    updated_at = now()
WHERE user_id = sqlc.arg(user_id);

-- name: AddFrame :execrows
INSERT INTO user_frames (user_id, frame_key, bought_at)
VALUES ($1, $2, $3)
ON CONFLICT DO NOTHING;

-- name: OwnsFrame :one
SELECT EXISTS (SELECT 1 FROM user_frames WHERE user_id = $1 AND frame_key = $2);

-- name: SetFrame :exec
UPDATE profiles
SET frame      = sqlc.narg(frame),
    updated_at = now()
WHERE user_id = sqlc.arg(user_id);
