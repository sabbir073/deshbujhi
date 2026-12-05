-- Development only: puts the newest guest of the emulator into a class a demo
-- player teaches, and lets the guest teach a second class, so both sides of the
-- classroom screens have something to show. Run after seed_demo_level.sql.
-- Safe to run again.
DELETE FROM classes WHERE code IN ('K7P4Q2', 'DEMO42');

WITH me AS (
    SELECT p.user_id FROM profiles p JOIN users u ON u.id = p.user_id WHERE p.username LIKE 'guest\_%' ORDER BY u.created_at DESC LIMIT 1
), teacher AS (
    SELECT user_id FROM profiles WHERE username = 'demo_rafi'
)
INSERT INTO classes (code, teacher_id, name, school, note)
SELECT 'K7P4Q2', teacher.user_id, 'নবম শ্রেণি · খ শাখা', 'চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়',
       'বৃহস্পতিবার ক্লাসে ছোট কুইজ হবে'
FROM teacher
UNION ALL
SELECT 'DEMO42', me.user_id, 'দশম শ্রেণি · ক শাখা', 'চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়', ''
FROM me;

-- The guest and half of the demo players study in the first class; the rest in the guest's own.
WITH me AS (
    SELECT p.user_id FROM profiles p JOIN users u ON u.id = p.user_id WHERE p.username LIKE 'guest\_%' ORDER BY u.created_at DESC LIMIT 1
), demo AS (
    SELECT user_id, row_number() OVER (ORDER BY username) AS n
    FROM profiles WHERE username LIKE 'demo\_%' AND username <> 'demo_rafi'
)
INSERT INTO class_members (class_id, user_id)
SELECT (SELECT id FROM classes WHERE code = 'K7P4Q2'), user_id FROM me
UNION ALL
SELECT (SELECT id FROM classes WHERE code = CASE WHEN n % 2 = 0 THEN 'K7P4Q2' ELSE 'DEMO42' END), user_id FROM demo
ON CONFLICT DO NOTHING;

INSERT INTO class_assignments (class_id, level_number, due_on)
SELECT id, 1, (now() AT TIME ZONE 'Asia/Dhaka')::date + 4 FROM classes WHERE code IN ('K7P4Q2', 'DEMO42');
