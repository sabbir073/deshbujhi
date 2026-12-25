-- name: AdminCountPlayers :one
SELECT count(*)::int                              AS players,
       (count(*) FILTER (WHERE NOT is_guest))::int AS with_google
FROM users
WHERE status <> 'deleted';

-- name: AdminListPlayers :many
-- A player counts as active when one of their devices last talked to the server.
SELECT u.id,
       u.is_guest,
       (u.status = 'banned')::bool                           AS suspended,
       p.display_name,
       p.username,
       p.current_level,
       p.streak_current,
       COALESCE(d.name_bn, '')::text                         AS district_bn,
       COALESCE(w.xp, 0)::int                                AS weekly_xp,
       COALESCE(seen.last_seen_at, u.created_at)::timestamptz AS last_active_at,
       (f.user_id IS NOT NULL)::bool                         AS flagged,
       EXISTS (SELECT 1 FROM classes c WHERE c.teacher_id = u.id)::bool AS teacher,
       count(*) OVER ()::int                                 AS matching
FROM users u
         JOIN profiles p ON p.user_id = u.id
         LEFT JOIN districts d ON d.id = p.district_id
         LEFT JOIN weekly_xp w ON w.user_id = u.id AND w.week_start = sqlc.arg(week_start)::date
         LEFT JOIN player_flags f ON f.user_id = u.id
         LEFT JOIN LATERAL (SELECT max(dv.last_seen_at) AS last_seen_at FROM devices dv WHERE dv.user_id = u.id) seen ON true
WHERE u.status <> 'deleted'
  AND (sqlc.narg(search_pattern)::text IS NULL
    OR p.display_name ILIKE sqlc.narg(search_pattern)::text
    OR p.username ILIKE sqlc.narg(search_pattern)::text
    OR EXISTS (SELECT 1 FROM user_identities i WHERE i.user_id = u.id AND i.email ILIKE sqlc.narg(search_pattern)::text))
  AND (sqlc.arg(filter)::text <> 'guests' OR u.is_guest)
  AND (sqlc.arg(filter)::text <> 'google' OR NOT u.is_guest)
  AND (sqlc.arg(filter)::text <> 'flagged' OR f.user_id IS NOT NULL)
  AND (sqlc.arg(filter)::text <> 'teachers' OR EXISTS (SELECT 1 FROM classes c WHERE c.teacher_id = u.id))
ORDER BY CASE sqlc.arg(sort)::text
             WHEN 'level' THEN p.current_level
             WHEN 'weekly_xp' THEN COALESCE(w.xp, 0)
             WHEN 'streak' THEN p.streak_current
             END DESC NULLS LAST,
         CASE WHEN sqlc.arg(sort)::text = 'joined' THEN u.created_at END DESC NULLS LAST,
         COALESCE(seen.last_seen_at, u.created_at) DESC,
         u.id
LIMIT sqlc.arg(max_rows) OFFSET sqlc.arg(skip);

-- name: AdminGetPlayer :one
SELECT u.id,
       u.is_guest,
       u.created_at,
       (u.status = 'banned')::bool                                                          AS suspended,
       p.display_name,
       p.username,
       COALESCE(p.avatar, '')::text                                                         AS avatar,
       p.current_level,
       p.stars_total,
       p.streak_current,
       p.streak_best,
       p.shields,
       p.coins,
       p.league_tier,
       p.language::text                                                                     AS language,
       COALESCE(p.area_type::text, '')::text                                                AS area_type,
       COALESCE(d.name_bn, '')::text                                                        AS district_bn,
       COALESCE((SELECT w.xp FROM weekly_xp w WHERE w.user_id = u.id AND w.week_start = sqlc.arg(week_start)::date), 0)::int AS weekly_xp,
       COALESCE((SELECT i.email FROM user_identities i WHERE i.user_id = u.id LIMIT 1), '')::text AS email,
       COALESCE((SELECT max(dv.last_seen_at) FROM devices dv WHERE dv.user_id = u.id), u.created_at)::timestamptz AS last_active_at,
       COALESCE((SELECT f.signal FROM player_flags f WHERE f.user_id = u.id), '')::text     AS flag_signal,
       EXISTS (SELECT 1 FROM classes c WHERE c.teacher_id = u.id)::bool                     AS teacher,
       COALESCE((SELECT c.name FROM class_members m JOIN classes c ON c.id = m.class_id WHERE m.user_id = u.id), '')::text AS class_name,
       (SELECT count(*) FROM user_badges b WHERE b.user_id = u.id)::int                     AS badges,
       (SELECT count(*) FROM question_reports r WHERE r.user_id = u.id)::int                AS reports_sent,
       (SELECT count(*) FROM question_reports r WHERE r.user_id = u.id AND r.status = 'resolved')::int AS reports_accepted
