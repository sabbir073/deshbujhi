-- name: SetDevicePushToken :execrows
-- The push address of the player's phone. Empty when the phone takes no pushes.
UPDATE devices
SET fcm_token    = sqlc.narg(token),
    last_seen_at = now()
WHERE user_id = sqlc.arg(user_id)
  AND install_id = sqlc.arg(install_id);

-- name: ReleasePushToken :exec
-- A phone belongs to the account that used it last: its address leaves every other row.
UPDATE devices
SET fcm_token = NULL
WHERE fcm_token = sqlc.arg(token)::text
  AND NOT (user_id = sqlc.arg(user_id) AND install_id = sqlc.arg(install_id));

-- name: ForgetPushToken :exec
-- The push service says this address is dead: the app was removed or its data cleared.
UPDATE devices
SET fcm_token = NULL
WHERE fcm_token = sqlc.arg(token)::text;

-- name: LockDuePushes :many
-- The one-off pushes whose time has come. A push another worker holds is skipped.
SELECT id, title_bn, audience, opens
FROM pushes
WHERE sent_at IS NULL
  AND send_at <= sqlc.arg(now)::timestamptz
ORDER BY send_at, id
LIMIT sqlc.arg(max_rows)
    FOR UPDATE SKIP LOCKED;

-- name: ListPushTargets :many
-- The phones of an audience, without the players who had their pushes for today.
SELECT u.id AS user_id, d.fcm_token::text AS token
FROM users u
         JOIN profiles p ON p.user_id = u.id
         JOIN devices d ON d.user_id = u.id AND d.fcm_token IS NOT NULL
         LEFT JOIN push_counts c ON c.user_id = u.id AND c.day = sqlc.arg(today)::date
WHERE u.status = 'active'
  AND u.deleted_at IS NULL
  AND COALESCE(c.sent, 0) < sqlc.arg(daily_limit)::int
  AND (sqlc.arg(audience)::text = 'all'
    OR (sqlc.arg(audience)::text = 'streak_7' AND p.streak_current >= 7)
    OR (sqlc.arg(audience)::text = 'idle_today' AND p.last_played_date IS DISTINCT FROM sqlc.arg(today)::date)
    OR (sqlc.arg(audience)::text = 'teachers' AND EXISTS (SELECT 1 FROM classes k WHERE k.teacher_id = u.id))
    OR (sqlc.arg(audience)::text = 'signed_in' AND EXISTS (SELECT 1 FROM user_identities i WHERE i.user_id = u.id))
    OR (sqlc.arg(audience)::text = 'guests' AND NOT EXISTS (SELECT 1 FROM user_identities i WHERE i.user_id = u.id))
    -- A streak that ends at midnight unless the player plays today.
    OR (sqlc.arg(audience)::text = 'streak_at_risk' AND p.streak_current > 0
        AND p.last_played_date = sqlc.arg(today)::date - 1)
    -- A league week that is over and whose ending the player has not seen yet.
    OR (sqlc.arg(audience)::text = 'league_ended' AND EXISTS (SELECT 1
                                                              FROM league_members m
                                                              WHERE m.user_id = u.id
                                                                AND m.week_start < sqlc.arg(today)::date
                                                                AND m.settled_at IS NULL)));

-- name: ListPushTokensOfUser :many
-- The phones of one player, unless they had their pushes for today.
SELECT d.fcm_token::text AS token
FROM users u
         JOIN devices d ON d.user_id = u.id AND d.fcm_token IS NOT NULL
         LEFT JOIN push_counts c ON c.user_id = u.id AND c.day = sqlc.arg(today)::date
WHERE u.id = sqlc.arg(user_id)
  AND u.status = 'active'
  AND u.deleted_at IS NULL
  AND COALESCE(c.sent, 0) < sqlc.arg(daily_limit)::int;

-- name: CountPushes :exec
-- One more push today for each of the players.
INSERT INTO push_counts (user_id, day, sent)
SELECT unnest(sqlc.arg(user_ids)::uuid[]), sqlc.arg(today)::date, 1
ON CONFLICT (user_id, day) DO UPDATE SET sent = push_counts.sent + 1;

-- name: MarkPushSent :exec
UPDATE pushes
SET sent_at = sqlc.arg(sent_at)::timestamptz,
    reached = sqlc.arg(reached)
WHERE id = sqlc.arg(id);

-- name: DeleteOldPushCounts :exec
DELETE
FROM push_counts
WHERE day < sqlc.arg(before)::date;

-- name: EnqueuePush :exec
-- An automatic push for one player, or for everyone when user_id is empty.
INSERT INTO push_outbox (kind, user_id, title_bn, opens)
VALUES (sqlc.arg(kind), sqlc.narg(user_id), sqlc.arg(title_bn), sqlc.arg(opens));

-- name: EnqueuePushes :exec
-- The same automatic push for several players.
INSERT INTO push_outbox (kind, user_id, title_bn, opens)
SELECT sqlc.arg(kind), unnest(sqlc.arg(user_ids)::uuid[]), sqlc.arg(title_bn), sqlc.arg(opens);

-- name: LockPushOutbox :many
-- The pushes without a notification; LockPersonalPushes takes the others.
SELECT id, kind, user_id, title_bn, opens
FROM push_outbox
WHERE notification_id IS NULL
ORDER BY id
LIMIT sqlc.arg(max_rows)
    FOR UPDATE SKIP LOCKED;

-- name: DeletePushOutbox :exec
DELETE
FROM push_outbox
WHERE id = ANY (sqlc.arg(ids)::uuid[]);

-- name: ClaimPushRun :execrows
-- One row when this worker is the one to send today's push of the kind, none when it went out.
INSERT INTO push_runs (kind, day)
VALUES (sqlc.arg(kind), sqlc.arg(day)::date)
ON CONFLICT DO NOTHING;

-- name: DeleteOldPushRuns :exec
DELETE
FROM push_runs
WHERE day < sqlc.arg(before)::date;

-- name: LockAnnouncementPushes :many
-- The published messages that also go out as a push and have not yet.
SELECT id, title_bn, audience, action
FROM announcements
WHERE push
  AND push_sent_at IS NULL
  AND NOT draft
  AND user_id IS NULL
  AND publish_at <= sqlc.arg(now)::timestamptz
ORDER BY publish_at, id
LIMIT sqlc.arg(max_rows)
    FOR UPDATE SKIP LOCKED;

-- name: MarkAnnouncementPushed :exec
UPDATE announcements
SET push_sent_at = sqlc.arg(sent_at)::timestamptz
WHERE id = sqlc.arg(id);
