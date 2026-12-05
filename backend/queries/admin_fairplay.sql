-- Leaderboards and fair play in the admin panel.

-- name: AdminFairPlayCounts :one
SELECT (SELECT count(*) FROM league_members m WHERE m.week_start = sqlc.arg(week_start)::date)::int AS in_leagues,
       (SELECT count(*) FROM player_flags f JOIN users u ON u.id = f.user_id AND u.status <> 'deleted')::int AS flagged,
       (SELECT count(*)
        FROM player_flags f
                 JOIN users u ON u.id = f.user_id AND u.status <> 'deleted'
        WHERE f.flagged_at >= sqlc.arg(week_began)::timestamptz)::int                                AS flagged_this_week,
       (SELECT count(*)
        FROM player_flags f
                 JOIN users u ON u.id = f.user_id AND u.status <> 'deleted'
        WHERE f.flagged_at >= sqlc.arg(today_began)::timestamptz)::int                               AS flagged_today,
       (SELECT count(*) FROM board_hides h WHERE h.week_start = sqlc.arg(week_start)::date)::int     AS hidden;

-- name: AdminListFlags :many
-- The flagged players, the latest flag first.
SELECT u.id,
       u.is_guest,
       p.display_name,
       p.username,
       p.current_level,
       COALESCE(d.name_bn, '')::text AS district_bn,
       f.signal,
       f.flagged_at,
       COALESCE(w.xp, 0)::int        AS weekly_xp,
       (h.user_id IS NOT NULL)::bool AS hidden
FROM player_flags f
         JOIN users u ON u.id = f.user_id AND u.status <> 'deleted'
         JOIN profiles p ON p.user_id = u.id
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN weekly_xp w ON w.user_id = u.id AND w.week_start = sqlc.arg(week_start)::date
         LEFT JOIN board_hides h ON h.user_id = u.id AND h.week_start = sqlc.arg(week_start)::date
ORDER BY f.flagged_at DESC, u.id
LIMIT sqlc.arg(max_rows);

-- name: AdminGetFlagSignal :one
SELECT signal
FROM player_flags
WHERE user_id = $1;

-- name: AdminDeleteFlag :exec
DELETE
FROM player_flags
WHERE user_id = $1;

-- name: AdminSaveFlagClearance :exec
-- Remembers when a player was found fair and how many accounts shared a device with them then.
INSERT INTO flag_clearances (user_id, cleared_at, shared_accounts)
VALUES (sqlc.arg(user_id), sqlc.arg(now),
        (SELECT count(DISTINCT other.user_id)
         FROM devices mine
                  JOIN devices other ON other.install_id = mine.install_id AND other.user_id <> mine.user_id
         WHERE mine.user_id = sqlc.arg(user_id)))
ON CONFLICT (user_id) DO UPDATE
    SET cleared_at      = EXCLUDED.cleared_at,
        shared_accounts = EXCLUDED.shared_accounts;

-- name: AdminHideFromBoards :execrows
INSERT INTO board_hides (week_start, user_id, hidden_at)
VALUES (sqlc.arg(week_start), sqlc.arg(user_id), sqlc.arg(now))
ON CONFLICT DO NOTHING;

-- name: AdminShowOnBoards :execrows
DELETE
FROM board_hides
WHERE week_start = sqlc.arg(week_start)
  AND user_id = sqlc.arg(user_id);

-- name: AdminWeeklyBoard :many
-- Everyone with XP this week, the most first. Hidden players are listed and marked,
-- so the team sees what the players do not.
SELECT u.id,
       u.is_guest,
       p.display_name,
       p.username,
       p.current_level,
       p.stars_total,
       p.league_tier,
       COALESCE(d.name_bn, '')::text AS district_bn,
       w.xp::int                     AS score,
       (f.user_id IS NOT NULL)::bool AS flagged,
       (h.user_id IS NOT NULL)::bool AS hidden
FROM weekly_xp w
         JOIN users u ON u.id = w.user_id AND u.status = 'active'
         JOIN profiles p ON p.user_id = u.id
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN player_flags f ON f.user_id = u.id
         LEFT JOIN board_hides h ON h.user_id = u.id AND h.week_start = w.week_start
WHERE w.week_start = sqlc.arg(week_start)::date
  AND w.xp > 0
ORDER BY w.xp DESC, u.id
LIMIT sqlc.arg(max_rows) OFFSET sqlc.arg(skip);

-- name: AdminAllTimeBoard :many
-- The highest level first, then the most stars, as the app ranks it.
SELECT u.id,
       u.is_guest,
       p.display_name,
       p.username,
       p.current_level,
       p.stars_total,
       p.league_tier,
       COALESCE(d.name_bn, '')::text AS district_bn,
       p.xp_total::int               AS score,
       (f.user_id IS NOT NULL)::bool AS flagged,
       (h.user_id IS NOT NULL)::bool AS hidden
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN player_flags f ON f.user_id = u.id
         LEFT JOIN board_hides h ON h.user_id = u.id AND h.week_start = sqlc.arg(week_start)::date
ORDER BY p.current_level DESC, p.stars_total DESC, p.user_id
LIMIT sqlc.arg(max_rows);

-- name: AdminDistrictBoard :many
-- The districts with players, by the XP their players earned this week, then by how many play.
SELECT d.id,
       d.name_bn,
       count(*)::int                    AS players,
       COALESCE(sum(w.xp), 0)::int      AS weekly_xp,
       COALESCE(sum(p.xp_total), 0)::bigint AS xp_total
FROM districts d
         JOIN profiles p ON p.district_id = d.id
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN weekly_xp w ON w.user_id = p.user_id AND w.week_start = sqlc.arg(week_start)::date
GROUP BY d.id
ORDER BY weekly_xp DESC, players DESC, d.id;
