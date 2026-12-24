-- name: LockProfile :one
-- Taken first by every game write, so one player's requests run one at a time.
SELECT current_level, streak_current, last_played_date, shields
FROM profiles
WHERE user_id = $1
    FOR UPDATE;

-- name: GetLevelByNumber :one
SELECT *
FROM levels
WHERE number = $1;

-- name: GetLevelByID :one
SELECT *
FROM levels
WHERE id = $1;

-- name: GetCurrentSet :one
SELECT id, question_ids
FROM user_level_sets
WHERE user_id = $1
  AND level_id = $2
  AND is_current;

-- name: PickQuestions :many
-- The candidates for a draw, best first: unseen questions, then ones answered wrong,
-- then the ones seen longest ago. The draw then picks by the zone's difficulty mix.
-- topic_id is the question's subject only when that is a topic under an area: a level is
-- mostly about one area, so only topics are limited per round.
SELECT q.id, q.difficulty, t.id AS topic_id, q.fact_card_id, q.type
FROM questions q
         LEFT JOIN subjects t ON t.id = q.subject_id AND t.parent_id IS NOT NULL
         LEFT JOIN user_seen_questions s ON s.question_id = q.id AND s.user_id = sqlc.arg(user_id)
WHERE q.level_id = sqlc.arg(level_id)::int
  AND q.status = 'published'
  AND NOT q.pulled
  AND q.id <> ALL (sqlc.arg(exclude_ids)::uuid[])
ORDER BY (s.question_id IS NOT NULL), COALESCE(s.last_correct, false), s.last_seen_at NULLS FIRST, random()
LIMIT sqlc.arg(max_count);

-- name: GetZoneMix :one
-- How many questions of each difficulty step a round of the level holds.
SELECT difficulty_mix
FROM zones
WHERE sqlc.arg(level_number)::int BETWEEN first_level AND last_level;

-- name: CreateSet :one
INSERT INTO user_level_sets (user_id, level_id, set_no, question_ids)
VALUES ($1, $2,
        (SELECT COALESCE(max(s.set_no), 0) + 1 FROM user_level_sets s WHERE s.user_id = $1 AND s.level_id = $2),
        $3)
RETURNING id;

-- name: RetireCurrentSet :exec
UPDATE user_level_sets
SET is_current = false
WHERE user_id = $1
  AND level_id = $2
  AND is_current;

-- name: CreateRounds :exec
INSERT INTO user_rounds (set_id, round_no, status)
SELECT sqlc.arg(set_id), n, (CASE WHEN n = 1 THEN 'open' ELSE 'locked' END)::round_status
FROM generate_series(1, sqlc.arg(rounds)::int) AS n;

-- name: ListRounds :many
SELECT r.round_no,
       r.status,
       COALESCE(b.best_score, 0)::smallint AS best_score,
       COALESCE(b.best_stars, 0)::smallint AS best_stars
FROM user_rounds r
         LEFT JOIN user_round_bests b
                   ON b.user_id = sqlc.arg(user_id) AND b.level_id = sqlc.arg(level_id) AND b.round_no = r.round_no
WHERE r.set_id = sqlc.arg(set_id)
ORDER BY r.round_no;

-- name: GetRoundStatus :one
SELECT status
FROM user_rounds
WHERE set_id = $1
  AND round_no = $2;

-- name: MarkRoundPassed :exec
UPDATE user_rounds
SET status = 'passed'
WHERE set_id = $1
  AND round_no = $2;

-- name: OpenRoundIfLocked :execrows
UPDATE user_rounds
SET status = 'open'
WHERE set_id = $1
  AND round_no = $2
  AND status = 'locked';

-- name: CountUnpassedRounds :one
SELECT count(*)
FROM user_rounds
WHERE set_id = $1
  AND status <> 'passed';

-- name: GetActiveAttempt :one
SELECT *
FROM round_attempts
WHERE user_id = $1
  AND submitted_at IS NULL;

-- name: GetLastRoundAttemptQuestions :one
SELECT question_ids
FROM round_attempts
WHERE set_id = $1
  AND round_no = $2
ORDER BY started_at DESC
LIMIT 1;

-- name: CreateAttempt :one
INSERT INTO round_attempts (user_id, level_id, set_id, round_no, question_ids, started_at, deadline_at)
VALUES ($1, $2, $3, $4, $5, $6, $7)
RETURNING *;

-- name: MarkQuestionsSeen :exec
INSERT INTO user_seen_questions (user_id, question_id, last_seen_at)
SELECT sqlc.arg(user_id), unnest(sqlc.arg(question_ids)::uuid[]), sqlc.arg(seen_at)
ON CONFLICT (user_id, question_id) DO UPDATE
    SET times_seen   = user_seen_questions.times_seen + 1,
        last_seen_at = EXCLUDED.last_seen_at;

-- name: GetAttempt :one
SELECT *
FROM round_attempts
WHERE id = $1
  AND user_id = $2;

-- name: GetAttemptForUpdate :one
SELECT *
FROM round_attempts
WHERE id = $1
  AND user_id = $2
    FOR UPDATE;

-- name: SaveAnswers :exec
UPDATE round_attempts
SET answers     = $2,
    answers_seq = $3
WHERE id = $1;

-- name: FinishAttempt :exec
UPDATE round_attempts
SET submitted_at   = $2,
    auto_submitted = $3,
    correct_count  = $4,
    passed         = $5,
    stars          = $6,
    xp_awarded     = $7,
    coins_awarded  = $8
WHERE id = $1;

-- name: ListQuestionsByIDs :many
SELECT id, type, prompt_bn, prompt_en, explanation_bn
FROM questions
WHERE id = ANY (sqlc.arg(ids)::uuid[]);

