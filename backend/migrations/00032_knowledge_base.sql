-- +goose Up
-- The question bank grows from laws and offices to all of Bangladesh. Questions are
-- written from verified facts, and the facts point at the events, people, places, laws,
-- articles and bodies they are about, so the panel can show what has no questions yet.

-- Groups of ten levels. Each zone sets how many questions of each difficulty step a
-- round holds, so every round of a level is equally hard.
CREATE TABLE zones (
    number         integer PRIMARY KEY CHECK (number >= 1),
    name_bn        text       NOT NULL CHECK (char_length(name_bn) BETWEEN 1 AND 60),
    name_en        text       NOT NULL CHECK (char_length(name_en) BETWEEN 1 AND 60),
    first_level    integer    NOT NULL CHECK (first_level >= 1),
    last_level     integer    NOT NULL,
    -- Questions per round of difficulty 1 to 5, in that order. They add up to the
    -- questions of a round; a level whose round size differs falls back to a plain draw.
    difficulty_mix smallint[] NOT NULL CHECK (cardinality(difficulty_mix) = 5 AND 0 <= ALL (difficulty_mix)),
    CHECK (first_level <= last_level),
    EXCLUDE USING gist (int4range(first_level, last_level, '[]') WITH &&)
);

INSERT INTO zones (number, name_bn, name_en, first_level, last_level, difficulty_mix)
VALUES (1, 'চেনা বাংলাদেশ', 'Bangladesh basics', 1, 10, '{8,2,0,0,0}'),
       (2, 'নাগরিকের হাতেখড়ি', 'First steps as a citizen', 11, 20, '{6,3,1,0,0}'),
       (3, 'ইতিহাস ও রাষ্ট্রের ভিত', 'History and the state', 21, 30, '{4,4,2,0,0}'),
       (4, 'সচেতন নাগরিক', 'Aware citizen', 31, 40, '{2,5,3,0,0}'),
       (5, 'অধিকার ও দায়িত্ব', 'Rights and duties', 41, 50, '{1,4,4,1,0}'),
       (6, 'আইনের পথে', 'The way of the law', 51, 60, '{0,3,5,2,0}'),
       (7, 'রাষ্ট্রের ভেতরে', 'Inside the state', 61, 70, '{0,2,5,3,0}'),
       (8, 'ইতিহাসের গভীরে', 'Deep history', 71, 80, '{0,1,4,4,1}'),
       (9, 'বিশেষজ্ঞের পথে', 'Expert path', 81, 90, '{0,0,3,5,2}'),
       (10, 'দেশ বুঝি মাস্টার', 'Desh Bujhi master', 91, 100, '{0,0,2,5,3}');

-- A boss level mixes the questions of the other levels of its zone.
ALTER TABLE levels
    ADD COLUMN is_boss boolean NOT NULL DEFAULT false;

-- The sixteen subject areas, and topics under them.
CREATE TABLE subjects (
    id           integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    key          text    NOT NULL UNIQUE CHECK (key ~ '^[a-z0-9_]{1,40}$'),
    parent_id    integer REFERENCES subjects (id) ON DELETE RESTRICT,
    name_bn      text    NOT NULL CHECK (char_length(name_bn) BETWEEN 1 AND 80),
    name_en      text    NOT NULL CHECK (char_length(name_en) BETWEEN 1 AND 80),
    -- The share of all level questions the area aims for. Only areas, not topics, have one.
    target_share smallint CHECK (target_share BETWEEN 0 AND 100),
    sort_order   integer NOT NULL DEFAULT 0
);

CREATE INDEX subjects_parent_idx ON subjects (parent_id, sort_order);

