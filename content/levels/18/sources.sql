-- The sources level 18 cites. Run once on a server before importing questions.csv;
-- a source that already exists under the same title is left alone.

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'বাংলা একাডেমি', 'https://banglaacademy.gov.bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'বাংলা একাডেমি');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Bangladeshi art (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladeshi_art', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Bangladeshi art (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Bengali literature (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bengali_literature', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Bengali literature (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Bangladesh national cricket team (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Bangladesh_national_cricket_team', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Bangladesh national cricket team (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Cinema of Bangladesh (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Cinema_of_Bangladesh', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Cinema of Bangladesh (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Jasimuddin (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jasimuddin', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Jasimuddin (উইকিপিডিয়া)');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Jibanananda Das (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Jibanananda_Das', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Jibanananda Das (উইকিপিডিয়া)');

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
SELECT 'Ekushey Padak (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Ekushey_Padak', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Ekushey Padak (উইকিপিডিয়া)');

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
SELECT 'ইউনেস্কো বিশ্ব ঐতিহ্য: বাংলাদেশ', 'https://whc.unesco.org/en/statesparties/bd', 'website', 1, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'ইউনেস্কো বিশ্ব ঐতিহ্য: বাংলাদেশ');

INSERT INTO sources (title_bn, url, kind, tier, last_checked_on)
SELECT 'Zainul Abedin (উইকিপিডিয়া)', 'https://en.wikipedia.org/wiki/Zainul_Abedin', 'other', 3, DATE '2026-12-24'
WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = 'Zainul Abedin (উইকিপিডিয়া)');
