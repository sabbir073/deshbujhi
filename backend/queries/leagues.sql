-- name: LockLeaguePlayer :one
-- Holds the player's row, so that a week is settled and a group is joined once.
SELECT league_tier
FROM profiles
WHERE user_id = $1
    FOR UPDATE;

-- name: LockLeagueTier :exec
-- One player at a time picks a group of a league, so that no group overfills.
SELECT pg_advisory_xact_lock(sqlc.arg(key)::bigint);

-- name: GetLeagueMember :one
SELECT m.group_id, g.tier
FROM league_members m
         JOIN league_groups g ON g.id = m.group_id
WHERE m.week_start = $1
  AND m.user_id = $2;

-- name: ListUnsettledLeagues :many
-- The weeks that are over and whose ending the player has not been given yet, oldest first.
SELECT m.week_start, m.group_id, g.tier
FROM league_members m
         JOIN league_groups g ON g.id = m.group_id
WHERE m.user_id = sqlc.arg(user_id)
  AND m.week_start < sqlc.arg(before)
  AND m.settled_at IS NULL
ORDER BY m.week_start;

-- name: GetLeagueStanding :one
-- A player's place in their group. Ties go to the player who joined the game
-- first; players without XP share the place after everyone who has some.
WITH mine AS (SELECT COALESCE((SELECT w.xp
                               FROM weekly_xp w
                               WHERE w.week_start = sqlc.arg(week_start)
                                 AND w.user_id = sqlc.arg(user_id)), 0)::int AS xp)
SELECT mine.xp,
       (SELECT count(*)
        FROM league_members m
                 JOIN weekly_xp w ON w.week_start = m.week_start AND w.user_id = m.user_id
        WHERE m.group_id = sqlc.arg(group_id)
          AND w.xp > 0
          AND (w.xp > mine.xp OR (w.xp = mine.xp AND m.user_id < sqlc.arg(user_id))))::int + 1 AS rank,
       COALESCE((SELECT min(w.xp)
                 FROM league_members m
                          JOIN weekly_xp w ON w.week_start = m.week_start AND w.user_id = m.user_id
                 WHERE m.group_id = sqlc.arg(group_id)
                   AND w.xp > mine.xp), 0)::int                                                AS next_xp,
       (SELECT g.members FROM league_groups g WHERE g.id = sqlc.arg(group_id))::int            AS members
FROM mine;

-- name: ListLeagueLeaders :many
-- The players of a group who have XP this week, the most first. A player the team hid
-- from the boards this week is left out for everyone but themselves.
SELECT m.user_id,
       w.xp,
       p.display_name,
       p.avatar,
       d.name_bn AS district_bn,
       d.name_en AS district_en
FROM league_members m
         JOIN weekly_xp w ON w.week_start = m.week_start AND w.user_id = m.user_id
         JOIN users u ON u.id = m.user_id AND u.status = 'active'
         JOIN profiles p ON p.user_id = m.user_id
         LEFT JOIN districts d ON d.id = p.district_id
WHERE m.group_id = sqlc.arg(group_id)
  AND w.xp > 0
  AND (m.user_id = sqlc.arg(viewer)
    OR NOT EXISTS (SELECT 1 FROM board_hides h WHERE h.user_id = m.user_id AND h.week_start = m.week_start))
ORDER BY w.xp DESC, m.user_id;

-- name: SettleLeague :exec
UPDATE league_members
SET final_rank = sqlc.arg(final_rank),
    final_xp   = sqlc.arg(final_xp),
    outcome    = sqlc.arg(outcome),
    tier_after = sqlc.arg(tier_after),
    coins      = sqlc.arg(coins),
    settled_at = sqlc.arg(settled_at)
WHERE week_start = sqlc.arg(week_start)
  AND user_id = sqlc.arg(user_id);

-- name: SetLeagueTier :exec
UPDATE profiles
SET league_tier = sqlc.arg(tier),
    coins       = coins + sqlc.arg(coins)::int
WHERE user_id = sqlc.arg(user_id);

-- name: PickOpenLeagueGroup :one
SELECT id
FROM league_groups
WHERE week_start = $1
  AND tier = $2
  AND members < 30
ORDER BY id
LIMIT 1;

-- name: InsertLeagueGroup :one
INSERT INTO league_groups (week_start, tier)
VALUES ($1, $2)
RETURNING id;

-- name: InsertLeagueMember :exec
WITH joined AS (
    INSERT INTO league_members (week_start, user_id, group_id)
        VALUES (sqlc.arg(week_start), sqlc.arg(user_id), sqlc.arg(group_id)))
UPDATE league_groups
SET members = members + 1
WHERE id = sqlc.arg(group_id);

-- name: GetUnseenLeagueResult :one
-- The ending of the latest week the player has not been shown.
SELECT m.week_start, g.tier, m.final_rank, m.final_xp, m.outcome, m.tier_after, m.coins, g.members
FROM league_members m
         JOIN league_groups g ON g.id = m.group_id
WHERE m.user_id = $1
  AND m.settled_at IS NOT NULL
  AND m.seen_at IS NULL
ORDER BY m.week_start DESC
LIMIT 1;

-- name: MarkLeagueResultsSeen :exec
UPDATE league_members
SET seen_at = sqlc.arg(seen_at)
WHERE user_id = sqlc.arg(user_id)
  AND settled_at IS NOT NULL
  AND seen_at IS NULL;
