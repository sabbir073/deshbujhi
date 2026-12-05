-- +goose Up
-- What a player has to do for a badge. The server checks the rule after every round;
-- a manual badge is given by an event or by an admin.
CREATE TYPE badge_rule AS ENUM ('first_pass', 'perfect_round', 'streak', 'levels_passed', 'level', 'manual');

-- The catalogue of badges. icon and color are keys of pictures drawn into the app.
CREATE TABLE badges (
    key            text PRIMARY KEY CHECK (key ~ '^[a-z0-9_]{1,40}$'),
    title_bn       text       NOT NULL,
    title_en       text       NOT NULL,
    description_bn text       NOT NULL,
    description_en text       NOT NULL,
    icon           text       NOT NULL CHECK (icon ~ '^[a-z0-9_]{1,32}$'),
    color          text       NOT NULL CHECK (color ~ '^[a-z0-9_]{1,32}$'),
    rule           badge_rule NOT NULL,
    -- Days for a streak, levels for levels_passed, the level number for level.
    threshold      integer    NOT NULL DEFAULT 0 CHECK (threshold >= 0),
    -- A limited badge can no longer be earned once its event is over.
    is_limited     boolean    NOT NULL DEFAULT false,
    is_active      boolean    NOT NULL DEFAULT true,
    sort_order     integer    NOT NULL DEFAULT 0
);

CREATE TABLE user_badges (
    user_id   uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    badge_key text        NOT NULL REFERENCES badges (key) ON DELETE CASCADE,
    earned_at timestamptz NOT NULL,
    PRIMARY KEY (user_id, badge_key)
);

CREATE INDEX user_badges_badge_idx ON user_badges (badge_key);

INSERT INTO badges (key, title_bn, title_en, description_bn, description_en, icon, color, rule, threshold, sort_order)
VALUES ('first_win', 'প্রথম জয়', 'First win',
        'প্রথমবার একটি রাউন্ড পাস করলে এই ব্যাজ মেলে।', 'Earned by passing a round for the first time.',
        'star', 'purple', 'first_pass', 0, 10),
       ('perfect_round', 'নিখুঁত রাউন্ড', 'Perfect round',
        'একটি রাউন্ডের সব প্রশ্নের ঠিক উত্তর দিলে এই ব্যাজ মেলে।', 'Earned by answering every question of a round right.',
        'verified', 'blue', 'perfect_round', 0, 20),
       ('streak_7', '৭ দিনের ধারা', '7-day streak',
        'টানা ৭ দিন খেললে এই ব্যাজ মেলে।', 'Earned by playing 7 days in a row.',
        'bolt', 'orange', 'streak', 7, 30),
       ('streak_30', '৩০ দিনের ধারা', '30-day streak',
        'টানা ৩০ দিন খেললে এই ব্যাজ মেলে।', 'Earned by playing 30 days in a row.',
        'fire', 'coral', 'streak', 30, 40),
       ('levels_1', 'প্রথম লেভেল', 'First level',
        'প্রথম লেভেলের সব রাউন্ড পাস করলে এই ব্যাজ মেলে।', 'Earned by passing every round of your first level.',
        'premium', 'gold', 'levels_passed', 1, 50),
       ('levels_5', 'পাঁচ লেভেল পার', 'Five levels',
        '৫টি লেভেল পাস করলে এই ব্যাজ মেলে।', 'Earned by passing 5 levels.',
        'flag', 'green', 'levels_passed', 5, 60),
       ('levels_10', 'অর্ধেক পথ', 'Halfway there',
        '১০টি লেভেল পাস করলে এই ব্যাজ মেলে।', 'Earned by passing 10 levels.',
        'trophy', 'violet', 'levels_passed', 10, 70),
       ('levels_20', 'দেশ বুঝি', 'Desh Bujhi',
        '২০টি লেভেলের সবগুলো পাস করলে এই ব্যাজ মেলে।', 'Earned by passing all 20 levels.',
        'crown', 'gold', 'levels_passed', 20, 80);

-- +goose Down
DROP TABLE user_badges;
DROP TABLE badges;
DROP TYPE badge_rule;
