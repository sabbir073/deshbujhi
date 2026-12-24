-- The sources level 5 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সশস্ত্র বাহিনী দিবস (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Armed_Forces_Day_(Bangladesh)', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সশস্ত্র বাহিনী দিবস (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: স্বাধীন বাংলা বেতার কেন্দ্র', 'https://en.banglapedia.org/index.php/Swadhin_Bangla_Betar_Kendra', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: স্বাধীন বাংলা বেতার কেন্দ্র');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '১৯৭০ সালের পাকিস্তানের সাধারণ নির্বাচন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1970_Pakistani_general_election', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৭০ সালের পাকিস্তানের সাধারণ নির্বাচন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২৫ মার্চ গণহত্যা দিবস ঘোষণা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/frontpage/mar-25-now-genocide-day-1374679', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২৫ মার্চ গণহত্যা দিবস ঘোষণা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-announces-official-list-public-holidays-2026-4031596', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শহীদ বুদ্ধিজীবী দিবস (প্রথম আলো)', 'https://en.prothomalo.com/bangladesh/Martyred-Intellectuals-Day-observed', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শহীদ বুদ্ধিজীবী দিবস (প্রথম আলো)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাহানারা ইমাম (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jahanara_Imam', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাহানারা ইমাম (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুক্তিযুদ্ধবিষয়ক মন্ত্রণালয়', 'https://molwa.gov.bd/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুক্তিযুদ্ধবিষয়ক মন্ত্রণালয়');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: মুজিবনগর সরকার', 'https://en.banglapedia.org/index.php/Mujibnagar_Government', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: মুজিবনগর সরকার');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুক্তিবাহিনী (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mukti_Bahini', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুক্তিবাহিনী (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুক্তিযুদ্ধ জাদুঘর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Liberation_War_Museum', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুক্তিযুদ্ধ জাদুঘর (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শেখ মুজিবুর রহমানের স্বদেশ প্রত্যাবর্তন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Sheikh_Mujibur_Rahman%27s_homecoming', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শেখ মুজিবুর রহমানের স্বদেশ প্রত্যাবর্তন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'অপারেশন সার্চলাইট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Operation_Searchlight', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'অপারেশন সার্চলাইট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুক্তিযুদ্ধের সেক্টরসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/List_of_sectors_in_the_Bangladesh_Liberation_War', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুক্তিযুদ্ধের সেক্টরসমূহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '৭ মার্চের ভাষণ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/7th_March_Speech_of_Sheikh_Mujibur_Rahman', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '৭ মার্চের ভাষণ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বীরশ্রেষ্ঠ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bir_Sreshtho', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বীরশ্রেষ্ঠ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'স্বাধীনতা স্তম্ভ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Swadhinata_Stambha', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'স্বাধীনতা স্তম্ভ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পাকিস্তানের আত্মসমর্পণের দলিল (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Pakistani_Instrument_of_Surrender', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পাকিস্তানের আত্মসমর্পণের দলিল (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুক্তিযুদ্ধের সময়রেখা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Timeline_of_the_Bangladesh_Liberation_War', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুক্তিযুদ্ধের সময়রেখা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের মুক্তিযুদ্ধ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh_Liberation_War', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের মুক্তিযুদ্ধ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'তারামন বিবি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Taramon_Bibi', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'তারামন বিবি (উইকিপিডিয়া)');
