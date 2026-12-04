-- +goose Up
-- Game rules live on the level row so the admin panel can tune them without an app release.
CREATE TABLE levels (
    id                   integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number               integer     NOT NULL UNIQUE CHECK (number >= 1),
    title_bn             text        NOT NULL,
    title_en             text        NOT NULL,
    target_difficulty    smallint    NOT NULL DEFAULT 1 CHECK (target_difficulty BETWEEN 1 AND 10),
    bank_size_target     integer     NOT NULL DEFAULT 200 CHECK (bank_size_target >= 1),
    rounds               integer     NOT NULL DEFAULT 5 CHECK (rounds BETWEEN 1 AND 20),
    questions_per_round  integer     NOT NULL DEFAULT 10 CHECK (questions_per_round BETWEEN 1 AND 50),
    time_limit_seconds   integer     NOT NULL DEFAULT 600 CHECK (time_limit_seconds BETWEEN 30 AND 7200),
    pass_percent         integer     NOT NULL DEFAULT 90 CHECK (pass_percent BETWEEN 1 AND 100),
    min_to_publish       integer     NOT NULL DEFAULT 200 CHECK (min_to_publish >= 1),
    is_published         boolean     NOT NULL DEFAULT false,
    published_at         timestamptz,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now()
);

-- One of a level's active comments is picked at random when a player passes the level.
CREATE TABLE level_comments (
    id         uuid PRIMARY KEY DEFAULT uuidv7(),
    level_id   integer     NOT NULL REFERENCES levels (id) ON DELETE CASCADE,
    text_bn    text        NOT NULL,
    is_active  boolean     NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX level_comments_level_idx ON level_comments (level_id) WHERE is_active;

CREATE TYPE question_type AS ENUM ('mcq', 'true_false', 'scenario', 'order', 'match');
CREATE TYPE question_status AS ENUM ('draft', 'in_review', 'published', 'retired');

CREATE TABLE questions (
    id             uuid PRIMARY KEY DEFAULT uuidv7(),
    level_id       integer         NOT NULL REFERENCES levels (id),
    type           question_type   NOT NULL,
    prompt_bn      text            NOT NULL,
    prompt_en      text,
    explanation_bn text            NOT NULL,
    action_card    jsonb,
    difficulty     smallint        NOT NULL DEFAULT 1 CHECK (difficulty BETWEEN 1 AND 10),
    status         question_status NOT NULL DEFAULT 'draft',
    version        integer         NOT NULL DEFAULT 1,
    published_at   timestamptz,
    created_at     timestamptz     NOT NULL DEFAULT now(),
    updated_at     timestamptz     NOT NULL DEFAULT now()
);

CREATE INDEX questions_level_published_idx ON questions (level_id) WHERE status = 'published';

CREATE TYPE pair_side AS ENUM ('left', 'right');

-- Options (mcq, true_false, scenario), steps (order) or pair halves (match).
-- is_correct, correct_position and pair_key are the answer key and are never sent before a round is submitted.
CREATE TABLE question_items (
    id               uuid PRIMARY KEY DEFAULT uuidv7(),
    question_id      uuid     NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    text_bn          text     NOT NULL,
    sort_order       smallint NOT NULL DEFAULT 0,
    is_correct       boolean  NOT NULL DEFAULT false,
    correct_position smallint CHECK (correct_position >= 1),
    pair_key         smallint,
    pair_side        pair_side,
    CHECK ((pair_key IS NULL) = (pair_side IS NULL))
);

CREATE INDEX question_items_question_idx ON question_items (question_id, sort_order);

-- +goose Down
DROP TABLE question_items;
DROP TYPE pair_side;
DROP TABLE questions;
DROP TYPE question_status;
DROP TYPE question_type;
DROP TABLE level_comments;
DROP TABLE levels;
