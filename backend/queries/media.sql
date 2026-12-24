-- name: InsertMedia :one
INSERT INTO media (content_type, bytes)
VALUES ($1, $2)
RETURNING id;

-- name: GetMedia :one
SELECT content_type, bytes
FROM media
WHERE id = $1;

-- name: MediaExists :one
SELECT EXISTS (SELECT 1 FROM media WHERE id = $1);
