-- Development only: opens the Victory Day event today and fills its bank with
-- demo questions, so the event screens can be tried on any day.
UPDATE events
SET day       = (now() AT TIME ZONE 'Asia/Dhaka')::date + 2,
    starts_on = (now() AT TIME ZONE 'Asia/Dhaka')::date - 5
WHERE key = 'victory_day_2026';

WITH new_questions AS (
    INSERT INTO questions (event_key, type, prompt_bn, explanation_bn, status, published_at)
        SELECT 'victory_day_2026', 'mcq', 'ডেমো ইভেন্ট প্রশ্ন ' || n || ': সঠিক উত্তর কোনটি?',
               'এটি একটি ডেমো প্রশ্ন। আসল প্রশ্ন পরে যোগ হবে।', 'published', now()
        FROM generate_series(1, 15) AS n
        WHERE NOT EXISTS (SELECT 1 FROM questions WHERE event_key = 'victory_day_2026')
        RETURNING id)
INSERT
INTO question_items (question_id, text_bn, sort_order, is_correct)
SELECT q.id, CASE WHEN o = 2 THEN 'সঠিক উত্তর' ELSE 'ভুল উত্তর ' || o END, o, o = 2
FROM new_questions q,
     generate_series(1, 4) AS o;
