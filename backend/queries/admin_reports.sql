-- The reports queue of the admin panel: what players said is wrong with a question.
-- Reports are worked on question by question, so the queue lists questions.

-- name: AdminCountReportedQuestions :one
SELECT count(DISTINCT question_id) FILTER (WHERE status = 'open')::int      AS open,
       count(DISTINCT question_id) FILTER (WHERE status = 'resolved')::int  AS fixed,
       count(DISTINCT question_id) FILTER (WHERE status = 'dismissed')::int AS dismissed
FROM question_reports;

-- name: AdminListReportedQuestions :many
-- The questions with reports of one status, the latest reported first.
-- The reason shown is the one most players gave.
SELECT q.id,
       q.prompt_bn,
       q.pulled,
       count(*)::int                                          AS reports,
       (mode() WITHIN GROUP (ORDER BY r.reason))::report_reason AS reason
FROM question_reports r
         JOIN questions q ON q.id = r.question_id
WHERE r.status = sqlc.arg(status)::report_status
GROUP BY q.id
ORDER BY max(r.created_at) DESC, q.id
LIMIT sqlc.arg(max_rows);

-- name: AdminGetReportedQuestion :one
SELECT q.id,
       q.number,
       q.prompt_bn,
       q.pulled,
       q.needs_recheck,
       COALESCE(l.number, 0)::int                                                             AS level_number,
       COALESCE(s.title_bn, '')::text                                                         AS source_title,
       s.changed_at                                                                           AS source_changed_at,
       (SELECT count(*) FROM questions o WHERE o.source_id = q.source_id AND o.needs_recheck)::int AS source_flagged,
       (SELECT count(*) FROM question_reports r
        WHERE r.question_id = q.id AND r.status = sqlc.arg(status)::report_status)::int       AS reports
FROM questions q
         LEFT JOIN levels l ON l.id = q.level_id
         LEFT JOIN sources s ON s.id = q.source_id
WHERE q.id = sqlc.arg(id);

-- name: AdminListReportComments :many
-- What the players wrote, the latest first. A report without a note has nothing to read.
SELECT r.id, r.reason, r.detail, r.created_at, COALESCE(p.display_name, '')::text AS player_name
FROM question_reports r
         LEFT JOIN profiles p ON p.user_id = r.user_id
WHERE r.question_id = sqlc.arg(question_id)
  AND r.status = sqlc.arg(status)::report_status
  AND r.detail <> ''
ORDER BY r.created_at DESC, r.id
LIMIT sqlc.arg(max_rows);

-- name: AdminLockReportedQuestion :one
SELECT id, number, pulled
FROM questions
WHERE id = $1
    FOR UPDATE;

-- name: AdminSetQuestionPulled :exec
UPDATE questions
SET pulled = sqlc.arg(pulled)
WHERE id = sqlc.arg(id);

-- name: AdminCloseQuestionReports :many
-- Closes the open reports of a question and gives the players who sent them.
-- A player has one open report for a question at most, so nobody comes twice.
UPDATE question_reports
SET status     = sqlc.arg(status)::report_status,
    updated_at = sqlc.arg(now)::timestamptz
WHERE question_id = sqlc.arg(question_id)
  AND status = 'open'
RETURNING user_id;

-- name: AdminPayReporters :exec
UPDATE profiles
SET coins      = coins + sqlc.arg(coins)::int,
    updated_at = now()
WHERE user_id = ANY (sqlc.arg(user_ids)::uuid[]);

-- name: AdminInsertReportRewards :exec
INSERT INTO coin_transactions (user_id, amount, reason, ref_id)
SELECT reporter, sqlc.arg(coins)::int, 'report_reward', sqlc.arg(question_id)::uuid
FROM unnest(sqlc.arg(user_ids)::uuid[]) AS reporter;

-- name: AdminThankReporters :exec
-- A notice of their own for each player whose report led to a fix.
INSERT INTO announcements (user_id, kind, title_bn, title_en, summary_bn, summary_en, body_bn, body_en, publish_at)
SELECT reporter,
       'news',
       sqlc.arg(title_bn)::text,
       sqlc.arg(title_en)::text,
       sqlc.arg(summary_bn)::text,
       sqlc.arg(summary_en)::text,
       sqlc.arg(body_bn)::text,
       sqlc.arg(body_en)::text,
       sqlc.arg(now)::timestamptz
FROM unnest(sqlc.arg(user_ids)::uuid[]) AS reporter;