FROM users u
         JOIN profiles p ON p.user_id = u.id
         LEFT JOIN districts d ON d.id = p.district_id
WHERE u.id = sqlc.arg(id)
  AND u.status <> 'deleted';

-- name: AdminGetPlayerDevice :one
-- The device the player used last.
SELECT os_version, model, app_version
FROM devices
WHERE user_id = sqlc.arg(user_id)
ORDER BY last_seen_at DESC
LIMIT 1;

-- name: AdminListPlayerRounds :many
-- The rounds and daily challenges a player finished, newest first.
SELECT played.kind, played.level_number, played.round_number, played.correct, played.total, played.stars,
       played.started_at, played.finished_at
FROM (SELECT 'level'::text                    AS kind,
             l.number::int                    AS level_number,
             a.round_no::int                  AS round_number,
             COALESCE(a.correct_count, 0)::int AS correct,
             cardinality(a.question_ids)::int AS total,
             COALESCE(a.stars, 0)::int        AS stars,
             a.started_at::timestamptz        AS started_at,
             a.submitted_at::timestamptz      AS finished_at
      FROM round_attempts a
               JOIN levels l ON l.id = a.level_id
      WHERE a.user_id = sqlc.arg(user_id)
        AND a.submitted_at IS NOT NULL
      UNION ALL
      SELECT 'daily'::text,
             0,
             0,
             COALESCE(a.correct_count, 0)::int,
             cardinality(c.question_ids)::int,
             0,
             a.started_at::timestamptz,
             a.submitted_at::timestamptz
      FROM daily_attempts a
               JOIN daily_challenges c ON c.day = a.day
      WHERE a.user_id = sqlc.arg(user_id)
        AND a.submitted_at IS NOT NULL) played
ORDER BY played.finished_at DESC
LIMIT sqlc.arg(max_rows);

-- name: AdminLockPlayer :one
SELECT u.id, u.status, u.is_guest, p.display_name, p.username, p.shields
FROM users u
         JOIN profiles p ON p.user_id = u.id
WHERE u.id = sqlc.arg(id)
  AND u.status <> 'deleted'
    FOR UPDATE OF u;

-- name: AdminSetPlayerStatus :exec
UPDATE users
SET status = sqlc.arg(status)
WHERE id = sqlc.arg(id);

-- name: AdminSetPlayerDeleted :exec
-- Closes an account. It is removed for good once the week of grace is over.
UPDATE users
SET status     = 'deleted',
    deleted_at = sqlc.arg(deleted_at)
WHERE id = sqlc.arg(id);

-- name: AdminGivePlayerShield :exec
UPDATE profiles
SET shields    = shields + 1,
    updated_at = sqlc.arg(now)::timestamptz
WHERE user_id = sqlc.arg(user_id);

-- name: AdminResetPlayerProfile :exec
UPDATE profiles
SET xp_total         = 0,
    current_level    = 1,
    stars_total      = 0,
    streak_current   = 0,
    last_played_date = NULL,
    updated_at       = sqlc.arg(now)::timestamptz
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerSets :exec
-- The rounds of a set and the attempts at them go with the set.
DELETE
FROM user_level_sets
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerLevelProgress :exec
DELETE
FROM user_level_progress
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerRoundBests :exec
DELETE
FROM user_round_bests
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerSeenQuestions :exec
DELETE
FROM user_seen_questions
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerMistakes :exec
DELETE
FROM user_mistakes
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerOffices :exec
DELETE
FROM user_offices
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerBadges :exec
DELETE
FROM user_badges
WHERE user_id = sqlc.arg(user_id);

-- name: AdminDeletePlayerWeeklyXp :exec
DELETE
FROM weekly_xp
WHERE user_id = sqlc.arg(user_id)
  AND week_start = sqlc.arg(week_start)::date;

-- name: AdminExportPlayerProfile :one
SELECT (to_jsonb(p) - 'user_id')::jsonb AS profile
FROM profiles p
WHERE p.user_id = sqlc.arg(user_id);