INSERT INTO subjects (key, name_bn, name_en, target_share, sort_order)
VALUES ('identity', 'দেশ পরিচিতি', 'National identity', 4, 1),
       ('geography', 'ভূগোল ও প্রকৃতি', 'Geography and nature', 6, 2),
       ('early_history', 'প্রাচীন থেকে ব্রিটিশ বাংলা', 'Ancient to British Bengal', 5, 3),
       ('pakistan_era', 'পাকিস্তান আমল', 'Pakistan era', 6, 4),
       ('liberation_war', 'মুক্তিযুদ্ধ ১৯৭১', 'Liberation War 1971', 9, 5),
       ('bangladesh_1972_2023', 'বাংলাদেশ ১৯৭২–২০২৩', 'Bangladesh 1972 to 2023', 5, 6),
       ('july_2024', 'জুলাই গণঅভ্যুত্থান ২০২৪ ও পরবর্তী', 'July 2024 uprising and after', 6, 7),
       ('constitution', 'সংবিধান', 'Constitution', 9, 8),
       ('state', 'রাষ্ট্র কীভাবে চলে', 'How the state works', 8, 9),
       ('elections', 'নির্বাচন ও সংসদ', 'Elections and Parliament', 4, 10),
       ('local_government', 'স্থানীয় সরকার', 'Local government', 6, 11),
       ('courts_laws', 'আদালত ও আইন', 'Courts and laws', 10, 12),
       ('services', 'নাগরিক সেবা ও অফিস', 'Citizen services and offices', 12, 13),
       ('economy', 'অর্থনীতি ও উন্নয়ন', 'Economy and development', 3, 14),
       ('culture', 'সংস্কৃতি, মানুষ ও খেলা', 'Culture, people and sport', 5, 15),
       ('world', 'বাংলাদেশ ও বিশ্ব', 'Bangladesh and the world', 2, 16);

-- The subject areas a level is about. A boss level lists the areas of its zone.
CREATE TABLE level_subjects (
    level_id   integer NOT NULL REFERENCES levels (id) ON DELETE CASCADE,
    subject_id integer NOT NULL REFERENCES subjects (id) ON DELETE RESTRICT,
    PRIMARY KEY (level_id, subject_id)
);

-- Sources: books such as Banglapedia or school textbooks, reports such as those of the
-- UN, and news for recent events that have no official record yet.
ALTER TYPE source_kind ADD VALUE 'book';
ALTER TYPE source_kind ADD VALUE 'report';
ALTER TYPE source_kind ADD VALUE 'news';

ALTER TABLE sources
    -- 1: official (laws, gazette, government sites). 2: standard reference. 3: news.
    ADD COLUMN tier smallint NOT NULL DEFAULT 1 CHECK (tier BETWEEN 1 AND 3);

-- How precisely a date is known. Old history is often known only to the year.
CREATE TYPE date_precision AS ENUM ('day', 'month', 'year', 'decade', 'century');

-- Every dated event from ancient Bengal to today. Not the special-day quizzes, which
-- live in events.
CREATE TABLE history_events (
    id             uuid PRIMARY KEY        DEFAULT uuidv7(),
    key            text           NOT NULL UNIQUE CHECK (key ~ '^[a-z0-9_]{1,60}$'),
    title_bn       text           NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 200),
    title_en       text           NOT NULL DEFAULT '' CHECK (char_length(title_en) <= 200),
    summary_bn     text           NOT NULL DEFAULT '' CHECK (char_length(summary_bn) <= 1000),
    -- For dates before the common era, a year is enough: starts_year is negative.
    starts_year    integer        NOT NULL,
    starts_on      date,
    ends_on        date,
    precision      date_precision NOT NULL DEFAULT 'day',
    subject_id     integer        NOT NULL REFERENCES subjects (id),
    place_bn       text           NOT NULL DEFAULT '' CHECK (char_length(place_bn) <= 120),
    -- 1: every citizen should know it. 3: detail for the hardest levels.
    importance     smallint       NOT NULL DEFAULT 2 CHECK (importance BETWEEN 1 AND 3),
    source_id      uuid REFERENCES sources (id),
    source_ref     text           NOT NULL DEFAULT '' CHECK (char_length(source_ref) <= 200),
    created_at     timestamptz    NOT NULL DEFAULT now(),
    updated_at     timestamptz    NOT NULL DEFAULT now(),
    CHECK (starts_on IS NULL OR extract(year FROM starts_on) = starts_year),
    CHECK (ends_on IS NULL OR starts_on IS NOT NULL AND ends_on >= starts_on)
);

