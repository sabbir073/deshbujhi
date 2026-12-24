-- name: ListOffices :many
-- Every office, with the day the player won its card.
SELECT o.key,
       o.level_number,
       o.name_bn,
       o.name_en,
       o.summary_bn,
       o.summary_en,
       o.reach_bn,
       o.reach_en,
       o.serves_city,
       o.serves_union,
       o.rarity,
       o.does_bn,
       o.does_en,
       o.when_title_bn,
       o.when_title_en,
       o.when_bn,
       o.when_en,
       o.source_title_bn,
       o.source_title_en,
       o.source_url,
       o.hotline,
       uo.earned_at
FROM offices o
         LEFT JOIN user_offices uo ON uo.office_key = o.key AND uo.user_id = $1
WHERE o.is_active
ORDER BY o.sort_order, o.key;

-- name: AwardOfficeCards :many
-- Gives the player the card of every office whose level they have passed, and returns the new ones.
INSERT INTO user_offices (user_id, office_key, earned_at)
SELECT sqlc.arg(user_id), o.key, sqlc.arg(earned_at)
FROM offices o
WHERE o.is_active
  AND o.level_number IN (SELECT l.number
                         FROM user_level_progress g
                                  JOIN levels l ON l.id = g.level_id
                         WHERE g.user_id = sqlc.arg(user_id)
                           AND g.passed_at IS NOT NULL)
ON CONFLICT DO NOTHING
RETURNING office_key;

-- name: CountOfficeCards :one
SELECT count(*)::int
FROM user_offices uo
         JOIN offices o ON o.key = uo.office_key
WHERE uo.user_id = $1
  AND o.is_active;
