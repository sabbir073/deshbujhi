-- The sources level 20 cites. Run once on a server before importing questions.csv;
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
SELECT 'লালবাগ কেল্লা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Lalbagh_Fort', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'লালবাগ কেল্লা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মহাস্থানগড় (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mahasthangarh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মহাস্থানগড় (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ময়নামতি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mainamati', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ময়নামতি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ঢাকাই মসলিন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Dhaka_muslin', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ঢাকাই মসলিন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সোমপুর মহাবিহার, পাহাড়পুর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Somapura_Mahavihara', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সোমপুর মহাবিহার, পাহাড়পুর (উইকিপিডিয়া)');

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
SELECT '১৯৪৭ সালের সিলেট গণভোট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1947_Sylhet_referendum', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৪৭ সালের সিলেট গণভোট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'তিতুমীর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Titumir', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'তিতুমীর (উইকিপিডিয়া)');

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
SELECT '১৯৭০ সালের পাকিস্তানের সাধারণ নির্বাচন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/1970_Pakistani_general_election', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '১৯৭০ সালের পাকিস্তানের সাধারণ নির্বাচন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পূর্ব পাকিস্তান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/East_Pakistan', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পূর্ব পাকিস্তান (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আইনগত কাঠামো আদেশ, ১৯৭০ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Legal_Framework_Order,_1970', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আইনগত কাঠামো আদেশ, ১৯৭০ (উইকিপিডিয়া)');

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

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'করমুক্ত আয়সীমা ৩ লাখ ৭৫ হাজার টাকা (প্রথম আলো, জুন ২০২৬)', 'https://en.prothomalo.com/business/local/0sug1clq5v', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'করমুক্ত আয়সীমা ৩ লাখ ৭৫ হাজার টাকা (প্রথম আলো, জুন ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নামজারির ফি শুধু অনলাইনে (দ্য বিজনেস স্ট্যান্ডার্ড, অক্টোবর ২০২২)', 'https://www.tbsnews.net/bangladesh/tk1100-fees-land-mutation-must-be-paid-online-ministry-507090', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নামজারির ফি শুধু অনলাইনে (দ্য বিজনেস স্ট্যান্ডার্ড, অক্টোবর ২০২২)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ই-পাসপোর্ট অনলাইন আবেদন (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)', 'https://www.epassport.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ই-পাসপোর্ট অনলাইন আবেদন (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'অনলাইনে আয়কর রিটার্ন জমার নিয়ম (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/business/news/how-file-income-tax-return-online-step-step-guideline-3997576', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'অনলাইনে আয়কর রিটার্ন জমার নিয়ম (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ই-টিআইএন নিবন্ধন (জাতীয় রাজস্ব বোর্ড)', 'https://secure.incometax.gov.bd/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ই-টিআইএন নিবন্ধন (জাতীয় রাজস্ব বোর্ড)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'অনলাইনে ভূমি উন্নয়ন কর (ভূমি মন্ত্রণালয়)', 'https://ldtax.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'অনলাইনে ভূমি উন্নয়ন কর (ভূমি মন্ত্রণালয়)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভূমি উন্নয়ন কর আদায়ের সময়কাল ১ জুলাই থেকে ৩০ জুন (ভূমি মন্ত্রণালয়)', 'https://minland.portal.gov.bd/site/news/755f8998-714d-44da-a656-28b0916d35e4/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভূমি উন্নয়ন কর আদায়ের সময়কাল ১ জুলাই থেকে ৩০ জুন (ভূমি মন্ত্রণালয়)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নামজারি নির্দেশিকা (সহকারী কমিশনার ভূমি অফিস, রংপুর)', 'https://aclrmrc.rangpur.gov.bd/en/site/page/%E0%A6%A8%E0%A6%BE%E0%A6%AE%E0%A6%9C%E0%A6%BE%E0%A6%B0%E0%A6%BF-%E0%A6%A8%E0%A6%BF%E0%A6%B0%E0%A7%8D%E0%A6%A6%E0%A7%87%E0%A6%B6%E0%A6%BF%E0%A6%95%E0%A6%BE', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নামজারি নির্দেশিকা (সহকারী কমিশনার ভূমি অফিস, রংপুর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় রাজস্ব বোর্ড', 'https://nbr.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় রাজস্ব বোর্ড');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশি পাসপোর্ট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladeshi_passport', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশি পাসপোর্ট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ই-পাসপোর্ট ফি (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)', 'https://www.epassport.gov.bd/instructions/passport-fees', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ই-পাসপোর্ট ফি (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাল্যবিবাহ নিরোধ আইন, ২০১৭', 'https://bdlaws.minlaw.gov.bd/act-1207.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাল্যবিবাহ নিরোধ আইন, ২০১৭');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভোক্তা-অধিকার সংরক্ষণ আইন, ২০০৯', 'https://bdlaws.minlaw.gov.bd/act-1014.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভোক্তা-অধিকার সংরক্ষণ আইন, ২০০৯');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'প্রতিবন্ধী ব্যক্তির অধিকার ও সুরক্ষা আইন, ২০১৩', 'https://bdlaws.minlaw.gov.bd/act-details-1126.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'প্রতিবন্ধী ব্যক্তির অধিকার ও সুরক্ষা আইন, ২০১৩');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নির্যাতনের শিকার নারীরা কোথায় যাবেন? (দ্য ডেইলি স্টার বাংলা)', 'https://bangla.thedailystar.net/news/bangladesh/news-717421', 'news', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নির্যাতনের শিকার নারীরা কোথায় যাবেন? (দ্য ডেইলি স্টার বাংলা)');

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
SELECT 'সরকারের কাছে তথ্য চাইবেন যেভাবে (বিডিনিউজ২৪)', 'https://bdnews24.com/bangladesh/how-to-seek-information-from-the-government', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সরকারের কাছে তথ্য চাইবেন যেভাবে (বিডিনিউজ২৪)');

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
SELECT 'গণপ্রতিনিধিত্ব আদেশ, ১৯৭২', 'https://bdlaws.minlaw.gov.bd/act-424.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রতিনিধিত্ব আদেশ, ১৯৭২');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Jatiya Sangsad (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jatiya_Sangsad', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Jatiya Sangsad (উইকিপিডিয়া)');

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

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলা একাডেমি', 'https://banglaacademy.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলা একাডেমি');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Bengali literature (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengali_literature', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Bengali literature (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Bangladesh national cricket team (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh_national_cricket_team', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Bangladesh national cricket team (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Jasimuddin (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jasimuddin', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Jasimuddin (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Lalon (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Lalon', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Lalon (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Michael Madhusudan Dutt (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Michael_Madhusudan_Dutt', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Michael Madhusudan Dutt (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Music of Bangladesh (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Music_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Music of Bangladesh (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Kazi Nazrul Islam (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Kazi_Nazrul_Islam', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Kazi Nazrul Islam (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Begum Rokeya (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Begum_Rokeya', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Begum Rokeya (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Rabindranath Tagore (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Rabindranath_Tagore', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Rabindranath Tagore (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ইউনেস্কো অস্পৃশ্য সাংস্কৃতিক ঐতিহ্য: বাংলাদেশ', 'https://ich.unesco.org/en/state/bangladesh-BD', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইউনেস্কো অস্পৃশ্য সাংস্কৃতিক ঐতিহ্য: বাংলাদেশ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Zainul Abedin (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Zainul_Abedin', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Zainul Abedin (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'শিশু আইন, ২০১৩', 'https://bdlaws.minlaw.gov.bd/act-1119.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শিশু আইন, ২০১৩');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ফৌজদারি কার্যবিধি, ১৮৯৮', 'https://bdlaws.minlaw.gov.bd/act-75.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ফৌজদারি কার্যবিধি, ১৮৯৮');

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
