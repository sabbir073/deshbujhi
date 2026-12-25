-- name: InsertClass :execrows
-- Nothing is inserted when the code is already taken.
INSERT INTO classes (code, teacher_id, name, school, show_board, created_at)
VALUES ($1, $2, $3, $4, $5, $6)
ON CONFLICT (code) DO NOTHING;

-- name: GetClassByCode :one
SELECT c.id,
       c.code,
       c.teacher_id,
       c.name,
       c.school,
       c.show_board,
       c.joining_open,
       c.note,
       p.display_name                                                        AS teacher_name,
       p.avatar                                                              AS teacher_avatar,
       (SELECT count(*) FROM class_members m WHERE m.class_id = c.id)::int   AS students
FROM classes c
         JOIN profiles p ON p.user_id = c.teacher_id
         JOIN users u ON u.id = c.teacher_id AND u.status = 'active'
WHERE c.code = $1;

-- name: GetClass :one
SELECT c.id,
       c.code,
       c.teacher_id,
       c.name,
       c.school,
       c.show_board,
       c.joining_open,
       c.note,
       p.display_name                                                        AS teacher_name,
       p.avatar                                                              AS teacher_avatar,
       (SELECT count(*) FROM class_members m WHERE m.class_id = c.id)::int   AS students
FROM classes c
         JOIN profiles p ON p.user_id = c.teacher_id
         JOIN users u ON u.id = c.teacher_id AND u.status = 'active'
WHERE c.id = $1;

-- name: LockClass :one
-- Held while students join, so a class never grows past its size.
SELECT id
FROM classes
WHERE id = $1
    FOR UPDATE;

-- name: CountClassesTaught :one
SELECT count(*)::int
FROM classes
WHERE teacher_id = $1;

-- name: ListClassesTaught :many
SELECT c.id,
       c.code,
       c.name,
       c.school,
       (SELECT count(*) FROM class_members m WHERE m.class_id = c.id)::int AS students
FROM classes c
WHERE c.teacher_id = $1
ORDER BY c.created_at DESC;

-- name: GetClassJoined :one
-- The class the player is a student of.
SELECT c.id,
       c.name,
       c.school,
       p.display_name                                                      AS teacher_name,
       (SELECT count(*) FROM class_members x WHERE x.class_id = c.id)::int AS students
FROM class_members m
         JOIN classes c ON c.id = m.class_id
         JOIN profiles p ON p.user_id = c.teacher_id
         JOIN users u ON u.id = c.teacher_id AND u.status = 'active'
WHERE m.user_id = $1;

-- name: IsClassMember :one
SELECT EXISTS (SELECT 1 FROM class_members WHERE class_id = $1 AND user_id = $2);

-- name: InsertClassMember :execrows
-- Nothing is inserted when the player is already a student of a class.
INSERT INTO class_members (class_id, user_id, joined_at)
VALUES ($1, $2, $3)
ON CONFLICT DO NOTHING;

-- name: LeaveHiddenClass :exec
-- Takes the player out of a class whose teacher is suspended or has left. Nobody can open such
-- a class any more, so the player could not leave it to join another.
DELETE
FROM class_members m
    USING classes c, users u
WHERE m.user_id = $1
  AND c.id = m.class_id
  AND u.id = c.teacher_id
  AND u.status <> 'active';

-- name: DeleteClassMember :execrows
DELETE
FROM class_members
WHERE class_id = $1
  AND user_id = $2;

-- name: UpdateClass :exec
UPDATE classes
SET show_board   = $2,
    joining_open = $3,
    note         = $4
WHERE id = $1;

-- name: SetClassCode :execrows
-- Nothing changes when the new code is already taken.
UPDATE classes c
SET code = sqlc.arg(code)
WHERE c.id = sqlc.arg(id)
  AND NOT EXISTS (SELECT 1 FROM classes x WHERE x.code = sqlc.arg(code));

-- name: DeleteClass :exec
DELETE
FROM classes
WHERE id = $1;

-- name: UpsertClassAssignment :exec
INSERT INTO class_assignments (class_id, level_number, due_on, created_at)
VALUES ($1, $2, $3, $4)
ON CONFLICT (class_id, level_number) DO UPDATE SET due_on = EXCLUDED.due_on;

-- name: GetClassAssignment :one
-- The work of the class: what is due next, or else what was due last.
SELECT a.level_number,
       a.due_on,
       l.id       AS level_id,
       l.title_bn,
       l.title_en,
       l.rounds
FROM class_assignments a
         JOIN levels l ON l.number = a.level_number
WHERE a.class_id = sqlc.arg(class_id)
ORDER BY (a.due_on >= sqlc.arg(today)::date) DESC,
         CASE WHEN a.due_on >= sqlc.arg(today)::date THEN a.due_on END,
         a.due_on DESC
LIMIT 1;

-- name: CountRoundsPassed :one
-- How many rounds of a level a player has passed at least once.
SELECT count(*)::int
FROM user_round_bests
WHERE user_id = $1
  AND level_id = $2
  AND first_passed_at IS NOT NULL;

-- name: ListClassBoard :many
-- The students by the XP of this week.
SELECT p.user_id,
       p.display_name,
       p.avatar,
       COALESCE(w.xp, 0)::int AS xp
FROM class_members m
         JOIN profiles p ON p.user_id = m.user_id
         JOIN users u ON u.id = m.user_id AND u.status = 'active'
         LEFT JOIN weekly_xp w ON w.user_id = m.user_id AND w.week_start = sqlc.arg(week_start)
