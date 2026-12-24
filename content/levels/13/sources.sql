-- The sources level 13 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ঊনসত্তরের গণঅভ্যুত্থান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1969_East_Pakistan_mass_uprising', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ঊনসত্তরের গণঅভ্যুত্থান (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আগরতলা ষড়যন্ত্র মামলা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Agartala_Conspiracy_Case', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আগরতলা ষড়যন্ত্র মামলা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আওয়ামী লীগ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Awami_League', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আওয়ামী লীগ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আইয়ুব খান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Ayub_Khan', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আইয়ুব খান (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মওলানা আবদুল হামিদ খান ভাসানী (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Abdul_Hamid_Khan_Bhashani', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মওলানা আবদুল হামিদ খান ভাসানী (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৯৭০ সালের ভোলা ঘূর্ণিঝড় (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1970_Bhola_cyclone', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৭০ সালের ভোলা ঘূর্ণিঝড় (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৯৫৪ সালের পূর্ববঙ্গ প্রাদেশিক নির্বাচন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1954_East_Bengal_legislative_election', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৫৪ সালের পূর্ববঙ্গ প্রাদেশিক নির্বাচন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৯৭০ সালের পাকিস্তানের সাধারণ নির্বাচন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1970_Pakistani_general_election', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৭০ সালের পাকিস্তানের সাধারণ নির্বাচন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পূর্ব পাকিস্তান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/East_Pakistan', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পূর্ব পাকিস্তান (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আইনগত কাঠামো আদেশ, ১৯৭০ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Legal_Framework_Order,_1970', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আইনগত কাঠামো আদেশ, ১৯৭০ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ন্যাশনাল আওয়ামী পার্টি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/National_Awami_Party', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ন্যাশনাল আওয়ামী পার্টি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'এক ইউনিট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/One_Unit', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'এক ইউনিট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ছয় দফা আন্দোলন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Six_point_movement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ছয় দফা আন্দোলন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'তাসখন্দ ঘোষণা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Tashkent_Declaration', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'তাসখন্দ ঘোষণা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'যুক্তফ্রন্ট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/United_Front_(East_Pakistan)', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'যুক্তফ্রন্ট (উইকিপিডিয়া)');
