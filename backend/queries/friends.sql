-- name: GetFriendCode :one
SELECT friend_code
FROM profiles
WHERE user_id = $1;

-- name: GetPlayerByFriendCode :one
SELECT p.user_id
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
WHERE p.friend_code = $1;

-- name: GetFriendship :one
-- The row of a pair of players, whoever asked.
SELECT requester_id, accepted_at
FROM friendships
WHERE (requester_id = sqlc.arg(one) AND addressee_id = sqlc.arg(other))
   OR (requester_id = sqlc.arg(other) AND addressee_id = sqlc.arg(one));

-- name: InsertFriendship :execrows
-- Does nothing when the pair already has a row, which the caller then reads.
INSERT INTO friendships (requester_id, addressee_id, requested_at, accepted_at)
VALUES (sqlc.arg(requester_id), sqlc.arg(addressee_id), sqlc.arg(requested_at), sqlc.narg(accepted_at))
ON CONFLICT DO NOTHING;

-- name: AcceptFriendship :execrows
UPDATE friendships
SET accepted_at = sqlc.arg(accepted_at)
WHERE accepted_at IS NULL
  AND ((requester_id = sqlc.arg(one) AND addressee_id = sqlc.arg(other))
    OR (requester_id = sqlc.arg(other) AND addressee_id = sqlc.arg(one)));

-- name: DeleteFriendship :exec
DELETE
FROM friendships
WHERE (requester_id = sqlc.arg(one) AND addressee_id = sqlc.arg(other))
   OR (requester_id = sqlc.arg(other) AND addressee_id = sqlc.arg(one));

-- name: CountFriends :one
SELECT count(*)::int
FROM friendships
WHERE accepted_at IS NOT NULL
  AND (requester_id = sqlc.arg(user_id) OR addressee_id = sqlc.arg(user_id));

-- name: ListFriends :many
-- The player's friends, the busiest of this week first.
SELECT p.user_id,
       p.username,
       p.display_name,
       p.avatar,
       p.frame,
       d.name_bn               AS district_bn,
       d.name_en               AS district_en,
       p.current_level,
       p.streak_current,
       p.last_played_date,
       COALESCE(w.xp, 0)::int  AS week_xp
FROM friendships f
         JOIN profiles p ON p.user_id = (CASE
                                             WHEN f.requester_id = sqlc.arg(user_id) THEN f.addressee_id
                                             ELSE f.requester_id END)
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN weekly_xp w ON w.user_id = p.user_id AND w.week_start = sqlc.arg(week_start)
WHERE f.accepted_at IS NOT NULL
  AND (f.requester_id = sqlc.arg(user_id) OR f.addressee_id = sqlc.arg(user_id))
ORDER BY week_xp DESC, p.user_id;

-- name: ListFriendRequests :many
-- The requests waiting for the player's answer, the newest first.
SELECT p.user_id,
       p.username,
       p.display_name,
       p.avatar,
       p.frame,
       d.name_bn               AS district_bn,
       d.name_en               AS district_en,
       p.current_level,
       p.streak_current,
       p.last_played_date,
       COALESCE(w.xp, 0)::int  AS week_xp
FROM friendships f
         JOIN profiles p ON p.user_id = f.requester_id
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN weekly_xp w ON w.user_id = p.user_id AND w.week_start = sqlc.arg(week_start)
WHERE f.accepted_at IS NULL
  AND f.addressee_id = sqlc.arg(user_id)
ORDER BY f.requested_at DESC, p.user_id;

-- name: SearchPlayers :many
-- Players whose username starts with the words typed, or whose name holds them.
-- A player on either side of a block is never found.
SELECT p.user_id,
       p.username,
       p.display_name,
       p.avatar,
       p.frame,
       d.name_bn AS district_bn,
       d.name_en AS district_en,
       p.current_level
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
WHERE p.user_id <> sqlc.arg(user_id)
  AND (p.username LIKE sqlc.arg(username_prefix)::text OR p.display_name ILIKE sqlc.arg(name_pattern)::text)
  AND NOT EXISTS (SELECT 1
                  FROM player_blocks b
                  WHERE (b.user_id = sqlc.arg(user_id) AND b.blocked_id = p.user_id)
                     OR (b.user_id = p.user_id AND b.blocked_id = sqlc.arg(user_id)))
ORDER BY (p.username = sqlc.arg(exact_username)::text) DESC, p.username
LIMIT sqlc.arg(max_count);

-- name: ListFriendLeaders :many
-- The player and their friends by the XP of this week.
SELECT p.user_id,
       COALESCE(w.xp, 0)::int AS xp,
       p.display_name,
       p.avatar,
       d.name_bn              AS district_bn,
       d.name_en              AS district_en
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN weekly_xp w ON w.user_id = p.user_id AND w.week_start = sqlc.arg(week_start)
WHERE p.user_id = sqlc.arg(user_id)
   OR p.user_id IN (SELECT (CASE WHEN f.requester_id = sqlc.arg(user_id) THEN f.addressee_id ELSE f.requester_id END)
                    FROM friendships f
                    WHERE f.accepted_at IS NOT NULL
                      AND (f.requester_id = sqlc.arg(user_id) OR f.addressee_id = sqlc.arg(user_id)))
ORDER BY xp DESC, p.user_id;

-- name: GetBlocks :one
-- Which of two players has blocked the other.
SELECT EXISTS (SELECT 1 FROM player_blocks b WHERE b.user_id = sqlc.arg(user_id) AND b.blocked_id = sqlc.arg(other_id)) AS by_me,
       EXISTS (SELECT 1 FROM player_blocks b WHERE b.user_id = sqlc.arg(other_id) AND b.blocked_id = sqlc.arg(user_id)) AS by_them;

-- name: InsertBlock :exec
INSERT INTO player_blocks (user_id, blocked_id)
VALUES ($1, $2)
ON CONFLICT DO NOTHING;

-- name: DeleteBlock :exec
DELETE
FROM player_blocks
WHERE user_id = $1
  AND blocked_id = $2;

-- name: InsertPlayerReport :exec
-- A second report of the same player replaces the one that is still open.
INSERT INTO player_reports (reporter_id, reported_id, reason, note)
VALUES ($1, $2, $3, $4)
ON CONFLICT (reporter_id, reported_id) WHERE resolved_at IS NULL
    DO UPDATE SET reason     = EXCLUDED.reason,
                  note       = EXCLUDED.note,
                  created_at = now();

-- name: LockPlayerPair :exec
-- Asking, accepting, taking back, blocking and challenging run one at a time for two players.
SELECT pg_advisory_xact_lock(hashtextextended(LEAST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid)::text ||
                                              GREATEST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid)::text, 0));

-- name: ListSentFriendRequests :many
-- The requests the player sent that still wait, the newest first.
SELECT p.user_id,
       p.username,
       p.display_name,
       p.avatar,
       p.frame,
       d.name_bn               AS district_bn,
       d.name_en               AS district_en,
       p.current_level,
       p.streak_current,
       p.last_played_date,
       COALESCE(w.xp, 0)::int  AS week_xp
FROM friendships f
         JOIN profiles p ON p.user_id = f.addressee_id
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN weekly_xp w ON w.user_id = p.user_id AND w.week_start = sqlc.arg(week_start)
WHERE f.accepted_at IS NULL
  AND f.requester_id = sqlc.arg(user_id)
ORDER BY f.requested_at DESC, p.user_id;
