-- +goose Up
-- The five leagues, lowest to highest: Shapla, Padma, Meghna, Jamuna, Surma.
ALTER TABLE profiles
    ADD COLUMN league_tier smallint NOT NULL DEFAULT 1 CHECK (league_tier BETWEEN 1 AND 5);

-- Players of one league compete for a week in groups of at most thirty.
CREATE TABLE league_groups (
    id         uuid PRIMARY KEY  DEFAULT uuidv7(),
    week_start date     NOT NULL,
    tier       smallint NOT NULL CHECK (tier BETWEEN 1 AND 5),
    members    smallint NOT NULL DEFAULT 0 CHECK (members BETWEEN 0 AND 30)
);

CREATE INDEX league_groups_open_idx ON league_groups (week_start, tier, id) WHERE members < 30;

CREATE TYPE league_outcome AS ENUM ('promoted', 'stayed', 'demoted');

-- A player's group of a week. The week's XP stays in weekly_xp. Once the week
-- is over the row also holds how it ended, and whether the player has seen that.
CREATE TABLE league_members (
    week_start date     NOT NULL,
    user_id    uuid     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    group_id   uuid     NOT NULL REFERENCES league_groups (id) ON DELETE CASCADE,
    final_rank smallint,
    final_xp   integer,
    outcome    league_outcome,
    tier_after smallint CHECK (tier_after BETWEEN 1 AND 5),
    coins      integer,
    settled_at timestamptz,
    seen_at    timestamptz,
    PRIMARY KEY (week_start, user_id)
);

CREATE INDEX league_members_group_idx ON league_members (group_id);
CREATE INDEX league_members_open_idx ON league_members (user_id, week_start) WHERE settled_at IS NULL;
CREATE INDEX league_members_unseen_idx ON league_members (user_id, week_start) WHERE settled_at IS NOT NULL AND seen_at IS NULL;

-- +goose Down
DROP TABLE league_members;
DROP TYPE league_outcome;
DROP TABLE league_groups;
ALTER TABLE profiles
    DROP COLUMN league_tier;
