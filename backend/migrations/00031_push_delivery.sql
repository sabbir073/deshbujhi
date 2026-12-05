-- +goose Up
-- How many pushes a player got on a day, so nobody gets more than the daily limit.
CREATE TABLE push_counts (
    user_id uuid    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day     date    NOT NULL,
    sent    integer NOT NULL CHECK (sent > 0),
    PRIMARY KEY (user_id, day)
);

-- One phone has one push address. It is found by it when the push service says it is dead.
CREATE INDEX devices_fcm_token_idx ON devices (fcm_token) WHERE fcm_token IS NOT NULL;

-- Automatic pushes wait here until the delivery worker takes them. Whoever causes one
-- writes the row in the same transaction as the change itself, so a push never tells of
-- something that did not happen.
CREATE TABLE push_outbox (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    -- Which switch of the admin panel turns this push off.
    kind       text        NOT NULL CHECK (kind IN ('duels', 'new_levels', 'report_fixed', 'league_result')),
    -- The player it is for. Empty: every player.
    user_id    uuid REFERENCES users (id) ON DELETE CASCADE,
    title_bn   text        NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 65),
    opens      text        NOT NULL CHECK (opens IN ('next_round', 'daily', 'event', 'home')),
    created_at timestamptz NOT NULL DEFAULT now()
);

-- The pushes that go out once a day, such as the streak warning, leave a row when they ran.
CREATE TABLE push_runs (
    kind text NOT NULL,
    day  date NOT NULL,
    PRIMARY KEY (kind, day)
);

-- +goose Down
DROP TABLE push_runs;
DROP TABLE push_outbox;
DROP INDEX devices_fcm_token_idx;
DROP TABLE push_counts;
