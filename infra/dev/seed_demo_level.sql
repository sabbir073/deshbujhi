-- Demo content for local development only: one published level with 60 placeholder
-- questions, twelve of each question type, so the app and the API can be tried
-- before real content is written. It replaces an earlier demo level and the rounds
-- played on it. Run it against the local stack (see backend/README.md).
-- Never run it in production.
BEGIN;

CREATE TEMP TABLE old_demo ON COMMIT DROP AS
SELECT id FROM levels WHERE number = 1 AND title_en = 'Demo level';
DELETE FROM round_attempts WHERE level_id IN (SELECT id FROM old_demo);
DELETE FROM user_level_progress WHERE level_id IN (SELECT id FROM old_demo);
DELETE FROM user_round_bests WHERE level_id IN (SELECT id FROM old_demo);
DELETE FROM user_level_sets WHERE level_id IN (SELECT id FROM old_demo);
DELETE FROM questions WHERE level_id IN (SELECT id FROM old_demo);
DELETE FROM levels WHERE id IN (SELECT id FROM old_demo);

WITH level AS (
    INSERT INTO levels (number, title_bn, title_en, subtitle_bn, subtitle_en, min_to_publish, is_published, published_at)
        VALUES (1, 'ডেমো স্তর', 'Demo level', '৯৯৯, ফায়ার সার্ভিস, হাসপাতাল', '999, fire service, hospital', 50, true, now())
        RETURNING id),
     comment AS (
         INSERT INTO level_comments (level_id, title_bn, text_bn)
             SELECT id, 'জরুরি সেবার বন্ধু', 'দারুণ! আপনি দেশ বুঝতে শুরু করেছেন।' FROM level),
     kind (slot, type, prompt, explanation) AS (
         VALUES (0, 'mcq'::question_type, 'সঠিক উত্তর কোনটি?', 'প্রথম উত্তরটি সঠিক।'),
                (1, 'true_false'::question_type, 'এই বাক্যটি সত্য।', 'বাক্যটি সত্য।'),
                (2, 'scenario'::question_type, 'রহিম সাহেব একটি সেবা নিতে চান। তিনি কোথায় যাবেন?', 'প্রথম উত্তরটি সঠিক।'),
                (3, 'order'::question_type, 'ধাপগুলো সঠিক ক্রমে সাজান।', 'ধাপ ১ থেকে ধাপ ৪, এই ক্রমে।'),
                (4, 'match'::question_type, 'অফিসের সাথে কাজ মেলান।', 'অফিস ক-এর কাজ ক, খ-এর কাজ খ, গ-এর কাজ গ।')),
     question AS (
         INSERT INTO questions (level_id, type, prompt_bn, explanation_bn, status, published_at)
             SELECT level.id, kind.type, 'ডেমো প্রশ্ন ' || n || ': ' || kind.prompt, 'ডেমো ব্যাখ্যা: ' || kind.explanation, 'published', now()
             FROM level, generate_series(1, 60) AS n
                      JOIN kind ON kind.slot = n % 5
             RETURNING id, type),
     item (type, text, sort_order, is_correct, correct_position, pair_key, pair_side) AS (
         VALUES ('mcq'::question_type, 'সঠিক উত্তর', 1, true, NULL::int, NULL::int, NULL::pair_side),
                ('mcq', 'ভুল উত্তর ক', 2, false, NULL, NULL, NULL),
                ('mcq', 'ভুল উত্তর খ', 3, false, NULL, NULL, NULL),
                ('mcq', 'ভুল উত্তর গ', 4, false, NULL, NULL, NULL),
                ('true_false', 'সত্য', 1, true, NULL, NULL, NULL),
                ('true_false', 'মিথ্যা', 2, false, NULL, NULL, NULL),
                ('scenario', 'সঠিক অফিস', 1, true, NULL, NULL, NULL),
                ('scenario', 'ভুল অফিস ক', 2, false, NULL, NULL, NULL),
                ('scenario', 'ভুল অফিস খ', 3, false, NULL, NULL, NULL),
                ('scenario', 'ভুল অফিস গ', 4, false, NULL, NULL, NULL),
                ('order', 'ধাপ ১', 1, false, 1, NULL, NULL),
                ('order', 'ধাপ ২', 2, false, 2, NULL, NULL),
                ('order', 'ধাপ ৩', 3, false, 3, NULL, NULL),
                ('order', 'ধাপ ৪', 4, false, 4, NULL, NULL),
                ('match', 'অফিস ক', 1, false, NULL, 1, 'left'),
                ('match', 'অফিস খ', 2, false, NULL, 2, 'left'),
                ('match', 'অফিস গ', 3, false, NULL, 3, 'left'),
                ('match', 'কাজ ক', 4, false, NULL, 1, 'right'),
                ('match', 'কাজ খ', 5, false, NULL, 2, 'right'),
                ('match', 'কাজ গ', 6, false, NULL, 3, 'right'))
INSERT INTO question_items (question_id, text_bn, sort_order, is_correct, correct_position, pair_key, pair_side)
SELECT question.id, item.text, item.sort_order, item.is_correct, item.correct_position, item.pair_key, item.pair_side
FROM question
         JOIN item USING (type);

COMMIT;
