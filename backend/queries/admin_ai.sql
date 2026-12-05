-- name: AdminGetAiDraftRun :one
SELECT r.*, l.number AS level_number
FROM ai_draft_runs r
         JOIN levels l ON l.id = r.level_id
WHERE r.member_id = sqlc.arg(member_id);

-- name: AdminLockAiDraftRun :one
SELECT status, started_at
FROM ai_draft_runs
WHERE member_id = sqlc.arg(member_id)
    FOR UPDATE;

-- name: AdminStartAiDraftRun :exec
INSERT INTO ai_draft_runs (member_id, source_id, level_id, section, types, wanted, status, started_at)
VALUES (sqlc.arg(member_id), sqlc.arg(source_id), sqlc.arg(level_id), sqlc.arg(section), sqlc.arg(types),
        sqlc.arg(wanted), 'running', sqlc.arg(now)::timestamptz)
ON CONFLICT (member_id) DO UPDATE
    SET source_id   = EXCLUDED.source_id,
        level_id    = EXCLUDED.level_id,
        section     = EXCLUDED.section,
        types       = EXCLUDED.types,
        wanted      = EXCLUDED.wanted,
        status      = 'running',
        failure     = '',
        started_at  = EXCLUDED.started_at,
        finished_at = NULL;

-- name: AdminFinishAiDraftRun :execrows
-- Only the run that was started at the given moment is finished, so an answer that
-- arrives late cannot end the run that replaced it.
UPDATE ai_draft_runs
SET status      = sqlc.arg(status),
    failure     = sqlc.arg(failure),
    finished_at = sqlc.arg(now)::timestamptz
WHERE member_id = sqlc.arg(member_id)
  AND started_at = sqlc.arg(started_at)::timestamptz
  AND status = 'running';

-- name: AdminDeleteUndecidedAiDrafts :exec
-- A new run clears the table of the member, except for the drafts they chose to keep.
DELETE
FROM ai_drafts
WHERE member_id = sqlc.arg(member_id)
  AND decision <> 'kept';

-- name: AdminInsertAiDraft :exec
INSERT INTO ai_drafts (member_id, source_id, level_id, draft, created_at)
VALUES (sqlc.arg(member_id), sqlc.arg(source_id), sqlc.arg(level_id), sqlc.arg(draft), sqlc.arg(now)::timestamptz);

-- name: AdminListAiDrafts :many
SELECT *
FROM ai_drafts
WHERE member_id = sqlc.arg(member_id)
ORDER BY created_at, id;

-- name: AdminLockAiDraft :one
SELECT *
FROM ai_drafts
WHERE id = sqlc.arg(id)
  AND member_id = sqlc.arg(member_id)
    FOR UPDATE;

-- name: AdminUpdateAiDraft :exec
UPDATE ai_drafts
SET draft    = sqlc.arg(draft),
    decision = sqlc.arg(decision)
WHERE id = sqlc.arg(id);

-- name: AdminLockKeptAiDrafts :many
SELECT *
FROM ai_drafts
WHERE member_id = sqlc.arg(member_id)
  AND decision = 'kept'
ORDER BY created_at, id
    FOR UPDATE;

-- name: AdminDeleteAiDrafts :exec
DELETE
FROM ai_drafts
WHERE id = ANY (sqlc.arg(ids)::uuid[]);
