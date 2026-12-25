-- name: Notify :exec
-- One notification for each of the players, and the push that tells their phones.
WITH told AS (
    INSERT INTO notifications (user_id, kind, actor_id, ref, title_bn, title_en, body_bn, body_en, created_at)
        SELECT unnest(sqlc.arg(user_ids)::uuid[]),
               sqlc.arg(kind),
               sqlc.narg(actor_id),
               sqlc.narg(ref),
               sqlc.arg(title_bn),
               sqlc.arg(title_en),
               sqlc.arg(body_bn),
               sqlc.arg(body_en),
               sqlc.arg(created_at)
        RETURNING id, user_id, title_bn)
INSERT
INTO push_outbox (kind, user_id, title_bn, opens, notification_id)
SELECT sqlc.arg(push_switch)::text, told.user_id, told.title_bn, sqlc.arg(opens)::text, told.id
FROM told;

-- name: ListNotifications :many
-- The newest notifications of a player. Those of a player who left are not shown.
SELECT n.id,
       n.kind,
       n.ref,
       n.title_bn,
       n.title_en,
       n.body_bn,
       n.body_en,
       n.created_at,
       (n.read_at IS NOT NULL)::bool AS read,
       n.actor_id,
       a.display_name                AS actor_name,
       a.avatar                      AS actor_avatar,
       a.frame                       AS actor_frame,
       (CASE n.kind
            WHEN 'friend_request' THEN EXISTS (SELECT 1
                                               FROM friendships f
                                               WHERE f.requester_id = n.actor_id
                                                 AND f.addressee_id = n.user_id
                                                 AND f.accepted_at IS NULL)
            WHEN 'duel_invite' THEN EXISTS (SELECT 1
                                            FROM duels d
                                            WHERE d.code = n.ref
                                              AND d.accepted_at IS NULL
                                              AND d.settled_at IS NULL
                                              AND d.expires_at > sqlc.arg(now)::timestamptz)
            ELSE false END)::bool    AS actionable
FROM notifications n
         LEFT JOIN profiles a ON a.user_id = n.actor_id
WHERE n.user_id = sqlc.arg(user_id)
  AND n.created_at >= sqlc.arg(since)
  AND (n.actor_id IS NULL OR EXISTS (SELECT 1 FROM users u WHERE u.id = n.actor_id AND u.status = 'active'))
ORDER BY n.created_at DESC, n.id DESC
LIMIT sqlc.arg(max_count);

-- name: CountUnreadNotifications :one
SELECT count(*)::int
FROM notifications n
WHERE n.user_id = sqlc.arg(user_id)
  AND n.read_at IS NULL
  AND n.created_at >= sqlc.arg(since)
  AND (n.actor_id IS NULL OR EXISTS (SELECT 1 FROM users u WHERE u.id = n.actor_id AND u.status = 'active'));

-- name: ReadNotifications :exec
UPDATE notifications
SET read_at = sqlc.arg(read_at)::timestamptz
WHERE user_id = sqlc.arg(user_id)
  AND read_at IS NULL;

-- name: DeleteNotificationsOf :exec
-- Takes back what one player's action told another, with the push that has not left yet.
DELETE
FROM notifications
WHERE user_id = ANY (sqlc.arg(user_ids)::uuid[])
  AND kind = sqlc.arg(kind)
  AND actor_id = sqlc.arg(actor_id)::uuid
  AND ref = sqlc.arg(ref)::text;

-- name: DeleteNotificationsBetween :exec
-- After a block neither player keeps a notification of the other.
DELETE
FROM notifications
WHERE (user_id = sqlc.arg(one)::uuid AND actor_id = sqlc.arg(other)::uuid)
   OR (user_id = sqlc.arg(other)::uuid AND actor_id = sqlc.arg(one)::uuid);

-- name: DeleteClassNotifications :exec
-- Notifications of a class that can no longer be opened: by one player, or by anyone when user_id is empty.
DELETE
FROM notifications
WHERE ref = sqlc.arg(ref)::text
  AND kind IN ('class_joined', 'class_work', 'class_note', 'class_due')
  AND (sqlc.narg(user_id)::uuid IS NULL OR user_id = sqlc.narg(user_id)::uuid);

-- name: DeleteOldNotifications :exec
DELETE
FROM notifications
WHERE created_at < $1;

-- name: LockPersonalPushes :many
-- The pushes of notifications that have not left yet.
SELECT o.id        AS outbox_id,
       o.kind      AS push_switch,
       o.opens,
       n.id,
       n.user_id,
       n.kind,
       n.actor_id,
       n.ref,
       n.title_bn,
       n.title_en,
       n.body_bn,
       n.body_en,
       n.created_at,
       n.read_at
FROM push_outbox o
         JOIN notifications n ON n.id = o.notification_id
ORDER BY o.id
LIMIT sqlc.arg(max_rows)
    FOR UPDATE OF o SKIP LOCKED;

-- name: ListPersonalPushTokens :many
-- The phones of one player, unless they had their pushes about other players for today.
SELECT d.fcm_token::text AS token
FROM users u
         JOIN devices d ON d.user_id = u.id AND d.fcm_token IS NOT NULL
         LEFT JOIN push_counts c ON c.user_id = u.id AND c.day = sqlc.arg(today)::date
WHERE u.id = sqlc.arg(user_id)
  AND u.status = 'active'
  AND u.deleted_at IS NULL
  AND COALESCE(c.personal, 0) < sqlc.arg(daily_limit)::int;

-- name: CountPersonalPush :exec
INSERT INTO push_counts (user_id, day, sent, personal)
VALUES (sqlc.arg(user_id), sqlc.arg(today)::date, 0, 1)
ON CONFLICT (user_id, day) DO UPDATE SET personal = push_counts.personal + 1;
