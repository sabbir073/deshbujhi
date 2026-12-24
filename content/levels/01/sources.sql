-- The sources level 1 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের প্রশাসনিক ভূগোল (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Administrative_geography_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের প্রশাসনিক ভূগোল (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় সংগীত', 'https://en.banglapedia.org/index.php/National_Anthem', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় সংগীত');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জনশুমারি ও গৃহগণনা ২০২২ (দ্য ফিন্যান্সিয়াল এক্সপ্রেস)', 'https://thefinancialexpress.com.bd/national/bangladesh-population-16982-million', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জনশুমারি ও গৃহগণনা ২০২২ (দ্য ফিন্যান্সিয়াল এক্সপ্রেস)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় পতাকা', 'https://en.banglapedia.org/index.php/National_Flag', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় পতাকা');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২৫ মার্চ গণহত্যা দিবস ঘোষণা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/frontpage/mar-25-now-genocide-day-1374679', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২৫ মার্চ গণহত্যা দিবস ঘোষণা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ইলিশ কীভাবে জাতীয় মাছ হলো (প্রথম আলো)', 'https://en.prothomalo.com/environment/5mkih0ab04', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইলিশ কীভাবে জাতীয় মাছ হলো (প্রথম আলো)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-announces-official-list-public-holidays-2026-4031596', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: আন্তর্জাতিক মাতৃভাষা দিবস', 'https://en.banglapedia.org/index.php/International_Mother_Language_Day', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: আন্তর্জাতিক মাতৃভাষা দিবস');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শহীদ বুদ্ধিজীবী দিবস (প্রথম আলো)', 'https://en.prothomalo.com/bangladesh/Martyred-Intellectuals-Day-observed', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শহীদ বুদ্ধিজীবী দিবস (প্রথম আলো)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: কাবাডি', 'https://en.banglapedia.org/index.php/Kabadi', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: কাবাডি');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আমগাছ জাতীয় বৃক্ষ ঘোষণা (বিডিনিউজ২৪)', 'https://bdnews24.com/bangladesh/mango-tree-national-tree', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আমগাছ জাতীয় বৃক্ষ ঘোষণা (বিডিনিউজ২৪)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'চল চল চল, জাতীয় রণসংগীত (উইকিপিডিয়া)', 'https://simple.wikipedia.org/wiki/Notuner_Gaan', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'চল চল চল, জাতীয় রণসংগীত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: শহীদ মিনার', 'https://en.banglapedia.org/index.php/Shaheed_Minar', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: শহীদ মিনার');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: বায়তুল মোকাররম মসজিদ', 'https://en.banglapedia.org/index.php/Baitul_Mukarram_Mosque', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: বায়তুল মোকাররম মসজিদ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নজরুলকে জাতীয় কবি ঘোষণার গেজেট (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-officially-declares-nazrul-national-poet-3790471', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নজরুলকে জাতীয় কবি ঘোষণার গেজেট (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় সংসদ ভবন', 'https://en.banglapedia.org/index.php/Jatiya_Sangsad_Bhaban', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় সংসদ ভবন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় স্মৃতিসৌধ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/National_Martyrs%27_Memorial', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় স্মৃতিসৌধ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের জাতীয় প্রতীকসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/National_symbols_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের জাতীয় প্রতীকসমূহ (উইকিপিডিয়া)');
