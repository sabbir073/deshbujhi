-- +goose Up
-- The last time a member asked the AI draft tool for questions. The model takes a minute
-- or more to answer, so the request is noted here and the panel asks how it is going.
-- A member has one run: a new one replaces the last.
CREATE TABLE ai_draft_runs (
    member_id   uuid PRIMARY KEY REFERENCES admin_members (id) ON DELETE CASCADE,
    source_id   uuid        NOT NULL REFERENCES sources (id) ON DELETE CASCADE,
    level_id    integer     NOT NULL REFERENCES levels (id) ON DELETE CASCADE,
    -- The part of the source to draft from, such as a chapter. Empty means all of it.
    section     text        NOT NULL DEFAULT '' CHECK (char_length(section) <= 200),
    -- The kinds of question that were asked for.
    types       text[]      NOT NULL,
    wanted      smallint    NOT NULL CHECK (wanted BETWEEN 1 AND 20),
    status      text        NOT NULL CHECK (status IN ('running', 'done', 'failed')),
    -- Why a failed run failed, as a short key the panel turns into words.
    failure     text        NOT NULL DEFAULT '',
    started_at  timestamptz NOT NULL,
    finished_at timestamptz
);

-- +goose Down
DROP TABLE ai_draft_runs;
