-- +goose Up
-- A duel: two players answer the same few questions, each in their own time
-- within a day. The code is what the invite link carries.
CREATE TABLE duels (
    id            uuid PRIMARY KEY     DEFAULT uuidv7(),
    code          text        NOT NULL CHECK (code ~ '^[A-Z2-9]{6}$'),
    challenger_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    opponent_id   uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    -- The level the questions come from; null for a mix of the levels both have opened.
    level_number  smallint,
    question_ids  uuid[]      NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    expires_at    timestamptz NOT NULL,
    -- Set when both have played, or when the day ran out.
    settled_at    timestamptz,
    -- Null after a draw and after a duel that ran out.
    winner_id     uuid REFERENCES users (id) ON DELETE SET NULL,
    expired       boolean     NOT NULL DEFAULT false,
    CHECK (challenger_id <> opponent_id)
);

CREATE UNIQUE INDEX duels_code_key ON duels (code);
CREATE INDEX duels_challenger_idx ON duels (challenger_id, created_at DESC);
CREATE INDEX duels_opponent_idx ON duels (opponent_id, created_at DESC);
-- Two players have one open duel at a time.
CREATE UNIQUE INDEX duels_open_pair_key
    ON duels (LEAST(challenger_id, opponent_id), GREATEST(challenger_id, opponent_id))
    WHERE settled_at IS NULL;

-- One player's side of a duel, from the moment they start.
CREATE TABLE duel_parts (
    duel_id       uuid        NOT NULL REFERENCES duels (id) ON DELETE CASCADE,
    user_id       uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    started_at    timestamptz NOT NULL,
    deadline_at   timestamptz NOT NULL,
    finished_at   timestamptz,
    -- Question id to chosen item ids, in the form round attempts use.
    answers       jsonb       NOT NULL DEFAULT '{}',
    -- Right or wrong for every answered question, in the order they are asked.
    marks         boolean[]   NOT NULL DEFAULT '{}',
    correct_count smallint    NOT NULL DEFAULT 0,
    xp            integer     NOT NULL DEFAULT 0,
    coins         integer     NOT NULL DEFAULT 0,
    PRIMARY KEY (duel_id, user_id)
);

CREATE INDEX duel_parts_user_idx ON duel_parts (user_id);

-- +goose Down
DROP TABLE duel_parts;
DROP TABLE duels;
