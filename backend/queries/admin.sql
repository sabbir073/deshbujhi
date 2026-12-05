-- Queries of the admin panel: the team, its sessions, the audit log, app settings and the overview.

-- name: GetAdminMemberByEmail :one
SELECT *
FROM admin_members
WHERE email = $1
  AND removed_at IS NULL;

-- name: GetAdminMember :one
SELECT *
FROM admin_members
WHERE id = $1
  AND removed_at IS NULL;

-- name: GetAdminMemberForUpdate :one
SELECT *
FROM admin_members
WHERE id = $1
  AND removed_at IS NULL
FOR UPDATE;

-- name: ListAdminMembers :many
SELECT *
FROM admin_members
WHERE removed_at IS NULL
ORDER BY created_at, id;

-- name: CountAdminOwners :one
SELECT count(*)::int
FROM admin_members
WHERE removed_at IS NULL
  AND role = 'owner';

-- name: InsertAdminMember :one
INSERT INTO admin_members (email, name, note, role, invited_by, created_at)
VALUES ($1, $2, $3, $4, $5, $6)
RETURNING *;

-- name: UpdateAdminMember :one
UPDATE admin_members
SET name = $2,
    note = $3,
    role = $4
WHERE id = $1
RETURNING *;

-- name: RemoveAdminMember :exec
-- The Google account and the authenticator secret are let go, so the person can be invited again.
UPDATE admin_members
SET removed_at        = $2,
    google_subject    = NULL,
    totp_secret       = NULL,
    totp_confirmed_at = NULL
WHERE id = $1;

-- name: SetAdminMemberGoogle :exec
UPDATE admin_members
SET google_subject = $2
WHERE id = $1;

-- name: SetAdminTotpSecret :exec
UPDATE admin_members
SET totp_secret = $2
WHERE id = $1
  AND totp_confirmed_at IS NULL;

-- name: AcceptAdminCode :exec
-- A right code confirms a new secret, remembers its time step and forgives earlier wrong codes.
UPDATE admin_members
SET totp_confirmed_at = COALESCE(totp_confirmed_at, sqlc.arg(now)::timestamptz),
    totp_last_step    = sqlc.arg(step),
    failed_codes      = 0,
    locked_until      = NULL,
    last_seen_at      = sqlc.arg(now)::timestamptz
WHERE id = sqlc.arg(id);

-- name: FailAdminCode :exec
UPDATE admin_members
SET failed_codes = CASE WHEN failed_codes + 1 >= sqlc.arg(max_fails)::int THEN 0 ELSE failed_codes + 1 END,
    locked_until = CASE WHEN failed_codes + 1 >= sqlc.arg(max_fails)::int THEN sqlc.arg(lock_until)::timestamptz ELSE locked_until END
WHERE id = sqlc.arg(id);

-- name: ResetAdminTotp :exec
UPDATE admin_members
SET totp_secret       = NULL,
    totp_confirmed_at = NULL,
    totp_last_step    = 0,
    failed_codes      = 0,
    locked_until      = NULL
WHERE id = $1;

-- name: InsertAdminSession :exec
INSERT INTO admin_sessions (token_hash, member_id, created_at, last_used_at, expires_at)
VALUES ($1, $2, sqlc.arg(now), sqlc.arg(now), $3);

-- name: GetAdminSession :one
SELECT s.verified_at, s.last_used_at, s.expires_at, sqlc.embed(m)
FROM admin_sessions s
         JOIN admin_members m ON m.id = s.member_id
WHERE s.token_hash = $1
  AND m.removed_at IS NULL;

-- name: TouchAdminSession :exec
UPDATE admin_sessions
SET last_used_at = $2
WHERE token_hash = $1;

-- name: VerifyAdminSession :exec
UPDATE admin_sessions
SET verified_at  = $2,
    last_used_at = $2
WHERE token_hash = $1;

-- name: DeleteAdminSession :exec
DELETE
FROM admin_sessions
WHERE token_hash = $1;

-- name: DeleteAdminSessionsOfMember :exec
DELETE
FROM admin_sessions
WHERE member_id = $1;

-- name: DeleteStaleAdminSessions :exec
DELETE
FROM admin_sessions
WHERE expires_at < sqlc.arg(now)
   OR last_used_at < sqlc.arg(idle_before);

-- name: InsertAudit :exec
INSERT INTO audit_log (member_id, member_name, member_role, action, summary, reason, target_type, target_id, created_at)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9);

-- name: ListAudit :many
SELECT id, member_name, member_role, summary, reason, created_at
FROM audit_log
WHERE (sqlc.narg(before)::uuid IS NULL OR id < sqlc.narg(before)::uuid)
ORDER BY id DESC
LIMIT sqlc.arg(row_limit);

-- name: ListAppConfig :many
SELECT key, value
FROM app_config;

