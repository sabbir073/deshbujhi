-- +goose Up
-- A player the fair-play checks noticed, with what they noticed. The flag stays until a
-- team member clears it. The player is never told about it.
CREATE TABLE player_flags (
    user_id    uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    -- What was noticed, in words, such as "40 rounds of 10/10 in under 90 seconds each".
    signal     text        NOT NULL CHECK (char_length(signal) BETWEEN 1 AND 200),
    flagged_at timestamptz NOT NULL
);

-- +goose Down
DROP TABLE player_flags;
