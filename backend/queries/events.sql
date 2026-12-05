-- name: GetCurrentEvent :one
-- The event that runs on the given Dhaka day, if any.
SELECT *
FROM events
WHERE is_active
  AND sqlc.arg(today)::date BETWEEN starts_on AND day
ORDER BY day
LIMIT 1;

-- name: GetEvent :one
SELECT *
FROM events
WHERE key = $1;

-- name: CountEventQuestions :one
SELECT count(*)::int
FROM questions
WHERE event_key = sqlc.arg(event_key)::text
  AND status = 'published';

-- name: PickEventQuestions :many
-- Questions the player has not been asked in this event come first.
SELECT q.id
FROM questions q
WHERE q.event_key = sqlc.arg(event_key)::text
  AND q.status = 'published'
  AND NOT q.pulled
ORDER BY EXISTS (SELECT 1
                 FROM event_attempts a
                 WHERE a.event_key = sqlc.arg(event_key)::text
                   AND a.user_id = sqlc.arg(user_id)
                   AND q.id = ANY (a.question_ids)),
         random()
LIMIT sqlc.arg(size);

-- name: LockOpenEventAttempt :one
SELECT *
FROM event_attempts
WHERE user_id = $1
  AND submitted_at IS NULL
ORDER BY started_at DESC
LIMIT 1 FOR UPDATE;

-- name: InsertEventAttempt :one
INSERT INTO event_attempts (user_id, event_key, question_ids, started_at, deadline_at)
VALUES ($1, $2, $3, $4, $5)
RETURNING *;

-- name: FinishEventAttempt :exec
UPDATE event_attempts
SET submitted_at  = sqlc.arg(submitted_at),
    answers       = sqlc.arg(answers),
    correct_ids   = sqlc.arg(correct_ids),
    correct_count = sqlc.arg(correct_count)
WHERE id = sqlc.arg(id);

-- name: UpsertEventScore :exec
-- Keeps the best score, and the time it was first reached.
INSERT INTO event_scores (event_key, user_id, best_count, best_at)
VALUES ($1, $2, $3, $4)
ON CONFLICT (event_key, user_id) DO UPDATE
    SET best_count = EXCLUDED.best_count,
        best_at    = EXCLUDED.best_at
WHERE EXCLUDED.best_count > event_scores.best_count;

-- name: GetEventScore :one
-- The player's best score with their place: a higher score first, then the earlier time.
SELECT s.best_count,
       (SELECT count(*)
        FROM event_scores o
                 JOIN users u ON u.id = o.user_id AND u.status = 'active'
        WHERE o.event_key = s.event_key
          AND (o.best_count > s.best_count
            OR (o.best_count = s.best_count AND (o.best_at, o.user_id) < (s.best_at, s.user_id))))::int + 1 AS rank
FROM event_scores s
WHERE s.event_key = $1
  AND s.user_id = $2;

-- name: ListEventLeaders :many
SELECT s.user_id,
       s.best_count,
       p.display_name,
       p.avatar,
       d.name_bn AS district_bn,
       d.name_en AS district_en
FROM event_scores s
         JOIN users u ON u.id = s.user_id AND u.status = 'active'
         JOIN profiles p ON p.user_id = s.user_id
         LEFT JOIN districts d ON d.id = p.district_id
WHERE s.event_key = sqlc.arg(event_key)
ORDER BY s.best_count DESC, s.best_at, s.user_id
LIMIT sqlc.arg(max_count);

-- name: CountEventPlayers :one
SELECT count(*)::int
FROM event_scores
WHERE event_key = $1;

-- name: GetBadgeFor :one
-- One badge with the day the player earned it.
SELECT b.key, b.title_bn, b.title_en, b.description_bn, b.description_en, b.icon, b.color, b.is_limited, ub.earned_at
FROM badges b
         LEFT JOIN user_badges ub ON ub.badge_key = b.key AND ub.user_id = sqlc.arg(user_id)
WHERE b.key = sqlc.arg(key);
