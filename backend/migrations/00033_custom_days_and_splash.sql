-- +goose Up
-- A picture the team uploaded: the art of a special day or of the opening screen.
-- It is small, so it lives beside the rows that point at it and is backed up with them.
CREATE TABLE media (
    id           uuid PRIMARY KEY     DEFAULT uuidv7(),
    content_type text        NOT NULL CHECK (content_type IN ('image/png', 'image/jpeg', 'image/webp')),
    bytes        bytea       NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now()
);

-- A special day no longer has to be one of the four drawn into the app:
-- the theme "custom" shows the uploaded picture in the colour the team chose.
ALTER TABLE events
    ADD COLUMN image_id uuid REFERENCES media (id),
    ADD COLUMN accent   text NOT NULL DEFAULT '' CHECK (accent ~ '^(#[0-9a-f]{6})?$');

-- +goose Down
ALTER TABLE events
    DROP COLUMN accent,
    DROP COLUMN image_id;
DROP TABLE media;
