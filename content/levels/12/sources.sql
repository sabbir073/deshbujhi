-- The sources level 12 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৮৫৭ সালের সিপাহি বিদ্রোহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Indian_Rebellion_of_1857', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৮৫৭ সালের সিপাহি বিদ্রোহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আহসান মঞ্জিল (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Ahsan_Manzil', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আহসান মঞ্জিল (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'চট্টগ্রাম অস্ত্রাগার লুণ্ঠন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Chittagong_armoury_raid', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'চট্টগ্রাম অস্ত্রাগার লুণ্ঠন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বক্সারের যুদ্ধ ও দেওয়ানি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Battle_of_Buxar', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বক্সারের যুদ্ধ ও দেওয়ানি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ঢাকা বিশ্ববিদ্যালয় (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/University_of_Dhaka', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ঢাকা বিশ্ববিদ্যালয় (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পঞ্চাশের মন্বন্তর, ১৯৪৩ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengal_famine_of_1943', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পঞ্চাশের মন্বন্তর, ১৯৪৩ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ছিয়াত্তরের মন্বন্তর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Great_Bengal_famine_of_1770', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ছিয়াত্তরের মন্বন্তর (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ফরায়েজি আন্দোলন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Faraizi_movement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ফরায়েজি আন্দোলন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'এ কে ফজলুল হক (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/A._K._Fazlul_Huq', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'এ কে ফজলুল হক (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নীল বিদ্রোহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Indigo_revolt', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নীল বিদ্রোহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'লাহোর প্রস্তাব (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Lahore_Resolution', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'লাহোর প্রস্তাব (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নিখিল ভারত মুসলিম লীগ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/All-India_Muslim_League', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নিখিল ভারত মুসলিম লীগ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৯০৫ সালের বঙ্গভঙ্গ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Partition_of_Bengal_(1905)', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯০৫ সালের বঙ্গভঙ্গ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভারত ভাগ, ১৯৪৭ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Partition_of_India', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভারত ভাগ, ১৯৪৭ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'চিরস্থায়ী বন্দোবস্ত (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Permanent_Settlement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'চিরস্থায়ী বন্দোবস্ত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পলাশীর যুদ্ধ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Battle_of_Plassey', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পলাশীর যুদ্ধ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'প্রীতিলতা ওয়াদ্দেদার (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Pritilata_Waddedar', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'প্রীতিলতা ওয়াদ্দেদার (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ রেলওয়ের ইতিহাস (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh_Railway', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ রেলওয়ের ইতিহাস (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলার নবজাগরণ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengal_Renaissance', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলার নবজাগরণ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বেগম রোকেয়া (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Begum_Rokeya', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বেগম রোকেয়া (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৯৪৭ সালের সিলেট গণভোট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1947_Sylhet_referendum', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৪৭ সালের সিলেট গণভোট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'রবীন্দ্রনাথ ঠাকুর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Rabindranath_Tagore', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'রবীন্দ্রনাথ ঠাকুর (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'তিতুমীর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Titumir', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'তিতুমীর (উইকিপিডিয়া)');
