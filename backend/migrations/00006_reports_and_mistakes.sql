-- +goose Up
CREATE TYPE report_reason AS ENUM ('wrong_answer', 'outdated', 'typo', 'unclear', 'broken_source', 'other');
CREATE TYPE report_status AS ENUM ('open', 'resolved', 'dismissed');

-- A player's note that something is wrong with a question. A reviewer closes it in the admin panel.
CREATE TABLE question_reports (
    id               uuid PRIMARY KEY DEFAULT uuidv7(),
    question_id      uuid          NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    user_id          uuid          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason           report_reason NOT NULL,
    detail           text          NOT NULL DEFAULT '' CHECK (char_length(detail) <= 500),
    status           report_status NOT NULL DEFAULT 'open',
    -- The version the player saw, so a reviewer knows whether the question changed since.
    question_version integer       NOT NULL,
    created_at       timestamptz   NOT NULL DEFAULT now(),
    updated_at       timestamptz   NOT NULL DEFAULT now()
);

-- One open report per player and question. Reporting again replaces it.
CREATE UNIQUE INDEX question_reports_open_key ON question_reports (user_id, question_id) WHERE status = 'open';
CREATE INDEX question_reports_queue_idx ON question_reports (status, created_at);

-- Questions a player got wrong and has not learned yet. A row goes away once
-- the question was answered right often enough afterwards.
CREATE TABLE user_mistakes (
    user_id       uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    question_id   uuid        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    times_wrong   integer     NOT NULL DEFAULT 1 CHECK (times_wrong >= 1),
    learned_count smallint    NOT NULL DEFAULT 0 CHECK (learned_count >= 0),
    last_wrong_at timestamptz NOT NULL,
    PRIMARY KEY (user_id, question_id)
);

CREATE INDEX user_mistakes_recent_idx ON user_mistakes (user_id, last_wrong_at DESC);

-- +goose Down
DROP TABLE user_mistakes;
DROP TABLE question_reports;
DROP TYPE report_status;
DROP TYPE report_reason;
