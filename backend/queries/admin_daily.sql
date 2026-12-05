-- name: AdminListDailyDays :many
-- What is set for each day from the given one on: the questions players already got,
-- or else the ones the team planned. A day with a challenge can no longer be changed.
SELECT d.day::date                                                     AS day,
       (c.day IS NOT NULL)::bool                                       AS locked,
       COALESCE(c.question_ids, p.question_ids, '{}')::uuid[]          AS question_ids
FROM generate_series(sqlc.arg(first_day)::date, sqlc.arg(last_day)::date, interval '1 day') AS d(day)
         LEFT JOIN daily_challenges c ON c.day = d.day::date
         LEFT JOIN daily_plans p ON p.day = d.day::date
ORDER BY d.day;

-- name: AdminListDailyQuestions :many
-- The given questions as the planner shows them.
SELECT q.id, q.prompt_bn, l.number AS level_number, q.times_answered, q.times_correct
FROM questions q
         JOIN levels l ON l.id = q.level_id
WHERE q.id = ANY (sqlc.arg(ids)::uuid[]);

-- name: AdminCountDailyEligible :one
-- How many of the given questions the daily challenge may ask: published ones with
-- one right option, in a level players can see.
SELECT count(*)::int
FROM questions q
         JOIN levels l ON l.id = q.level_id
WHERE q.id = ANY (sqlc.arg(ids)::uuid[])
  AND q.status = 'published'
  AND NOT q.pulled
  AND q.type = 'mcq'
  AND l.is_published;

-- name: AdminListDailyCandidates :many
-- Questions that could still go into the given day: fit for the daily challenge and not
-- used on any other day from sixty days before it on, whether played or only planned.
-- The order mixes the levels and stays the same for a day, so the list does not jump.
SELECT q.id, q.prompt_bn, l.number AS level_number, q.times_answered, q.times_correct
FROM questions q
         JOIN levels l ON l.id = q.level_id
WHERE q.status = 'published'
  AND NOT q.pulled
  AND q.type = 'mcq'
  AND l.is_published
  AND (sqlc.arg(search)::text = '' OR q.prompt_bn ILIKE '%' || sqlc.arg(search)::text || '%')
  AND NOT q.id = ANY (sqlc.arg(taken)::uuid[])
  AND NOT EXISTS (SELECT 1
                  FROM daily_challenges c
                  WHERE c.day >= sqlc.arg(day)::date - sqlc.arg(repeat_after_days)::int
                    AND c.day <> sqlc.arg(day)::date
                    AND q.id = ANY (c.question_ids))
  AND NOT EXISTS (SELECT 1
                  FROM daily_plans p
                  WHERE p.day >= sqlc.arg(day)::date - sqlc.arg(repeat_after_days)::int
                    AND p.day <> sqlc.arg(day)::date
                    AND q.id = ANY (p.question_ids))
ORDER BY md5(q.id::text || sqlc.arg(day)::date::text)
LIMIT sqlc.arg(max_rows);

-- name: AdminDailyDayIsLocked :one
SELECT EXISTS (SELECT 1 FROM daily_challenges WHERE day = $1);

-- name: AdminSaveDailyPlan :exec
INSERT INTO daily_plans (day, question_ids, updated_at, updated_by)
VALUES (sqlc.arg(day), sqlc.arg(question_ids), sqlc.arg(now), sqlc.arg(updated_by))
ON CONFLICT (day) DO UPDATE
    SET question_ids = EXCLUDED.question_ids,
        updated_at   = EXCLUDED.updated_at,
        updated_by   = EXCLUDED.updated_by;
