-- +goose Up
-- XP earned in one week, Sunday to Saturday in Dhaka time. A new week starts
-- empty by itself, so nothing has to be reset on a schedule.
CREATE TABLE weekly_xp (
    week_start date    NOT NULL,
    user_id    uuid    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    xp         integer NOT NULL DEFAULT 0 CHECK (xp >= 0),
    PRIMARY KEY (week_start, user_id)
);

CREATE INDEX weekly_xp_rank_idx ON weekly_xp (week_start, xp DESC, user_id);

-- The weekly table replaces the counter that nothing ever reset.
ALTER TABLE profiles
    DROP COLUMN xp_week,
    ADD COLUMN stars_total integer NOT NULL DEFAULT 0 CHECK (stars_total >= 0);

UPDATE profiles p
SET stars_total = b.stars
FROM (SELECT user_id, sum(best_stars)::int AS stars FROM user_round_bests GROUP BY user_id) b
WHERE b.user_id = p.user_id;

CREATE INDEX profiles_all_time_rank_idx ON profiles (current_level DESC, stars_total DESC, user_id);
CREATE INDEX profiles_district_rank_idx ON profiles (district_id, xp_total DESC, user_id)
    WHERE district_id IS NOT NULL;

-- The short name of a comment card, shown above its text.
ALTER TABLE level_comments
    ADD COLUMN title_bn text NOT NULL DEFAULT '';

-- +goose Down
ALTER TABLE level_comments
    DROP COLUMN title_bn;

DROP INDEX profiles_district_rank_idx;
DROP INDEX profiles_all_time_rank_idx;

ALTER TABLE profiles
    DROP COLUMN stars_total,
    ADD COLUMN xp_week integer NOT NULL DEFAULT 0 CHECK (xp_week >= 0);

DROP TABLE weekly_xp;
