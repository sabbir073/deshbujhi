-- Development only: gives the newest guest of the emulator a few friends among
-- the demo players of the leaderboard, and one request that waits for an answer.
-- Run after seed_demo_level.sql. Safe to run again.
WITH me AS (
    SELECT user_id FROM profiles WHERE username LIKE 'guest\_%' ORDER BY xp_total DESC LIMIT 1
), demo AS (
    SELECT user_id, username FROM profiles WHERE username LIKE 'demo\_%'
)
INSERT INTO friendships (requester_id, addressee_id, requested_at, accepted_at)
SELECT me.user_id, demo.user_id, now(), now()
FROM me, demo
WHERE demo.username IN ('demo_rafi', 'demo_nusrat', 'demo_mitu')
UNION ALL
SELECT demo.user_id, me.user_id, now(), NULL
FROM me, demo
WHERE demo.username = 'demo_sadia'
ON CONFLICT DO NOTHING;

UPDATE profiles SET streak_current = 12, last_played_date = (now() AT TIME ZONE 'Asia/Dhaka')::date
WHERE username = 'demo_rafi';
UPDATE profiles SET streak_current = 5, last_played_date = (now() AT TIME ZONE 'Asia/Dhaka')::date - 1
WHERE username = 'demo_nusrat';
