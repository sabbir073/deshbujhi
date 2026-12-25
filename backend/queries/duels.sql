-- name: PickDuelQuestions :many
-- Questions with one right option, from one level or from every level up to a number.
SELECT q.id
FROM questions q
         JOIN levels l ON l.id = q.level_id
WHERE q.status = 'published'
  AND NOT q.pulled
  AND q.type = 'mcq'
  AND l.is_published
  AND ((sqlc.narg(level_number)::int IS NOT NULL AND l.number = sqlc.narg(level_number)::int)
    OR (sqlc.narg(level_number)::int IS NULL AND l.number <= sqlc.arg(max_level)::int))
ORDER BY random()
LIMIT sqlc.arg(size);

-- name: InsertDuel :execrows
-- Does nothing when the code is taken or the two already have an open duel.
INSERT INTO duels (code, challenger_id, opponent_id, level_number, question_ids, created_at, expires_at)
VALUES (sqlc.arg(code), sqlc.arg(challenger_id), sqlc.arg(opponent_id), sqlc.narg(level_number),
        sqlc.arg(question_ids), sqlc.arg(created_at), sqlc.arg(expires_at))
ON CONFLICT DO NOTHING;

-- name: GetOpenDuelOfPair :one
SELECT code
FROM duels
WHERE settled_at IS NULL
  AND LEAST(challenger_id, opponent_id) = LEAST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid)
  AND GREATEST(challenger_id, opponent_id) = GREATEST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid);

-- name: LockDuel :one
-- Taken first by every duel write, so the two players' requests run one at a time.
SELECT *
FROM duels
WHERE code = $1
    FOR UPDATE;

-- name: ListDuelCodes :many
-- The player's duels, the newest first.
SELECT code
FROM duels
WHERE challenger_id = sqlc.arg(user_id)
   OR opponent_id = sqlc.arg(user_id)
ORDER BY created_at DESC
LIMIT sqlc.arg(max_count);

-- name: ListDuelParts :many
SELECT *
FROM duel_parts
WHERE duel_id = $1;

-- name: InsertDuelPart :exec
INSERT INTO duel_parts (duel_id, user_id, started_at, deadline_at)
VALUES ($1, $2, $3, $4);

-- name: SaveDuelAnswer :exec
UPDATE duel_parts
SET answers       = sqlc.arg(answers),
    marks         = sqlc.arg(marks),
    correct_count = sqlc.arg(correct_count)
WHERE duel_id = sqlc.arg(duel_id)
  AND user_id = sqlc.arg(user_id);

-- name: FinishDuelPart :exec
UPDATE duel_parts
SET finished_at = sqlc.arg(finished_at)
WHERE duel_id = sqlc.arg(duel_id)
  AND user_id = sqlc.arg(user_id);

-- name: PayDuelPart :exec
UPDATE duel_parts
SET xp    = sqlc.arg(xp),
    coins = sqlc.arg(coins)
WHERE duel_id = sqlc.arg(duel_id)
  AND user_id = sqlc.arg(user_id);

-- name: SettleDuel :exec
UPDATE duels
SET settled_at = sqlc.arg(settled_at),
    winner_id  = sqlc.narg(winner_id),
    expired    = sqlc.arg(expired)
WHERE id = sqlc.arg(id);

-- name: CountPaidDuelsSince :one
-- How many duels have paid the player something since a moment.
SELECT count(*)::int
FROM duel_parts p
         JOIN duels d ON d.id = p.duel_id
WHERE p.user_id = sqlc.arg(user_id)
  AND d.settled_at >= sqlc.arg(since)
  AND (p.xp > 0 OR p.coins > 0);

-- name: CountDuelRecord :one
-- The finished duels between two players: won by the first, won by the second.
SELECT count(*) FILTER (WHERE winner_id = sqlc.arg(one)::uuid)::int   AS wins,
       count(*) FILTER (WHERE winner_id = sqlc.arg(other)::uuid)::int AS losses
FROM duels
WHERE settled_at IS NOT NULL
  AND NOT expired
  AND LEAST(challenger_id, opponent_id) = LEAST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid)
  AND GREATEST(challenger_id, opponent_id) = GREATEST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid);

-- name: GetDuelPlayer :one
-- What a duel shows of a player, and what choosing its questions needs to know.
SELECT p.user_id, p.display_name, p.avatar, p.frame, p.current_level, (u.status = 'active')::bool AS active
FROM profiles p
         JOIN users u ON u.id = p.user_id
WHERE p.user_id = $1;

-- name: GetLevelTitle :one
SELECT title_bn, title_en
FROM levels
WHERE number = $1;

-- name: ListDuelLevels :many
-- The published levels up to a number: what two players can duel about.
SELECT number, title_bn, title_en
FROM levels
WHERE is_published
  AND number <= sqlc.arg(max_level)::int
ORDER BY number;

-- name: AcceptDuel :exec
-- The day the two have to play begins with the yes.
UPDATE duels
SET accepted_at = sqlc.arg(accepted_at)::timestamptz,
    expires_at  = sqlc.arg(expires_at)
WHERE id = sqlc.arg(id);

-- name: DeclineDuel :exec
-- Turned down by the called player or taken back by the challenger. It has no winner.
UPDATE duels
SET declined_at = sqlc.arg(declined_at)::timestamptz,
    settled_at  = sqlc.arg(declined_at)::timestamptz,
    expired     = true
WHERE id = sqlc.arg(id);

-- name: EndOpenDuelOfPair :exec
-- After a block the two do not go on playing each other.
UPDATE duels
SET settled_at  = sqlc.arg(at)::timestamptz,
    declined_at = CASE WHEN accepted_at IS NULL THEN sqlc.arg(at)::timestamptz END,
    expired     = true
WHERE settled_at IS NULL
  AND LEAST(challenger_id, opponent_id) = LEAST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid)
  AND GREATEST(challenger_id, opponent_id) = GREATEST(sqlc.arg(one)::uuid, sqlc.arg(other)::uuid);

-- name: ListDueDuels :many
-- Duels whose day is over, and duels with a part whose time ran out.
SELECT d.code, d.challenger_id
FROM duels d
WHERE d.settled_at IS NULL
  AND d.expires_at <= sqlc.arg(now)
UNION
SELECT d.code, d.challenger_id
FROM duel_parts p
         JOIN duels d ON d.id = p.duel_id
WHERE p.finished_at IS NULL
  AND p.deadline_at < sqlc.arg(part_cutoff)
LIMIT sqlc.arg(max_count);
