-- +goose Up
-- The team decides whether the home screen wears the colours of an event while it runs.
ALTER TABLE events
    ADD COLUMN themed_home boolean NOT NULL DEFAULT true;

-- +goose Down
ALTER TABLE events
    DROP COLUMN themed_home;
