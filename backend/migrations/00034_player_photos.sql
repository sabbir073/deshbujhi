-- +goose Up
-- A photo a player uploaded for the profile. The server draws it again as a small JPEG before
-- it is stored, so nothing the phone wrote into the file, such as the place, is kept.
CREATE TABLE player_photos (
    id         uuid PRIMARY KEY     DEFAULT gen_random_uuid(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    bytes      bytea       NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX player_photos_user_idx ON player_photos (user_id);

-- The avatar is now the key of a drawn picture, or "photo/" and the id of a photo.
ALTER TABLE profiles
    DROP CONSTRAINT profiles_avatar_check,
    ADD CONSTRAINT profiles_avatar_check CHECK (avatar ~ '^([a-z0-9_]{1,32}|photo/[0-9a-f-]{36})$'),
    -- Set when the team removed a photo: no new one may be uploaded before this time.
    ADD COLUMN photo_blocked_until timestamptz,
    ADD COLUMN photo_uploads       smallint NOT NULL DEFAULT 0,
    ADD COLUMN photo_uploads_day   date;

ALTER TYPE player_report_reason ADD VALUE IF NOT EXISTS 'photo';

-- +goose Down
UPDATE profiles SET avatar = NULL WHERE avatar LIKE 'photo/%';
ALTER TABLE profiles
    DROP COLUMN photo_uploads_day,
    DROP COLUMN photo_uploads,
    DROP COLUMN photo_blocked_until,
    DROP CONSTRAINT profiles_avatar_check,
    ADD CONSTRAINT profiles_avatar_check CHECK (avatar ~ '^[a-z0-9_]{1,32}$');
DROP TABLE player_photos;
