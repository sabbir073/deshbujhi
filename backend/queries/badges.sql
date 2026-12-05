-- name: ListBadges :many
-- The whole catalogue with the day the player earned each badge, and how many players hold it.
SELECT b.key,
       b.title_bn,
       b.title_en,
       b.description_bn,
       b.description_en,
       b.icon,
       b.color,
       b.is_limited,
       ub.earned_at,
       (SELECT count(*) FROM user_badges h WHERE h.badge_key = b.key)::int AS holders
FROM badges b
         LEFT JOIN user_badges ub ON ub.badge_key = b.key AND ub.user_id = $1
WHERE b.is_active
   OR ub.user_id IS NOT NULL
ORDER BY b.sort_order, b.key;

-- name: ListUnearnedBadges :many
SELECT b.key,
       b.title_bn,
       b.title_en,
       b.description_bn,
       b.description_en,
       b.icon,
       b.color,
       b.is_limited,
       b.rule,
       b.threshold
FROM badges b
WHERE b.is_active
  AND b.rule <> 'manual'
  AND NOT EXISTS (SELECT 1 FROM user_badges ub WHERE ub.badge_key = b.key AND ub.user_id = $1)
ORDER BY b.sort_order, b.key;

-- name: AwardBadge :exec
INSERT INTO user_badges (user_id, badge_key, earned_at)
VALUES ($1, $2, $3)
ON CONFLICT DO NOTHING;

-- name: CountBadges :one
SELECT count(*)::int
FROM user_badges
WHERE user_id = $1;

-- name: CountActivePlayers :one
SELECT count(*)::int
FROM users
WHERE status = 'active';

-- name: CountPassedLevels :one
SELECT count(*)::int
FROM user_level_progress
WHERE user_id = $1
  AND passed_at IS NOT NULL;

-- name: HasPassedLevelNumber :one
SELECT EXISTS (SELECT 1
               FROM user_level_progress g
                        JOIN levels l ON l.id = g.level_id
               WHERE g.user_id = sqlc.arg(user_id)
                 AND g.passed_at IS NOT NULL
                 AND l.number = sqlc.arg(level_number));

-- name: ListCommentCards :many
-- Every comment card the player has won, the latest first.
SELECT l.number AS level_number, l.title_bn AS level_title_bn, l.title_en AS level_title_en,
       c.title_bn, c.text_bn, g.passed_at
FROM user_level_progress g
         JOIN levels l ON l.id = g.level_id
         JOIN level_comments c ON c.id = g.comment_id
WHERE g.user_id = $1
  AND g.passed_at IS NOT NULL
ORDER BY g.passed_at DESC;
