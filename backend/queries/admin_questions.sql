-- Questions, the review queue and the offices list of the admin panel.
-- A question belongs to a level or to a special day. Its level number reads 0 when it belongs to a special day.

-- name: AdminCountQuestions :one
SELECT count(*) FILTER (WHERE status <> 'retired')::int  AS total,
       count(*) FILTER (WHERE status = 'published')::int AS approved
FROM questions;

-- name: AdminListQuestions :many
-- Retired questions show only when the status filter asks for them.
SELECT q.id,
       q.number,
       q.prompt_bn,
       q.type,
       q.status,
       q.origin,
       q.needs_recheck,
       q.area_note,
       q.times_answered,
       q.times_correct,
       COALESCE(l.number, 0)::int     AS level_number,
       q.event_key,
       COALESCE(s.title_bn, '')::text AS source_title,
       count(*) OVER ()::int          AS matching
FROM questions q
         LEFT JOIN levels l ON l.id = q.level_id
         LEFT JOIN sources s ON s.id = q.source_id
WHERE (sqlc.narg(search)::text IS NULL OR strpos(q.prompt_bn, sqlc.narg(search)::text) > 0)
  AND (sqlc.narg(question_number)::int IS NULL OR q.number = sqlc.narg(question_number)::int)
  AND (sqlc.narg(level_number)::int IS NULL OR l.number = sqlc.narg(level_number)::int)
  AND (sqlc.narg(event_key)::text IS NULL OR q.event_key = sqlc.narg(event_key)::text)
  AND (sqlc.narg(type)::question_type IS NULL OR q.type = sqlc.narg(type)::question_type)
  AND (q.status = sqlc.narg(status)::question_status
    OR (sqlc.narg(status)::question_status IS NULL AND q.status <> 'retired'))
  AND (sqlc.narg(office_key)::text IS NULL OR q.office_key = sqlc.narg(office_key)::text)
  AND (sqlc.narg(source_id)::uuid IS NULL OR q.source_id = sqlc.narg(source_id)::uuid)
  AND (NOT sqlc.arg(with_area_note)::bool OR q.area_note <> '')
  AND (NOT sqlc.arg(to_recheck)::bool OR q.needs_recheck)
ORDER BY q.number DESC
LIMIT sqlc.arg(max_rows) OFFSET sqlc.arg(skip);

-- name: AdminGetQuestion :one
SELECT sqlc.embed(q),
       COALESCE(l.number, 0)::int     AS level_number,
       COALESCE(l.title_bn, '')::text AS level_title_bn,
       -- A special day is about the state and its history, and is checked as carefully.
       COALESCE(l.topic::text, 'state')::text AS level_topic,
       COALESCE(s.title_bn, '')::text AS source_title,
       COALESCE(s.url, '')::text      AS source_url,
       COALESCE(w.name, '')::text     AS written_by_name,
       COALESCE(a.name, '')::text     AS assigned_to_name,
       COALESCE(f.name, '')::text     AS first_approval_name
FROM questions q
         LEFT JOIN levels l ON l.id = q.level_id
         LEFT JOIN sources s ON s.id = q.source_id
         LEFT JOIN admin_members w ON w.id = q.written_by
         LEFT JOIN admin_members a ON a.id = q.assigned_to
         LEFT JOIN admin_members f ON f.id = q.first_approval
WHERE q.id = $1;

-- name: AdminLockQuestion :one
SELECT sqlc.embed(q),
       COALESCE(l.number, 0)::int             AS level_number,
       COALESCE(l.topic::text, 'state')::text AS level_topic
FROM questions q
         LEFT JOIN levels l ON l.id = q.level_id
WHERE q.id = $1
    FOR UPDATE OF q;

-- name: AdminSourceExists :one
SELECT EXISTS (SELECT 1 FROM sources WHERE id = $1);

-- name: AdminSubjectExists :one
SELECT EXISTS (SELECT 1 FROM subjects WHERE key = $1);

-- name: AdminListSubjectNames :many
SELECT key, name_bn, name_en
FROM subjects;

-- name: AdminOfficeExists :one
SELECT EXISTS (SELECT 1 FROM offices WHERE key = $1);

