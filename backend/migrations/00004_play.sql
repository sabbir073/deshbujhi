-- +goose Up
-- The questions drawn for one player on one level. A reset retires the set and draws a new one.
CREATE TABLE user_level_sets (
    id           uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id      uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    level_id     integer     NOT NULL REFERENCES levels (id),
    set_no       integer     NOT NULL,
    question_ids uuid[]      NOT NULL,
    is_current   boolean     NOT NULL DEFAULT true,
    created_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (user_id, level_id, set_no)
);

CREATE UNIQUE INDEX user_level_sets_current_key ON user_level_sets (user_id, level_id) WHERE is_current;

CREATE TYPE round_status AS ENUM ('locked', 'open', 'passed');

-- Round state inside one set. It starts again from round 1 after a reset.
CREATE TABLE user_rounds (
    set_id   uuid         NOT NULL REFERENCES user_level_sets (id) ON DELETE CASCADE,
    round_no smallint     NOT NULL CHECK (round_no >= 1),
    status   round_status NOT NULL,
    PRIMARY KEY (set_id, round_no)
);

-- Permanent bests per round. They survive resets, so XP and coins cannot be earned twice.
CREATE TABLE user_round_bests (
    user_id         uuid     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    level_id        integer  NOT NULL REFERENCES levels (id),
    round_no        smallint NOT NULL,
    best_score      smallint NOT NULL DEFAULT 0 CHECK (best_score >= 0),
    best_stars      smallint NOT NULL DEFAULT 0 CHECK (best_stars BETWEEN 0 AND 3),
    first_passed_at timestamptz,
    PRIMARY KEY (user_id, level_id, round_no)
);

-- Permanent level result. A reset never clears a pass or the comment that was won.
CREATE TABLE user_level_progress (
    user_id     uuid    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    level_id    integer NOT NULL REFERENCES levels (id),
    passed_at   timestamptz,
    comment_id  uuid REFERENCES level_comments (id) ON DELETE SET NULL,
    reset_count integer NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, level_id)
);

-- One row per play of a round. The deadline is set by the server when the round starts.
CREATE TABLE round_attempts (
    id             uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id        uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    level_id       integer     NOT NULL REFERENCES levels (id),
    set_id         uuid        NOT NULL REFERENCES user_level_sets (id) ON DELETE CASCADE,
    round_no       smallint    NOT NULL,
    question_ids   uuid[]      NOT NULL,
    started_at     timestamptz NOT NULL,
    deadline_at    timestamptz NOT NULL,
    answers        jsonb       NOT NULL DEFAULT '{}',
    answers_seq    integer     NOT NULL DEFAULT 0,
    submitted_at   timestamptz,
    auto_submitted boolean     NOT NULL DEFAULT false,
    correct_count  smallint CHECK (correct_count >= 0),
    passed         boolean,
    stars          smallint CHECK (stars BETWEEN 0 AND 3),
    xp_awarded     integer     NOT NULL DEFAULT 0,
    coins_awarded  integer     NOT NULL DEFAULT 0,
    CHECK ((submitted_at IS NULL) = (correct_count IS NULL))
);

-- A player has at most one round running at a time.
CREATE UNIQUE INDEX round_attempts_one_active_key ON round_attempts (user_id) WHERE submitted_at IS NULL;
CREATE INDEX round_attempts_due_idx ON round_attempts (deadline_at) WHERE submitted_at IS NULL;
CREATE INDEX round_attempts_round_idx ON round_attempts (set_id, round_no, started_at DESC);

-- Drives "unseen first" question picking and the "my mistakes" practice.
CREATE TABLE user_seen_questions (
    user_id      uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    question_id  uuid        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    times_seen   integer     NOT NULL DEFAULT 1,
    last_seen_at timestamptz NOT NULL,
    last_correct boolean,
    PRIMARY KEY (user_id, question_id)
);

-- Every coin change is a ledger row; profiles.coins is the running total.
CREATE TABLE coin_transactions (
    id         uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    amount     integer     NOT NULL CHECK (amount <> 0),
    reason     text        NOT NULL,
    ref_id     uuid,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX coin_transactions_user_idx ON coin_transactions (user_id, created_at DESC);

-- Days are Asia/Dhaka calendar days.
CREATE TABLE daily_activity (
    user_id         uuid    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day             date    NOT NULL,
    rounds_finished integer NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, day)
);

-- +goose Down
DROP TABLE daily_activity;
DROP TABLE coin_transactions;
DROP TABLE user_seen_questions;
DROP TABLE round_attempts;
DROP TABLE user_level_progress;
DROP TABLE user_round_bests;
DROP TABLE user_rounds;
DROP TYPE round_status;
DROP TABLE user_level_sets;
