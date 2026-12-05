-- name: CreateDailyChallenge :exec
-- Picks the day's questions once. The ones the team planned for the day go in first.
-- Questions with one right option are used, so the short timer is fair, and questions
-- of the last weeks come last.
INSERT INTO daily_challenges (day, question_ids)
SELECT sqlc.arg(day)::date, array_agg(picked.id)
FROM (SELECT q.id
      FROM questions q
               JOIN levels l ON l.id = q.level_id
      WHERE q.status = 'published'
        AND NOT q.pulled
        AND q.type = 'mcq'
        AND l.is_published
      ORDER BY NOT q.id = ANY (COALESCE((SELECT p.question_ids FROM daily_plans p WHERE p.day = sqlc.arg(day)::date), '{}')),
               EXISTS (SELECT 1
                       FROM daily_challenges c
                       WHERE c.day >= sqlc.arg(day)::date - sqlc.arg(repeat_after_days)::int
                         AND q.id = ANY (c.question_ids)),
               random()
      LIMIT sqlc.arg(size)) picked
HAVING count(*) = sqlc.arg(size)
ON CONFLICT (day) DO NOTHING;

-- name: GetDailyChallenge :one
SELECT day, question_ids
FROM daily_challenges
WHERE day = $1;

-- name: GetDailyAttempt :one
SELECT *
FROM daily_attempts
WHERE user_id = $1
  AND day = $2;

-- name: LockDailyAttempt :one
SELECT *
FROM daily_attempts
WHERE user_id = $1
  AND day = $2
    FOR UPDATE;

-- name: InsertDailyAttempt :one
INSERT INTO daily_attempts (user_id, day, started_at, deadline_at)
VALUES ($1, $2, $3, $4)
RETURNING *;

-- name: FinishDailyAttempt :exec
UPDATE daily_attempts
SET submitted_at  = sqlc.arg(submitted_at),
    answers       = sqlc.arg(answers),
    correct_ids   = sqlc.arg(correct_ids),
    correct_count = sqlc.arg(correct_count)
WHERE id = sqlc.arg(id);

-- name: CountDailyPlayers :one
SELECT count(*)
FROM daily_attempts
WHERE day = $1
  AND submitted_at IS NOT NULL;

-- name: CountDailyPlayersBelow :one
-- How many other players finished the day with a lower score.
SELECT count(*)
FROM daily_attempts
WHERE day = sqlc.arg(day)
  AND submitted_at IS NOT NULL
  AND correct_count < sqlc.arg(correct_count)::int;

-- name: CountDailyRightAnswers :many
-- For every question of the day, how many finished players got it right.
SELECT question_id::uuid AS question_id, count(*) AS players
FROM daily_attempts a,
     unnest(a.correct_ids) AS question_id
WHERE a.day = $1
  AND a.submitted_at IS NOT NULL
GROUP BY question_id;
