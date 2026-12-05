-- The fair-play checks that run when a player finishes a round.

-- name: GetFlagClearance :one
SELECT cleared_at, shared_accounts
FROM flag_clearances
WHERE user_id = $1;

-- name: GetFairPlaySigns :one
-- What the finished rounds and the devices of a player look like since a moment:
-- rounds with every answer right that were faster than a careful reader, rounds answered
-- mostly right in less time than the questions take to show, and other accounts that
-- played on a device of the player.
SELECT (SELECT count(*)
        FROM round_attempts a
        WHERE a.user_id = sqlc.arg(user_id)
          AND a.submitted_at >= sqlc.arg(since)::timestamptz
          AND a.correct_count = cardinality(a.question_ids)
          AND a.submitted_at - a.started_at < make_interval(secs => sqlc.arg(fast_seconds)::int))::int AS fast_perfect,
       (SELECT count(*)
        FROM round_attempts a
        WHERE a.user_id = sqlc.arg(user_id)
          AND a.submitted_at >= sqlc.arg(since)::timestamptz
          AND a.correct_count * 2 >= cardinality(a.question_ids)
          AND a.submitted_at - a.started_at
            < make_interval(secs => cardinality(a.question_ids) * sqlc.arg(instant_seconds_per_question)::int))::int AS instant,
       (SELECT count(DISTINCT other.user_id)
        FROM devices mine
                 JOIN devices other ON other.install_id = mine.install_id AND other.user_id <> mine.user_id
        WHERE mine.user_id = sqlc.arg(user_id))::int                                                       AS shared_accounts;

-- name: RaiseFlag :exec
-- A flag that already stands keeps its day and takes the newest words.
INSERT INTO player_flags (user_id, signal, flagged_at)
VALUES (sqlc.arg(user_id), sqlc.arg(signal), sqlc.arg(now))
ON CONFLICT (user_id) DO UPDATE SET signal = EXCLUDED.signal;
