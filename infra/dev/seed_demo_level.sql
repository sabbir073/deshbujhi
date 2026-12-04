-- Demo content for local development only: one published level with 60 placeholder
-- questions, so the app and the API can be tried before real content is written.
-- Run it once against the local stack (see backend/README.md). Never run it in production.
BEGIN;

WITH level AS (
    INSERT INTO levels (number, title_bn, title_en, min_to_publish, is_published, published_at)
        VALUES (1, 'ডেমো স্তর', 'Demo level', 50, true, now())
        ON CONFLICT (number) DO NOTHING
        RETURNING id),
     comment AS (
         INSERT INTO level_comments (level_id, text_bn)
             SELECT id, 'দারুণ! আপনি দেশ বুঝতে শুরু করেছেন।' FROM level),
     question AS (
         INSERT INTO questions (level_id, type, prompt_bn, explanation_bn, status, published_at)
             SELECT level.id, 'mcq', 'ডেমো প্রশ্ন ' || n || ': সঠিক উত্তর কোনটি?', 'ডেমো ব্যাখ্যা: প্রথম উত্তরটি সঠিক।', 'published', now()
             FROM level, generate_series(1, 60) AS n
             RETURNING id)
INSERT INTO question_items (question_id, text_bn, sort_order, is_correct)
SELECT question.id, (ARRAY ['সঠিক উত্তর', 'ভুল উত্তর ক', 'ভুল উত্তর খ', 'ভুল উত্তর গ'])[o], o, o = 1
FROM question, generate_series(1, 4) AS o;

COMMIT;
