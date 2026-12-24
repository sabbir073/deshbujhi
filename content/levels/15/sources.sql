-- The sources level 15 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাল্যবিবাহ নিরোধ আইন, ২০১৭', 'https://bdlaws.minlaw.gov.bd/act-1207.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাল্যবিবাহ নিরোধ আইন, ২০১৭');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভোক্তা-অধিকার সংরক্ষণ আইন, ২০০৯', 'https://bdlaws.minlaw.gov.bd/act-1014.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভোক্তা-অধিকার সংরক্ষণ আইন, ২০০৯');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'প্রতিবন্ধী ব্যক্তির অধিকার ও সুরক্ষা আইন, ২০১৩', 'https://bdlaws.minlaw.gov.bd/act-details-1126.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'প্রতিবন্ধী ব্যক্তির অধিকার ও সুরক্ষা আইন, ২০১৩');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় ভোক্তা-অধিকার সংরক্ষণ অধিদপ্তর', 'https://dncrp.portal.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় ভোক্তা-অধিকার সংরক্ষণ অধিদপ্তর');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভোক্তা অধিদপ্তরে কীভাবে অভিযোগ করবেন (দ্য ডেইলি স্টার বাংলা)', 'https://bangla.thedailystar.net/life-living/news-720126', 'website', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভোক্তা অধিদপ্তরে কীভাবে অভিযোগ করবেন (দ্য ডেইলি স্টার বাংলা)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নির্যাতনের শিকার নারীরা কোথায় যাবেন? (দ্য ডেইলি স্টার বাংলা)', 'https://bangla.thedailystar.net/news/bangladesh/news-717421', 'website', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নির্যাতনের শিকার নারীরা কোথায় যাবেন? (দ্য ডেইলি স্টার বাংলা)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পারিবারিক সহিংসতা (প্রতিরোধ ও সুরক্ষা) আইন, ২০১০', 'https://bdlaws.minlaw.gov.bd/act-details-1063.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পারিবারিক সহিংসতা (প্রতিরোধ ও সুরক্ষা) আইন, ২০১০');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'তথ্য কমিশন', 'https://infocom.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'তথ্য কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ শ্রম আইন, ২০০৬', 'https://bdlaws.minlaw.gov.bd/act-952.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ শ্রম আইন, ২০০৬');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সরকারি আইনি সহায়তা হটলাইন ১৬৪৩০ (ইউএনডিপি বাংলাদেশ)', 'https://www.undp.org/bangladesh/stories/legal-aid-made-easy-during-lockdown-through-16430-hotline', 'report', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সরকারি আইনি সহায়তা হটলাইন ১৬৪৩০ (ইউএনডিপি বাংলাদেশ)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় মানবাধিকার কমিশন', 'https://nhrc.org.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় মানবাধিকার কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় আইনগত সহায়তা প্রদান সংস্থা', 'https://nlaso.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় আইনগত সহায়তা প্রদান সংস্থা');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সরকারের কাছে তথ্য চাইবেন যেভাবে (বিডিনিউজ২৪)', 'https://bdnews24.com/bangladesh/how-to-seek-information-from-the-government', 'website', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সরকারের কাছে তথ্য চাইবেন যেভাবে (বিডিনিউজ২৪)');
