-- +goose Up
-- What kind of document an official source is.
CREATE TYPE source_kind AS ENUM ('act', 'rule', 'gazette', 'website', 'other');

-- The official laws, gazettes and websites that questions cite. Every question points to one.
CREATE TABLE sources (
    id              uuid PRIMARY KEY     DEFAULT uuidv7(),
    title_bn        text        NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 200),
    -- Where the source can be read. Empty when it is not online.
    url             text        NOT NULL DEFAULT '' CHECK (url = '' OR url ~ '^https://'),
    kind            source_kind NOT NULL,
    -- The last day a person compared the source with what the questions say.
    last_checked_on date        NOT NULL,
    -- Set when the source was found changed. Its questions are then flagged for a recheck.
    changed_at      timestamptz,
    -- The text of the source, pasted in so that the AI draft tool can quote from it.
    body_text       text        NOT NULL DEFAULT '',
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);

-- Where a question came from: written by hand, a spreadsheet, or the AI draft tool.
CREATE TYPE question_origin AS ENUM ('editor', 'import', 'ai');

ALTER TABLE questions
    ADD COLUMN source_id      uuid REFERENCES sources (id),
    -- The section or page of the source, such as "ধারা ১২" or "p. 42".
    ADD COLUMN source_ref     text            NOT NULL DEFAULT '' CHECK (char_length(source_ref) <= 200),
    -- The passage of the source the answer rests on.
    ADD COLUMN source_quote   text            NOT NULL DEFAULT '' CHECK (char_length(source_quote) <= 1000),
    -- The office whose card the question belongs to.
    ADD COLUMN office_key     text REFERENCES offices (key) ON DELETE SET NULL,
    -- Set when the answer differs by place, such as "City / pourashava / union differ".
    ADD COLUMN area_note      text            NOT NULL DEFAULT '' CHECK (char_length(area_note) <= 200),
    -- The day the answer was last compared with the source.
    ADD COLUMN checked_on     date,
    ADD COLUMN origin         question_origin NOT NULL DEFAULT 'editor',
    -- True while the source changed and nobody has looked at the question since.
    ADD COLUMN needs_recheck  boolean         NOT NULL DEFAULT false,
    -- What the reviewer wrote when sending the question back.
    ADD COLUMN review_note    text            NOT NULL DEFAULT '' CHECK (char_length(review_note) <= 500),
    -- The reviewer who took the question from the queue.
    ADD COLUMN assigned_to    uuid REFERENCES admin_members (id) ON DELETE SET NULL,
    ADD COLUMN submitted_at   timestamptz,
    -- Who wrote the current version. That member may not approve it.
    ADD COLUMN written_by     uuid REFERENCES admin_members (id) ON DELETE SET NULL,
    -- The first of the two approvals a question of a law level needs.
    ADD COLUMN first_approval uuid REFERENCES admin_members (id) ON DELETE SET NULL;

CREATE INDEX questions_review_idx ON questions (submitted_at) WHERE status = 'in_review';
CREATE INDEX questions_source_idx ON questions (source_id);
CREATE INDEX questions_level_idx ON questions (level_id, created_at);

-- What happened to a question, step by step. Shown as "History" in the editor.
CREATE TABLE question_history (
    id          uuid PRIMARY KEY    DEFAULT uuidv7(),
    question_id uuid       NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    version     integer    NOT NULL,
    -- created, edited, sent_to_review, approved, sent_back, rejected, retired, restored.
    action      text       NOT NULL CHECK (action ~ '^[a-z_]+$'),
    member_id   uuid       REFERENCES admin_members (id) ON DELETE SET NULL,
    member_name text       NOT NULL,
    member_role admin_role NOT NULL,
    note        text       NOT NULL DEFAULT '',
    created_at  timestamptz NOT NULL
);

CREATE INDEX question_history_question_idx ON question_history (question_id, id);

-- The picture family of a level. The app draws the level and its office cards with it.
ALTER TABLE levels
    ADD COLUMN topic text NOT NULL DEFAULT 'mixed'
        CHECK (topic IN ('emergency', 'documents', 'utilities', 'local_government', 'rights', 'state', 'mixed'));

-- Until now the app picked the picture from the level number, three levels to a topic.
UPDATE levels
SET topic = (ARRAY ['emergency', 'documents', 'utilities', 'local_government', 'rights', 'state', 'mixed'])
    [least((number - 1) / 3, 6) + 1];

ALTER TABLE offices
    ADD COLUMN hotline          text   NOT NULL DEFAULT '' CHECK (char_length(hotline) <= 40),
    -- "What it does not do", one line each.
    ADD COLUMN does_not_bn      text[] NOT NULL DEFAULT '{}',
    ADD COLUMN does_not_en      text[] NOT NULL DEFAULT '{}',
    -- Offices people often mix it up with.
    ADD COLUMN confused_with_bn text[] NOT NULL DEFAULT '{}',
    ADD COLUMN confused_with_en text[] NOT NULL DEFAULT '{}';

-- A spreadsheet of questions that was read and checked, and waits to be imported.
CREATE TABLE question_imports (
    id          uuid PRIMARY KEY     DEFAULT uuidv7(),
    member_id   uuid        NOT NULL REFERENCES admin_members (id) ON DELETE CASCADE,
    file_name   text        NOT NULL,
    row_count   integer     NOT NULL,
    -- The rows that passed every check, ready to become questions.
    good_rows   jsonb       NOT NULL,
    -- The rows that failed, each with its problem and the column to fix.
    problems    jsonb       NOT NULL,
    created_at  timestamptz NOT NULL,
    imported_at timestamptz
);

-- A question the AI draft tool wrote. It becomes a real question only when a person keeps it.
CREATE TABLE ai_drafts (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    member_id  uuid        NOT NULL REFERENCES admin_members (id) ON DELETE CASCADE,
    source_id  uuid        NOT NULL REFERENCES sources (id) ON DELETE CASCADE,
    level_id   integer     NOT NULL REFERENCES levels (id) ON DELETE CASCADE,
    -- The question in the shape the question editor saves.
    draft      jsonb       NOT NULL,
    -- kept, discarded, or still open.
    decision   text        NOT NULL DEFAULT 'open' CHECK (decision IN ('open', 'kept', 'discarded')),
    created_at timestamptz NOT NULL
);

CREATE INDEX ai_drafts_member_idx ON ai_drafts (member_id, created_at DESC);

-- +goose Down
DROP TABLE ai_drafts;
DROP TABLE question_imports;
ALTER TABLE offices
    DROP COLUMN hotline,
    DROP COLUMN does_not_bn,
    DROP COLUMN does_not_en,
    DROP COLUMN confused_with_bn,
    DROP COLUMN confused_with_en;
ALTER TABLE levels DROP COLUMN topic;
DROP TABLE question_history;
ALTER TABLE questions
    DROP COLUMN source_id,
    DROP COLUMN source_ref,
    DROP COLUMN source_quote,
    DROP COLUMN office_key,
    DROP COLUMN area_note,
    DROP COLUMN checked_on,
    DROP COLUMN origin,
    DROP COLUMN needs_recheck,
    DROP COLUMN review_note,
    DROP COLUMN assigned_to,
    DROP COLUMN submitted_at,
    DROP COLUMN written_by,
    DROP COLUMN first_approval;
DROP TYPE question_origin;
DROP TABLE sources;
DROP TYPE source_kind;