CREATE INDEX history_events_date_idx ON history_events (starts_year, starts_on);
CREATE INDEX history_events_subject_idx ON history_events (subject_id);
-- For the "on this day" quiz.
CREATE INDEX history_events_day_idx ON history_events (extract(month FROM starts_on), extract(day FROM starts_on))
    WHERE precision = 'day';

-- People the questions are about: heroes, leaders by office, writers, commanders.
CREATE TABLE people (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    key        text        NOT NULL UNIQUE CHECK (key ~ '^[a-z0-9_]{1,60}$'),
    name_bn    text        NOT NULL CHECK (char_length(name_bn) BETWEEN 1 AND 120),
    name_en    text        NOT NULL DEFAULT '' CHECK (char_length(name_en) <= 120),
    -- What they are known for, in plain facts, such as "বীরশ্রেষ্ঠ" or "২ নম্বর সেক্টর কমান্ডার".
    known_for_bn text      NOT NULL DEFAULT '' CHECK (char_length(known_for_bn) <= 300),
    born_year  integer,
    died_year  integer,
    source_id  uuid REFERENCES sources (id),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CHECK (died_year IS NULL OR born_year IS NULL OR died_year >= born_year)
);

CREATE TYPE place_kind AS ENUM (
    'division', 'district', 'upazila', 'city_corporation', 'pourashava', 'union',
    'constituency', 'river', 'haor', 'hill', 'island', 'forest', 'heritage_site', 'monument', 'other'
);

-- Divisions, districts, constituencies, rivers, heritage sites and other places.
CREATE TABLE places (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    key        text        NOT NULL UNIQUE CHECK (key ~ '^[a-z0-9_]{1,60}$'),
    kind       place_kind  NOT NULL,
    -- The place it lies in, such as the division of a district.
    parent_id  uuid REFERENCES places (id) ON DELETE RESTRICT,
    name_bn    text        NOT NULL CHECK (char_length(name_bn) BETWEEN 1 AND 120),
    name_en    text        NOT NULL DEFAULT '' CHECK (char_length(name_en) <= 120),
    -- An official number where there is one, such as a constituency's seat number.
    code       text        NOT NULL DEFAULT '' CHECK (char_length(code) <= 20),
    source_id  uuid REFERENCES sources (id),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX places_kind_idx ON places (kind, parent_id);

-- Acts, ordinances and main rules. Core laws are the ones the levels ask about.
CREATE TABLE laws (
    id              uuid PRIMARY KEY     DEFAULT uuidv7(),
    key             text        NOT NULL UNIQUE CHECK (key ~ '^[a-z0-9_]{1,60}$'),
    name_bn         text        NOT NULL CHECK (char_length(name_bn) BETWEEN 1 AND 200),
    name_en         text        NOT NULL DEFAULT '' CHECK (char_length(name_en) <= 200),
    year            integer     NOT NULL CHECK (year BETWEEN 1800 AND 2200),
    -- Such as "২০০৯ সনের ২০ নং আইন".
    act_number      text        NOT NULL DEFAULT '' CHECK (char_length(act_number) <= 60),
    in_force        boolean     NOT NULL DEFAULT true,
    last_amended_on date,
    is_core         boolean     NOT NULL DEFAULT false,
    source_id       uuid REFERENCES sources (id),
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);

-- Every article of the Constitution, with the amendment that last changed it.
CREATE TABLE constitution_articles (
    id               integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- As printed, such as "7", "47A" or "70".
    article          text     NOT NULL UNIQUE CHECK (article ~ '^[0-9]{1,3}[A-Z]?$'),
    part             smallint NOT NULL CHECK (part BETWEEN 1 AND 20),
    title_bn         text     NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 200),
    title_en         text     NOT NULL DEFAULT '' CHECK (char_length(title_en) <= 200),
    -- The number of the amendment that last changed it, if any.
    last_amendment   smallint CHECK (last_amendment >= 1),
    -- False for an article that an amendment or a court took out.
    in_force         boolean  NOT NULL DEFAULT true,
    sort_order       integer  NOT NULL
);