-- name: UpsertAppConfig :exec
INSERT INTO app_config (key, value, updated_at, updated_by)
VALUES ($1, $2, $3, $4)
ON CONFLICT (key) DO UPDATE
    SET value      = EXCLUDED.value,
        updated_at = EXCLUDED.updated_at,
        updated_by = EXCLUDED.updated_by;

-- name: CountReviewQueue :one
SELECT count(*)::int
FROM questions
WHERE status = 'in_review';

-- name: CountOpenReports :one
-- Reports are worked on question by question, so questions are counted, not reports.
SELECT count(DISTINCT question_id)::int                                                AS questions,
       count(DISTINCT question_id) FILTER (WHERE created_at >= sqlc.arg(today_start))::int AS new_today
FROM question_reports
WHERE status = 'open';

-- name: AdminDailyStats :many
-- One row for each Dhaka calendar day: who started a round, how many rounds were
-- finished and how many players finished at least one.
-- The days are plain timestamps, so that "AT TIME ZONE" reads them as Dhaka midnights.
SELECT d.day::date                                                               AS day,
       count(DISTINCT a.user_id)::int                                            AS players,
       count(a.id) FILTER (WHERE a.submitted_at IS NOT NULL)::int                AS rounds,
       count(DISTINCT a.user_id) FILTER (WHERE a.submitted_at IS NOT NULL)::int  AS finishers
FROM generate_series(sqlc.arg(first_day)::date::timestamp, sqlc.arg(last_day)::date::timestamp, interval '1 day') AS d(day)
         LEFT JOIN round_attempts a
                   ON a.started_at >= (d.day AT TIME ZONE 'Asia/Dhaka')
                       AND a.started_at < ((d.day + interval '1 day') AT TIME ZONE 'Asia/Dhaka')
GROUP BY d.day
ORDER BY d.day;

-- name: AdminNewPlayerFunnel :one
-- What became of the players who installed the app since a moment.
SELECT count(*)::int                                AS opened,
       count(*) FILTER (WHERE EXISTS (SELECT 1
                                      FROM round_attempts a
                                      WHERE a.user_id = u.id
                                        AND a.submitted_at IS NOT NULL))::int AS finished_round,
       count(*) FILTER (WHERE NOT u.is_guest)::int  AS signed_in,
       count(*) FILTER (WHERE EXISTS (SELECT 1
                                      FROM round_attempts a
                                      WHERE a.user_id = u.id
                                        AND (a.started_at AT TIME ZONE 'Asia/Dhaka')::date =
                                            (u.created_at AT TIME ZONE 'Asia/Dhaka')::date + 1))::int AS played_day_two
FROM users u
WHERE u.created_at >= sqlc.arg(since)
  AND u.status <> 'deleted';

-- name: AdminLevelHealth :many
-- Every level with its approved questions, the players standing on it and how often
-- its rounds were passed since a moment.
SELECT l.number,
       l.title_bn,
       l.is_published,
       l.min_to_publish,
       (SELECT count(*) FROM questions q WHERE q.level_id = l.id AND q.status = 'published')::int AS approved,
       (SELECT count(*) FROM profiles p WHERE p.current_level = l.number)::int                    AS players,
       (SELECT count(*)
        FROM round_attempts a
        WHERE a.level_id = l.id
          AND a.submitted_at IS NOT NULL
          AND a.started_at >= sqlc.arg(since))::int                                               AS rounds,
       (SELECT count(*)
        FROM round_attempts a
        WHERE a.level_id = l.id
          AND a.passed
          AND a.started_at >= sqlc.arg(since))::int                                               AS passed
FROM levels l
ORDER BY l.number;

-- name: AdminListSources :many
-- Every source with the questions that cite it and how many of them wait for a recheck.
SELECT sqlc.embed(s),
       (SELECT count(*) FROM questions q WHERE q.source_id = s.id AND q.status <> 'retired')::int AS questions,
       (SELECT count(*) FROM questions q WHERE q.source_id = s.id AND q.needs_recheck)::int       AS to_recheck
FROM sources s
ORDER BY s.title_bn, s.id;

-- name: AdminGetSource :one
SELECT sqlc.embed(s),
       (SELECT count(*) FROM questions q WHERE q.source_id = s.id AND q.status <> 'retired')::int AS questions,
       (SELECT count(*) FROM questions q WHERE q.source_id = s.id AND q.needs_recheck)::int       AS to_recheck
FROM sources s
WHERE s.id = $1;

-- name: AdminInsertSource :one
INSERT INTO sources (title_bn, url, kind, last_checked_on, body_text, created_at, updated_at)
VALUES ($1, $2, $3, $4, $5, sqlc.arg(now), sqlc.arg(now))
RETURNING id;

-- name: AdminUpdateSource :execrows
UPDATE sources
SET title_bn   = $2,
    url        = $3,
    kind       = $4,
    body_text  = $5,
    updated_at = $6
WHERE id = $1;

