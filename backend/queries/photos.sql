-- name: CountPhotoUpload :one
-- Counts one more upload of today and says how many there were, and whether the player may upload at all.
UPDATE profiles
SET photo_uploads     = CASE WHEN photo_uploads_day = sqlc.arg(today)::date THEN photo_uploads + 1 ELSE 1 END,
    photo_uploads_day = sqlc.arg(today)::date
WHERE user_id = sqlc.arg(user_id)
RETURNING photo_uploads, photo_blocked_until;

-- name: InsertPhoto :one
INSERT INTO player_photos (user_id, bytes)
VALUES ($1, $2)
RETURNING id;

-- name: GetPhoto :one
-- The photo of a deleted or suspended player is no longer shown to anyone.
SELECT ph.bytes
FROM player_photos ph
         JOIN users u ON u.id = ph.user_id
WHERE ph.id = $1
  AND u.status = 'active';

-- name: OwnsPhoto :one
SELECT EXISTS (SELECT 1 FROM player_photos WHERE id = sqlc.arg(id) AND user_id = sqlc.arg(user_id));

-- name: DeleteUnusedPhotos :exec
-- Only the photo a player shows is kept, and the one that is about to be chosen.
DELETE
FROM player_photos ph
    USING profiles p
WHERE p.user_id = ph.user_id
  AND ph.user_id = sqlc.arg(user_id)
  AND ph.id IS DISTINCT FROM sqlc.narg(keep)::uuid
  AND p.avatar IS DISTINCT FROM 'photo/' || ph.id::text;

-- name: RemovePlayerPhoto :execrows
-- Takes the photo off the profile. The rows themselves go with DeleteUnusedPhotos.
UPDATE profiles
SET avatar              = NULL,
    photo_blocked_until = sqlc.arg(blocked_until),
    updated_at          = now()
WHERE user_id = sqlc.arg(user_id)
  AND avatar LIKE 'photo/%';