-- name: AdminInsertQuestion :one
INSERT INTO questions (level_id, event_key, type, prompt_bn, prompt_en, explanation_bn, action_card, difficulty,
                       source_id, source_ref, source_quote, office_key, area_note, checked_on,
                       origin, written_by, subject_id, created_at, updated_at)
VALUES (sqlc.narg(level_id)::int, sqlc.narg(event_key)::text, sqlc.arg(type), sqlc.arg(prompt_bn), sqlc.narg(prompt_en), sqlc.arg(explanation_bn),
        sqlc.narg(action_card), sqlc.arg(difficulty),
        sqlc.narg(source_id), sqlc.arg(source_ref), sqlc.arg(source_quote), sqlc.narg(office_key),
        sqlc.arg(area_note), sqlc.narg(checked_on),
        sqlc.arg(origin), sqlc.narg(written_by),
        (SELECT s.id FROM subjects s WHERE s.key = sqlc.narg(subject_key)::text), sqlc.arg(now), sqlc.arg(now))
RETURNING id, number;

-- name: AdminUpdateQuestion :exec
-- Saves a new version. The version waits for its approvals again, whoever gave one before.
UPDATE questions
SET level_id       = sqlc.narg(level_id)::int,
    event_key      = sqlc.narg(event_key)::text,
    type           = sqlc.arg(type),
    prompt_bn      = sqlc.arg(prompt_bn),
    prompt_en      = sqlc.narg(prompt_en),
    explanation_bn = sqlc.arg(explanation_bn),
    action_card    = sqlc.narg(action_card),
    difficulty     = sqlc.arg(difficulty),
    source_id      = sqlc.narg(source_id),
    source_ref     = sqlc.arg(source_ref),
    source_quote   = sqlc.arg(source_quote),
    office_key     = sqlc.narg(office_key),
    area_note      = sqlc.arg(area_note),
    checked_on     = sqlc.narg(checked_on),
    -- A request without a subject keeps the one the question has.
    subject_id     = CASE
                         WHEN sqlc.narg(subject_key)::text IS NULL THEN subject_id
                         ELSE (SELECT s.id FROM subjects s WHERE s.key = sqlc.narg(subject_key)::text)
        END,
    status         = sqlc.arg(status),
    version        = version + 1,
    written_by     = sqlc.narg(written_by),
    first_approval = NULL,
    published_at   = NULL,
    updated_at     = sqlc.arg(now)
WHERE questions.id = sqlc.arg(id);

-- name: AdminListQuestionItems :many
SELECT *
FROM question_items
WHERE question_id = $1
ORDER BY sort_order, id;

-- name: AdminInsertQuestionItem :exec
INSERT INTO question_items (question_id, text_bn, sort_order, is_correct, correct_position, pair_key, pair_side)
VALUES ($1, $2, $3, $4, $5, $6, $7);

-- name: AdminUpdateQuestionItem :exec
UPDATE question_items
SET text_bn          = $2,
    sort_order       = $3,
    is_correct       = $4,
    correct_position = $5,
    pair_key         = $6,
    pair_side        = $7
WHERE id = $1;

-- name: AdminDeleteQuestionItems :exec
DELETE
FROM question_items
WHERE id = ANY (sqlc.arg(ids)::uuid[]);

-- name: AdminSendQuestionToReview :exec
UPDATE questions
SET status         = 'in_review',
    submitted_at   = sqlc.arg(now)::timestamptz,
    review_note    = '',
    assigned_to    = NULL,
    first_approval = NULL,
    updated_at     = sqlc.arg(now)::timestamptz
WHERE id = sqlc.arg(id);

-- name: AdminAssignQuestion :exec
UPDATE questions
SET assigned_to = sqlc.arg(member_id),
    updated_at  = sqlc.arg(now)
WHERE id = sqlc.arg(id);

-- name: AdminGiveFirstApproval :exec
-- A question of a law level goes back to the queue for its second reviewer.
UPDATE questions
SET first_approval = sqlc.arg(member_id),
    assigned_to    = NULL,
    updated_at     = sqlc.arg(now)
WHERE id = sqlc.arg(id);

