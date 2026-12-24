-- The sources level 8 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'স্থানীয় সরকারের কাঠামো (দ্য ডেইলি স্টার, জানুয়ারি ২০২৬)', 'https://www.thedailystar.net/rising-stars/explained/news/structure-the-local-government-system-bangladesh-explained-4092536', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'স্থানীয় সরকারের কাঠামো (দ্য ডেইলি স্টার, জানুয়ারি ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'স্থানীয় সরকার (ইউনিয়ন পরিষদ) আইন, ২০০৯', 'https://bdlaws.minlaw.gov.bd/act-1027.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'স্থানীয় সরকার (ইউনিয়ন পরিষদ) আইন, ২০০৯');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গ্রাম আদালত (সংশোধন) বিল পাস (দ্য ডেইলি স্টার, ২০২৪)', 'https://www.thedailystar.net/news/bangladesh/crime-justice/news/village-court-bill-passed-parliament-3604401', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গ্রাম আদালত (সংশোধন) বিল পাস (দ্য ডেইলি স্টার, ২০২৪)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের স্থানীয় সরকার (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Local_government_in_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের স্থানীয় সরকার (উইকিপিডিয়া)');
