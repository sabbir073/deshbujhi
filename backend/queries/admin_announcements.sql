-- name: AdminListAnnouncements :many
-- The messages written for everyone, drafts first and then the newest. Personal notices are left out.
SELECT a.id,
       a.title_bn,
       a.body_bn,
       a.action,
       a.audience,
       a.popup,
       a.push,
       a.pinned,
       a.draft,
       a.publish_at,
       COALESCE(m.name, '')::text                                                      AS written_by,
       (SELECT count(*) FROM announcement_reads r WHERE r.announcement_id = a.id)::int AS readers
FROM announcements a
         LEFT JOIN admin_members m ON m.id = a.written_by
WHERE a.user_id IS NULL
  AND (sqlc.narg(announcement_id)::uuid IS NULL OR a.id = sqlc.narg(announcement_id))
ORDER BY a.draft DESC, a.publish_at DESC, a.id DESC
LIMIT sqlc.arg(max_rows);

-- name: AdminInsertAnnouncement :one
INSERT INTO announcements (kind, title_bn, summary_bn, body_bn, action, audience, popup, push, pinned, draft, publish_at, written_by)
VALUES (sqlc.arg(kind), sqlc.arg(title_bn), sqlc.arg(summary_bn), sqlc.arg(body_bn), sqlc.narg(action), sqlc.arg(audience),
        sqlc.arg(popup), sqlc.arg(push), sqlc.arg(pinned), sqlc.arg(draft), sqlc.arg(publish_at)::timestamptz, sqlc.arg(written_by))
RETURNING id;

-- name: AdminLockAnnouncement :one
SELECT id, title_bn, draft, publish_at
FROM announcements
WHERE id = $1
  AND user_id IS NULL
    FOR UPDATE;

-- name: AdminUpdateAnnouncement :exec
UPDATE announcements
SET kind       = sqlc.arg(kind),
    title_bn   = sqlc.arg(title_bn),
    summary_bn = sqlc.arg(summary_bn),
    body_bn    = sqlc.arg(body_bn),
    action     = sqlc.narg(action),
    audience   = sqlc.arg(audience),
    popup      = sqlc.arg(popup),
    push       = sqlc.arg(push),
    pinned     = sqlc.arg(pinned),
    draft      = sqlc.arg(draft),
    publish_at = sqlc.arg(publish_at)::timestamptz
WHERE id = sqlc.arg(id);

-- name: AdminDeleteAnnouncement :exec
DELETE
FROM announcements
WHERE id = $1;
