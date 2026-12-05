-- name: AdminListPushes :many
-- The one-off pushes, those still waiting first and then the newest.
SELECT p.id,
       p.title_bn,
       p.audience,
       p.opens,
       p.send_at,
       p.sent_at,
       p.reached,
       COALESCE(m.name, '')::text AS written_by
FROM pushes p
         LEFT JOIN admin_members m ON m.id = p.written_by
WHERE sqlc.narg(push_id)::uuid IS NULL
   OR p.id = sqlc.narg(push_id)
ORDER BY (p.sent_at IS NULL) DESC, p.send_at DESC, p.id DESC
LIMIT sqlc.arg(max_rows);

-- name: AdminInsertPush :one
INSERT INTO pushes (title_bn, audience, opens, send_at, written_by)
VALUES (sqlc.arg(title_bn), sqlc.arg(audience), sqlc.arg(opens), sqlc.arg(send_at)::timestamptz, sqlc.arg(written_by))
RETURNING id;

-- name: AdminLockPush :one
SELECT id, title_bn, sent_at
FROM pushes
WHERE id = $1
    FOR UPDATE;

-- name: AdminDeletePush :exec
DELETE
FROM pushes
WHERE id = $1;

-- name: AdminCountPushReach :one
-- The players of an audience who have a phone that takes pushes.
SELECT count(*)::int
FROM users u
         JOIN profiles p ON p.user_id = u.id
WHERE u.status = 'active'
  AND u.deleted_at IS NULL
  AND EXISTS (SELECT 1 FROM devices d WHERE d.user_id = u.id AND d.fcm_token IS NOT NULL)
  AND (sqlc.arg(audience)::text = 'all'
    OR (sqlc.arg(audience)::text = 'streak_7' AND p.streak_current >= 7)
    OR (sqlc.arg(audience)::text = 'idle_today' AND p.last_played_date IS DISTINCT FROM sqlc.arg(today)::date)
    OR (sqlc.arg(audience)::text = 'teachers' AND EXISTS (SELECT 1 FROM classes c WHERE c.teacher_id = u.id)));

-- name: AdminListPushTokensOfEmail :many
-- The phones of the player account that signs in with an e-mail, for a test push.
SELECT d.fcm_token::text
FROM user_identities i
         JOIN users u ON u.id = i.user_id
         JOIN devices d ON d.user_id = u.id
WHERE lower(i.email) = lower(sqlc.arg(email)::text)
  AND u.deleted_at IS NULL
  AND d.fcm_token IS NOT NULL;
