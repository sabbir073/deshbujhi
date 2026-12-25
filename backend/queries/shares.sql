-- name: SaveShare :one
INSERT INTO shares (code, user_id, kind, ref, language, content)
VALUES ($1, $2, $3, $4, $5, $6)
ON CONFLICT (user_id, kind, ref, language) DO UPDATE
    SET content    = excluded.content,
        updated_at = now()
RETURNING code;

-- name: GetShare :one
SELECT s.kind, s.language::text AS language, s.content, p.display_name, p.username, p.avatar
FROM shares s
         JOIN users u ON u.id = s.user_id AND u.status = 'active'
         JOIN profiles p ON p.user_id = s.user_id
WHERE s.code = $1;

-- name: GetSharedRound :one
SELECT l.number                            AS level_number,
       a.round_no,
       a.correct_count,
       cardinality(a.question_ids)::int    AS questions,
       a.passed,
       a.stars
FROM round_attempts a
         JOIN levels l ON l.id = a.level_id
WHERE a.id = $1
  AND a.user_id = $2
  AND a.submitted_at IS NOT NULL;

-- name: GetSharedDaily :one
SELECT a.correct_count, cardinality(c.question_ids)::int AS questions
FROM daily_attempts a
         JOIN daily_challenges c ON c.day = a.day
WHERE a.user_id = $1
  AND a.day = $2
  AND a.submitted_at IS NOT NULL;

-- name: GetSharedEvent :one
-- The best result of the player in an event. Without one the event itself can still be shared.
SELECT e.title_bn,
       e.title_en,
       e.intro_bn,
       e.intro_en,
       s.best_count,
       COALESCE((SELECT max(cardinality(a.question_ids))
                 FROM event_attempts a
                 WHERE a.event_key = e.key
                   AND a.user_id = sqlc.arg(user_id)), 0)::int AS questions
FROM events e
         LEFT JOIN event_scores s ON s.event_key = e.key AND s.user_id = sqlc.arg(user_id)
WHERE e.key = sqlc.arg(key)
  AND e.is_active;

-- name: GetSharedLevel :one
SELECT l.number AS level_number, l.title_bn, l.title_en, c.title_bn AS comment_title, c.text_bn AS comment_text
FROM user_level_progress g
         JOIN levels l ON l.id = g.level_id
         LEFT JOIN level_comments c ON c.id = g.comment_id
WHERE g.user_id = $1
  AND l.number = $2
  AND g.passed_at IS NOT NULL;

-- name: GetSharedBadge :one
SELECT b.title_bn, b.title_en, b.description_bn, b.description_en
FROM badges b
         JOIN user_badges ub ON ub.badge_key = b.key
WHERE ub.user_id = $1
  AND b.key = $2;

-- name: GetSharedOffice :one
SELECT level_number, name_bn, name_en, summary_bn, summary_en
FROM offices
WHERE key = $1
  AND is_active;

-- name: GetSharedDuel :one
-- A finished duel, seen from the side of one player.
SELECT cardinality(d.question_ids)::int AS questions,
       mine.correct_count               AS my_count,
       rival.correct_count              AS rival_count,
       d.winner_id
FROM duels d
         JOIN duel_parts mine ON mine.duel_id = d.id AND mine.user_id = sqlc.arg(user_id)
         JOIN duel_parts rival ON rival.duel_id = d.id AND rival.user_id <> sqlc.arg(user_id)
WHERE d.code = sqlc.arg(code)
  AND d.settled_at IS NOT NULL
  AND NOT d.expired;

-- name: GetSharedDistrict :one
SELECT name_bn, name_en
FROM districts
WHERE id = $1;

-- name: GetSharedProfile :one
SELECT current_level, xp_total, streak_current
FROM profiles
WHERE user_id = $1;

-- name: GetDuelInvite :one
SELECT p.display_name, p.avatar, p.language::text AS language, p.current_level
FROM duels d
         JOIN profiles p ON p.user_id = d.challenger_id
         JOIN users u ON u.id = d.challenger_id AND u.status = 'active'
WHERE d.code = $1;

-- name: GetClassInvite :one
SELECT c.name, p.language::text AS language
FROM classes c
         JOIN profiles p ON p.user_id = c.teacher_id
         JOIN users u ON u.id = c.teacher_id AND u.status = 'active'
WHERE c.code = $1;

-- name: GetFriendInvite :one
SELECT p.display_name, p.avatar, p.language::text AS language, p.current_level
FROM profiles p
         JOIN users u ON u.id = p.user_id AND u.status = 'active'
WHERE p.friend_code = $1;
