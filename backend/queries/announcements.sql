-- name: ListAnnouncements :many
-- A message published before the player joined counts as read: it was never news to them.
SELECT a.id,
       a.kind,
       a.title_bn,
       a.title_en,
       a.summary_bn,
       a.summary_en,
       a.body_bn,
       a.body_en,
       a.action,
       a.popup,
       a.publish_at,
       (r.user_id IS NOT NULL OR a.publish_at < u.created_at)::bool AS read
FROM announcements a
         JOIN users u ON u.id = sqlc.arg(user_id)
         LEFT JOIN announcement_reads r ON r.announcement_id = a.id AND r.user_id = u.id
WHERE a.publish_at <= sqlc.arg(now)
  AND a.publish_at > sqlc.arg(since)
  AND (a.expires_at IS NULL OR a.expires_at > sqlc.arg(now))
  AND (a.user_id IS NULL OR a.user_id = u.id)
  AND NOT a.draft
  AND (a.audience = 'all'
    OR (a.audience = 'signed_in' AND NOT u.is_guest)
    OR (a.audience = 'guests' AND u.is_guest)
    OR (a.audience = 'teachers' AND EXISTS (SELECT 1 FROM classes c WHERE c.teacher_id = u.id)))
ORDER BY a.pinned DESC, a.publish_at DESC, a.id DESC
LIMIT sqlc.arg(max_rows);

-- name: CanSeeAnnouncement :one
SELECT EXISTS (SELECT 1
               FROM announcements a
               WHERE a.id = sqlc.arg(id)
                 AND a.publish_at <= sqlc.arg(now)
                 AND NOT a.draft
                 AND (a.user_id IS NULL OR a.user_id = sqlc.arg(user_id)));

-- name: MarkAnnouncementRead :exec
INSERT INTO announcement_reads (user_id, announcement_id, read_at)
VALUES ($1, $2, $3)
ON CONFLICT DO NOTHING;

-- name: GetAppConfig :one
SELECT value
FROM app_config
WHERE key = $1;
