-- +goose Up
-- The avatar is the key of one of the pictures drawn into the app, never a file.
ALTER TABLE profiles
    ADD COLUMN avatar               text CHECK (avatar ~ '^[a-z0-9_]{1,32}$'),
    ADD COLUMN profile_completed_at timestamptz;

-- One line under the level title that names what the level covers.
ALTER TABLE levels
    ADD COLUMN subtitle_bn text NOT NULL DEFAULT '',
    ADD COLUMN subtitle_en text NOT NULL DEFAULT '';

-- +goose Down
ALTER TABLE levels
    DROP COLUMN subtitle_en,
    DROP COLUMN subtitle_bn;

ALTER TABLE profiles
    DROP COLUMN profile_completed_at,
    DROP COLUMN avatar;
