-- +goose Up
-- The code a player shows or sends to be added as a friend. It leaves out the
-- letters and digits that are easy to mix up when read aloud or typed.
-- +goose StatementBegin
CREATE FUNCTION new_friend_code() RETURNS text
    LANGUAGE plpgsql
    VOLATILE AS
$$
DECLARE
    alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    code              text;
BEGIN
    LOOP
        SELECT string_agg(substr(alphabet, 1 + floor(random() * length(alphabet))::int, 1), '')
        INTO code
        FROM generate_series(1, 7);
        EXIT WHEN NOT EXISTS (SELECT 1 FROM profiles WHERE friend_code = code);
    END LOOP;
    RETURN code;
END;
$$;
-- +goose StatementEnd

ALTER TABLE profiles
    ADD COLUMN friend_code text CHECK (friend_code ~ '^[A-Z2-9]{7}$');

UPDATE profiles
SET friend_code = new_friend_code();

ALTER TABLE profiles
    ALTER COLUMN friend_code SET NOT NULL,
    ALTER COLUMN friend_code SET DEFAULT new_friend_code();

CREATE UNIQUE INDEX profiles_friend_code_key ON profiles (friend_code);

-- One row for each pair of players: a request until it is accepted, a friendship after.
CREATE TABLE friendships (
    requester_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    addressee_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    requested_at timestamptz NOT NULL DEFAULT now(),
    accepted_at  timestamptz,
    PRIMARY KEY (requester_id, addressee_id),
    CHECK (requester_id <> addressee_id)
);

CREATE UNIQUE INDEX friendships_pair_key
    ON friendships (LEAST(requester_id, addressee_id), GREATEST(requester_id, addressee_id));
CREATE INDEX friendships_addressee_idx ON friendships (addressee_id);

-- A blocked player cannot find, add or challenge the player who blocked them.
CREATE TABLE player_blocks (
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    blocked_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, blocked_id),
    CHECK (user_id <> blocked_id)
);

CREATE INDEX player_blocks_blocked_idx ON player_blocks (blocked_id);

CREATE TYPE player_report_reason AS ENUM ('name', 'cheating', 'harassment', 'other');

-- A player reported by another, for the admin panel to review.
CREATE TABLE player_reports (
    id          uuid PRIMARY KEY              DEFAULT uuidv7(),
    reporter_id uuid                 NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reported_id uuid                 NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason      player_report_reason NOT NULL,
    note        text                 NOT NULL DEFAULT '' CHECK (char_length(note) <= 500),
    created_at  timestamptz          NOT NULL DEFAULT now(),
    resolved_at timestamptz,
    CHECK (reporter_id <> reported_id)
);

CREATE INDEX player_reports_open_idx ON player_reports (created_at) WHERE resolved_at IS NULL;
-- A player reports another once until the report is handled.
CREATE UNIQUE INDEX player_reports_open_key ON player_reports (reporter_id, reported_id) WHERE resolved_at IS NULL;

-- +goose Down
DROP TABLE player_reports;
DROP TYPE player_report_reason;
DROP TABLE player_blocks;
DROP TABLE friendships;
DROP INDEX profiles_friend_code_key;
ALTER TABLE profiles
    DROP COLUMN friend_code;
DROP FUNCTION new_friend_code();
