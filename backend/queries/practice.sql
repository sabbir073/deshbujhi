-- name: RecordMistakes :exec
-- A wrong answer starts the learning count again.
INSERT INTO user_mistakes (user_id, question_id, last_wrong_at)
SELECT sqlc.arg(user_id), unnest(sqlc.arg(question_ids)::uuid[]), sqlc.arg(wrong_at)
ON CONFLICT (user_id, question_id) DO UPDATE
    SET times_wrong   = user_mistakes.times_wrong + 1,
        learned_count = 0,
        last_wrong_at = EXCLUDED.last_wrong_at;

-- name: CreditMistakes :exec
UPDATE user_mistakes
SET learned_count = learned_count + 1
WHERE user_id = sqlc.arg(user_id)
  AND question_id = ANY (sqlc.arg(question_ids)::uuid[]);

-- name: DeleteLearnedMistakes :execrows
DELETE
FROM user_mistakes
WHERE user_id = sqlc.arg(user_id)
  AND learned_count >= sqlc.arg(learn_target);

-- name: ListMistakes :many
SELECT m.question_id, m.times_wrong, m.learned_count, q.prompt_bn, q.prompt_en, l.number AS level_number
FROM user_mistakes m
         JOIN questions q ON q.id = m.question_id
         JOIN levels l ON l.id = q.level_id
WHERE m.user_id = sqlc.arg(user_id)
  AND q.status = 'published'
ORDER BY m.last_wrong_at DESC, m.question_id
LIMIT sqlc.arg(max_count);

-- name: ListMistakeTopics :many
SELECT l.number, l.title_bn, l.title_en, count(*) AS mistakes
FROM user_mistakes m
         JOIN questions q ON q.id = m.question_id
         JOIN levels l ON l.id = q.level_id
WHERE m.user_id = $1
  AND q.status = 'published'
GROUP BY l.id
ORDER BY l.number;

-- name: PickMistakes :many
-- The least learned and the most often wrong come first.
SELECT m.question_id
FROM user_mistakes m
         JOIN questions q ON q.id = m.question_id
         JOIN levels l ON l.id = q.level_id
WHERE m.user_id = sqlc.arg(user_id)
  AND q.status = 'published'
  AND NOT q.pulled
  AND (sqlc.narg(level_number)::integer IS NULL OR l.number = sqlc.narg(level_number)::integer)
ORDER BY m.learned_count, m.times_wrong DESC, random()
LIMIT sqlc.arg(max_count);

-- name: LockMistakes :many
-- Which of the given questions are still on the player's list.
SELECT question_id
FROM user_mistakes
WHERE user_id = sqlc.arg(user_id)
  AND question_id = ANY (sqlc.arg(question_ids)::uuid[])
ORDER BY question_id
    FOR UPDATE;

-- name: CountMistakes :one
SELECT count(*)
FROM user_mistakes m
         JOIN questions q ON q.id = m.question_id
WHERE m.user_id = $1
  AND q.status = 'published';

-- name: HasSeenQuestion :one
-- True for a question the player met in a round, a daily challenge or an event.
SELECT (EXISTS (SELECT 1 FROM user_seen_questions s WHERE s.user_id = sqlc.arg(user_id) AND s.question_id = sqlc.arg(question_id))
    OR EXISTS (SELECT 1
               FROM daily_attempts a
                        JOIN daily_challenges c ON c.day = a.day
               WHERE a.user_id = sqlc.arg(user_id)
                 AND sqlc.arg(question_id)::uuid = ANY (c.question_ids))
    OR EXISTS (SELECT 1
               FROM event_attempts e
               WHERE e.user_id = sqlc.arg(user_id)
                 AND sqlc.arg(question_id)::uuid = ANY (e.question_ids)))::boolean AS seen;

-- name: UpsertQuestionReport :exec
INSERT INTO question_reports (question_id, user_id, reason, detail, question_version)
SELECT q.id, sqlc.arg(user_id), sqlc.arg(reason), sqlc.arg(detail), q.version
FROM questions q
WHERE q.id = sqlc.arg(question_id)
ON CONFLICT (user_id, question_id) WHERE status = 'open' DO UPDATE
    SET reason           = EXCLUDED.reason,
        detail           = EXCLUDED.detail,
        question_version = EXCLUDED.question_version,
        updated_at       = now();
