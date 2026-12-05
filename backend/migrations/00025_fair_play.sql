-- +goose Up
-- A team member looked at a flag and found the player fair. The checks start counting
-- again from that moment, so the same rounds do not raise the same flag twice.
CREATE TABLE flag_clearances (
    user_id         uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    cleared_at      timestamptz NOT NULL,
    -- How many other accounts shared a device with the player then. Only more raise a flag again.
    shared_accounts integer     NOT NULL DEFAULT 0 CHECK (shared_accounts >= 0)
);

-- A player who is left off the boards for one week. Their progress is kept, and they
-- still see themselves on the boards, so nothing tells them.
CREATE TABLE board_hides (
    week_start date        NOT NULL,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    hidden_at  timestamptz NOT NULL,
    PRIMARY KEY (week_start, user_id)
);

CREATE INDEX round_attempts_user_submitted_idx ON round_attempts (user_id, submitted_at) WHERE submitted_at IS NOT NULL;

-- +goose Down
DROP INDEX round_attempts_user_submitted_idx;
DROP TABLE board_hides;
DROP TABLE flag_clearances;
