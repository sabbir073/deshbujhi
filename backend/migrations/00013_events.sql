-- +goose Up
-- A national-day event: a special quiz that runs for a week and gives a badge
-- that cannot be earned afterwards. One row is one year's event.
CREATE TABLE events (
    key         text PRIMARY KEY CHECK (key ~ '^[a-z0-9_]{1,40}$'),
    -- The key of the colours and pictures drawn into the app.
    theme       text    NOT NULL CHECK (theme ~ '^[a-z0-9_]{1,32}$'),
    title_bn    text    NOT NULL,
    title_en    text    NOT NULL,
    intro_bn    text    NOT NULL,
    intro_en    text    NOT NULL,
    -- The line the home screen greets the player with while the event runs.
    greeting_bn text    NOT NULL,
    greeting_en text    NOT NULL,
    -- The national day itself, on the Dhaka calendar. It is the last day of the event.
    day         date    NOT NULL UNIQUE,
    starts_on   date    NOT NULL,
    badge_key   text    NOT NULL REFERENCES badges (key),
    is_active   boolean NOT NULL DEFAULT true,
    CHECK (starts_on <= day)
);

-- An event question belongs to its event and to no level.
ALTER TABLE questions
    ALTER COLUMN level_id DROP NOT NULL,
    ADD COLUMN event_key text REFERENCES events (key),
    ADD CONSTRAINT questions_level_or_event CHECK ((level_id IS NULL) <> (event_key IS NULL));

CREATE INDEX questions_event_published_idx ON questions (event_key) WHERE status = 'published';

-- A player may play an event again; the best try counts.
CREATE TABLE event_attempts (
    id            uuid PRIMARY KEY     DEFAULT uuidv7(),
    user_id       uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    event_key     text        NOT NULL REFERENCES events (key) ON DELETE CASCADE,
    question_ids  uuid[]      NOT NULL,
    started_at    timestamptz NOT NULL,
    deadline_at   timestamptz NOT NULL,
    submitted_at  timestamptz,
    answers       jsonb       NOT NULL DEFAULT '{}',
    correct_ids   uuid[]      NOT NULL DEFAULT '{}',
    correct_count smallint
);

CREATE INDEX event_attempts_user_idx ON event_attempts (event_key, user_id, started_at);
CREATE UNIQUE INDEX event_attempts_open_key ON event_attempts (event_key, user_id) WHERE submitted_at IS NULL;

-- The best finished try of every player, which is what the event leaderboard ranks.
CREATE TABLE event_scores (
    event_key  text        NOT NULL REFERENCES events (key) ON DELETE CASCADE,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    best_count smallint    NOT NULL,
    -- When the best score was first reached. An earlier time wins a tie.
    best_at    timestamptz NOT NULL,
    PRIMARY KEY (event_key, user_id)
);

CREATE INDEX event_scores_rank_idx ON event_scores (event_key, best_count DESC, best_at, user_id);

INSERT INTO badges (key, title_bn, title_en, description_bn, description_en, icon, color, rule, is_limited, sort_order)
VALUES ('victory_day_2026', 'বিজয় দিবস ২০২৬', 'Victory Day 2026',
        'বিজয় দিবস কুইজে ১০টির মধ্যে ৯টি বা বেশি ঠিক উত্তর দিলে এই ব্যাজ মেলে।',
        'Earned with 9 or more right answers out of 10 in the Victory Day quiz.',
        'victory_day', 'gold', 'manual', true, 200),
       ('ekushe_2027', 'অমর একুশে ২০২৭', 'Ekushey 2027',
        'অমর একুশে কুইজে ১০টির মধ্যে ৯টি বা বেশি ঠিক উত্তর দিলে এই স্মারক ব্যাজ মেলে।',
        'Earned with 9 or more right answers out of 10 in the Ekushey quiz.',
        'ekushe', 'gold', 'manual', true, 210),
       ('independence_day_2027', 'স্বাধীনতা দিবস ২০২৭', 'Independence Day 2027',
        'স্বাধীনতা দিবস কুইজে ১০টির মধ্যে ৯টি বা বেশি ঠিক উত্তর দিলে এই ব্যাজ মেলে।',
        'Earned with 9 or more right answers out of 10 in the Independence Day quiz.',
        'independence_day', 'gold', 'manual', true, 220),
       ('boishakh_1434', 'বৈশাখ ১৪৩৪', 'Boishakh 1434',
        'পহেলা বৈশাখ কুইজে ১০টির মধ্যে ৯টি বা বেশি ঠিক উত্তর দিলে এই ব্যাজ মেলে।',
        'Earned with 9 or more right answers out of 10 in the Pohela Boishakh quiz.',
        'boishakh', 'gold', 'manual', true, 230);

INSERT INTO events (key, theme, title_bn, title_en, intro_bn, intro_en, greeting_bn, greeting_en, day, starts_on, badge_key)
VALUES ('victory_day_2026', 'victory_day', 'বিজয় দিবস কুইজ', 'Victory Day quiz',
        '১৬ ডিসেম্বর ১৯৭১ থেকে আজকের রাষ্ট্র — ১০টি প্রশ্ন।', 'From 16 December 1971 to the state of today: 10 questions.',
        'শুভ বিজয় দিবস!', 'Happy Victory Day!',
        '2026-12-16', '2026-12-09', 'victory_day_2026'),
       ('ekushe_2027', 'ekushe', 'অমর একুশে', 'Amar Ekushey',
        'ভাষা আন্দোলন আর ভাষার অধিকার নিয়ে ১০টি প্রশ্ন। শ্রদ্ধার সঙ্গে খেলুন, জানুন।',
        'Ten questions on the Language Movement and the right to a language. Play with respect, and learn.',
        'অমর একুশে', 'Amar Ekushey',
        '2027-02-21', '2027-02-14', 'ekushe_2027'),
       ('independence_day_2027', 'independence_day', 'স্বাধীনতা দিবস কুইজ', 'Independence Day quiz',
        '২৬ মার্চ ১৯৭১ থেকে আজকের সংবিধান: ১০টি প্রশ্ন।', 'From 26 March 1971 to the constitution of today: 10 questions.',
        'শুভ স্বাধীনতা দিবস', 'Happy Independence Day',
        '2027-03-26', '2027-03-19', 'independence_day_2027'),
       ('boishakh_1434', 'boishakh', 'পহেলা বৈশাখ কুইজ', 'Pohela Boishakh quiz',
        'নতুন বছর, নতুন জানা। ১৪ এপ্রিল ১০টি প্রশ্ন।', 'A new year, new things to know. 10 questions on 14 April.',
        'শুভ নববর্ষ ১৪৩৪', 'Happy New Year 1434',
        '2027-04-14', '2027-04-07', 'boishakh_1434');

-- +goose Down
DROP TABLE event_scores;
DROP TABLE event_attempts;
DELETE FROM questions WHERE event_key IS NOT NULL;
ALTER TABLE questions
    DROP CONSTRAINT questions_level_or_event,
    DROP COLUMN event_key,
    ALTER COLUMN level_id SET NOT NULL;
DROP TABLE events;
DELETE FROM badges WHERE key IN ('victory_day_2026', 'ekushe_2027', 'independence_day_2027', 'boishakh_1434');
