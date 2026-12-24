-- The sources level 6 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জন্ম ও মৃত্যু নিবন্ধন আইন, ২০০৪', 'https://bdlaws.minlaw.gov.bd/act-921.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জন্ম ও মৃত্যু নিবন্ধন আইন, ২০০৪');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাল্যবিবাহ নিরোধ আইন, ২০১৭', 'https://mowca.portal.gov.bd/sites/default/files/files/mowca.portal.gov.bd/law/fdb57e33_02dd_43fa_a9ce_ea6ca269a1d5/Child%20Marriage%20Restraint%20ACT,%202017.pdf', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাল্যবিবাহ নিরোধ আইন, ২০১৭');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ডিজিটাল জন্ম নিবন্ধন (দ্য ডেইলি স্টার, ২০২২)', 'https://www.thedailystar.net/news/bangladesh/news/digital-birth-registration-new-system-brings-new-hassles-2946381', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ডিজিটাল জন্ম নিবন্ধন (দ্য ডেইলি স্টার, ২০২২)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জন্ম নিবন্ধন যাচাই (রেজিস্ট্রার জেনারেলের কার্যালয়)', 'https://everify.bdris.gov.bd/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জন্ম নিবন্ধন যাচাই (রেজিস্ট্রার জেনারেলের কার্যালয়)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জন্ম-মৃত্যু নিবন্ধন ফি কমল (দ্য ফিন্যান্সিয়াল এক্সপ্রেস, ২০১৭)', 'https://today.thefinancialexpress.com.bd/first-page/birth-death-reg-fees-come-down-1513705395', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জন্ম-মৃত্যু নিবন্ধন ফি কমল (দ্য ফিন্যান্সিয়াল এক্সপ্রেস, ২০১৭)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুসলিম বিবাহ ও তালাক (নিবন্ধন) আইন, ১৯৭৪', 'https://bdlaws.minlaw.gov.bd/act-476.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুসলিম বিবাহ ও তালাক (নিবন্ধন) আইন, ১৯৭৪');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় পরিচয় নিবন্ধন আইন ২০২৩ বাতিল (ঢাকা ট্রিবিউন, জানুয়ারি ২০২৫)', 'https://www.dhakatribune.com/bangladesh/government-affairs/370996/national-identity-registration-act-of-2023', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় পরিচয় নিবন্ধন আইন ২০২৩ বাতিল (ঢাকা ট্রিবিউন, জানুয়ারি ২০২৫)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় পরিচয় নিবন্ধন অনুবিভাগ, নির্বাচন কমিশন', 'https://nidw.gov.bd/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় পরিচয় নিবন্ধন অনুবিভাগ, নির্বাচন কমিশন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় জন্ম ও মৃত্যু নিবন্ধন দিবস (প্রথম আলো, অক্টোবর ২০২৬)', 'https://en.prothomalo.com/bangladesh/dbri4oq23i', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় জন্ম ও মৃত্যু নিবন্ধন দিবস (প্রথম আলো, অক্টোবর ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জন্ম ও মৃত্যু নিবন্ধন সনদ (প্রথম আলো, ডিসেম্বর ২০২৫)', 'https://en.prothomalo.com/bangladesh/a4nffw50ag', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জন্ম ও মৃত্যু নিবন্ধন সনদ (প্রথম আলো, ডিসেম্বর ২০২৫)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'স্মার্ট এনআইডি সংশোধনের নিয়ম ও ফি (ইউএনবি, ২০২২)', 'https://unb.com.bd/category/lifestyle/bangladesh-smart-national-id-card-correction-process-payments-and-necessary-documents/85744', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'স্মার্ট এনআইডি সংশোধনের নিয়ম ও ফি (ইউএনবি, ২০২২)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের জাতীয় পরিচয়পত্র (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladeshi_national_identity_card', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের জাতীয় পরিচয়পত্র (উইকিপিডিয়া)');
