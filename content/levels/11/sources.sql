-- The sources level 11 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'অতীশ দীপঙ্কর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Atisa', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'অতীশ দীপঙ্কর (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাগেরহাটের মসজিদের শহর (ইউনেস্কো বিশ্ব ঐতিহ্য)', 'https://whc.unesco.org/en/list/321', 'website', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাগেরহাটের মসজিদের শহর (ইউনেস্কো বিশ্ব ঐতিহ্য)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ইবনে বতুতা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Ibn_Battuta', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইবনে বতুতা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বারো ভূঁইয়া (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Baro-Bhuyan', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বারো ভূঁইয়া (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বঙ্গাব্দ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengali_calendars', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বঙ্গাব্দ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'চর্যাপদ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Charyapada', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'চর্যাপদ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জামদানি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jamdani', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জামদানি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'লালবাগ কেল্লা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Lalbagh_Fort', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'লালবাগ কেল্লা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মহাস্থানগড় (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mahasthangarh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মহাস্থানগড় (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ময়নামতি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mainamati', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ময়নামতি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মধ্যযুগের বাংলা সাহিত্য (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Middle_Bengali_literature', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মধ্যযুগের বাংলা সাহিত্য (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ঢাকাই মসলিন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Dhaka_muslin', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ঢাকাই মসলিন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সোমপুর মহাবিহার, পাহাড়পুর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Somapura_Mahavihara', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সোমপুর মহাবিহার, পাহাড়পুর (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পাহাড়পুরের বৌদ্ধ বিহার (ইউনেস্কো বিশ্ব ঐতিহ্য)', 'https://whc.unesco.org/en/list/322', 'website', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পাহাড়পুরের বৌদ্ধ বিহার (ইউনেস্কো বিশ্ব ঐতিহ্য)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পাল সাম্রাজ্য (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Pala_Empire', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পাল সাম্রাজ্য (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সেন রাজবংশ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Sena_dynasty', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সেন রাজবংশ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শাহজালাল (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Shah_Jalal', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শাহজালাল (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শশাঙ্ক (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Shashanka', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শশাঙ্ক (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শের শাহ সুরি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Sher_Shah_Suri', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শের শাহ সুরি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সোনারগাঁও (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Sonargaon', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সোনারগাঁও (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মোগল সুবা বাংলা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengal_Subah', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মোগল সুবা বাংলা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলা সালতানাত (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengal_Sultanate', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলা সালতানাত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'উয়ারী-বটেশ্বর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Wari-Bateshwar_ruins', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'উয়ারী-বটেশ্বর (উইকিপিডিয়া)');