-- What kind of body a government body is.
CREATE TYPE body_kind AS ENUM (
    'ministry', 'division', 'department', 'directorate', 'constitutional_body', 'statutory_body',
    'court', 'force', 'local_government', 'company', 'other'
);

-- Ministries, divisions, departments, constitutional bodies, courts and the tiers of
-- local government, as a tree. office_key links the bodies that also have an office card.
CREATE TABLE government_bodies (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    key        text        NOT NULL UNIQUE CHECK (key ~ '^[a-z0-9_]{1,60}$'),
    kind       body_kind   NOT NULL,
    parent_id  uuid REFERENCES government_bodies (id) ON DELETE RESTRICT,
    name_bn    text        NOT NULL CHECK (char_length(name_bn) BETWEEN 1 AND 200),
    name_en    text        NOT NULL DEFAULT '' CHECK (char_length(name_en) <= 200),
    summary_bn text        NOT NULL DEFAULT '' CHECK (char_length(summary_bn) <= 500),
    hotline    text        NOT NULL DEFAULT '' CHECK (char_length(hotline) <= 20),
    website    text        NOT NULL DEFAULT '' CHECK (website = '' OR website ~ '^https://'),
    office_key text REFERENCES offices (key) ON DELETE SET NULL,
    is_active  boolean     NOT NULL DEFAULT true,
    source_id  uuid REFERENCES sources (id),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX government_bodies_parent_idx ON government_bodies (parent_id);

CREATE TYPE fact_status AS ENUM ('draft', 'verified', 'outdated');

-- One checked fact with its source. Questions are written from facts; when a fact goes
-- out of date, the questions written from it are pulled for a recheck.
CREATE TABLE fact_cards (
    id           uuid PRIMARY KEY     DEFAULT uuidv7(),
    statement_bn text        NOT NULL CHECK (char_length(statement_bn) BETWEEN 1 AND 1000),
    subject_id   integer     NOT NULL REFERENCES subjects (id),
    source_id    uuid        NOT NULL REFERENCES sources (id),
    source_ref   text        NOT NULL DEFAULT '' CHECK (char_length(source_ref) <= 200),
    source_quote text        NOT NULL DEFAULT '' CHECK (char_length(source_quote) <= 1000),
    status       fact_status NOT NULL DEFAULT 'draft',
    -- From when the fact holds, and by when someone must check it again. A fact that
    -- can change, such as a count of upazilas, has a check_by date.
    valid_from   date,
    check_by     date,
    -- True for facts on topics where sources disagree or feelings run high. Their
    -- questions need the second review.
    is_sensitive boolean     NOT NULL DEFAULT false,
    checked_on   date,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX fact_cards_subject_idx ON fact_cards (subject_id, status);
CREATE INDEX fact_cards_check_by_idx ON fact_cards (check_by) WHERE status = 'verified';

-- What a fact is about. Each row names exactly one thing.
CREATE TABLE fact_card_links (
    id               uuid PRIMARY KEY DEFAULT uuidv7(),
    fact_card_id     uuid NOT NULL REFERENCES fact_cards (id) ON DELETE CASCADE,
    history_event_id uuid REFERENCES history_events (id) ON DELETE CASCADE,
    person_id        uuid REFERENCES people (id) ON DELETE CASCADE,
    place_id         uuid REFERENCES places (id) ON DELETE CASCADE,
    law_id           uuid REFERENCES laws (id) ON DELETE CASCADE,
    article_id       integer REFERENCES constitution_articles (id) ON DELETE CASCADE,
    body_id          uuid REFERENCES government_bodies (id) ON DELETE CASCADE,
    CHECK (num_nonnulls(history_event_id, person_id, place_id, law_id, article_id, body_id) = 1)
);

CREATE INDEX fact_card_links_fact_idx ON fact_card_links (fact_card_id);
CREATE INDEX fact_card_links_event_idx ON fact_card_links (history_event_id) WHERE history_event_id IS NOT NULL;
CREATE INDEX fact_card_links_person_idx ON fact_card_links (person_id) WHERE person_id IS NOT NULL;
CREATE INDEX fact_card_links_place_idx ON fact_card_links (place_id) WHERE place_id IS NOT NULL;
CREATE INDEX fact_card_links_law_idx ON fact_card_links (law_id) WHERE law_id IS NOT NULL;
CREATE INDEX fact_card_links_article_idx ON fact_card_links (article_id) WHERE article_id IS NOT NULL;
CREATE INDEX fact_card_links_body_idx ON fact_card_links (body_id) WHERE body_id IS NOT NULL;

-- What a question asks the player to do with the fact.
CREATE TYPE question_skill AS ENUM ('recall', 'apply', 'analyse');

-- Three more single-choice types: a sentence with a gap, the one that does not belong,
-- and a year or number among close values. All are answered like a multiple choice.
ALTER TYPE question_type ADD VALUE 'gap';
ALTER TYPE question_type ADD VALUE 'odd_one_out';
ALTER TYPE question_type ADD VALUE 'number';

ALTER TABLE questions
    ADD COLUMN subject_id   integer REFERENCES subjects (id),
    -- The fact the question is written from. A round never holds two questions on one fact.
    ADD COLUMN fact_card_id uuid REFERENCES fact_cards (id) ON DELETE SET NULL,
    ADD COLUMN skill        question_skill NOT NULL DEFAULT 'recall';

CREATE INDEX questions_fact_card_idx ON questions (fact_card_id) WHERE fact_card_id IS NOT NULL;

-- The five difficulty steps. Older questions were stored on a scale of ten.
UPDATE questions SET difficulty = LEAST(5, GREATEST(1, (difficulty + 1) / 2)) WHERE difficulty > 5;
ALTER TABLE questions DROP CONSTRAINT questions_difficulty_check;
ALTER TABLE questions ADD CONSTRAINT questions_difficulty_check CHECK (difficulty BETWEEN 1 AND 5);

-- +goose Down
ALTER TABLE questions DROP CONSTRAINT questions_difficulty_check;
ALTER TABLE questions ADD CONSTRAINT questions_difficulty_check CHECK (difficulty BETWEEN 1 AND 10);
DROP INDEX questions_fact_card_idx;
ALTER TABLE questions
    DROP COLUMN skill,
    DROP COLUMN fact_card_id,
    DROP COLUMN subject_id;
-- PostgreSQL cannot take a value out of an enum, so the new question types and source
-- kinds stay. Questions of those types must be removed before going down.
DROP TYPE question_skill;
DROP TABLE fact_card_links;
DROP TABLE fact_cards;
DROP TYPE fact_status;
DROP TABLE government_bodies;
DROP TYPE body_kind;
DROP TABLE constitution_articles;
DROP TABLE laws;
DROP TABLE places;
DROP TYPE place_kind;
DROP TABLE people;
DROP TABLE history_events;
DROP TYPE date_precision;
ALTER TABLE sources DROP COLUMN tier;
DROP TABLE level_subjects;
DROP TABLE subjects;
ALTER TABLE levels DROP COLUMN is_boss;
DROP TABLE zones;
