-- The classes teachers opened, as the admin panel shows them.
-- A class counts as reported while a player's report about its teacher is open.

-- name: AdminCountClasses :one
SELECT (SELECT count(*) FROM classes)::int       AS classes,
       (SELECT count(*) FROM class_members)::int AS students,
       (SELECT count(DISTINCT m.class_id)
        FROM class_members m
        WHERE EXISTS (SELECT 1
                      FROM round_attempts a
                      WHERE a.user_id = m.user_id
                        AND a.submitted_at >= sqlc.arg(since)::timestamptz))::int AS active,
       (SELECT count(*)
        FROM class_members m
        WHERE EXISTS (SELECT 1
                      FROM round_attempts a
                      WHERE a.user_id = m.user_id
                        AND a.submitted_at >= sqlc.arg(since)::timestamptz))::int AS students_played,
       (SELECT count(*)
        FROM classes c
        WHERE EXISTS (SELECT 1
                      FROM player_reports r
                      WHERE r.reported_id = c.teacher_id
                        AND r.resolved_at IS NULL))::int                        AS reported;

-- name: AdminListClasses :many
-- Reported classes first, then the largest. The work shown is what is due next,
-- or else what was due last.
SELECT c.id,
       c.name,
       c.school,
       c.code,
       c.created_at,
       c.teacher_id,
       p.display_name                                                         AS teacher_name,
       p.username                                                             AS teacher_username,
       (SELECT count(*) FROM class_members m WHERE m.class_id = c.id)::int    AS students,
       (SELECT count(DISTINCT m.user_id)
        FROM class_members m
                 JOIN round_attempts a ON a.user_id = m.user_id AND a.submitted_at >= sqlc.arg(since)::timestamptz
        WHERE m.class_id = c.id)::int                                         AS played,
       COALESCE(work.level_number, 0)::int                                    AS level_number,
       -- The day counts only for a class that has work.
       COALESCE(work.due_on, '0001-01-01'::date)::date                        AS due_on,
       EXISTS (SELECT 1
               FROM player_reports r
               WHERE r.reported_id = c.teacher_id
                 AND r.resolved_at IS NULL)::bool                             AS reported
FROM classes c
         JOIN profiles p ON p.user_id = c.teacher_id
         LEFT JOIN LATERAL (SELECT a.level_number, a.due_on
                            FROM class_assignments a
                            WHERE a.class_id = c.id
                            ORDER BY (a.due_on >= sqlc.arg(today)::date) DESC,
                                     CASE WHEN a.due_on >= sqlc.arg(today)::date THEN a.due_on END,
                                     a.due_on DESC
                            LIMIT 1) work ON true
WHERE sqlc.narg(class_id)::uuid IS NULL
   OR c.id = sqlc.narg(class_id)::uuid
ORDER BY reported DESC, students DESC, c.id
LIMIT sqlc.arg(max_rows) OFFSET sqlc.arg(skip);

-- name: AdminClassAverageScore :one
-- The average number of right answers in the rounds the students finished since the week began.
SELECT COALESCE(avg(a.correct_count), 0)::float8 AS average_score
FROM class_members m
         JOIN round_attempts a ON a.user_id = m.user_id
WHERE m.class_id = sqlc.arg(class_id)
  AND a.submitted_at >= sqlc.arg(since)::timestamptz;

-- name: AdminClassMostMissed :many
-- The questions the class gets wrong most, over every level: of the students who
-- have seen a question, the share whose last answer was wrong.
SELECT q.id,
       q.prompt_bn,
       count(*)::int                                       AS seen,
       count(*) FILTER (WHERE s.last_correct = false)::int AS wrong
FROM class_members m
         JOIN user_seen_questions s ON s.user_id = m.user_id
         JOIN questions q ON q.id = s.question_id
WHERE m.class_id = sqlc.arg(class_id)
GROUP BY q.id, q.prompt_bn
HAVING count(*) FILTER (WHERE s.last_correct = false) > 0
ORDER BY (count(*) FILTER (WHERE s.last_correct = false))::float8 / count(*) DESC, wrong DESC, q.id
LIMIT sqlc.arg(max_rows);

-- name: AdminListClassReports :many
-- The open reports about the teacher of a class, the latest first.
SELECT r.id, r.reason, r.note, r.created_at
FROM player_reports r
         JOIN classes c ON c.teacher_id = r.reported_id
WHERE c.id = sqlc.arg(class_id)
  AND r.resolved_at IS NULL
ORDER BY r.created_at DESC, r.id
LIMIT sqlc.arg(max_rows);

-- name: AdminLockClass :one
SELECT c.id, c.name, c.school, c.teacher_id
FROM classes c
WHERE c.id = $1
    FOR UPDATE;

-- name: AdminResolveTeacherReports :execrows
UPDATE player_reports
SET resolved_at = sqlc.arg(now)::timestamptz
WHERE reported_id = sqlc.arg(teacher_id)
  AND resolved_at IS NULL;

-- name: AdminDeleteClass :exec
DELETE
FROM classes
WHERE id = $1;

-- name: AdminInsertPersonalNotice :exec
-- A message in the inbox of one player.
INSERT INTO announcements (user_id, kind, title_bn, summary_bn, body_bn, publish_at)
VALUES (sqlc.arg(user_id), 'news', sqlc.arg(title_bn), sqlc.arg(summary_bn), sqlc.arg(body_bn), sqlc.arg(now));
