-- The sources level 3 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ-ভারত সীমান্ত (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh%E2%80%93India_border', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ-ভারত সীমান্ত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: বুড়িগঙ্গা নদী', 'https://en.banglapedia.org/index.php/Buriganga_River', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: বুড়িগঙ্গা নদী');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'কক্সবাজার সমুদ্রসৈকত (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Cox%27s_Bazar_Beach', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'কক্সবাজার সমুদ্রসৈকত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের জেলাসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Districts_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের জেলাসমূহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের বিভাগসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Divisions_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের বিভাগসমূহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের ভূগোল (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Geography_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের ভূগোল (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'যমুনা সেতু (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jamuna_Bridge', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'যমুনা সেতু (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: কাপ্তাই হ্রদ', 'https://en.banglapedia.org/index.php/Kaptai_Lake', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: কাপ্তাই হ্রদ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: কর্ণফুলী নদী', 'https://en.banglapedia.org/index.php/Karnafuli_River', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: কর্ণফুলী নদী');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পদ্মা সেতু (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Padma_Bridge', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পদ্মা সেতু (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের নদীর তালিকা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/List_of_rivers_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের নদীর তালিকা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: সেন্ট মার্টিন দ্বীপ', 'https://en.banglapedia.org/index.php/St_Martin%27s_Island', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: সেন্ট মার্টিন দ্বীপ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: সুন্দরবন', 'https://en.banglapedia.org/index.php/Sundarbans,_The', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: সুন্দরবন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'টাঙ্গুয়ার হাওর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Tanguar_Haor', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'টাঙ্গুয়ার হাওর (উইকিপিডিয়া)');