-- name: AdminApproveQuestion :exec
-- The reviewer compared the answer with the source, so the check is as fresh as the approval.
UPDATE questions
SET status        = 'published',
    published_at  = sqlc.arg(now)::timestamptz,
    checked_on    = sqlc.arg(today),
    needs_recheck = false,
    assigned_to   = NULL,
    review_note   = '',
    updated_at    = sqlc.arg(now)::timestamptz
WHERE id = sqlc.arg(id);

-- name: AdminMoveQuestionOutOfReview :exec
-- Back to a draft with the reviewer's note, or out of the game as retired.
UPDATE questions
SET status         = sqlc.arg(status),
    review_note    = sqlc.arg(review_note),
    assigned_to    = NULL,
    first_approval = NULL,
    submitted_at   = NULL,
    published_at   = NULL,
    updated_at     = sqlc.arg(now)
WHERE id = sqlc.arg(id);

-- name: AdminInsertQuestionHistory :exec
INSERT INTO question_history (question_id, version, action, member_id, member_name, member_role, note, created_at)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8);

-- name: AdminListQuestionHistory :many
SELECT version, action, member_name, note, created_at
FROM question_history
WHERE question_id = $1
ORDER BY id DESC;

-- name: AdminCountReviewQueue :one
SELECT count(*)::int
FROM questions
WHERE status = 'in_review';

-- name: AdminListReviewQueue :many
SELECT q.id,
       q.prompt_bn,
       q.origin,
       COALESCE(q.submitted_at, q.updated_at)::timestamptz AS submitted_at,
       q.assigned_to,
       (q.first_approval IS NOT NULL)::bool                AS first_approved,
       COALESCE(l.number, 0)::int                          AS level_number,
       q.event_key,
       COALESCE(a.name, '')::text                          AS assigned_to_name
FROM questions q
         LEFT JOIN levels l ON l.id = q.level_id
         LEFT JOIN admin_members a ON a.id = q.assigned_to
WHERE q.status = 'in_review'
ORDER BY COALESCE(q.submitted_at, q.updated_at), q.number
LIMIT sqlc.arg(max_rows);

-- name: AdminListOffices :many
SELECT o.key,
       o.name_bn,
       o.name_en,
       o.summary_en,
       o.hotline,
       o.level_number,
       o.is_active,
       (SELECT count(*) FROM user_offices uo WHERE uo.office_key = o.key)::int AS unlocked_by
FROM offices o
ORDER BY o.sort_order, o.key;

-- name: AdminGetOffice :one
SELECT sqlc.embed(o),
       (SELECT count(*) FROM user_offices uo WHERE uo.office_key = o.key)::int AS unlocked_by
FROM offices o
WHERE o.key = $1;

-- name: AdminInsertOffice :execrows
-- A new office goes to the end of the directory. Nothing is added when the key is taken.
INSERT INTO offices (key, level_number, name_bn, name_en, summary_bn, summary_en, reach_bn, reach_en,
                     serves_city, serves_union, rarity, does_bn, does_en, does_not_bn, does_not_en,
                     confused_with_bn, confused_with_en, when_title_bn, when_title_en, when_bn, when_en,
                     source_title_bn, source_title_en, source_url, hotline, is_active, sort_order)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17, $18, $19, $20, $21, $22, $23, $24,
        $25, $26, (SELECT COALESCE(max(sort_order), 0) + 10 FROM offices))
ON CONFLICT (key) DO NOTHING;

-- name: AdminUpdateOffice :execrows
UPDATE offices
SET level_number     = $2,
    name_bn          = $3,
    name_en          = $4,
    summary_bn       = $5,
    summary_en       = $6,
    reach_bn         = $7,
    reach_en         = $8,
    serves_city      = $9,
    serves_union     = $10,
    rarity           = $11,
    does_bn          = $12,
    does_en          = $13,
    does_not_bn      = $14,
    does_not_en      = $15,
    confused_with_bn = $16,
    confused_with_en = $17,
    when_title_bn    = $18,
    when_title_en    = $19,
    when_bn          = $20,
    when_en          = $21,
    source_title_bn  = $22,
    source_title_en  = $23,
    source_url       = $24,
    hotline          = $25,
    is_active        = $26
WHERE key = $1;
