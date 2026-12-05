-- name: AdminInsertQuestionImport :one
INSERT INTO question_imports (member_id, file_name, row_count, good_rows, problems, created_at)
VALUES (sqlc.arg(member_id), sqlc.arg(file_name), sqlc.arg(row_count), sqlc.arg(good_rows), sqlc.arg(problems),
        sqlc.arg(now)::timestamptz)
RETURNING *;

-- name: AdminDeleteOpenQuestionImports :exec
-- A member works on one file at a time: a new upload replaces the one that waited.
DELETE
FROM question_imports
WHERE member_id = sqlc.arg(member_id)
  AND imported_at IS NULL;

-- name: AdminGetOpenQuestionImport :one
SELECT *
FROM question_imports
WHERE member_id = sqlc.arg(member_id)
  AND imported_at IS NULL
ORDER BY created_at DESC
LIMIT 1;

-- name: AdminGetQuestionImport :one
SELECT *
FROM question_imports
WHERE id = sqlc.arg(id)
  AND member_id = sqlc.arg(member_id);

-- name: AdminLockOpenQuestionImport :one
SELECT *
FROM question_imports
WHERE id = sqlc.arg(id)
  AND member_id = sqlc.arg(member_id)
  AND imported_at IS NULL
    FOR UPDATE;

-- name: AdminFinishQuestionImport :exec
-- The rows are questions now, so the copy in the import is dropped.
UPDATE question_imports
SET imported_at = sqlc.arg(now)::timestamptz,
    good_rows   = '[]'
WHERE id = sqlc.arg(id);

-- name: AdminDeleteOpenQuestionImport :exec
DELETE
FROM question_imports
WHERE id = sqlc.arg(id)
  AND member_id = sqlc.arg(member_id)
  AND imported_at IS NULL;

-- name: AdminListLevelNumbers :many
SELECT number
FROM levels;

-- name: AdminListSourceNames :many
SELECT id, title_bn, url
FROM sources;

-- name: AdminListOfficeNames :many
SELECT key, name_bn, name_en
FROM offices;

-- name: AdminListQuestionPrompts :many
-- The texts of every question that is not retired, to spot a question that is written twice.
SELECT number, prompt_bn
FROM questions
WHERE status <> 'retired';
