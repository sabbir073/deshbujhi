-- The sources level 16 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Election (বাংলাপিডিয়া)', 'https://en.banglapedia.org/index.php/Election', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Election (বাংলাপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ নির্বাচন কমিশন', 'https://www.ecs.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ নির্বাচন কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Yes victory paves way for new constitutional era (দ্য ফিন্যান্সিয়াল এক্সপ্রেস)', 'https://today.thefinancialexpress.com.bd/print/yes-victory-paves-way-for-new-constitutional-era-1771006478', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Yes victory paves way for new constitutional era (দ্য ফিন্যান্সিয়াল এক্সপ্রেস)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ জাতীয় সংসদ', 'https://www.parliament.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ জাতীয় সংসদ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রতিনিধিত্ব আদেশ, ১৯৭২', 'https://bdlaws.minlaw.gov.bd/act-424.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রতিনিধিত্ব আদেশ, ১৯৭২');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Elections in Bangladesh (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Elections_in_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Elections in Bangladesh (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Jatiya Sangsad (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jatiya_Sangsad', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Jatiya Sangsad (উইকিপিডিয়া)');
