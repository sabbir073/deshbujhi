-- +goose Up
-- How hard an office card is to come by; the app shows it as a label on the card.
CREATE TYPE office_rarity AS ENUM ('common', 'rare', 'special');

-- The offices and helplines the game teaches. Each one is a card the player wins by
-- passing its level, and an entry of the directory anyone can search.
CREATE TABLE offices (
    key             text PRIMARY KEY CHECK (key ~ '^[a-z0-9_]{1,40}$'),
    -- The level whose pass wins the card. Its topic also decides the picture of the card.
    level_number    integer       NOT NULL CHECK (level_number >= 1),
    name_bn         text          NOT NULL,
    name_en         text          NOT NULL,
    -- One line on what people go there for, shown in the directory.
    summary_bn      text          NOT NULL,
    summary_en      text          NOT NULL,
    -- Where the office works or how to reach it, such as "জাতীয়" or "শুধু সিটি এলাকায়".
    reach_bn        text          NOT NULL,
    reach_en        text          NOT NULL,
    -- Whether people who live in a city corporation, or in a union, are served by it.
    serves_city     boolean       NOT NULL DEFAULT true,
    serves_union    boolean       NOT NULL DEFAULT true,
    rarity          office_rarity NOT NULL DEFAULT 'common',
    -- "What it does", one line each.
    does_bn         text[]        NOT NULL DEFAULT '{}',
    does_en         text[]        NOT NULL DEFAULT '{}',
    -- "When to go" or "when to call": the heading differs between an office and a helpline.
    when_title_bn   text          NOT NULL,
    when_title_en   text          NOT NULL,
    when_bn         text[]        NOT NULL DEFAULT '{}',
    when_en         text[]        NOT NULL DEFAULT '{}',
    -- Where the facts come from. The link is empty when the source is not online.
    source_title_bn text          NOT NULL,
    source_title_en text          NOT NULL,
    source_url      text          NOT NULL DEFAULT '' CHECK (source_url = '' OR source_url ~ '^https://'),
    is_active       boolean       NOT NULL DEFAULT true,
    sort_order      integer       NOT NULL DEFAULT 0
);

CREATE INDEX offices_level_idx ON offices (level_number);

CREATE TABLE user_offices (
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    office_key text        NOT NULL REFERENCES offices (key) ON DELETE CASCADE,
    earned_at  timestamptz NOT NULL,
    PRIMARY KEY (user_id, office_key)
);

-- +goose Down
DROP TABLE user_offices;
DROP TABLE offices;
DROP TYPE office_rarity;
