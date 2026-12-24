-- The sources level 9 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জুলাই জাতীয় সনদ স্বাক্ষর (প্রথম আলো, অক্টোবর ২০২৫)', 'https://en.prothomalo.com/bangladesh/politics/yh98pwezmr', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জুলাই জাতীয় সনদ স্বাক্ষর (প্রথম আলো, অক্টোবর ২০২৫)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-announces-official-list-public-holidays-2026-4031596', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জুলাই গণঅভ্যুত্থান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/July_Revolution_(Bangladesh)', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জুলাই গণঅভ্যুত্থান (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতিসংঘ মানবাধিকার দপ্তরের তথ্যানুসন্ধান প্রতিবেদন, ফেব্রুয়ারি ২০২৫', 'https://www.ohchr.org/en/countries/bangladesh', 'report', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতিসংঘ মানবাধিকার দপ্তরের তথ্যানুসন্ধান প্রতিবেদন, ফেব্রুয়ারি ২০২৫');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৪ সালের কোটা সংস্কার আন্দোলন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/2024_Bangladesh_quota_reform_movement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৪ সালের কোটা সংস্কার আন্দোলন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সাংবিধানিক গণভোট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/2026_Bangladeshi_constitutional_referendum', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সাংবিধানিক গণভোট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ইউনূস অন্তর্বর্তী সরকার (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Yunus_ministry', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইউনূস অন্তর্বর্তী সরকার (উইকিপিডিয়া)');