-- name: AdminExportPlayerRows :one
-- Everything else the game holds about a player, one list for each kind of record.
SELECT jsonb_build_object(
               'sign_in', COALESCE((SELECT jsonb_agg(jsonb_build_object('provider', i.provider, 'email', i.email, 'linked_at', i.linked_at))
                                    FROM user_identities i WHERE i.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'photos', COALESCE((SELECT jsonb_agg(jsonb_build_object('uploaded_at', ph.created_at, 'jpeg_base64', encode(ph.bytes, 'base64')) ORDER BY ph.created_at)
                                   FROM player_photos ph WHERE ph.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'shared_links', COALESCE((SELECT jsonb_agg(jsonb_build_object('code', s.code, 'kind', s.kind, 'content', s.content, 'at', s.created_at) ORDER BY s.created_at)
                                         FROM shares s WHERE s.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'light', COALESCE((SELECT jsonb_agg(jsonb_build_object('total', p.light_total)) FROM profiles p WHERE p.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'devices', COALESCE((SELECT jsonb_agg(jsonb_build_object('model', d.model, 'os_version', d.os_version, 'app_version', d.app_version,
                                                                        'first_seen_at', d.created_at, 'last_seen_at', d.last_seen_at))
                                    FROM devices d WHERE d.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'levels', COALESCE((SELECT jsonb_agg(jsonb_build_object('level', l.number, 'passed_at', g.passed_at) ORDER BY l.number)
                                   FROM user_level_progress g JOIN levels l ON l.id = g.level_id WHERE g.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'rounds', COALESCE((SELECT jsonb_agg(jsonb_build_object('level', l.number, 'round', a.round_no, 'started_at', a.started_at,
                                                                       'finished_at', a.submitted_at, 'correct', a.correct_count, 'stars', a.stars,
                                                                       'answers', a.answers) ORDER BY a.started_at)
                                   FROM round_attempts a JOIN levels l ON l.id = a.level_id WHERE a.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'daily_challenges', COALESCE((SELECT jsonb_agg(jsonb_build_object('day', a.day, 'finished_at', a.submitted_at, 'correct', a.correct_count,
                                                                                 'answers', a.answers) ORDER BY a.day)
                                             FROM daily_attempts a WHERE a.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'days_played', COALESCE((SELECT jsonb_agg(jsonb_build_object('day', a.day, 'rounds', a.rounds_finished, 'shielded', a.shielded) ORDER BY a.day)
                                        FROM daily_activity a WHERE a.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'coins', COALESCE((SELECT jsonb_agg(jsonb_build_object('amount', t.amount, 'reason', t.reason, 'at', t.created_at) ORDER BY t.created_at)
                                  FROM coin_transactions t WHERE t.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'badges', COALESCE((SELECT jsonb_agg(jsonb_build_object('badge', b.badge_key, 'earned_at', b.earned_at) ORDER BY b.earned_at)
                                   FROM user_badges b WHERE b.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'office_cards', COALESCE((SELECT jsonb_agg(jsonb_build_object('office', o.office_key, 'earned_at', o.earned_at) ORDER BY o.earned_at)
                                         FROM user_offices o WHERE o.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'question_reports', COALESCE((SELECT jsonb_agg(jsonb_build_object('reason', r.reason, 'detail', r.detail, 'status', r.status, 'at', r.created_at) ORDER BY r.created_at)
                                             FROM question_reports r WHERE r.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'classes_joined', COALESCE((SELECT jsonb_agg(jsonb_build_object('class', c.name, 'school', c.school, 'joined_at', m.joined_at))
                                           FROM class_members m JOIN classes c ON c.id = m.class_id WHERE m.user_id = sqlc.arg(user_id)), '[]'::jsonb),
               'classes_taught', COALESCE((SELECT jsonb_agg(jsonb_build_object('class', c.name, 'school', c.school, 'created_at', c.created_at))
                                           FROM classes c WHERE c.teacher_id = sqlc.arg(user_id)), '[]'::jsonb)
       )::jsonb AS rows;

-- name: AdminListReportedPlayers :many
-- Players with open reports, the most reported first, with what was picked and the newest note.
SELECT p.user_id,
       p.display_name,
       p.username,
       COALESCE(p.avatar, '')::text                                       AS avatar,
       (u.status = 'banned')::bool                                        AS suspended,
       count(*)::int                                                      AS reports,
       array_agg(DISTINCT r.reason::text ORDER BY r.reason::text)::text[] AS reasons,
       COALESCE((array_agg(r.note ORDER BY r.created_at DESC) FILTER (WHERE r.note <> ''))[1], '')::text AS note,
       max(r.created_at)::timestamptz                                     AS last_reported_at
FROM player_reports r
         JOIN users u ON u.id = r.reported_id AND u.status <> 'deleted'
         JOIN profiles p ON p.user_id = u.id
WHERE r.resolved_at IS NULL
GROUP BY p.user_id, p.display_name, p.username, p.avatar, u.status
ORDER BY reports DESC, last_reported_at DESC
LIMIT sqlc.arg(max_rows);

-- name: AdminSettlePlayerReports :execrows
UPDATE player_reports
SET resolved_at = sqlc.arg(now)::timestamptz
WHERE reported_id = sqlc.arg(player_id)
  AND resolved_at IS NULL;
