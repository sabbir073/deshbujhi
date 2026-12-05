-- Development only: puts the newest guest of the emulator and the demo players
-- in one Meghna league group for this week, and gives the guest a league result
-- of last week (third in Padma, moved up) that has not been seen yet.
-- Run after seed_demo_level.sql. Running it again shows the result again.
DELETE FROM league_groups
WHERE id IN (SELECT m.group_id
             FROM league_members m
                      JOIN profiles p ON p.user_id = m.user_id
             WHERE p.username LIKE 'demo\_%');

WITH week AS (
    SELECT (date_trunc('week', (now() AT TIME ZONE 'Asia/Dhaka')::date + 1)::date - 1) AS this_week
), players AS (
    SELECT user_id
    FROM profiles
    WHERE username LIKE 'demo\_%'
       OR user_id = (SELECT user_id FROM profiles WHERE username LIKE 'guest\_%' ORDER BY xp_total DESC LIMIT 1)
), raised AS (
    UPDATE profiles SET league_tier = 3 WHERE user_id IN (SELECT user_id FROM players)
), old_group AS (
    INSERT INTO league_groups (week_start, tier, members)
    SELECT this_week - 7, 2, (SELECT count(*) FROM players) FROM week
    RETURNING id, week_start
), new_group AS (
    INSERT INTO league_groups (week_start, tier, members)
    SELECT this_week, 3, (SELECT count(*) FROM players) FROM week
    RETURNING id, week_start
), joined AS (
    INSERT INTO league_members (week_start, user_id, group_id)
    SELECT new_group.week_start, players.user_id, new_group.id
    FROM new_group, players
)
INSERT INTO league_members (week_start, user_id, group_id, final_rank, final_xp, outcome, tier_after, coins, settled_at)
SELECT old_group.week_start, p.user_id, old_group.id, 3, 810, 'promoted', 3, 50, now()
FROM old_group,
     (SELECT user_id FROM profiles WHERE username LIKE 'guest\_%' ORDER BY xp_total DESC LIMIT 1) p;
