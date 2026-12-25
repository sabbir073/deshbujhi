-- name: CreateUser :one
INSERT INTO users (is_guest)
VALUES ($1)
RETURNING id;

-- name: CreateProfile :exec
INSERT INTO profiles (user_id, username, display_name)
VALUES ($1, $2, $3);

-- name: UpsertDevice :one
INSERT INTO devices (user_id, install_id, app_version, os_version, model)
VALUES ($1, $2, $3, $4, $5)
ON CONFLICT (user_id, install_id) DO UPDATE
    SET app_version  = EXCLUDED.app_version,
        os_version   = EXCLUDED.os_version,
        model        = EXCLUDED.model,
        last_seen_at = now()
RETURNING id;

-- name: TouchDevice :exec
UPDATE devices
SET last_seen_at = now()
WHERE id = $1;

-- name: InsertRefreshToken :one
INSERT INTO refresh_tokens (user_id, device_id, family_id, token_hash, expires_at)
VALUES ($1, $2, $3, $4, $5)
RETURNING id;

-- name: GetRefreshTokenForUpdate :one
SELECT rt.id,
       rt.user_id,
       rt.device_id,
       rt.family_id,
       rt.expires_at,
       rt.revoked_at,
       rt.replaced_by,
       u.status,
       u.is_guest
FROM refresh_tokens rt
         JOIN users u ON u.id = rt.user_id
WHERE rt.token_hash = $1
    FOR UPDATE OF rt;

-- name: MarkRefreshTokenRotated :exec
UPDATE refresh_tokens
SET revoked_at  = $2,
    replaced_by = $3
WHERE id = $1;

-- name: RevokeRefreshFamily :exec
UPDATE refresh_tokens
SET revoked_at = now()
WHERE family_id = $1
  AND revoked_at IS NULL;

-- name: RevokeRefreshFamilyByTokenHash :exec
UPDATE refresh_tokens
SET revoked_at = now()
WHERE revoked_at IS NULL
  AND family_id = (SELECT f.family_id FROM refresh_tokens f WHERE f.token_hash = $1);

-- name: GetMe :one
SELECT u.id,
       u.is_guest,
       p.username,
       p.display_name,
       p.avatar,
       p.profile_completed_at,
       p.last_played_date,
       p.district_id,
       p.area_type,
       p.language,
       p.xp_total,
       p.coins,
       p.current_level,
       p.streak_current,
       p.streak_best,
       p.shields,
       p.frame,
       i.email
FROM users u
         JOIN profiles p ON p.user_id = u.id
         LEFT JOIN user_identities i ON i.user_id = u.id AND i.provider = 'google'
WHERE u.id = $1
  AND u.status = 'active';

-- name: GetUserByIdentity :one
SELECT u.id, u.status, u.deleted_at
FROM user_identities i
         JOIN users u ON u.id = i.user_id
WHERE i.provider = $1
  AND i.subject = $2;

-- name: GetUserForLink :one
SELECT status, is_guest
FROM users
WHERE id = $1
    FOR UPDATE;

-- name: LinkIdentity :exec
INSERT INTO user_identities (user_id, provider, subject, email)
VALUES ($1, $2, $3, $4);

-- name: TouchIdentityEmail :exec
UPDATE user_identities
SET email = $3
WHERE provider = $1
  AND subject = $2;

-- name: MarkUserRegistered :exec
UPDATE users
SET is_guest = false
WHERE id = $1;

-- name: SetDisplayName :exec
UPDATE profiles
SET display_name = $2
WHERE user_id = $1;

-- name: UpdateProfile :exec
-- Changes only the columns the caller names; a null argument keeps the stored value.
UPDATE profiles
SET display_name         = COALESCE(sqlc.narg(display_name), display_name),
    username             = COALESCE(sqlc.narg(username), username),
    avatar               = COALESCE(sqlc.narg(avatar), avatar),
    district_id          = COALESCE(sqlc.narg(district_id), district_id),
    area_type            = COALESCE(sqlc.narg(area_type), area_type),
    language             = COALESCE(sqlc.narg(language), language),
    profile_completed_at = CASE
                               WHEN sqlc.arg(complete_setup)::boolean THEN COALESCE(profile_completed_at, now())
                               ELSE profile_completed_at
        END,
    updated_at           = now()
WHERE user_id = sqlc.arg(user_id);

-- name: UsernameTakenByOther :one
SELECT EXISTS (SELECT 1
               FROM profiles
               WHERE username = sqlc.arg(username)
                 AND user_id <> sqlc.arg(user_id));

-- name: ListDistricts :many
SELECT id, name_bn, name_en, division_bn, division_en, latitude::float8 AS latitude, longitude::float8 AS longitude
FROM districts
ORDER BY name_en;

-- name: MarkUserDeleted :one
UPDATE users
SET status     = 'deleted',
    deleted_at = $2
WHERE id = $1
  AND status = 'active'
RETURNING is_guest;

-- name: DeleteUser :exec
-- Everything a player owns hangs off the users row and goes with it.
DELETE
FROM users
WHERE id = $1;

-- name: RestoreUser :exec
UPDATE users
SET status     = 'active',
    deleted_at = NULL
WHERE id = $1
  AND status = 'deleted';

-- name: RevokeUserTokens :exec
UPDATE refresh_tokens
SET revoked_at = now()
WHERE user_id = $1
  AND revoked_at IS NULL;

-- name: PurgeDeletedUsers :execrows
DELETE
FROM users
WHERE status = 'deleted'
  AND deleted_at < $1;

-- name: PurgeIdleGuests :execrows
-- A guest who has not opened the app since the cutoff is removed with everything they own.
DELETE
FROM users u
WHERE u.is_guest
  AND u.created_at < sqlc.arg(cutoff)::timestamptz
  AND NOT EXISTS (SELECT 1 FROM devices d WHERE d.user_id = u.id AND d.last_seen_at >= sqlc.arg(cutoff)::timestamptz);
