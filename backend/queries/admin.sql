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
