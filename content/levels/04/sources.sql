-- The sources level 4 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: বাংলা একাডেমি', 'https://en.banglapedia.org/index.php/Bangla_Academy', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: বাংলা একাডেমি');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পহেলা বৈশাখ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Pohela_Boishakh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পহেলা বৈশাখ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-announces-official-list-public-holidays-2026-4031596', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: আন্তর্জাতিক মাতৃভাষা দিবস', 'https://en.banglapedia.org/index.php/International_Mother_Language_Day', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: আন্তর্জাতিক মাতৃভাষা দিবস');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: ভাষা আন্দোলন', 'https://en.banglapedia.org/index.php/Language_Movement', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: ভাষা আন্দোলন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলা ভাষা আন্দোলন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengali_language_movement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলা ভাষা আন্দোলন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: শহীদ মিনার', 'https://en.banglapedia.org/index.php/Shaheed_Minar', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: শহীদ মিনার');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'একুশে পদক (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Ekushey_Padak', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'একুশে পদক (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পহেলা বৈশাখের শোভাযাত্রা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mangal_Shobhajatra', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পহেলা বৈশাখের শোভাযাত্রা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আমার ভাইয়ের রক্তে রাঙানো (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Amar_Bhaier_Rokte_Rangano', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আমার ভাইয়ের রক্তে রাঙানো (উইকিপিডিয়া)');
