-- +goose Up
-- The five questions every player gets on one Dhaka calendar day.
-- The row is made by the first player who opens the challenge that day.
CREATE TABLE daily_challenges (
    day          date PRIMARY KEY,
    question_ids uuid[]      NOT NULL CHECK (cardinality(question_ids) >= 1),
    created_at   timestamptz NOT NULL DEFAULT now()
);

-- One try a day. Apart from the streak, it changes nothing in the levels.
CREATE TABLE daily_attempts (
    id            uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id       uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day           date        NOT NULL REFERENCES daily_challenges (day),
    started_at    timestamptz NOT NULL,
    deadline_at   timestamptz NOT NULL,
    submitted_at  timestamptz,
    answers       jsonb       NOT NULL DEFAULT '{}',
    correct_ids   uuid[]      NOT NULL DEFAULT '{}',
    correct_count smallint CHECK (correct_count >= 0),
    UNIQUE (user_id, day),
    CHECK ((submitted_at IS NULL) = (correct_count IS NULL))
);

-- The result screen counts the finished tries of one day.
CREATE INDEX daily_attempts_finished_idx ON daily_attempts (day) WHERE submitted_at IS NOT NULL;

-- +goose Down
DROP TABLE daily_attempts;
DROP TABLE daily_challenges;
