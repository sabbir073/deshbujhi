-- name: AdminListEvents :many
-- Every event in the order of its day, with how full its quiz is and how many played it.
SELECT e.key,
       e.theme,
       e.title_bn,
       e.title_en,
       e.intro_bn,
       e.intro_en,
       e.greeting_bn,
       e.greeting_en,
       e.starts_on,
       e.day,
       e.badge_key,
       b.title_bn                                                                                     AS badge_title_bn,
       e.is_active,
       e.themed_home,
       e.map_day,
       e.image_id,
       e.accent,
       e.mood,
       e.focus_x,
       e.focus_y,
       e.front_image_id,
       e.shade_color,
       e.text_on_image,
       (SELECT count(*) FROM questions q WHERE q.event_key = e.key AND q.status = 'published' AND NOT q.pulled)::int AS questions,
       (SELECT count(*) FROM event_scores s WHERE s.event_key = e.key)::int                           AS players
FROM events e
         JOIN badges b ON b.key = e.badge_key
WHERE sqlc.narg(event_key)::text IS NULL
   OR e.key = sqlc.narg(event_key)
ORDER BY e.day;

-- name: AdminListEventBadges :many
-- The badges an event can give: the limited ones.
SELECT key, title_bn
FROM badges
WHERE is_limited
ORDER BY sort_order, key;

-- name: AdminLockEvent :one
SELECT *
FROM events
WHERE key = $1 FOR UPDATE;

-- name: AdminEventOnDay :one
-- The key of another event that ends on the same day, or no row.
SELECT key
FROM events
WHERE day = sqlc.arg(day)
  AND key <> sqlc.arg(except_key);

-- name: AdminIsLimitedBadge :one
SELECT EXISTS (SELECT 1 FROM badges WHERE key = $1 AND is_limited);

-- name: AdminInsertEventBadge :exec
-- The badge of a new event, placed after the limited badges that are already there.
INSERT INTO badges (key, title_bn, title_en, description_bn, description_en, icon, color, rule, is_limited, sort_order)
VALUES (sqlc.arg(key), sqlc.arg(title_bn), sqlc.arg(title_en), sqlc.arg(description_bn), sqlc.arg(description_en),
        sqlc.arg(icon), 'gold', 'manual', true,
        (SELECT COALESCE(max(sort_order), 190) + 10 FROM badges WHERE is_limited));

-- name: AdminInsertEvent :exec
INSERT INTO events (key, theme, title_bn, title_en, intro_bn, intro_en, greeting_bn, greeting_en, day, starts_on, badge_key, is_active, themed_home, image_id, accent,
                    mood, focus_x, focus_y, front_image_id, shade_color, text_on_image)
VALUES (sqlc.arg(key), sqlc.arg(theme), sqlc.arg(title_bn), sqlc.arg(title_en), sqlc.arg(intro_bn), sqlc.arg(intro_en),
        sqlc.arg(greeting_bn), sqlc.arg(greeting_en), sqlc.arg(day), sqlc.arg(starts_on), sqlc.arg(badge_key), false, true, sqlc.narg(image_id), sqlc.arg(accent),
        sqlc.arg(mood), sqlc.arg(focus_x), sqlc.arg(focus_y), sqlc.narg(front_image_id), sqlc.arg(shade_color), sqlc.arg(text_on_image));

-- name: AdminUpdateEvent :exec
UPDATE events
SET theme          = sqlc.arg(theme),
    title_bn       = sqlc.arg(title_bn),
    title_en       = sqlc.arg(title_en),
    intro_bn       = sqlc.arg(intro_bn),
    intro_en       = sqlc.arg(intro_en),
    greeting_bn    = sqlc.arg(greeting_bn),
    greeting_en    = sqlc.arg(greeting_en),
    day            = sqlc.arg(day),
    starts_on      = sqlc.arg(starts_on),
    badge_key      = sqlc.arg(badge_key),
    is_active      = sqlc.arg(is_active),
    themed_home    = sqlc.arg(themed_home),
    map_day        = sqlc.arg(map_day),
    image_id       = sqlc.narg(image_id),
    accent         = sqlc.arg(accent),
    mood           = sqlc.arg(mood),
    focus_x        = sqlc.arg(focus_x),
    focus_y        = sqlc.arg(focus_y),
    front_image_id = sqlc.narg(front_image_id),
    shade_color    = sqlc.arg(shade_color),
    text_on_image  = sqlc.arg(text_on_image)
WHERE key = sqlc.arg(key);