-- name: AdminMarkSourceChecked :execrows
-- The source reads as the questions say: the check date moves and the "changed" mark goes.
UPDATE sources
SET last_checked_on = $2,
    changed_at      = NULL,
    updated_at      = $3
WHERE id = $1;

-- name: AdminMarkSourceChanged :execrows
UPDATE sources
SET changed_at = $2,
    updated_at = $2
WHERE id = $1;

-- name: AdminFlagQuestionsOfSource :execrows
-- Every live or waiting question of a changed source must be looked at again.
UPDATE questions
SET needs_recheck = true
WHERE source_id = $1
  AND status <> 'retired';

-- name: AdminPullQuestionsOfSource :execrows
-- Takes the published questions of a changed source out of the rounds and into the review queue.
UPDATE questions
SET status       = 'in_review',
    submitted_at = sqlc.arg(now)::timestamptz,
    assigned_to  = NULL,
    updated_at   = sqlc.arg(now)::timestamptz
WHERE source_id = sqlc.arg(source_id)
  AND status = 'published';

-- name: AdminDeleteSource :execrows
-- Only a source no question cites can go.
DELETE
FROM sources s
WHERE s.id = $1
  AND NOT EXISTS (SELECT 1 FROM questions q WHERE q.source_id = s.id);

-- name: AdminListLevels :many
-- Every level with its approved questions, active comments, the players standing on it
-- and how often its rounds were passed since a moment.
SELECT l.id,
       l.number,
       l.title_bn,
       l.is_published,
       l.min_to_publish,
       (SELECT count(*) FROM questions q WHERE q.level_id = l.id AND q.status = 'published')::int AS approved,
       (SELECT count(*) FROM level_comments c WHERE c.level_id = l.id AND c.is_active)::int      AS comments,
       (SELECT count(*) FROM profiles p WHERE p.current_level = l.number)::int                    AS players,
       (SELECT count(*)
        FROM round_attempts a
        WHERE a.level_id = l.id
          AND a.submitted_at IS NOT NULL
          AND a.started_at >= sqlc.arg(since))::int                                               AS rounds,
       (SELECT count(*)
        FROM round_attempts a
        WHERE a.level_id = l.id
          AND a.passed
          AND a.started_at >= sqlc.arg(since))::int                                               AS passed
FROM levels l
ORDER BY l.number;

-- name: AdminGetLevel :one
SELECT sqlc.embed(l),
       (SELECT count(*) FROM questions q WHERE q.level_id = l.id AND q.status = 'published')::int AS approved,
       (SELECT count(*) FROM questions q WHERE q.level_id = l.id AND q.status <> 'retired')::int  AS questions
FROM levels l
WHERE l.id = $1;

-- name: AdminGetLevelForUpdate :one
SELECT *
FROM levels
WHERE id = $1
FOR UPDATE;

-- name: AdminNextLevelNumber :one
SELECT (COALESCE(max(number), 0) + 1)::int
FROM levels;

-- name: AdminInsertLevel :one
INSERT INTO levels (number, title_bn, title_en, subtitle_bn, subtitle_en, target_difficulty, topic, created_at, updated_at)
VALUES ($1, $2, $3, $4, $5, $6, $7, sqlc.arg(now), sqlc.arg(now))
RETURNING id;

-- name: AdminUpdateLevel :exec
UPDATE levels
SET title_bn          = $2,
    title_en          = $3,
    subtitle_bn       = $4,
    subtitle_en       = $5,
    target_difficulty = $6,
    topic             = $7,
    updated_at        = $8
WHERE id = $1;

-- name: AdminTouchLevel :exec
UPDATE levels
SET updated_at = $2
WHERE id = $1;

-- name: AdminCountUnpublishedBelow :one
-- Levels open in order, so every level before a new one must be live already.
SELECT count(*)::int
FROM levels
WHERE number < $1
  AND NOT is_published;

-- name: AdminPublishLevel :exec
UPDATE levels
SET is_published = true,
    published_at = $2,
    updated_at   = $2
WHERE id = $1;

-- name: AdminListLevelComments :many
SELECT id, title_bn, text_bn
FROM level_comments
WHERE level_id = $1
  AND is_active
ORDER BY created_at, id;

-- name: AdminCountLevelComments :one
SELECT count(*)::int
FROM level_comments
WHERE level_id = $1
  AND is_active;

-- name: AdminInsertLevelComment :one
INSERT INTO level_comments (level_id, title_bn, text_bn, created_at)
VALUES ($1, $2, $3, $4)
RETURNING id;

-- name: AdminUpdateLevelComment :execrows
UPDATE level_comments
SET title_bn = $3,
    text_bn  = $4
WHERE id = $1
  AND level_id = $2
  AND is_active;

-- name: AdminRetireLevelComment :execrows
-- The row stays, because players who won the comment keep it on their profile.
UPDATE level_comments
SET is_active = false
WHERE id = $1
  AND level_id = $2
  AND is_active;
