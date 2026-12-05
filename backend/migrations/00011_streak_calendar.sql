-- +goose Up
-- A day the player did not play but a streak shield covered. Such a row has no rounds.
ALTER TABLE daily_activity
    ADD COLUMN shielded boolean NOT NULL DEFAULT false;

-- +goose Down
DELETE FROM daily_activity WHERE shielded;
ALTER TABLE daily_activity
    DROP COLUMN shielded;
