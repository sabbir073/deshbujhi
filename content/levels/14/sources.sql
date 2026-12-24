-- The sources level 14 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'করমুক্ত আয়সীমা ৩ লাখ ৭৫ হাজার টাকা (প্রথম আলো, জুন ২০২৬)', 'https://en.prothomalo.com/business/local/0sug1clq5v', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'করমুক্ত আয়সীমা ৩ লাখ ৭৫ হাজার টাকা (প্রথম আলো, জুন ২০২৬)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'নামজারির ফি শুধু অনলাইনে (দ্য বিজনেস স্ট্যান্ডার্ড, অক্টোবর ২০২২)', 'https://www.tbsnews.net/bangladesh/tk1100-fees-land-mutation-must-be-paid-online-ministry-507090', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'নামজারির ফি শুধু অনলাইনে (দ্য বিজনেস স্ট্যান্ডার্ড, অক্টোবর ২০২২)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ই-পাসপোর্ট যুগে বাংলাদেশ (দ্য বিজনেস স্ট্যান্ডার্ড, জানুয়ারি ২০২০)', 'https://www.tbsnews.net/node/38279', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ই-পাসপোর্ট যুগে বাংলাদেশ (দ্য বিজনেস স্ট্যান্ডার্ড, জানুয়ারি ২০২০)');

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
SELECT 'ভূমি উন্নয়ন কর আইন, ২০২৩', 'https://bdlaws.minlaw.gov.bd/act-1449.html', 'act', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ভূমি উন্নয়ন কর আইন, ২০২৩');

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
SELECT 'পয়লা বৈশাখ থেকে অনলাইনে ভূমি উন্নয়ন কর (প্রথম আলো)', 'https://www.prothomalo.com/technology/wubseu7vow', 'news', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'পয়লা বৈশাখ থেকে অনলাইনে ভূমি উন্নয়ন কর (প্রথম আলো)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলাদেশি পাসপোর্ট (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladeshi_passport', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলাদেশি পাসপোর্ট (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'ই-পাসপোর্ট ফি (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)', 'https://www.epassport.gov.bd/instructions/passport-fees', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ই-পাসপোর্ট ফি (ইমিগ্রেশন ও পাসপোর্ট অধিদপ্তর)');
