-- The sources level 2 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশ ব্যাংকের হটলাইন ১৬২৩৬ (ইউএনবি)', 'https://unb.com.bd/category/Business/display-bb-hotline-number16236in-a-visible-place-for-banking-related-complaints/115030', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশ ব্যাংকের হটলাইন ১৬২৩৬ (ইউএনবি)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'চাইল্ড হেল্পলাইন ১০৯৮ (সমাজসেবা অধিদপ্তর)', 'https://www.dss.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'চাইল্ড হেল্পলাইন ১০৯৮ (সমাজসেবা অধিদপ্তর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '৯৯৯ জরুরি সেবার আনুষ্ঠানিক উদ্বোধন (বিডিনিউজ২৪)', 'https://bdnews24.com/bangladesh/bangladesh-officially-launches-999-emergency-helpline', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '৯৯৯ জরুরি সেবার আনুষ্ঠানিক উদ্বোধন (বিডিনিউজ২৪)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT '৯৯৯-এ সাত কোটির বেশি কল (ঢাকা ট্রিবিউন, জুন ২০২৬)', 'https://www.dhakatribune.com/bangladesh/412748/national-emergency-service-999-receives-over-72.36', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '৯৯৯-এ সাত কোটির বেশি কল (ঢাকা ট্রিবিউন, জুন ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ই-পাসপোর্ট অনলাইন আবেদন (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)', 'https://www.epassport.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ই-পাসপোর্ট অনলাইন আবেদন (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ফায়ার সার্ভিসের নতুন হটলাইন ১০২ (দ্য বিজনেস স্ট্যান্ডার্ড)', 'https://www.tbsnews.net/bangladesh/fire-service-launches-3-digit-hotline-number-102-870521', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ফায়ার সার্ভিসের নতুন হটলাইন ১০২ (দ্য বিজনেস স্ট্যান্ডার্ড)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ফায়ার সার্ভিস ও সিভিল ডিফেন্স অধিদপ্তর', 'https://fireservice.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ফায়ার সার্ভিস ও সিভিল ডিফেন্স অধিদপ্তর');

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
SELECT 'জরুরি ফোন নম্বর: মনে রাখুন, সহায়তা নিন (প্রথম আলো)', 'https://www.prothomalo.com/lifestyle/%E0%A6%9C%E0%A6%B0%E0%A7%81%E0%A6%B0%E0%A6%BF-%E0%A6%AB%E0%A7%8B%E0%A6%A8-%E0%A6%A8%E0%A6%AE%E0%A7%8D%E0%A6%AC%E0%A6%B0-%E0%A6%AE%E0%A6%A8%E0%A7%87-%E0%A6%B0%E0%A6%BE%E0%A6%96%E0%A7%81%E0%A6%A8-%E0%A6%B8%E0%A6%B9%E0%A6%BE%E0%A7%9F%E0%A6%A4%E0%A6%BE-%E0%A6%A8%E0%A6%BF%E0%A6%A8', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'জরুরি ফোন নম্বর: মনে রাখুন, সহায়তা নিন (প্রথম আলো)');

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
SELECT '৩৩৩-এর পাঁচ বছর (ইউএনডিপি বাংলাদেশ)', 'https://www.undp.org/bangladesh/news/5-years-national-helpline-333-creating-pathway-smart-bangladesh', 'report', 2, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = '৩৩৩-এর পাঁচ বছর (ইউএনডিপি বাংলাদেশ)');
