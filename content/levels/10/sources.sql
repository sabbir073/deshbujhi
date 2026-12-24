-- The sources level 10 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় সংগীত', 'https://en.banglapedia.org/index.php/National_Anthem', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় সংগীত');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জনশুমারি ও গৃহগণনা ২০২২ (দ্য ফিন্যান্সিয়াল এক্সপ্রেস)', 'https://thefinancialexpress.com.bd/national/bangladesh-population-16982-million', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জনশুমারি ও গৃহগণনা ২০২২ (দ্য ফিন্যান্সিয়াল এক্সপ্রেস)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় প্রতীক', 'https://en.banglapedia.org/index.php/National_Emblem', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় প্রতীক');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় পতাকা', 'https://en.banglapedia.org/index.php/National_Flag', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় পতাকা');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ইলিশ কীভাবে জাতীয় মাছ হলো (প্রথম আলো)', 'https://en.prothomalo.com/environment/5mkih0ab04', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইলিশ কীভাবে জাতীয় মাছ হলো (প্রথম আলো)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-announces-official-list-public-holidays-2026-4031596', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: কাবাডি', 'https://en.banglapedia.org/index.php/Kabadi', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: কাবাডি');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আমগাছ জাতীয় বৃক্ষ ঘোষণা (বিডিনিউজ২৪)', 'https://bdnews24.com/bangladesh/mango-tree-national-tree', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আমগাছ জাতীয় বৃক্ষ ঘোষণা (বিডিনিউজ২৪)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'চল চল চল, জাতীয় রণসংগীত (উইকিপিডিয়া)', 'https://simple.wikipedia.org/wiki/Notuner_Gaan', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'চল চল চল, জাতীয় রণসংগীত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: শহীদ মিনার', 'https://en.banglapedia.org/index.php/Shaheed_Minar', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: শহীদ মিনার');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: বায়তুল মোকাররম মসজিদ', 'https://en.banglapedia.org/index.php/Baitul_Mukarram_Mosque', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: বায়তুল মোকাররম মসজিদ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নজরুলকে জাতীয় কবি ঘোষণার গেজেট (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-officially-declares-nazrul-national-poet-3790471', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নজরুলকে জাতীয় কবি ঘোষণার গেজেট (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: জাতীয় সংসদ ভবন', 'https://en.banglapedia.org/index.php/Jatiya_Sangsad_Bhaban', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: জাতীয় সংসদ ভবন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় স্মৃতিসৌধ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/National_Martyrs%27_Memorial', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় স্মৃতিসৌধ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের জাতীয় প্রতীকসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/National_symbols_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের জাতীয় প্রতীকসমূহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ ব্যাংকের হটলাইন ১৬২৩৬ (ইউএনবি)', 'https://unb.com.bd/category/Business/display-bb-hotline-number16236in-a-visible-place-for-banking-related-complaints/115030', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ ব্যাংকের হটলাইন ১৬২৩৬ (ইউএনবি)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '৯৯৯ জরুরি সেবার আনুষ্ঠানিক উদ্বোধন (বিডিনিউজ২৪)', 'https://bdnews24.com/bangladesh/bangladesh-officially-launches-999-emergency-helpline', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '৯৯৯ জরুরি সেবার আনুষ্ঠানিক উদ্বোধন (বিডিনিউজ২৪)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '৯৯৯-এ সাত কোটির বেশি কল (ঢাকা ট্রিবিউন, জুন ২০২৬)', 'https://www.dhakatribune.com/bangladesh/412748/national-emergency-service-999-receives-over-72.36', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '৯৯৯-এ সাত কোটির বেশি কল (ঢাকা ট্রিবিউন, জুন ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ফায়ার সার্ভিসের নতুন হটলাইন ১০২ (দ্য বিজনেস স্ট্যান্ডার্ড)', 'https://www.tbsnews.net/bangladesh/fire-service-launches-3-digit-hotline-number-102-870521', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ফায়ার সার্ভিসের নতুন হটলাইন ১০২ (দ্য বিজনেস স্ট্যান্ডার্ড)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গ্যাসের গন্ধ পেলে করণীয়: রাজউকের বিজ্ঞপ্তি (দেশ রূপান্তর)', 'https://www.deshrupantor.com/494493', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গ্যাসের গন্ধ পেলে করণীয়: রাজউকের বিজ্ঞপ্তি (দেশ রূপান্তর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাতীয় হেল্পলাইন ৩৩৩ (এটুআই)', 'https://a2i.gov.bd/pages/static-pages/6922df18933eb65569e1fced', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাতীয় হেল্পলাইন ৩৩৩ (এটুআই)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'দুর্যোগের আগাম বার্তা: আইভিআর ১০৯০ (দুর্যোগ ব্যবস্থাপনা অধিদপ্তর)', 'https://ddm.portal.gov.bd/site/page/5de3f14d-66fe-447e-b61a-67300e680fd7/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'দুর্যোগের আগাম বার্তা: আইভিআর ১০৯০ (দুর্যোগ ব্যবস্থাপনা অধিদপ্তর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সরকারি হটলাইনের তালিকা (যুগান্তর, নভেম্বর ২০২৬)', 'https://www.jugantor.com/tp-firstpage/1181183', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সরকারি হটলাইনের তালিকা (যুগান্তর, নভেম্বর ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভূমি সেবা হটলাইন ১৬১২২ চালু (বাংলা ট্রিবিউন)', 'https://www.banglatribune.com/national/554301/', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভূমি সেবা হটলাইন ১৬১২২ চালু (বাংলা ট্রিবিউন)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ভূমিকম্পে করণীয় (বিডিনিউজ২৪, নভেম্বর ২০২৫)', 'https://bangla.bdnews24.com/bangladesh/b5a2db1b8d4f', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভূমিকম্পে করণীয় (বিডিনিউজ২৪, নভেম্বর ২০২৫)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'সমুদ্রবন্দরের ১ থেকে ১১ নম্বর সংকেত (দ্য বিজনেস স্ট্যান্ডার্ড)', 'https://www.tbsnews.net/bangladesh/environment/what-signals-1-11-mean-maritime-ports-during-storms-860361', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'সমুদ্রবন্দরের ১ থেকে ১১ নম্বর সংকেত (দ্য বিজনেস স্ট্যান্ডার্ড)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'রাসেলস ভাইপার নিয়ে সরকারি নির্দেশনা (দ্য ডেইলি স্টার বাংলা)', 'https://bangla.thedailystar.net/environment/news-591891', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'রাসেলস ভাইপার নিয়ে সরকারি নির্দেশনা (দ্য ডেইলি স্টার বাংলা)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ-ভারত সীমান্ত (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh%E2%80%93India_border', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ-ভারত সীমান্ত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: বুড়িগঙ্গা নদী', 'https://en.banglapedia.org/index.php/Buriganga_River', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: বুড়িগঙ্গা নদী');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'কক্সবাজার সমুদ্রসৈকত (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Cox%27s_Bazar_Beach', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'কক্সবাজার সমুদ্রসৈকত (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের জেলাসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Districts_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের জেলাসমূহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের বিভাগসমূহ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Divisions_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের বিভাগসমূহ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'যমুনা সেতু (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jamuna_Bridge', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'যমুনা সেতু (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: কাপ্তাই হ্রদ', 'https://en.banglapedia.org/index.php/Kaptai_Lake', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: কাপ্তাই হ্রদ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: কর্ণফুলী নদী', 'https://en.banglapedia.org/index.php/Karnafuli_River', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: কর্ণফুলী নদী');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পদ্মা সেতু (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Padma_Bridge', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পদ্মা সেতু (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের নদীর তালিকা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/List_of_rivers_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের নদীর তালিকা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: সেন্ট মার্টিন দ্বীপ', 'https://en.banglapedia.org/index.php/St_Martin%27s_Island', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: সেন্ট মার্টিন দ্বীপ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: সুন্দরবন', 'https://en.banglapedia.org/index.php/Sundarbans,_The', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: সুন্দরবন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'টাঙ্গুয়ার হাওর (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Tanguar_Haor', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'টাঙ্গুয়ার হাওর (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: বাংলা একাডেমি', 'https://en.banglapedia.org/index.php/Bangla_Academy', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: বাংলা একাডেমি');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পহেলা বৈশাখ (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Pohela_Boishakh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পহেলা বৈশাখ (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: আন্তর্জাতিক মাতৃভাষা দিবস', 'https://en.banglapedia.org/index.php/International_Mother_Language_Day', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: আন্তর্জাতিক মাতৃভাষা দিবস');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাপিডিয়া: ভাষা আন্দোলন', 'https://en.banglapedia.org/index.php/Language_Movement', 'book', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাপিডিয়া: ভাষা আন্দোলন');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলা ভাষা আন্দোলন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengali_language_movement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলা ভাষা আন্দোলন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'একুশে পদক (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Ekushey_Padak', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'একুশে পদক (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'পহেলা বৈশাখের শোভাযাত্রা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Mangal_Shobhajatra', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পহেলা বৈশাখের শোভাযাত্রা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'আমার ভাইয়ের রক্তে রাঙানো (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Amar_Bhaier_Rokte_Rangano', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'আমার ভাইয়ের রক্তে রাঙানো (উইকিপিডিয়া)');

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
SELECT 'শহীদ বুদ্ধিজীবী দিবস (প্রথম আলো)', 'https://en.prothomalo.com/bangladesh/Martyred-Intellectuals-Day-observed', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'শহীদ বুদ্ধিজীবী দিবস (প্রথম আলো)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জাহানারা ইমাম (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jahanara_Imam', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জাহানারা ইমাম (উইকিপিডিয়া)');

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
SELECT 'পাকিস্তানের আত্মসমর্পণের দলিল (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Pakistani_Instrument_of_Surrender', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পাকিস্তানের আত্মসমর্পণের দলিল (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'মুক্তিযুদ্ধের সময়রেখা (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Timeline_of_the_Bangladesh_Liberation_War', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'মুক্তিযুদ্ধের সময়রেখা (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'তারামন বিবি (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Taramon_Bibi', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'তারামন বিবি (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জন্ম ও মৃত্যু নিবন্ধন আইন, ২০০৪', 'https://bdlaws.minlaw.gov.bd/act-921.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জন্ম ও মৃত্যু নিবন্ধন আইন, ২০০৪');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাল্যবিবাহ নিরোধ আইন, ২০১৭', 'https://mowca.portal.gov.bd/sites/default/files/files/mowca.portal.gov.bd/law/fdb57e33_02dd_43fa_a9ce_ea6ca269a1d5/Child%20Marriage%20Restraint%20ACT,%202017.pdf', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাল্যবিবাহ নিরোধ আইন, ২০১৭');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ডিজিটাল জন্ম নিবন্ধন (দ্য ডেইলি স্টার, ২০২২)', 'https://www.thedailystar.net/news/bangladesh/news/digital-birth-registration-new-system-brings-new-hassles-2946381', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ডিজিটাল জন্ম নিবন্ধন (দ্য ডেইলি স্টার, ২০২২)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জন্ম নিবন্ধন যাচাই (রেজিস্ট্রার জেনারেলের কার্যালয়)', 'https://everify.bdris.gov.bd/', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জন্ম নিবন্ধন যাচাই (রেজিস্ট্রার জেনারেলের কার্যালয়)');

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
SELECT 'স্মার্ট এনআইডি সংশোধনের নিয়ম ও ফি (ইউএনবি, ২০২২)', 'https://unb.com.bd/category/lifestyle/bangladesh-smart-national-id-card-correction-process-payments-and-necessary-documents/85744', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'স্মার্ট এনআইডি সংশোধনের নিয়ম ও ফি (ইউএনবি, ২০২২)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান', 'https://bdlaws.minlaw.gov.bd/act-957.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশের সংবিধান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Constitution_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশের সংবিধান (উইকিপিডিয়া)');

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

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জুলাই জাতীয় সনদ স্বাক্ষর (প্রথম আলো, অক্টোবর ২০২৫)', 'https://en.prothomalo.com/bangladesh/politics/yh98pwezmr', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জুলাই জাতীয় সনদ স্বাক্ষর (প্রথম আলো, অক্টোবর ২০২৫)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)', 'https://www.thedailystar.net/news/bangladesh/news/govt-announces-official-list-public-holidays-2026-4031596', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সরকারি ছুটির তালিকা (দ্য ডেইলি স্টার)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'জুলাই গণঅভ্যুত্থান (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/July_Revolution_(Bangladesh)', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জুলাই গণঅভ্যুত্থান (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৪ সালের কোটা সংস্কার আন্দোলন (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/2024_Bangladesh_quota_reform_movement', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৪ সালের কোটা সংস্কার আন্দোলন (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '২০২৬ সালের সাংবিধানিক গণভোট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/2026_Bangladeshi_constitutional_referendum', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '২০২৬ সালের সাংবিধানিক গণভোট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ইউনূস অন্তর্বর্তী সরকার (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Yunus_ministry', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইউনূস অন্তর্বর্তী সরকার (উইকিপিডিয়া)');