-- name: ListItemsByQuestionIDs :many
SELECT id, question_id, text_bn, sort_order, is_correct, correct_position, pair_key, pair_side
FROM question_items
WHERE question_id = ANY (sqlc.arg(ids)::uuid[])
ORDER BY question_id, sort_order, id;

-- name: SetLastCorrect :exec
UPDATE user_seen_questions
SET last_correct = (question_id = ANY (sqlc.arg(correct_ids)::uuid[]))
WHERE user_id = sqlc.arg(user_id)
  AND question_id = ANY (sqlc.arg(question_ids)::uuid[]);

-- name: GetRoundBest :one
SELECT best_score, best_stars, first_passed_at
FROM user_round_bests
WHERE user_id = $1
  AND level_id = $2
  AND round_no = $3;

-- name: UpsertRoundBest :exec
INSERT INTO user_round_bests (user_id, level_id, round_no, best_score, best_stars, first_passed_at)
VALUES ($1, $2, $3, $4, $5, $6)
ON CONFLICT (user_id, level_id, round_no) DO UPDATE
    SET best_score      = EXCLUDED.best_score,
        best_stars      = EXCLUDED.best_stars,
        first_passed_at = EXCLUDED.first_passed_at;

-- name: AddRewards :exec
UPDATE profiles
SET xp_total    = xp_total + sqlc.arg(xp)::int,
    coins       = coins + sqlc.arg(coins)::int,
    stars_total = stars_total + sqlc.arg(stars)::int,
    updated_at  = now()
WHERE user_id = sqlc.arg(user_id);

-- name: InsertCoinTransaction :exec
INSERT INTO coin_transactions (user_id, amount, reason, ref_id)
VALUES ($1, $2, $3, $4);

-- name: GetLevelProgress :one
SELECT p.passed_at, p.reset_count, c.text_bn AS comment_bn, c.title_bn AS comment_title_bn
FROM user_level_progress p
         LEFT JOIN level_comments c ON c.id = p.comment_id
WHERE p.user_id = $1
  AND p.level_id = $2;

-- name: PickLevelComment :one
SELECT id
FROM level_comments
WHERE level_id = $1
  AND is_active
ORDER BY random()
LIMIT 1;

-- name: MarkLevelPassed :exec
-- The first pass and the first comment are kept for good.
INSERT INTO user_level_progress (user_id, level_id, passed_at, comment_id)
VALUES ($1, $2, $3, $4)
ON CONFLICT (user_id, level_id) DO UPDATE
    SET passed_at  = COALESCE(user_level_progress.passed_at, EXCLUDED.passed_at),
        comment_id = COALESCE(user_level_progress.comment_id, EXCLUDED.comment_id);

-- name: IncrementResetCount :exec
INSERT INTO user_level_progress (user_id, level_id, reset_count)
VALUES ($1, $2, 1)
ON CONFLICT (user_id, level_id) DO UPDATE
    SET reset_count = user_level_progress.reset_count + 1;

-- name: AdvanceCurrentLevel :exec
UPDATE profiles
SET current_level = sqlc.arg(level_number)::int + 1
WHERE user_id = sqlc.arg(user_id)
  AND current_level = sqlc.arg(level_number)::int;

-- name: UpdateStreak :exec
UPDATE profiles
SET streak_current   = sqlc.arg(streak)::int,
    streak_best      = GREATEST(streak_best, sqlc.arg(streak)::int),
    shields          = shields - sqlc.arg(shields_used)::int,
    last_played_date = sqlc.arg(day)
WHERE user_id = sqlc.arg(user_id);

-- name: BumpDailyActivity :exec
INSERT INTO daily_activity (user_id, day, rounds_finished)
VALUES ($1, $2, 1)
ON CONFLICT (user_id, day) DO UPDATE
    SET rounds_finished = daily_activity.rounds_finished + 1;

-- name: ListDueAttempts :many
SELECT id, user_id
FROM round_attempts
WHERE submitted_at IS NULL
  AND deadline_at < sqlc.arg(due_before)
ORDER BY deadline_at
LIMIT 200;

-- name: MarkShieldedDays :exec
-- Records the missed days that streak shields covered, so the calendar can show them.
INSERT INTO daily_activity (user_id, day, rounds_finished, shielded)
SELECT sqlc.arg(user_id), d::date, 0, true
FROM generate_series(sqlc.arg(first_day)::date, sqlc.arg(last_day)::date, interval '1 day') AS d
ON CONFLICT (user_id, day) DO NOTHING;

-- name: ListDailyActivity :many
SELECT day, rounds_finished, shielded
FROM daily_activity
WHERE user_id = sqlc.arg(user_id)
  AND day BETWEEN sqlc.arg(first_day)::date AND sqlc.arg(last_day)::date
ORDER BY day;

-- name: GetStreak :one
SELECT streak_current, streak_best, shields
FROM profiles
WHERE user_id = $1;

-- name: CountQuestionAnswers :exec
-- Adds one finished round to the "correct rate" of its questions. The rows are locked
-- in the order of their ids, so two rounds that share questions never wait on each other in a ring.
WITH picked AS (SELECT q.id
                FROM questions q
                WHERE q.id = ANY (sqlc.arg(question_ids)::uuid[])
                ORDER BY q.id
                    FOR NO KEY UPDATE)
UPDATE questions
SET times_answered = times_answered + 1,
    times_correct  = times_correct + (questions.id = ANY (sqlc.arg(correct_ids)::uuid[]))::int
FROM picked
WHERE questions.id = picked.id;