WHERE m.class_id = sqlc.arg(class_id)
ORDER BY xp DESC, m.joined_at, p.user_id;

-- name: ListClassStudents :many
-- The students with how far each has come in a level, the furthest first.
SELECT p.user_id,
       p.display_name,
       p.avatar,
       (SELECT count(*)
        FROM user_round_bests b
        WHERE b.user_id = m.user_id
          AND b.level_id = sqlc.arg(level_id)
          AND b.first_passed_at IS NOT NULL)::int AS rounds_passed,
       COALESCE(w.xp, 0)::int                     AS week_xp
FROM class_members m
         JOIN profiles p ON p.user_id = m.user_id
         JOIN users u ON u.id = m.user_id AND u.status = 'active'
         LEFT JOIN weekly_xp w ON w.user_id = m.user_id AND w.week_start = sqlc.arg(week_start)
WHERE m.class_id = sqlc.arg(class_id)
ORDER BY rounds_passed DESC, week_xp DESC, m.joined_at, p.user_id;

-- name: GetClassWeek :one
-- How the class played since the week began: who played, and the average
-- score of the rounds they finished.
SELECT count(DISTINCT a.user_id)::int                AS played,
       COALESCE(avg(a.correct_count), 0)::float8     AS average_score
FROM class_members m
         JOIN round_attempts a ON a.user_id = m.user_id
WHERE m.class_id = sqlc.arg(class_id)
  AND a.submitted_at >= sqlc.arg(since);

-- name: CountClassPassed :one
-- How many students have passed a level.
SELECT count(*)::int
FROM class_members m
         JOIN user_level_progress g ON g.user_id = m.user_id
WHERE m.class_id = $1
  AND g.level_id = $2
  AND g.passed_at IS NOT NULL;

-- name: ListClassMostMissed :many
-- The questions of a level the class gets wrong most: of the students who
-- have seen a question, the share whose last answer was wrong.
SELECT q.id,
       q.prompt_bn,
       q.prompt_en,
       count(*)::int                                     AS seen,
       count(*) FILTER (WHERE s.last_correct = false)::int AS wrong
FROM class_members m
         JOIN user_seen_questions s ON s.user_id = m.user_id
         JOIN questions q ON q.id = s.question_id
WHERE m.class_id = sqlc.arg(class_id)
  AND q.level_id = sqlc.arg(level_id)
GROUP BY q.id, q.prompt_bn, q.prompt_en
HAVING count(*) FILTER (WHERE s.last_correct = false) > 0
ORDER BY (count(*) FILTER (WHERE s.last_correct = false))::float8 / count(*) DESC, wrong DESC, q.id
LIMIT sqlc.arg(max_rows);

-- name: ListPublishedLevelNumbers :many
SELECT number
FROM levels
WHERE is_published
  AND number = ANY (sqlc.arg(numbers)::int[]);

-- name: ListClassPeople :many
-- The teacher and the students by name, with how the player who asks stands to each.
SELECT p.user_id,
       p.username,
       p.display_name,
       p.avatar,
       p.frame,
       p.current_level,
       (p.user_id = c.teacher_id)::bool                                                              AS teacher,
       EXISTS (SELECT 1 FROM player_blocks b WHERE b.user_id = sqlc.arg(viewer) AND b.blocked_id = p.user_id) AS blocked_by_me,
       EXISTS (SELECT 1 FROM player_blocks b WHERE b.user_id = p.user_id AND b.blocked_id = sqlc.arg(viewer)) AS blocked_by_them,
       f.requester_id,
       f.accepted_at
FROM classes c
         JOIN profiles p ON p.user_id = c.teacher_id
    OR p.user_id IN (SELECT m.user_id FROM class_members m WHERE m.class_id = c.id)
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN friendships f ON (f.requester_id = sqlc.arg(viewer) AND f.addressee_id = p.user_id)
    OR (f.requester_id = p.user_id AND f.addressee_id = sqlc.arg(viewer))
WHERE c.id = sqlc.arg(class_id)
ORDER BY lower(p.display_name), p.user_id;

-- name: ListClassStudentIDs :many
SELECT m.user_id
FROM class_members m
         JOIN users u ON u.id = m.user_id AND u.status = 'active'
WHERE m.class_id = $1
ORDER BY m.user_id;

-- name: GetClassWorkDay :one
-- The last day of a level the class already has as work.
SELECT due_on
FROM class_assignments
WHERE class_id = $1
  AND level_number = $2;

-- name: ListClassWorkToRemind :many
-- The students who have not passed the work that is due on a day.
SELECT a.class_id, a.level_number, m.user_id
FROM class_assignments a
         JOIN levels l ON l.number = a.level_number AND l.is_published
         JOIN classes c ON c.id = a.class_id
         JOIN users t ON t.id = c.teacher_id AND t.status = 'active'
         JOIN class_members m ON m.class_id = a.class_id
         JOIN users u ON u.id = m.user_id AND u.status = 'active'
WHERE a.due_on = sqlc.arg(due_on)::date
  AND NOT EXISTS (SELECT 1
                  FROM user_level_progress g
                  WHERE g.user_id = m.user_id
                    AND g.level_id = l.id
                    AND g.passed_at IS NOT NULL)
ORDER BY a.class_id, a.level_number, m.user_id;
