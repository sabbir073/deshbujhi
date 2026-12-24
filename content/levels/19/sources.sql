-- The sources level 19 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শিশু আইন, ২০১৩', 'https://bdlaws.minlaw.gov.bd/act-1119.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শিশু আইন, ২০১৩');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'দেওয়ানি কার্যবিধি, ১৯০৮', 'https://bdlaws.minlaw.gov.bd/act-86.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'দেওয়ানি কার্যবিধি, ১৯০৮');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ফৌজদারি কার্যবিধি, ১৮৯৮', 'https://bdlaws.minlaw.gov.bd/act-75.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ফৌজদারি কার্যবিধি, ১৮৯৮');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সাক্ষ্য আইন, ১৮৭২', 'https://bdlaws.minlaw.gov.bd/act-24.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সাক্ষ্য আইন, ১৮৭২');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পারিবারিক আদালত আইন, ২০২৩', 'https://bdlaws.minlaw.gov.bd/act-1444.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পারিবারিক আদালত আইন, ২০২৩');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গ্রাম আদালত আইন, ২০০৬', 'https://bdlaws.minlaw.gov.bd/act-details-938.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গ্রাম আদালত আইন, ২০০৬');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Judiciary of Bangladesh (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Judiciary_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Judiciary of Bangladesh (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'দণ্ডবিধি, ১৮৬০', 'https://bdlaws.minlaw.gov.bd/act-11.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'দণ্ডবিধি, ১৮৬০');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ সুপ্রিম কোর্ট', 'https://www.supremecourt.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ সুপ্রিম কোর্ট');
