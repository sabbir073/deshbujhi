-- name: AddWeeklyXp :exec
INSERT INTO weekly_xp (week_start, user_id, xp)
VALUES ($1, $2, $3)
ON CONFLICT (week_start, user_id) DO UPDATE
    SET xp = weekly_xp.xp + EXCLUDED.xp;

-- name: ListWeeklyLeaders :many
-- Ties go to the player who joined first: user ids are time ordered.
SELECT w.user_id,
       w.xp,
       p.display_name,
       p.avatar,
       d.name_bn AS district_bn,
       d.name_en AS district_en
FROM weekly_xp w
         JOIN users u ON u.id = w.user_id AND u.status = 'active'
         JOIN profiles p ON p.user_id = w.user_id
         LEFT JOIN districts d ON d.id = p.district_id
WHERE w.week_start = sqlc.arg(week_start)
  AND w.xp > 0
ORDER BY w.xp DESC, w.user_id
LIMIT sqlc.arg(max_count);

-- name: GetWeeklyStanding :one
-- The player's own place this week, and the XP of the player just ahead of them.
WITH mine AS (SELECT COALESCE((SELECT w.xp
                               FROM weekly_xp w
                               WHERE w.week_start = sqlc.arg(week_start)
                                 AND w.user_id = sqlc.arg(user_id)), 0)::int AS xp)
SELECT mine.xp,
       (SELECT count(*)
        FROM weekly_xp w
                 JOIN users u ON u.id = w.user_id AND u.status = 'active'
        WHERE w.week_start = sqlc.arg(week_start)
          AND w.xp > 0
          AND (w.xp > mine.xp OR (w.xp = mine.xp AND w.user_id < sqlc.arg(user_id))))::int + 1 AS rank,
       COALESCE((SELECT min(w.xp)
                 FROM weekly_xp w
                 WHERE w.week_start = sqlc.arg(week_start)
                   AND w.xp > mine.xp), 0)::int                                                AS next_xp
FROM mine;

-- name: ListAllTimeLeaders :many
-- The highest level first, then the most stars. A player the team hid from the boards
-- this week is left out for everyone but themselves.
SELECT p.user_id,
       p.current_level,
       p.stars_total,
       p.xp_total,
       p.display_name,
       p.avatar,
       d.name_bn AS district_bn,
       d.name_en AS district_en
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
WHERE p.user_id = sqlc.arg(viewer)
   OR NOT EXISTS (SELECT 1 FROM board_hides h WHERE h.user_id = p.user_id AND h.week_start = sqlc.arg(week_start)::date)
ORDER BY p.current_level DESC, p.stars_total DESC, p.user_id
LIMIT sqlc.arg(max_count);

-- name: GetAllTimeRank :one
SELECT count(*)::int + 1 AS rank
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         JOIN profiles mine ON mine.user_id = sqlc.arg(user_id)
WHERE p.current_level > mine.current_level
   OR (p.current_level = mine.current_level AND p.stars_total > mine.stars_total)
   OR (p.current_level = mine.current_level AND p.stars_total = mine.stars_total AND p.user_id < mine.user_id);

-- name: GetDistrictSummary :one
SELECT d.id,
       d.name_bn,
       d.name_en,
       (SELECT count(*)
        FROM profiles p
                 JOIN users u ON u.id = p.user_id AND u.status = 'active'
        WHERE p.district_id = d.id)::int AS players
FROM districts d
WHERE d.id = $1;

-- name: ListDistrictLeaders :many
SELECT p.user_id,
       p.xp_total,
       p.display_name,
       p.avatar
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
WHERE p.district_id = sqlc.arg(district_id)
  AND (p.user_id = sqlc.arg(viewer)
    OR NOT EXISTS (SELECT 1 FROM board_hides h WHERE h.user_id = p.user_id AND h.week_start = sqlc.arg(week_start)::date))
ORDER BY p.xp_total DESC, p.user_id
LIMIT sqlc.arg(max_count);

-- name: GetDistrictRank :one
SELECT count(*)::int + 1 AS rank
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         JOIN profiles mine ON mine.user_id = sqlc.arg(user_id)
WHERE p.district_id = mine.district_id
  AND (p.xp_total > mine.xp_total OR (p.xp_total = mine.xp_total AND p.user_id < mine.user_id));

-- name: ListDistrictAverages :many
-- How well each district scores: the average best score of its players' rounds.
SELECT d.id,
       d.name_bn,
       d.name_en,
       avg(b.best_score)::float8 AS average
FROM districts d
         JOIN profiles p ON p.district_id = d.id
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         JOIN user_round_bests b ON b.user_id = p.user_id
GROUP BY d.id
ORDER BY average DESC, d.id;

-- name: GetPlayerCard :one
SELECT p.user_id,
       p.username,
       p.display_name,
       p.avatar,
       p.frame,
       p.district_id,
       d.name_bn AS district_bn,
       d.name_en AS district_en,
       p.current_level,
       p.xp_total,
       p.stars_total,
       p.streak_current,
       p.streak_best
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
         LEFT JOIN districts d ON d.id = p.district_id
WHERE p.user_id = $1;

-- name: GetLatestComment :one
-- The comment card of the level the player passed last.
SELECT l.number AS level_number, c.title_bn, c.text_bn
FROM user_level_progress g
         JOIN levels l ON l.id = g.level_id
         JOIN level_comments c ON c.id = g.comment_id
WHERE g.user_id = $1
  AND g.passed_at IS NOT NULL
ORDER BY g.passed_at DESC
LIMIT 1;
