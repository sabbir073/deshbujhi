-- The sources level 17 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'দুর্নীতি দমন কমিশন', 'https://acc.org.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'দুর্নীতি দমন কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ ব্যাংক', 'https://www.bb.org.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ ব্যাংক');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ সরকারি কর্ম কমিশন', 'https://bpsc.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ সরকারি কর্ম কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মন্ত্রিপরিষদ বিভাগ', 'https://cabinet.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মন্ত্রিপরিষদ বিভাগ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জনশুমারি ও গৃহগণনা ২০২২: ন্যাশনাল রিপোর্ট (ইত্তেফাক)', 'https://www.ittefaq.com.bd/668354', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জনশুমারি ও গৃহগণনা ২০২২: ন্যাশনাল রিপোর্ট (ইত্তেফাক)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'অভিযোগ প্রতিকার ব্যবস্থা (জিআরএস)', 'https://www.grs.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'অভিযোগ প্রতিকার ব্যবস্থা (জিআরএস)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'অর্থ বিভাগ, অর্থ মন্ত্রণালয়', 'https://mof.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'অর্থ বিভাগ, অর্থ মন্ত্রণালয়');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পরিকল্পনা কমিশন', 'https://plancomm.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পরিকল্পনা কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় তথ্য বাতায়ন', 'https://bangladesh.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় তথ্য বাতায়ন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সরকারি চাকরি আইন, ২০১৮', 'https://bdlaws.minlaw.gov.bd/act-1271.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সরকারি চাকরি আইন, ২০১৮');
