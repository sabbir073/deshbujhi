-- name: GetLightDay :one
SELECT day, question_ids
FROM light_days
WHERE user_id = $1;

-- name: SaveLightDay :exec
INSERT INTO light_days (user_id, day, question_ids)
VALUES ($1, $2, $3)
ON CONFLICT (user_id) DO UPDATE SET day          = excluded.day,
                                    question_ids = excluded.question_ids;

-- name: AddLight :one
UPDATE profiles
SET light_total = light_total + sqlc.arg(added)::integer
WHERE user_id = sqlc.arg(user_id)
RETURNING light_total, district_id;

-- name: MarkDistrictLit :exec
INSERT INTO district_lit_days (day, district_id)
VALUES ($1, $2)
ON CONFLICT DO NOTHING;

-- name: GetPlayerLight :one
SELECT light_total, district_id
FROM profiles
WHERE user_id = $1;

-- name: ListDistrictLight :many
-- The light of every district: the lifetime totals of the active players who are in it now.
SELECT d.id,
       d.population,
       COALESCE(sum(p.light_total), 0)::bigint AS total,
       count(p.user_id)::integer               AS players,
       COALESCE(l.lights, 0)::integer          AS reached,
       l.reached_at,
       EXISTS (SELECT 1
               FROM district_lit_days t
               WHERE t.district_id = d.id
                 AND t.day = sqlc.arg(today)) AS lit_today
FROM districts d
         LEFT JOIN (SELECT p.user_id, p.district_id, p.light_total
                    FROM profiles p
                             JOIN users u ON u.id = p.user_id AND u.status = 'active'
                    WHERE p.light_total > 0) p ON p.district_id = d.id
         LEFT JOIN district_lights l ON l.district_id = d.id
GROUP BY d.id, l.district_id
ORDER BY d.id;

-- name: SaveReachedLights :exec
INSERT INTO district_lights (district_id, lights, reached_at)
VALUES ($1, $2, $3)
ON CONFLICT (district_id) DO UPDATE SET lights     = excluded.lights,
                                        reached_at = excluded.reached_at
WHERE district_lights.lights < excluded.lights;

-- name: GetMapDay :one
-- The national day of today, when the team wants the map to mark the districts that gave light.
SELECT title_bn, title_en
FROM events
WHERE is_active
  AND map_day
  AND day = sqlc.arg(today)
LIMIT 1;
