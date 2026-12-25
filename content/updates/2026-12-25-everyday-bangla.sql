-- 330 questions reworded into everyday Bangla. Facts and answers are unchanged.
-- Each question is found by its level number and old text. Safe to run twice:
-- a question already reworded no longer matches its old text.

BEGIN;

-- level 1: স্বাধীনতার আগে উত্তোলিত পতাকার লাল বৃত্তের মাঝে কী ছিল, যা পরে বাদ দেওয়া হয়?
UPDATE questions SET explanation_bn = 'বাংলাপিডিয়া অনুযায়ী মুজিবনগর সরকার যে নকশা বেছে নেয়, তার মাঝে বাংলাদেশের মানচিত্র ছিল; পরে মানচিত্রটি বাদ দেওয়া হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('স্বাধীনতার আগে উত্তোলিত পতাকার লাল বৃত্তের মাঝে কী ছিল, যা পরে বাদ দেওয়া হয়?'), '\s+', ' ', 'g'));

-- level 1: বাংলাপিডিয়া অনুযায়ী ১৯৭১ সালের ২ মার্চ ছাত্রনেতারা কোথায় পতাকা ওড়ান, যার নকশা মুজিবনগর সরকার গ্রহণ করে?
UPDATE questions SET explanation_bn = 'মুজিবনগর সরকার ২ মার্চ ১৯৭১ ঢাকা বিশ্ববিদ্যালয়ে ছাত্রনেতাদের উত্তোলিত পতাকার নকশা বেছে নেয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাংলাপিডিয়া অনুযায়ী ১৯৭১ সালের ২ মার্চ ছাত্রনেতারা কোথায় পতাকা উত্তোলন করেন, যার নকশা মুজিবনগর সরকার গ্রহণ করে?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'বাংলাপিডিয়া অনুযায়ী ১৯৭১ সালের ২ মার্চ ছাত্রনেতারা কোথায় পতাকা ওড়ান, যার নকশা মুজিবনগর সরকার গ্রহণ করে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাংলাপিডিয়া অনুযায়ী ১৯৭১ সালের ২ মার্চ ছাত্রনেতারা কোথায় পতাকা উত্তোলন করেন, যার নকশা মুজিবনগর সরকার গ্রহণ করে?'), '\s+', ' ', 'g'));

-- level 1: বিজয় দিবসে সরকারি ও বেসরকারি ভবনে জাতীয় পতাকা ওড়ানো হয়।
UPDATE questions SET prompt_bn = 'বিজয় দিবসে সরকারি ও বেসরকারি ভবনে জাতীয় পতাকা ওড়ানো হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বিজয় দিবসে সরকারি ও বেসরকারি ভবনে জাতীয় পতাকা উত্তোলন করা হয়।'), '\s+', ' ', 'g'));

-- level 1: জাতীয় সংগীত "আমার সোনার বাংলা" কে লিখেছেন?
UPDATE questions SET prompt_bn = 'জাতীয় সংগীত "আমার সোনার বাংলা" কে লিখেছেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় সংগীত "আমার সোনার বাংলা"-র রচয়িতা কে?'), '\s+', ' ', 'g'));

-- level 1: মুক্তিযুদ্ধের পুরো সময় কোন বেতার কেন্দ্র "আমার সোনার বাংলা" প্রচার করে?
UPDATE questions SET explanation_bn = 'বাংলাপিডিয়া অনুযায়ী প্রবাসী সরকার গানটি বেছে নেয় এবং স্বাধীন বাংলা বেতার কেন্দ্র যুদ্ধজুড়ে এটি প্রচার করে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মুক্তিযুদ্ধের পুরো সময় কোন বেতার কেন্দ্র "আমার সোনার বাংলা" প্রচার করে?'), '\s+', ' ', 'g'));

-- level 1: জাতীয় রণসংগীত "চল চল চল" কে লিখেছেন?
UPDATE questions SET prompt_bn = 'জাতীয় রণসংগীত "চল চল চল" কে লিখেছেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় রণসংগীত "চল চল চল"-এর রচয়িতা কে?'), '\s+', ' ', 'g'));

-- level 1: কোন সালে "চল চল চল"-কে জাতীয় রণসংগীত হিসেবে বেছে নেওয়া হয়?
UPDATE questions SET explanation_bn = '১৩ জানুয়ারি ১৯৭২ স্বাধীনতার পর মন্ত্রিসভার প্রথম বৈঠকে গানটিকে জাতীয় রণসংগীত হিসেবে বেছে নেওয়া হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোন সালে "চল চল চল"-কে জাতীয় রণসংগীত হিসেবে গ্রহণ করা হয়?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'কোন সালে "চল চল চল"-কে জাতীয় রণসংগীত হিসেবে বেছে নেওয়া হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোন সালে "চল চল চল"-কে জাতীয় রণসংগীত হিসেবে গ্রহণ করা হয়?'), '\s+', ' ', 'g'));

-- level 1: জাতীয় প্রতীকগুলো মেলান।
UPDATE questions SET prompt_bn = 'জাতীয় প্রতীকগুলো মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় প্রতীকগুলো মেলাও।'), '\s+', ' ', 'g'));

-- level 1: কোনটি কোন জাতীয় প্রতীক, মেলান।
UPDATE questions SET prompt_bn = 'কোনটি কোন জাতীয় প্রতীক, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোনটি কোন জাতীয় প্রতীক, মেলাও।'), '\s+', ' ', 'g'));

-- level 1: জাতীয় স্মৃতিসৌধ কোন এলাকায়?
UPDATE questions SET prompt_bn = 'জাতীয় স্মৃতিসৌধ কোন এলাকায়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় স্মৃতিসৌধ কোথায় অবস্থিত?'), '\s+', ' ', 'g'));

-- level 1: জাতীয় স্মৃতিসৌধ মুক্তিযুদ্ধের শহীদদের স্মরণে তৈরি।
UPDATE questions SET explanation_bn = 'সাভারের জাতীয় স্মৃতিসৌধ মুক্তিযুদ্ধে শহীদদের স্মরণে তৈরি।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় স্মৃতিসৌধ মুক্তিযুদ্ধের শহীদদের স্মরণে নির্মিত।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জাতীয় স্মৃতিসৌধ মুক্তিযুদ্ধের শহীদদের স্মরণে তৈরি।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় স্মৃতিসৌধ মুক্তিযুদ্ধের শহীদদের স্মরণে নির্মিত।'), '\s+', ' ', 'g'));

-- level 1: কেন্দ্রীয় শহীদ মিনার কাদের স্মরণে তৈরি?
UPDATE questions SET explanation_bn = 'বাংলাপিডিয়া অনুযায়ী শহীদ মিনার মাতৃভাষার জন্য শহীদ ১৯৫২ সালের ভাষাশহীদদের স্মরণে তৈরি।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কেন্দ্রীয় শহীদ মিনার কাদের স্মরণে নির্মিত?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'কেন্দ্রীয় শহীদ মিনার কাদের স্মরণে তৈরি?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কেন্দ্রীয় শহীদ মিনার কাদের স্মরণে নির্মিত?'), '\s+', ' ', 'g'));

-- level 1: কেন্দ্রীয় শহীদ মিনার ঢাকায়।
UPDATE questions SET prompt_bn = 'কেন্দ্রীয় শহীদ মিনার ঢাকায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কেন্দ্রীয় শহীদ মিনার ঢাকায় অবস্থিত।'), '\s+', ' ', 'g'));

-- level 1: কোন স্থাপনার স্থপতি কে, মেলান।
UPDATE questions SET prompt_bn = 'কোন স্থাপনার স্থপতি কে, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোন স্থাপনার স্থপতি কে, মেলাও।'), '\s+', ' ', 'g'));

-- level 1: কোন স্থাপনা কোথায়, মেলান।
UPDATE questions SET prompt_bn = 'কোন স্থাপনা কোথায়, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোন স্থাপনা কোথায়, মেলাও।'), '\s+', ' ', 'g'));

-- level 1: বছরের শুরু থেকে তারিখ অনুযায়ী দিবসগুলো সাজান।
UPDATE questions SET prompt_bn = 'বছরের শুরু থেকে তারিখ অনুযায়ী দিবসগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বছরের শুরু থেকে তারিখ অনুযায়ী দিবসগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 1: ১৯৭১ সালের ঘটনার দিনগুলো তারিখ অনুযায়ী সাজান (যে দিনগুলো এখন পালিত হয়)।
UPDATE questions SET prompt_bn = '১৯৭১ সালের ঘটনার দিনগুলো তারিখ অনুযায়ী সাজান (যে দিনগুলো এখন পালিত হয়)।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৯৭১ সালের ঘটনার দিনগুলো তারিখ অনুযায়ী সাজাও (যে দিনগুলো এখন পালিত হয়)।'), '\s+', ' ', 'g'));

-- level 1: দিবস ও তারিখ মেলান।
UPDATE questions SET prompt_bn = 'দিবস ও তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('দিবস ও তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 1: কোনটি বাংলাদেশের বিভাগ নয়?
UPDATE questions SET explanation_bn = 'এখন ৮টি বিভাগ: ঢাকা, চট্টগ্রাম, রাজশাহী, খুলনা, বরিশাল, সিলেট, রংপুর ও ময়মনসিংহ। কুমিল্লা বিভাগ শুধু প্রস্তাবিত, এখনো গঠিত হয়নি।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোনটি বাংলাদেশের বিভাগ নয়?'), '\s+', ' ', 'g'));

-- level 1: বাংলাদেশের দক্ষিণে আছে ____।
UPDATE questions SET prompt_bn = 'বাংলাদেশের দক্ষিণে আছে ____।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাংলাদেশের দক্ষিণে ____ অবস্থিত।'), '\s+', ' ', 'g'));

-- level 1: জাতীয় সংগীত লিখেছেন রবীন্দ্রনাথ ঠাকুর।
UPDATE questions SET prompt_bn = 'জাতীয় সংগীত লিখেছেন রবীন্দ্রনাথ ঠাকুর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় সংগীতের রচয়িতা রবীন্দ্রনাথ ঠাকুর।'), '\s+', ' ', 'g'));

-- level 1: গান আর কে লিখেছেন, মেলান।
UPDATE questions SET prompt_bn = 'গান আর কে লিখেছেন, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('গান ও রচয়িতা মেলাও।'), '\s+', ' ', 'g'));

-- level 1: রবীন্দ্রনাথ ঠাকুর বাংলাদেশের জাতীয় কবি।
UPDATE questions SET explanation_bn = 'বাংলাদেশের জাতীয় কবি কাজী নজরুল ইসলাম। রবীন্দ্রনাথ জাতীয় সংগীত লিখেছেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রবীন্দ্রনাথ ঠাকুর বাংলাদেশের জাতীয় কবি।'), '\s+', ' ', 'g'));

-- level 1: জাতীয় সংসদ ভবন ঢাকায়।
UPDATE questions SET prompt_bn = 'জাতীয় সংসদ ভবন ঢাকায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় সংসদ ভবন ঢাকায় অবস্থিত।'), '\s+', ' ', 'g'));

-- level 1: সাভারের জাতীয় স্মৃতিসৌধ কাদের স্মরণে?
UPDATE questions SET explanation_bn = 'সাভারের জাতীয় স্মৃতিসৌধ মুক্তিযুদ্ধের শহীদদের স্মরণে তৈরি।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সাভারের জাতীয় স্মৃতিসৌধ কাদের স্মরণে?'), '\s+', ' ', 'g'));

-- level 1: শহীদ মিনার মুক্তিযুদ্ধের শহীদদের স্মরণে তৈরি।
UPDATE questions SET prompt_bn = 'শহীদ মিনার মুক্তিযুদ্ধের শহীদদের স্মরণে তৈরি।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শহীদ মিনার মুক্তিযুদ্ধের শহীদদের স্মরণে নির্মিত।'), '\s+', ' ', 'g'));

-- level 1: এই দিবসগুলোর তারিখ মেলান।
UPDATE questions SET prompt_bn = 'এই দিবসগুলোর তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 1 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই দিবসগুলোর তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 2: ৯৯৯-এর কল সেন্টার কোন শহরে?
UPDATE questions SET prompt_bn = '৯৯৯-এর কল সেন্টার কোন শহরে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 2 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('৯৯৯-এর কল সেন্টার কোন শহরে অবস্থিত?'), '\s+', ' ', 'g'));

-- level 2: সমুদ্রবন্দরের সংকেতগুলো কম বিপদ থেকে বেশি বিপদ অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'সমুদ্রবন্দরের সংকেতগুলো কম বিপদ থেকে বেশি বিপদ অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 2 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সমুদ্রবন্দরের সংকেতগুলো কম বিপদ থেকে বেশি বিপদ অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 2: সংকেত নম্বর আর তার নাম মেলান।
UPDATE questions SET prompt_bn = 'সংকেত নম্বর আর তার নাম মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 2 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংকেত নম্বর আর তার নাম মেলাও।'), '\s+', ' ', 'g'));

-- level 3: ফরিদপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ফরিদপুর জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ফরিদপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: টাঙ্গাইল জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'টাঙ্গাইল জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('টাঙ্গাইল জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: গাজীপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'গাজীপুর জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('গাজীপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নারায়ণগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নারায়ণগঞ্জ জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নারায়ণগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: কিশোরগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'কিশোরগঞ্জ জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কিশোরগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নরসিংদী জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নরসিংদী জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নরসিংদী জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: মুন্সিগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'মুন্সিগঞ্জ জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মুন্সিগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: মানিকগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'মানিকগঞ্জ জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মানিকগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: গোপালগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'গোপালগঞ্জ জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('গোপালগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: শরীয়তপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'শরীয়তপুর জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শরীয়তপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: মাদারীপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'মাদারীপুর জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মাদারীপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: রাজবাড়ী জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'রাজবাড়ী জেলা ঢাকা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাজবাড়ী জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: কুমিল্লা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'কুমিল্লা জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কুমিল্লা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নোয়াখালী জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নোয়াখালী জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নোয়াখালী জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: রাঙামাটি জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'রাঙামাটি জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাঙামাটি জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: বান্দরবান জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'বান্দরবান জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বান্দরবান জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: খাগড়াছড়ি জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'খাগড়াছড়ি জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('খাগড়াছড়ি জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: ব্রাহ্মণবাড়িয়া জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ব্রাহ্মণবাড়িয়া জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ব্রাহ্মণবাড়িয়া জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: কক্সবাজার জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'কক্সবাজার জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কক্সবাজার জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: চাঁদপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'চাঁদপুর জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('চাঁদপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: লক্ষ্মীপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'লক্ষ্মীপুর জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('লক্ষ্মীপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: ফেনী জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ফেনী জেলা চট্টগ্রাম বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ফেনী জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: বগুড়া জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'বগুড়া জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বগুড়া জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: পাবনা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'পাবনা জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পাবনা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: জয়পুরহাট জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'জয়পুরহাট জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জয়পুরহাট জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: সিরাজগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'সিরাজগঞ্জ জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সিরাজগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নওগাঁ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নওগাঁ জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নওগাঁ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নাটোর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নাটোর জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নাটোর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: চাঁপাইনবাবগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'চাঁপাইনবাবগঞ্জ জেলা রাজশাহী বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('চাঁপাইনবাবগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: যশোর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'যশোর জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('যশোর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: কুষ্টিয়া জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'কুষ্টিয়া জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কুষ্টিয়া জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: সাতক্ষীরা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'সাতক্ষীরা জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সাতক্ষীরা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: ঝিনাইদহ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ঝিনাইদহ জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঝিনাইদহ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: বাগেরহাট জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'বাগেরহাট জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাগেরহাট জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: চুয়াডাঙ্গা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'চুয়াডাঙ্গা জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('চুয়াডাঙ্গা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: মাগুরা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'মাগুরা জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মাগুরা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নড়াইল জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নড়াইল জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নড়াইল জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: মেহেরপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'মেহেরপুর জেলা খুলনা বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মেহেরপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: পটুয়াখালী জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'পটুয়াখালী জেলা বরিশাল বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পটুয়াখালী জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: ভোলা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ভোলা জেলা বরিশাল বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ভোলা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: পিরোজপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'পিরোজপুর জেলা বরিশাল বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পিরোজপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: বরগুনা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'বরগুনা জেলা বরিশাল বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বরগুনা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: ঝালকাঠি জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ঝালকাঠি জেলা বরিশাল বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঝালকাঠি জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: সুনামগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'সুনামগঞ্জ জেলা সিলেট বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সুনামগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: হবিগঞ্জ জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'হবিগঞ্জ জেলা সিলেট বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('হবিগঞ্জ জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: মৌলভীবাজার জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'মৌলভীবাজার জেলা সিলেট বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মৌলভীবাজার জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নীলফামারী জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নীলফামারী জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নীলফামারী জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: দিনাজপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'দিনাজপুর জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('দিনাজপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: ঠাকুরগাঁও জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'ঠাকুরগাঁও জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঠাকুরগাঁও জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: গাইবান্ধা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'গাইবান্ধা জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('গাইবান্ধা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: কুড়িগ্রাম জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'কুড়িগ্রাম জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কুড়িগ্রাম জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: লালমনিরহাট জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'লালমনিরহাট জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('লালমনিরহাট জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: পঞ্চগড় জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'পঞ্চগড় জেলা রংপুর বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পঞ্চগড় জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: জামালপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'জামালপুর জেলা ময়মনসিংহ বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জামালপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নেত্রকোনা জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'নেত্রকোনা জেলা ময়মনসিংহ বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নেত্রকোনা জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: শেরপুর জেলা কোন বিভাগে?
UPDATE questions SET explanation_bn = 'শেরপুর জেলা ময়মনসিংহ বিভাগে পড়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শেরপুর জেলা কোন বিভাগে?'), '\s+', ' ', 'g'));

-- level 3: নতুন বিভাগগুলোকে গঠনের ক্রম অনুযায়ী সাজান (আগেরটি প্রথমে)।
UPDATE questions SET prompt_bn = 'নতুন বিভাগগুলোকে গঠনের ক্রম অনুযায়ী সাজান (আগেরটি প্রথমে)।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নতুন বিভাগগুলোকে গঠনের ক্রম অনুযায়ী সাজাও (আগেরটি প্রথমে)।'), '\s+', ' ', 'g'));

-- level 3: কোন বিভাগ কোন বিভাগ থেকে আলাদা হয়েছে, মেলান।
UPDATE questions SET prompt_bn = 'কোন বিভাগ কোন বিভাগ থেকে আলাদা হয়েছে, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোন বিভাগ কোন বিভাগ থেকে আলাদা হয়েছে, মেলাও।'), '\s+', ' ', 'g'));

-- level 3: জেলা আর তার বিভাগ মেলান।
UPDATE questions SET prompt_bn = 'জেলা আর তার বিভাগ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জেলা আর তার বিভাগ মেলাও।'), '\s+', ' ', 'g'));

-- level 3: এই জেলাগুলো কোন বিভাগে, মেলান।
UPDATE questions SET prompt_bn = 'এই জেলাগুলো কোন বিভাগে, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই জেলাগুলো কোন বিভাগে, মেলাও।'), '\s+', ' ', 'g'));

-- level 3: শহর আর তার পাশের নদী মেলান।
UPDATE questions SET prompt_bn = 'শহর আর তার পাশের নদী মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 3 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শহর আর তার পাশের নদী মেলাও।'), '\s+', ' ', 'g'));

-- level 4: ভাষা শহীদদের একজনের নাম বেছে নিন।
UPDATE questions SET prompt_bn = 'ভাষা শহীদদের একজনের নাম বেছে নিন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ভাষা শহীদদের একজনের নাম বেছে নাও।'), '\s+', ' ', 'g'));

-- level 4: ভাষা শহীদ আর তাঁর পরিচয় মেলান।
UPDATE questions SET prompt_bn = 'ভাষা শহীদ আর তাঁর পরিচয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ভাষা শহীদ আর তাঁর পরিচয় মেলাও।'), '\s+', ' ', 'g'));

-- level 4: ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 4: মাস আর সেই মাসের জাতীয় দিবস মেলান।
UPDATE questions SET prompt_bn = 'মাস আর সেই মাসের জাতীয় দিবস মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মাস আর সেই মাসের জাতীয় দিবস মেলাও।'), '\s+', ' ', 'g'));

-- level 4: এই দিবসগুলো বছরের শুরু থেকে সাজান।
UPDATE questions SET prompt_bn = 'এই দিবসগুলো বছরের শুরু থেকে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই দিবসগুলো বছরের শুরু থেকে সাজাও।'), '\s+', ' ', 'g'));

-- level 4: ড. মুহম্মদ শহীদুল্লাহর নেতৃত্বে একটি কমিটি ১৯৬৬ সালে বাংলা বর্ষপঞ্জি সংস্কার করে।
UPDATE questions SET explanation_bn = 'শহীদুল্লাহ কমিটি ১৯৬৬ সালে বর্ষপঞ্জি সংস্কার করে; বাংলাদেশ সরকারিভাবে তা চালু করে ১৯৮৭ সালে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ড. মুহম্মদ শহীদুল্লাহর নেতৃত্বে একটি কমিটি ১৯৬৬ সালে বাংলা বর্ষপঞ্জি সংস্কার করে।'), '\s+', ' ', 'g'));

-- level 4: বাংলা একাডেমি ঢাকায়।
UPDATE questions SET prompt_bn = 'বাংলা একাডেমি ঢাকায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাংলা একাডেমি ঢাকায় অবস্থিত।'), '\s+', ' ', 'g'));

-- level 4: বাংলা মাসগুলো বছরের শুরু থেকে সাজান।
UPDATE questions SET prompt_bn = 'বাংলা মাসগুলো বছরের শুরু থেকে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 4 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাংলা মাসগুলো বছরের শুরু থেকে সাজাও।'), '\s+', ' ', 'g'));

-- level 5: মার্চ ১৯৭১-এর ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'মার্চ ১৯৭১-এর ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মার্চ ১৯৭১-এর ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 5: মুজিবনগর সরকারের পদ আর ব্যক্তি মেলান।
UPDATE questions SET prompt_bn = 'মুজিবনগর সরকারের পদ আর ব্যক্তি মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মুজিবনগর সরকারের পদ আর ব্যক্তি মেলাও।'), '\s+', ' ', 'g'));

-- level 5: বীরত্বের খেতাবগুলো উঁচু থেকে নিচু অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'বীরত্বের খেতাবগুলো উঁচু থেকে নিচু অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বীরত্বের খেতাবগুলো উঁচু থেকে নিচু অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 5: বীরশ্রেষ্ঠ আর তাঁর পদবি মেলান।
UPDATE questions SET prompt_bn = 'বীরশ্রেষ্ঠ আর তাঁর পদবি মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বীরশ্রেষ্ঠ আর তাঁর পদবি মেলাও।'), '\s+', ' ', 'g'));

-- level 5: ডিসেম্বর ১৯৭১-এর ঘটনাগুলো সাজান।
UPDATE questions SET prompt_bn = 'ডিসেম্বর ১৯৭১-এর ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ডিসেম্বর ১৯৭১-এর ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 5: মুক্তিযুদ্ধের ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'মুক্তিযুদ্ধের ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মুক্তিযুদ্ধের ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 5: ঘটনাগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'ঘটনাগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঘটনাগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 5: তারিখ আর দিবস মেলান।
UPDATE questions SET prompt_bn = 'তারিখ আর দিবস মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('তারিখ আর দিবস মেলাও।'), '\s+', ' ', 'g'));

-- level 5: অভিযান বা দল আর কারা মেলান।
UPDATE questions SET prompt_bn = 'অভিযান বা দল আর কারা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অভিযান বা দল আর কারা মেলাও।'), '\s+', ' ', 'g'));

-- level 5: বীরশ্রেষ্ঠ কে, বেছে নিন।
UPDATE questions SET prompt_bn = 'বীরশ্রেষ্ঠ কে, বেছে নিন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বীরশ্রেষ্ঠ কে, বেছে নাও।'), '\s+', ' ', 'g'));

-- level 5: মুক্তিযুদ্ধ জাদুঘর চট্টগ্রামে।
UPDATE questions SET prompt_bn = 'মুক্তিযুদ্ধ জাদুঘর চট্টগ্রামে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 5 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মুক্তিযুদ্ধ জাদুঘর চট্টগ্রামে অবস্থিত।'), '\s+', ' ', 'g'));

-- level 6: জন্ম নিবন্ধনের সময় অনুযায়ী দেশের ফি কম থেকে বেশি সাজান।
UPDATE questions SET prompt_bn = 'জন্ম নিবন্ধনের সময় অনুযায়ী দেশের ফি কম থেকে বেশি সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জন্ম নিবন্ধনের সময় অনুযায়ী দেশের ফি কম থেকে বেশি সাজাও।'), '\s+', ' ', 'g'));

-- level 6: এলাকা আর জন্ম নিবন্ধনের দায়িত্ব মেলান।
UPDATE questions SET prompt_bn = 'এলাকা আর জন্ম নিবন্ধনের দায়িত্ব মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এলাকা আর জন্ম নিবন্ধনের দায়িত্ব মেলাও।'), '\s+', ' ', 'g'));

-- level 6: কাজ আর প্রয়োজনীয় কাগজ মেলান।
UPDATE questions SET prompt_bn = 'কাজ আর প্রয়োজনীয় কাগজ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কাজ আর প্রয়োজনীয় কাগজ মেলাও।'), '\s+', ' ', 'g'));

-- level 6: অনলাইন জন্ম নিবন্ধন নম্বর কত অঙ্কের?
UPDATE questions SET explanation_bn = 'নতুন অনলাইন ব্যবস্থায় জন্ম নিবন্ধন নম্বর ১৭ অঙ্কের; কম অঙ্কের পুরোনো নম্বর নেয় না।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অনলাইন জন্ম নিবন্ধন নম্বর কত অঙ্কের?'), '\s+', ' ', 'g'));

-- level 6: ১৬ অঙ্কের পুরোনো জন্ম নিবন্ধন নম্বর নতুন অনলাইন ব্যবস্থায় চলে না।
UPDATE questions SET explanation_bn = 'নতুন ব্যবস্থা ১৭ অঙ্কের কম নম্বর নেয় না; পুরোনো সনদ অনলাইনে নিতে হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৬ অঙ্কের পুরোনো জন্ম নিবন্ধন নম্বর নতুন অনলাইন ব্যবস্থায় চলে না।'), '\s+', ' ', 'g'));

-- level 6: ইউনিয়নে জন্ম নিবন্ধনের ধাপগুলো সাজান।
UPDATE questions SET prompt_bn = 'ইউনিয়নে জন্ম নিবন্ধনের ধাপগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়নে জন্ম নিবন্ধনের ধাপগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 6: ____ বছর বয়স হলে বাংলাদেশের নাগরিক ভোটার তালিকায় নাম তোলার যোগ্য হন।
UPDATE questions SET explanation_bn = 'ভোটার হওয়ার বয়স কমপক্ষে ১৮।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('____ বছর বয়স হলে বাংলাদেশের নাগরিক ভোটার তালিকায় নাম তোলার যোগ্য হন।'), '\s+', ' ', 'g'));

-- level 6: এনআইডিতে কী বদলাতে কোন কাগজ, মেলান।
UPDATE questions SET prompt_bn = 'এনআইডিতে কী বদলাতে কোন কাগজ, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এনআইডিতে কী বদলাতে কোন কাগজ, মেলাও।'), '\s+', ' ', 'g'));

-- level 6: কাগজ আর যে প্রতিষ্ঠান দেয়, মেলান।
UPDATE questions SET prompt_bn = 'কাগজ আর যে প্রতিষ্ঠান দেয়, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কাগজ আর যে প্রতিষ্ঠান দেয়, মেলাও।'), '\s+', ' ', 'g'));

-- level 6: সাধারণত একজন মানুষ কোন কাগজ কখন পান, আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'সাধারণত একজন মানুষ কোন কাগজ কখন পান, আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সাধারণত একজন মানুষ কোন কাগজ কখন পান, আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 6: আইন অনুযায়ী মেয়েদের বিয়ের বয়স কমপক্ষে কত?
UPDATE questions SET prompt_bn = 'আইন অনুযায়ী মেয়েদের বিয়ের বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আইন অনুযায়ী মেয়েদের বিয়ের ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 6: আইন অনুযায়ী ছেলেদের বিয়ের বয়স কমপক্ষে কত?
UPDATE questions SET explanation_bn = 'পুরুষের ক্ষেত্রে বিয়ের বয়স কমপক্ষে ২১ বছর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আইন অনুযায়ী ছেলেদের বিয়ের ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'আইন অনুযায়ী ছেলেদের বিয়ের বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আইন অনুযায়ী ছেলেদের বিয়ের ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 6: ছেলে ও মেয়ের বিয়ের সর্বনিম্ন বয়স একই।
UPDATE questions SET prompt_bn = 'ছেলে ও মেয়ের বিয়ের সর্বনিম্ন বয়স একই।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছেলে ও মেয়ের বিয়ের ন্যূনতম বয়স একই।'), '\s+', ' ', 'g'));

-- level 6: নিয়ম আর সংখ্যা মেলান।
UPDATE question_items SET text_bn = 'নারীর বিয়ের সর্বনিম্ন বয়স' WHERE text_bn = 'নারীর বিয়ের ন্যূনতম বয়স' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নিয়ম আর সংখ্যা মেলাও।'), '\s+', ' ', 'g'));
UPDATE question_items SET text_bn = 'পুরুষের বিয়ের সর্বনিম্ন বয়স' WHERE text_bn = 'পুরুষের বিয়ের ন্যূনতম বয়স' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নিয়ম আর সংখ্যা মেলাও।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'নিয়ম আর সংখ্যা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নিয়ম আর সংখ্যা মেলাও।'), '\s+', ' ', 'g'));

-- level 6: আইন আর বিষয় মেলান।
UPDATE questions SET prompt_bn = 'আইন আর বিষয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আইন আর বিষয় মেলাও।'), '\s+', ' ', 'g'));

-- level 6: জাতীয় পরিচয়পত্রে নাগরিকের ছবি থাকে।
UPDATE questions SET explanation_bn = 'এনআইডিতে ছবি, নাম, বাবা-মায়ের নাম, জন্মতারিখ ও সই থাকে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় পরিচয়পত্রে নাগরিকের ছবি থাকে।'), '\s+', ' ', 'g'));

-- level 7: সংবিধান তৈরির পথের ঘটনাগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'সংবিধান তৈরির পথের ঘটনাগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 7 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংবিধান তৈরির পথের ঘটনাগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 7: সংবিধানের ভাগ আর বিষয় মেলান।
UPDATE questions SET prompt_bn = 'সংবিধানের ভাগ আর বিষয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 7 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংবিধানের ভাগ আর বিষয় মেলাও।'), '\s+', ' ', 'g'));

-- level 7: অনুচ্ছেদ আর বিষয় মেলান।
UPDATE questions SET prompt_bn = 'অনুচ্ছেদ আর বিষয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 7 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অনুচ্ছেদ আর বিষয় মেলাও।'), '\s+', ' ', 'g'));

-- level 7: অনুচ্ছেদ আর অধিকার মেলান।
UPDATE questions SET prompt_bn = 'অনুচ্ছেদ আর অধিকার মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 7 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অনুচ্ছেদ আর অধিকার মেলাও।'), '\s+', ' ', 'g'));

-- level 7: এই চার অনুচ্ছেদ কোন অধিকারের, মেলান।
UPDATE questions SET prompt_bn = 'এই চার অনুচ্ছেদ কোন অধিকারের, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 7 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই চার অনুচ্ছেদ কোন অধিকারের, মেলাও।'), '\s+', ' ', 'g'));

-- level 7: প্রতিষ্ঠান আর কাজ মেলান।
UPDATE questions SET prompt_bn = 'প্রতিষ্ঠান আর কাজ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 7 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রতিষ্ঠান আর কাজ মেলাও।'), '\s+', ' ', 'g'));

-- level 8: ইউনিয়ন পরিষদের পদ আর সংখ্যা মেলান।
UPDATE questions SET prompt_bn = 'ইউনিয়ন পরিষদের পদ আর সংখ্যা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদের পদ আর সংখ্যা মেলাও।'), '\s+', ' ', 'g'));

-- level 8: ইউনিয়ন পরিষদের ব্যাংক হিসাব চলে চেয়ারম্যান ও প্রশাসনিক কর্মকর্তার যৌথ সইয়ে।
UPDATE questions SET explanation_bn = '৪৬ ধারায় যৌথ সইয়ের কথা আছে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদের ব্যাংক হিসাব চলে চেয়ারম্যান ও প্রশাসনিক কর্মকর্তার যৌথ স্বাক্ষরে।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'ইউনিয়ন পরিষদের ব্যাংক হিসাব চলে চেয়ারম্যান ও প্রশাসনিক কর্মকর্তার যৌথ সইয়ে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদের ব্যাংক হিসাব চলে চেয়ারম্যান ও প্রশাসনিক কর্মকর্তার যৌথ স্বাক্ষরে।'), '\s+', ' ', 'g'));

-- level 8: গ্রামীণ স্থানীয় সরকারের স্তরগুলো ছোট থেকে বড় সাজান।
UPDATE questions SET prompt_bn = 'গ্রামীণ স্থানীয় সরকারের স্তরগুলো ছোট থেকে বড় সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('গ্রামীণ স্থানীয় সরকারের স্তরগুলো ছোট থেকে বড় সাজাও।'), '\s+', ' ', 'g'));

-- level 8: প্রশাসনিক এলাকাগুলো বড় থেকে ছোট সাজান।
UPDATE questions SET prompt_bn = 'প্রশাসনিক এলাকাগুলো বড় থেকে ছোট সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রশাসনিক এলাকাগুলো বড় থেকে ছোট সাজাও।'), '\s+', ' ', 'g'));

-- level 8: স্থানীয় সরকার আর তার প্রধান মেলান।
UPDATE questions SET prompt_bn = 'স্থানীয় সরকার আর তার প্রধান মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('স্থানীয় সরকার আর তার প্রধান মেলাও।'), '\s+', ' ', 'g'));

-- level 8: এলাকা আর স্থানীয় সরকার মেলান।
UPDATE questions SET prompt_bn = 'এলাকা আর স্থানীয় সরকার মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এলাকা আর স্থানীয় সরকার মেলাও।'), '\s+', ' ', 'g'));

-- level 8: ইউনিয়ন পরিষদ আইনের সংখ্যা মেলান।
UPDATE question_items SET text_bn = 'প্রার্থীর সর্বনিম্ন বয়স' WHERE text_bn = 'প্রার্থীর ন্যূনতম বয়স' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদ আইনের সংখ্যা মেলাও।'), '\s+', ' ', 'g'));
UPDATE questions SET explanation_bn = '৯ ওয়ার্ড, ১৩ স্থায়ী কমিটি, ৫ বছর মেয়াদ, ২৫ বছর সর্বনিম্ন বয়স।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদ আইনের সংখ্যা মেলাও।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'ইউনিয়ন পরিষদ আইনের সংখ্যা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদ আইনের সংখ্যা মেলাও।'), '\s+', ' ', 'g'));

-- level 8: ইউনিয়ন পরিষদের বাজেট প্রক্রিয়া ধাপে ধাপে সাজান।
UPDATE questions SET prompt_bn = 'ইউনিয়ন পরিষদের বাজেট প্রক্রিয়া ধাপে ধাপে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদের বাজেট প্রক্রিয়া ধাপে ধাপে সাজাও।'), '\s+', ' ', 'g'));

-- level 8: নির্বাচন আর যে পদগুলোতে ভোট হয়, মেলান।
UPDATE questions SET prompt_bn = 'নির্বাচন আর যে পদগুলোতে ভোট হয়, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নির্বাচন আর যে পদগুলোতে ভোট হয়, মেলাও।'), '\s+', ' ', 'g'));

-- level 8: ইউপির প্রার্থী হওয়ার সর্বনিম্ন বয়স আর ভোটার হওয়ার সর্বনিম্ন বয়সের পার্থক্য কত বছর?
UPDATE questions SET prompt_bn = 'ইউপির প্রার্থী হওয়ার সর্বনিম্ন বয়স আর ভোটার হওয়ার সর্বনিম্ন বয়সের পার্থক্য কত বছর?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউপির প্রার্থী হওয়ার ন্যূনতম বয়স আর ভোটার হওয়ার ন্যূনতম বয়সের পার্থক্য কত বছর?'), '\s+', ' ', 'g'));

-- level 9: আপিল বিভাগের রায়ে কার জন্য কত শতাংশ, মেলান।
UPDATE questions SET prompt_bn = 'আপিল বিভাগের রায়ে কার জন্য কত শতাংশ, মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আপিল বিভাগের রায়ে কার জন্য কত শতাংশ, মেলাও।'), '\s+', ' ', 'g'));

-- level 9: জুলাইয়ের ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'জুলাইয়ের ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাইয়ের ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 9: কোটা নিয়ে ঘটনাগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'কোটা নিয়ে ঘটনাগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোটা নিয়ে ঘটনাগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 9: আগস্টের ঘটনাগুলো সাজান।
UPDATE questions SET prompt_bn = 'আগস্টের ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আগস্টের ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 9: সংস্কার কমিশন আর প্রধান মেলান।
UPDATE questions SET prompt_bn = 'সংস্কার কমিশন আর প্রধান মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংস্কার কমিশন আর প্রধান মেলাও।'), '\s+', ' ', 'g'));

-- level 9: রাষ্ট্র সংস্কারের প্রস্তাব নিয়ে রাজনৈতিক দলগুলোর সই করা দলিলের নাম কী?
UPDATE questions SET explanation_bn = 'সংস্কার প্রস্তাবগুলো নিয়ে জুলাই জাতীয় সনদ সই হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাষ্ট্র সংস্কারের প্রস্তাব নিয়ে রাজনৈতিক দলগুলোর স্বাক্ষর করা দলিলের নাম কী?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'রাষ্ট্র সংস্কারের প্রস্তাব নিয়ে রাজনৈতিক দলগুলোর সই করা দলিলের নাম কী?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাষ্ট্র সংস্কারের প্রস্তাব নিয়ে রাজনৈতিক দলগুলোর স্বাক্ষর করা দলিলের নাম কী?'), '\s+', ' ', 'g'));

-- level 9: জুলাই জাতীয় সনদ কোন তারিখে সই হয়?
UPDATE questions SET explanation_bn = 'জুলাই জাতীয় সনদ সই হয় ১৭ অক্টোবর ২০২৫।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদ কোন তারিখে স্বাক্ষরিত হয়?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জুলাই জাতীয় সনদ কোন তারিখে সই হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদ কোন তারিখে স্বাক্ষরিত হয়?'), '\s+', ' ', 'g'));

-- level 9: জুলাই জাতীয় সনদের সই অনুষ্ঠান কোথায় হয়?
UPDATE questions SET explanation_bn = 'সই অনুষ্ঠান হয় সংসদ ভবনের দক্ষিণ প্লাজায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদের স্বাক্ষর অনুষ্ঠান কোথায় হয়?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জুলাই জাতীয় সনদের সই অনুষ্ঠান কোথায় হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদের স্বাক্ষর অনুষ্ঠান কোথায় হয়?'), '\s+', ' ', 'g'));

-- level 9: জুলাই জাতীয় সনদ সই হয় ২০২৫ সালে।
UPDATE questions SET explanation_bn = 'সনদ সই হয় ১৭ অক্টোবর ২০২৫।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদ স্বাক্ষরিত হয় ২০২৫ সালে।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জুলাই জাতীয় সনদ সই হয় ২০২৫ সালে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদ স্বাক্ষরিত হয় ২০২৫ সালে।'), '\s+', ' ', 'g'));

-- level 9: জুলাই জাতীয় সনদ সই হয় ২০২৩ সালে।
UPDATE questions SET explanation_bn = 'সনদ সই হয় ১৭ অক্টোবর ২০২৫।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদ স্বাক্ষরিত হয় ২০২৩ সালে।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জুলাই জাতীয় সনদ সই হয় ২০২৩ সালে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদ স্বাক্ষরিত হয় ২০২৩ সালে।'), '\s+', ' ', 'g'));

-- level 9: ১৭ অক্টোবর ২০২৫ সই হওয়া দলিলের নাম জুলাই জাতীয় ____।
UPDATE questions SET prompt_bn = '১৭ অক্টোবর ২০২৫ সই হওয়া দলিলের নাম জুলাই জাতীয় ____।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৭ অক্টোবর ২০২৫ স্বাক্ষরিত দলিলের নাম জুলাই জাতীয় ____।'), '\s+', ' ', 'g'));

-- level 9: তারিখ আর ঘটনা মেলান।
UPDATE questions SET prompt_bn = 'তারিখ আর ঘটনা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('তারিখ আর ঘটনা মেলাও।'), '\s+', ' ', 'g'));

-- level 9: কর্মসূচি আর তারিখ মেলান।
UPDATE questions SET prompt_bn = 'কর্মসূচি আর তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কর্মসূচি আর তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 9: ঘটনা আর তারিখ মেলান।
UPDATE question_items SET text_bn = 'জুলাই সনদ সই' WHERE text_bn = 'জুলাই সনদ স্বাক্ষর' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঘটনা আর তারিখ মেলাও।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'ঘটনা আর তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঘটনা আর তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 9: আগস্ট ২০২৪ থেকে ফেব্রুয়ারি ২০২৬ পর্যন্ত ঘটনাগুলো সাজান।
UPDATE question_items SET text_bn = 'জুলাই জাতীয় সনদ সই' WHERE text_bn = 'জুলাই জাতীয় সনদ স্বাক্ষর' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আগস্ট ২০২৪ থেকে ফেব্রুয়ারি ২০২৬ পর্যন্ত ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'আগস্ট ২০২৪ থেকে ফেব্রুয়ারি ২০২৬ পর্যন্ত ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আগস্ট ২০২৪ থেকে ফেব্রুয়ারি ২০২৬ পর্যন্ত ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 9: জুলাই জাতীয় সনদে রাজনৈতিক দলগুলো সই করে।
UPDATE questions SET explanation_bn = 'সনদে রাজনৈতিক দলগুলো ও ঐকমত্য কমিশন সই করে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদে রাজনৈতিক দলগুলো স্বাক্ষর করে।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জুলাই জাতীয় সনদে রাজনৈতিক দলগুলো সই করে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদে রাজনৈতিক দলগুলো স্বাক্ষর করে।'), '\s+', ' ', 'g'));

-- level 9: জুলাই জাতীয় সনদে শুধু বিদেশি রাষ্ট্রদূতেরা সই করেন।
UPDATE questions SET explanation_bn = 'সনদে রাজনৈতিক দলগুলো ও ঐকমত্য কমিশন সই করে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদে শুধু বিদেশি রাষ্ট্রদূতেরা স্বাক্ষর করেন।'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'জুলাই জাতীয় সনদে শুধু বিদেশি রাষ্ট্রদূতেরা সই করেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই জাতীয় সনদে শুধু বিদেশি রাষ্ট্রদূতেরা স্বাক্ষর করেন।'), '\s+', ' ', 'g'));

-- level 10: "আমার সোনার বাংলা" কার লেখা?
UPDATE questions SET explanation_bn = 'জাতীয় সংগীত লিখেছেন রবীন্দ্রনাথ ঠাকুর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('"আমার সোনার বাংলা" কার লেখা?'), '\s+', ' ', 'g'));

-- level 10: জাতীয় রণসংগীত "চল চল চল" কার লেখা?
UPDATE questions SET explanation_bn = 'রণসংগীত লিখেছেন কাজী নজরুল ইসলাম।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় রণসংগীত "চল চল চল" কার লেখা?'), '\s+', ' ', 'g'));

-- level 10: জাতীয় প্রতীক আর নাম মেলান।
UPDATE questions SET prompt_bn = 'জাতীয় প্রতীক আর নাম মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জাতীয় প্রতীক আর নাম মেলাও।'), '\s+', ' ', 'g'));

-- level 10: হটলাইন আর সেবা মেলান।
UPDATE questions SET prompt_bn = 'হটলাইন আর সেবা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('হটলাইন আর সেবা মেলাও।'), '\s+', ' ', 'g'));

-- level 10: জায়গা আর বিভাগ মেলান।
UPDATE questions SET prompt_bn = 'জায়গা আর বিভাগ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জায়গা আর বিভাগ মেলাও।'), '\s+', ' ', 'g'));

-- level 10: "আমার ভাইয়ের রক্তে রাঙানো" গানটি কে লিখেছেন?
UPDATE questions SET prompt_bn = '"আমার ভাইয়ের রক্তে রাঙানো" গানটি কে লিখেছেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('"আমার ভাইয়ের রক্তে রাঙানো" গানটির রচয়িতা কে?'), '\s+', ' ', 'g'));

-- level 10: একাত্তরের ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'একাত্তরের ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('একাত্তরের ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 10: বাল্যবিবাহ নিরোধ আইনে পুরুষের বিয়ের বয়স কমপক্ষে কত বছর?
UPDATE questions SET explanation_bn = 'পুরুষের বয়স কমপক্ষে ২১।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাল্যবিবাহ নিরোধ আইনে পুরুষের বিয়ের বয়স কমপক্ষে কত বছর?'), '\s+', ' ', 'g'));

-- level 10: এলাকার আকার অনুযায়ী ছোট থেকে বড় সাজান।
UPDATE questions SET prompt_bn = 'এলাকার আকার অনুযায়ী ছোট থেকে বড় সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এলাকার আকার অনুযায়ী ছোট থেকে বড় সাজাও।'), '\s+', ' ', 'g'));

-- level 10: ১৭ অক্টোবর ২০২৫ কোন দলিল সই হয়?
UPDATE questions SET explanation_bn = 'জুলাই জাতীয় সনদ সই হয় ১৭ অক্টোবর ২০২৫।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৭ অক্টোবর ২০২৫ কোন দলিল স্বাক্ষরিত হয়?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = '১৭ অক্টোবর ২০২৫ কোন দলিল সই হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৭ অক্টোবর ২০২৫ কোন দলিল স্বাক্ষরিত হয়?'), '\s+', ' ', 'g'));

-- level 10: দিবস আর তারিখ মেলান।
UPDATE questions SET prompt_bn = 'দিবস আর তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('দিবস আর তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 10: ইতিহাসের ঘটনাগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'ইতিহাসের ঘটনাগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইতিহাসের ঘটনাগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 10: স্থাপনা আর জায়গা মেলান।
UPDATE questions SET prompt_bn = 'স্থাপনা আর জায়গা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('স্থাপনা আর জায়গা মেলাও।'), '\s+', ' ', 'g'));

-- level 10: অন্তর্বর্তী সরকার শপথ নেওয়ার আগে ৫ আগস্ট কী ঘটে?
UPDATE question_items SET text_bn = 'জুলাই সনদ সই' WHERE text_bn = 'জুলাই সনদ স্বাক্ষর' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অন্তর্বর্তী সরকার শপথ নেওয়ার আগে ৫ আগস্ট কী ঘটে?'), '\s+', ' ', 'g'));

-- level 11: প্রত্নস্থান আর জেলা মেলান।
UPDATE questions SET prompt_bn = 'প্রত্নস্থান আর জেলা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রত্নস্থান আর জেলা মেলাও।'), '\s+', ' ', 'g'));

-- level 11: রাজবংশগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'রাজবংশগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাজবংশগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 11: সেন বংশ মোগলদের হাতে হেরে যায়।
UPDATE questions SET prompt_bn = 'সেন বংশ মোগলদের হাতে হেরে যায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সেন বংশ মোগলদের হাতে পরাজিত হয়।'), '\s+', ' ', 'g'));

-- level 11: চর্যাপদের পদগুলো কারা লেখেন?
UPDATE questions SET prompt_bn = 'চর্যাপদের পদগুলো কারা লেখেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('চর্যাপদের পদগুলো কারা রচনা করেন?'), '\s+', ' ', 'g'));

-- level 11: অতীশ দীপঙ্করের জন্ম কোন অঞ্চলে?
UPDATE questions SET explanation_bn = 'অতীশ দীপঙ্কর মুন্সিগঞ্জের বিক্রমপুরে জন্ম নেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অতীশ দীপঙ্করের জন্ম কোন অঞ্চলে?'), '\s+', ' ', 'g'));

-- level 11: বাংলায় রামায়ণ অনুবাদ করেন কে?
UPDATE questions SET explanation_bn = 'কৃত্তিবাস ওঝা বাংলায় রামায়ণ লেখেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাংলায় রামায়ণ অনুবাদ করেন কে?'), '\s+', ' ', 'g'));

-- level 11: শ্রীচৈতন্যদেবের জন্ম কোন শতকে?
UPDATE questions SET explanation_bn = 'চৈতন্যদেব জন্ম নেন ১৪৮৬ সালে, নবদ্বীপে।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শ্রীচৈতন্যদেবের জন্ম কোন শতকে?'), '\s+', ' ', 'g'));

-- level 11: কৃত্তিবাস ওঝা বাংলায় রামায়ণ লেখেন।
UPDATE questions SET prompt_bn = 'কৃত্তিবাস ওঝা বাংলায় রামায়ণ লেখেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কৃত্তিবাস ওঝা বাংলায় রামায়ণ রচনা করেন।'), '\s+', ' ', 'g'));

-- level 11: পুরো বাংলাকে প্রথম এক শাসনে আনেন কোন সুলতান?
UPDATE questions SET prompt_bn = 'পুরো বাংলাকে প্রথম এক শাসনে আনেন কোন সুলতান?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সমগ্র বাংলাকে প্রথম এক শাসনে আনেন কোন সুলতান?'), '\s+', ' ', 'g'));

-- level 11: শের শাহের তৈরি সড়ক এখন কী নামে পরিচিত?
UPDATE questions SET prompt_bn = 'শের শাহের তৈরি সড়ক এখন কী নামে পরিচিত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শের শাহের নির্মিত সড়ক এখন কী নামে পরিচিত?'), '\s+', ' ', 'g'));

-- level 11: শের শাহ কোন মোগল সম্রাটকে হারিয়েন?
UPDATE questions SET explanation_bn = 'শের শাহ হুমায়ুনকে হারিয়ে দিল্লি দখল করেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শের শাহ কোন মোগল সম্রাটকে পরাজিত করেন?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'শের শাহ কোন মোগল সম্রাটকে হারিয়েন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শের শাহ কোন মোগল সম্রাটকে পরাজিত করেন?'), '\s+', ' ', 'g'));

-- level 11: সুলতানি আমলের ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'সুলতানি আমলের ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সুলতানি আমলের ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 11: স্থাপনা আর নির্মাতা মেলান।
UPDATE questions SET prompt_bn = 'স্থাপনা আর নির্মাতা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('স্থাপনা আর নির্মাতা মেলাও।'), '\s+', ' ', 'g'));

-- level 11: মোগল আমলের ঢাকা ও চট্টগ্রামের ঘটনাগুলো সাজান।
UPDATE questions SET prompt_bn = 'মোগল আমলের ঢাকা ও চট্টগ্রামের ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মোগল আমলের ঢাকা ও চট্টগ্রামের ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 11: রাজবংশ আর ধর্ম মেলান।
UPDATE questions SET prompt_bn = 'রাজবংশ আর ধর্ম মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাজবংশ আর ধর্ম মেলাও।'), '\s+', ' ', 'g'));

-- level 11: কবি আর কাব্য মেলান।
UPDATE questions SET prompt_bn = 'কবি আর কাব্য মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কবি আর কাব্য মেলাও।'), '\s+', ' ', 'g'));

-- level 11: শহর আর পুরোনো নাম মেলান।
UPDATE questions SET prompt_bn = 'শহর আর পুরোনো নাম মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শহর আর পুরোনো নাম মেলাও।'), '\s+', ' ', 'g'));

-- level 11: মহাস্থানগড় বগুড়া জেলায়।
UPDATE questions SET prompt_bn = 'মহাস্থানগড় বগুড়া জেলায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মহাস্থানগড় বগুড়ায় অবস্থিত।'), '\s+', ' ', 'g'));

-- level 11: মহাস্থানগড় বরিশাল জেলায়।
UPDATE questions SET prompt_bn = 'মহাস্থানগড় বরিশাল জেলায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মহাস্থানগড় বরিশালে অবস্থিত।'), '\s+', ' ', 'g'));

-- level 11: আলাওল আরাকান রাজসভার কবি ছিলেন।
UPDATE questions SET explanation_bn = 'আলাওল সপ্তদশ শতকে আরাকানে কাব্য লেখেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আলাওল আরাকান রাজসভার কবি ছিলেন।'), '\s+', ' ', 'g'));

-- level 11: আলাওল ব্রিটিশ সরকারের কবি ছিলেন।
UPDATE questions SET explanation_bn = 'আলাওল সপ্তদশ শতকে আরাকানে কাব্য লেখেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আলাওল ব্রিটিশ সরকারের কবি ছিলেন।'), '\s+', ' ', 'g'));

-- level 11: কাশীরাম দাস বাংলায় মহাভারত লেখেন।
UPDATE questions SET prompt_bn = 'কাশীরাম দাস বাংলায় মহাভারত লেখেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কাশীরাম দাস বাংলায় মহাভারত রচনা করেন।'), '\s+', ' ', 'g'));

-- level 11: মধ্যযুগে আরাকান রাজসভায় বাংলা কাব্য লেখেন আলাওল ছাড়া আর কোন কবি?
UPDATE questions SET prompt_bn = 'মধ্যযুগে আরাকান রাজসভায় বাংলা কাব্য লেখেন আলাওল ছাড়া আর কোন কবি?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 11 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মধ্যযুগে আরাকান রাজসভায় বাংলা কাব্য রচনা করেন আলাওল ছাড়া আর কোন কবি?'), '\s+', ' ', 'g'));

-- level 12: পলাশীর যুদ্ধে বাংলার নবাব কে ছিলেন?
UPDATE questions SET explanation_bn = 'নবাব সিরাজউদ্দৌলা ইংরেজদের কাছে হেরে যান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পলাশীর যুদ্ধে বাংলার নবাব কে ছিলেন?'), '\s+', ' ', 'g'));

-- level 12: কোম্পানি আমলের ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = 'কোম্পানি আমলের ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কোম্পানি আমলের ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 12: পলাশীর যুদ্ধে নবাব সিরাজউদ্দৌলা হেরে যান।
UPDATE questions SET prompt_bn = 'পলাশীর যুদ্ধে নবাব সিরাজউদ্দৌলা হেরে যান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পলাশীর যুদ্ধে নবাব সিরাজউদ্দৌলা পরাজিত হন।'), '\s+', ' ', 'g'));

-- level 12: পলাশীর যুদ্ধে ইংরেজরা হেরে যায়।
UPDATE questions SET prompt_bn = 'পলাশীর যুদ্ধে ইংরেজরা হেরে যায়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পলাশীর যুদ্ধে ইংরেজরা পরাজিত হয়।'), '\s+', ' ', 'g'));

-- level 12: বেগম রোকেয়ার জন্ম কোন জেলায়?
UPDATE questions SET explanation_bn = 'বেগম রোকেয়া রংপুরের পায়রাবন্দে জন্ম নেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বেগম রোকেয়ার জন্ম কোন জেলায়?'), '\s+', ' ', 'g'));

-- level 12: কংগ্রেস থেকে বঙ্গভঙ্গ রদ: ঘটনাগুলো সাজান।
UPDATE questions SET prompt_bn = 'কংগ্রেস থেকে বঙ্গভঙ্গ রদ: ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কংগ্রেস থেকে বঙ্গভঙ্গ রদ: ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 12: বেগম রোকেয়া কোন বছর জন্ম নেন?
UPDATE questions SET prompt_bn = 'বেগম রোকেয়া কোন বছর জন্ম নেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বেগম রোকেয়া কোন বছর জন্মগ্রহণ করেন?'), '\s+', ' ', 'g'));

-- level 12: সাল আর ঘটনা মেলান।
UPDATE questions SET prompt_bn = 'সাল আর ঘটনা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সাল আর ঘটনা মেলাও।'), '\s+', ' ', 'g'));

-- level 12: ব্যক্তি আর পরিচয় মেলান।
UPDATE questions SET prompt_bn = 'ব্যক্তি আর পরিচয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ব্যক্তি আর পরিচয় মেলাও।'), '\s+', ' ', 'g'));

-- level 12: লেখক আর লেখা মেলান।
UPDATE questions SET prompt_bn = 'লেখক আর লেখা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('লেখক আর লেখা মেলাও।'), '\s+', ' ', 'g'));

-- level 12: ব্রিটিশ কর্মকর্তা আর কাজ মেলান।
UPDATE questions SET prompt_bn = 'ব্রিটিশ কর্মকর্তা আর কাজ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ব্রিটিশ কর্মকর্তা আর কাজ মেলাও।'), '\s+', ' ', 'g'));

-- level 12: পলাশীর যুদ্ধে হেরে যাওয়া নবাবের নাম ____।
UPDATE questions SET prompt_bn = 'পলাশীর যুদ্ধে হেরে যাওয়া নবাবের নাম ____।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 12 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পলাশীর যুদ্ধে পরাজিত নবাবের নাম ____।'), '\s+', ' ', 'g'));

-- level 13: ছয় দফা তোলা হয় কোন বছর?
UPDATE questions SET prompt_bn = 'ছয় দফা তোলা হয় কোন বছর?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছয় দফা উত্থাপিত হয় কোন বছর?'), '\s+', ' ', 'g'));

-- level 13: ছয় দফা প্রথম কোন শহরে তোলা হয়?
UPDATE questions SET prompt_bn = 'ছয় দফা প্রথম কোন শহরে তোলা হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছয় দফা প্রথম কোন শহরে উত্থাপিত হয়?'), '\s+', ' ', 'g'));

-- level 13: ছাত্রদের ১১ দফায় কোন পুরোনো দাবিও যোগ হয়?
UPDATE questions SET explanation_bn = '১১ দফায় ছয় দফার দাবিও ছিল।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছাত্রদের ১১ দফায় কোন পুরোনো দাবিও অন্তর্ভুক্ত হয়?'), '\s+', ' ', 'g'));
UPDATE questions SET prompt_bn = 'ছাত্রদের ১১ দফায় কোন পুরোনো দাবিও যোগ হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছাত্রদের ১১ দফায় কোন পুরোনো দাবিও অন্তর্ভুক্ত হয়?'), '\s+', ' ', 'g'));

-- level 13: ১৯৬৯ সালের ঘটনাগুলো সময় অনুযায়ী সাজান।
UPDATE questions SET prompt_bn = '১৯৬৯ সালের ঘটনাগুলো সময় অনুযায়ী সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৯৬৯ সালের ঘটনাগুলো সময় অনুযায়ী সাজাও।'), '\s+', ' ', 'g'));

-- level 13: ১৯৭০ সালের ঘটনাগুলো সাজান।
UPDATE questions SET prompt_bn = '১৯৭০ সালের ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৯৭০ সালের ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 13: দাবিনামা আর বছর মেলান।
UPDATE questions SET prompt_bn = 'দাবিনামা আর বছর মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('দাবিনামা আর বছর মেলাও।'), '\s+', ' ', 'g'));

-- level 13: শহীদ আর ঘটনা মেলান।
UPDATE questions SET prompt_bn = 'শহীদ আর ঘটনা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শহীদ আর ঘটনা মেলাও।'), '\s+', ' ', 'g'));

-- level 13: শাসক আর পরিচয় মেলান।
UPDATE questions SET prompt_bn = 'শাসক আর পরিচয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শাসক আর পরিচয় মেলাও।'), '\s+', ' ', 'g'));

-- level 13: পাকিস্তান আমলের স্মরণীয় তারিখ আর ঘটনা মেলান।
UPDATE questions SET prompt_bn = 'পাকিস্তান আমলের স্মরণীয় তারিখ আর ঘটনা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পাকিস্তান আমলের স্মরণীয় তারিখ আর ঘটনা মেলাও।'), '\s+', ' ', 'g'));

-- level 13: ছয় দফা প্রথম লাহোরে তোলা হয়।
UPDATE questions SET prompt_bn = 'ছয় দফা প্রথম লাহোরে তোলা হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছয় দফা প্রথম লাহোরে উত্থাপিত হয়।'), '\s+', ' ', 'g'));

-- level 13: ছয় দফা প্রথম লন্ডনে তোলা হয়।
UPDATE questions SET prompt_bn = 'ছয় দফা প্রথম লন্ডনে তোলা হয়।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 13 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ছয় দফা প্রথম লন্ডনে উত্থাপিত হয়।'), '\s+', ' ', 'g'));

-- level 14: পাসপোর্টের ধরন আর রং মেলান।
UPDATE questions SET prompt_bn = 'পাসপোর্টের ধরন আর রং মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 14 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পাসপোর্টের ধরন আর রং মেলাও।'), '\s+', ' ', 'g'));

-- level 14: জমির কাগজ আর অর্থ মেলান।
UPDATE questions SET prompt_bn = 'জমির কাগজ আর অর্থ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 14 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জমির কাগজ আর অর্থ মেলাও।'), '\s+', ' ', 'g'));

-- level 14: সেবা আর অফিস মেলান।
UPDATE questions SET prompt_bn = 'সেবা আর অফিস মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 14 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সেবা আর অফিস মেলাও।'), '\s+', ' ', 'g'));

-- level 14: জমি কেনার পর কাজগুলো সাধারণ ক্রমে সাজান।
UPDATE questions SET prompt_bn = 'জমি কেনার পর কাজগুলো সাধারণ ক্রমে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 14 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জমি কেনার পর কাজগুলো সাধারণ ক্রমে সাজাও।'), '\s+', ' ', 'g'));

-- level 14: কর আর কী নিয়ে মেলান।
UPDATE questions SET prompt_bn = 'কর আর কী নিয়ে মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 14 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কর আর কী নিয়ে মেলাও।'), '\s+', ' ', 'g'));

-- level 14: করদাতা আর ২০২৬-২৭ সালের করমুক্ত সীমা মেলান।
UPDATE questions SET prompt_bn = 'করদাতা আর ২০২৬-২৭ সালের করমুক্ত সীমা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 14 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('করদাতা আর ২০২৬-২৭ সালের করমুক্ত সীমা মেলাও।'), '\s+', ' ', 'g'));

-- level 15: ধরুন, এক হোটেল কারও ধর্ম দেখে ঘর দিল না। সংবিধানের কোন নীতি লঙ্ঘিত হতে পারে?
UPDATE questions SET prompt_bn = 'ধরুন, এক হোটেল কারও ধর্ম দেখে ঘর দিল না। সংবিধানের কোন নীতি লঙ্ঘিত হতে পারে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: এক হোটেল কারও ধর্ম দেখে ঘর দিল না। সংবিধানের কোন নীতি লঙ্ঘিত হতে পারে?'), '\s+', ' ', 'g'));

-- level 15: ধরুন, সংবাদপত্র সরকারের কোনো কাজের সমালোচনা করে প্রতিবেদন ছাপল। কোন অধিকার এর পক্ষে?
UPDATE questions SET prompt_bn = 'ধরুন, সংবাদপত্র সরকারের কোনো কাজের সমালোচনা করে প্রতিবেদন ছাপল। কোন অধিকার এর পক্ষে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: সংবাদপত্র সরকারের কোনো কাজের সমালোচনা করে প্রতিবেদন ছাপল। কোন অধিকার এর পক্ষে?'), '\s+', ' ', 'g'));

-- level 15: ধরুন, শ্রমিকেরা নিজেদের দাবি নিয়ে ইউনিয়ন গড়তে চান। কোন অধিকার এর পক্ষে?
UPDATE questions SET prompt_bn = 'ধরুন, শ্রমিকেরা নিজেদের দাবি নিয়ে ইউনিয়ন গড়তে চান। কোন অধিকার এর পক্ষে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: শ্রমিকেরা নিজেদের দাবি নিয়ে ইউনিয়ন গড়তে চান। কোন অধিকার এর পক্ষে?'), '\s+', ' ', 'g'));

-- level 15: ধরুন, কাউকে বিনা পারিশ্রমিকে জোর করে কাজ করানো হচ্ছে। সংবিধানে এটা কী?
UPDATE questions SET prompt_bn = 'ধরুন, কাউকে বিনা পারিশ্রমিকে জোর করে কাজ করানো হচ্ছে। সংবিধানে এটা কী?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কাউকে বিনা পারিশ্রমিকে জোর করে কাজ করানো হচ্ছে। সংবিধানে এটা কী?'), '\s+', ' ', 'g'));

-- level 15: ধরুন, কারও অনুমতি ছাড়া তার চিঠি খুলে পড়া হলো। কোন অধিকার লঙ্ঘিত হতে পারে?
UPDATE questions SET prompt_bn = 'ধরুন, কারও অনুমতি ছাড়া তার চিঠি খুলে পড়া হলো। কোন অধিকার লঙ্ঘিত হতে পারে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কারও অনুমতি ছাড়া তার চিঠি খুলে পড়া হলো। কোন অধিকার লঙ্ঘিত হতে পারে?'), '\s+', ' ', 'g'));

-- level 15: ধরুন, সরকারি চাকরির পরীক্ষায় শুধু নারী হওয়ার কারণে একজনকে অযোগ্য বলা হলো। কোন অনুচ্ছেদ প্রাসঙ্গিক?
UPDATE questions SET prompt_bn = 'ধরুন, সরকারি চাকরির পরীক্ষায় শুধু নারী হওয়ার কারণে একজনকে অযোগ্য বলা হলো। কোন অনুচ্ছেদ প্রাসঙ্গিক?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: সরকারি চাকরির পরীক্ষায় শুধু নারী হওয়ার কারণে একজনকে অযোগ্য বলা হলো। কোন অনুচ্ছেদ প্রাসঙ্গিক?'), '\s+', ' ', 'g'));

-- level 15: সমস্যা আর কোথায় জানাবেন মেলান।
UPDATE questions SET prompt_bn = 'সমস্যা আর কোথায় জানাবেন মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সমস্যা আর কোথায় জানাবেন মেলাও।'), '\s+', ' ', 'g'));

-- level 15: ভোক্তা অভিযোগ ৩০ দিনের মধ্যে করতে হয়।
UPDATE questions SET explanation_bn = 'কারণ ঘটার ৩০ দিন পরের অভিযোগ নেওয়া হয় না।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ভোক্তা অভিযোগ ৩০ দিনের মধ্যে করতে হয়।'), '\s+', ' ', 'g'));

-- level 15: ভোক্তা অভিযোগ দশ বছর পরেও করা যায়।
UPDATE questions SET explanation_bn = 'কারণ ঘটার ৩০ দিন পরের অভিযোগ নেওয়া হয় না।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ভোক্তা অভিযোগ দশ বছর পরেও করা যায়।'), '\s+', ' ', 'g'));

-- level 15: অধিকার আর অনুচ্ছেদ মেলান।
UPDATE questions SET prompt_bn = 'অধিকার আর অনুচ্ছেদ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অধিকার আর অনুচ্ছেদ মেলাও।'), '\s+', ' ', 'g'));

-- level 15: অধিকার রক্ষার হটলাইন আর তার সেবা মেলান।
UPDATE questions SET prompt_bn = 'অধিকার রক্ষার হটলাইন আর তার সেবা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অধিকার রক্ষার হটলাইন আর তার সেবা মেলাও।'), '\s+', ' ', 'g'));

-- level 15: আইন আর সাল মেলান।
UPDATE questions SET prompt_bn = 'আইন আর সাল মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('আইন আর সাল মেলাও।'), '\s+', ' ', 'g'));

-- level 15: অধিকার-সংক্রান্ত দিবস আর তারিখ মেলান।
UPDATE questions SET prompt_bn = 'অধিকার-সংক্রান্ত দিবস আর তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('অধিকার-সংক্রান্ত দিবস আর তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 15: বাল্যবিবাহ নিরোধ আইন অনুযায়ী মেয়েদের বিয়ের বয়স কমপক্ষে কত?
UPDATE questions SET prompt_bn = 'বাল্যবিবাহ নিরোধ আইন অনুযায়ী মেয়েদের বিয়ের বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাল্যবিবাহ নিরোধ আইন অনুযায়ী মেয়েদের বিয়ের ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 15: বাল্যবিবাহ নিরোধ আইন অনুযায়ী ছেলেদের বিয়ের বয়স কমপক্ষে কত?
UPDATE questions SET prompt_bn = 'বাল্যবিবাহ নিরোধ আইন অনুযায়ী ছেলেদের বিয়ের বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাল্যবিবাহ নিরোধ আইন অনুযায়ী ছেলেদের বিয়ের ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 15: পারিবারিক সহিংসতা আইনে কোন কোন নির্যাতন ধরা হয়?
UPDATE questions SET prompt_bn = 'পারিবারিক সহিংসতা আইনে কোন কোন নির্যাতন ধরা হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পারিবারিক সহিংসতা আইনে কোন ধরনের নির্যাতন অন্তর্ভুক্ত?'), '\s+', ' ', 'g'));

-- level 15: ১৬ বছরের মেয়ের বিয়ে দেওয়া আইনে বাল্যবিবাহ।
UPDATE questions SET explanation_bn = 'মেয়েদের বিয়ের বয়স কমপক্ষে ১৮ বছর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৬ বছরের মেয়ের বিয়ে দেওয়া আইনে বাল্যবিবাহ।'), '\s+', ' ', 'g'));

-- level 15: ১৬ বছরের মেয়ের বিয়ে আইনে পুরোপুরি বৈধ।
UPDATE questions SET explanation_bn = 'মেয়েদের বিয়ের বয়স কমপক্ষে ১৮ বছর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৬ বছরের মেয়ের বিয়ে আইনে পুরোপুরি বৈধ।'), '\s+', ' ', 'g'));

-- level 15: স্বাধীনতা আর সংবিধানের অনুচ্ছেদ মেলান।
UPDATE questions SET prompt_bn = 'স্বাধীনতা আর সংবিধানের অনুচ্ছেদ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('স্বাধীনতা আর সংবিধানের অনুচ্ছেদ মেলাও।'), '\s+', ' ', 'g'));

-- level 15: এই অধিকারগুলো সংবিধানে যে ক্রমে আছে, সেভাবে সাজান।
UPDATE questions SET prompt_bn = 'এই অধিকারগুলো সংবিধানে যে ক্রমে আছে, সেভাবে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই অধিকারগুলো সংবিধানে যে ক্রমে আছে, সেভাবে সাজাও।'), '\s+', ' ', 'g'));

-- level 15: মেয়েদের বিয়ের বয়স কমপক্ষে ____ বছর।
UPDATE questions SET prompt_bn = 'মেয়েদের বিয়ের বয়স কমপক্ষে ____ বছর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মেয়েদের বিয়ের ন্যূনতম বয়স ____ বছর।'), '\s+', ' ', 'g'));

-- level 16: সংসদ সদস্য হতে বয়স কমপক্ষে কত?
UPDATE questions SET prompt_bn = 'সংসদ সদস্য হতে বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংসদ সদস্য হতে ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 16: ভোটার হতে বয়স কমপক্ষে কত?
UPDATE questions SET prompt_bn = 'ভোটার হতে বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ভোটার হতে ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 16: নির্বাচন কমিশনারদের মেয়াদ কত বছর?
UPDATE questions SET explanation_bn = '১১৮ অনুচ্ছেদ: দায়িত্ব নেওয়ার দিন থেকে ৫ বছর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নির্বাচন কমিশনারদের মেয়াদ কত বছর?'), '\s+', ' ', 'g'));

-- level 16: এই চারটি সংসদ নির্বাচন আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'এই চারটি সংসদ নির্বাচন আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই চারটি সংসদ নির্বাচন আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 16: ১৯৭৯, ১৯৮৬, ১৯৮৮ আর ২০০১ সালের সংসদ নির্বাচনগুলো কততম, সেই ক্রমে সাজান।
UPDATE questions SET prompt_bn = '১৯৭৯, ১৯৮৬, ১৯৮৮ আর ২০০১ সালের সংসদ নির্বাচনগুলো কততম, সেই ক্রমে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('১৯৭৯, ১৯৮৬, ১৯৮৮ আর ২০০১ সালের সংসদ নির্বাচনগুলো কততম, সেই ক্রমে সাজাও।'), '\s+', ' ', 'g'));

-- level 16: সংসদ নির্বাচন আর তার বছর মেলান।
UPDATE questions SET prompt_bn = 'সংসদ নির্বাচন আর তার বছর মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংসদ নির্বাচন আর তার বছর মেলাও।'), '\s+', ' ', 'g'));

-- level 16: পরের দিকের সংসদ নির্বাচন আর তারিখ মেলান।
UPDATE questions SET prompt_bn = 'পরের দিকের সংসদ নির্বাচন আর তারিখ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরের দিকের সংসদ নির্বাচন আর তারিখ মেলাও।'), '\s+', ' ', 'g'));

-- level 16: ধরুন, রিনার বয়স সবে ১৮ হলো। ভোটার হতে তাকে কোথায় যেতে হবে?
UPDATE questions SET prompt_bn = 'ধরুন, রিনার বয়স সবে ১৮ হলো। ভোটার হতে তাকে কোথায় যেতে হবে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: রিনার বয়স সবে ১৮ হলো। ভোটার হতে তাকে কোথায় যেতে হবে?'), '\s+', ' ', 'g'));

-- level 16: ধরুন, কেউ টাকা দিয়ে ভোট কিনতে চাইছে। এটা কী?
UPDATE questions SET prompt_bn = 'ধরুন, কেউ টাকা দিয়ে ভোট কিনতে চাইছে। এটা কী?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কেউ টাকা দিয়ে ভোট কিনতে চাইছে। এটা কী?'), '\s+', ' ', 'g'));

-- level 16: ধরুন, একজন অন্যের নামে ভোট দিতে গেল। এটা কী?
UPDATE questions SET prompt_bn = 'ধরুন, একজন অন্যের নামে ভোট দিতে গেল। এটা কী?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: একজন অন্যের নামে ভোট দিতে গেল। এটা কী?'), '\s+', ' ', 'g'));

-- level 16: ধরুন, ভোটকেন্দ্রে কেউ ভোটারকে ভয় দেখাচ্ছে। ভোটকেন্দ্রে প্রথমে কাকে জানাবেন?
UPDATE questions SET prompt_bn = 'ধরুন, ভোটকেন্দ্রে কেউ ভোটারকে ভয় দেখাচ্ছে। ভোটকেন্দ্রে প্রথমে কাকে জানাবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: ভোটকেন্দ্রে কেউ ভোটারকে ভয় দেখাচ্ছে। ভোটকেন্দ্রে প্রথমে কাকে জানাবেন?'), '\s+', ' ', 'g'));

-- level 16: ধরুন, ২০ বছরের জামিল সংসদ নির্বাচনে প্রার্থী হতে চান। তিনি কি পারবেন?
UPDATE questions SET prompt_bn = 'ধরুন, ২০ বছরের জামিল সংসদ নির্বাচনে প্রার্থী হতে চান। তিনি কি পারবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: ২০ বছরের জামিল সংসদ নির্বাচনে প্রার্থী হতে চান। তিনি কি পারবেন?'), '\s+', ' ', 'g'));

-- level 16: ধরুন, ৩০ বছরের এক নারী সাধারণ আসনে প্রার্থী হতে চান। তিনি কি পারবেন?
UPDATE questions SET prompt_bn = 'ধরুন, ৩০ বছরের এক নারী সাধারণ আসনে প্রার্থী হতে চান। তিনি কি পারবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: ৩০ বছরের এক নারী সাধারণ আসনে প্রার্থী হতে চান। তিনি কি পারবেন?'), '\s+', ' ', 'g'));

-- level 16: ধরুন, কোনো সংসদ সদস্য মারা গেলে বা পদত্যাগ করলে সেই আসনে কী হয়?
UPDATE questions SET prompt_bn = 'ধরুন, কোনো সংসদ সদস্য মারা গেলে বা পদত্যাগ করলে সেই আসনে কী হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কোনো সংসদ সদস্য মারা গেলে বা পদত্যাগ করলে সেই আসনে কী হয়?'), '\s+', ' ', 'g'));

-- level 16: সংসদ ও নির্বাচনের সংখ্যা আর তার অর্থ মেলান।
UPDATE questions SET prompt_bn = 'সংসদ ও নির্বাচনের সংখ্যা আর তার অর্থ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংসদ ও নির্বাচনের সংখ্যা আর তার অর্থ মেলাও।'), '\s+', ' ', 'g'));

-- level 16: নির্বাচনী কর্মকর্তা আর তাঁর দায়িত্ব মেলান।
UPDATE questions SET prompt_bn = 'নির্বাচনী কর্মকর্তা আর তাঁর দায়িত্ব মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নির্বাচনী কর্মকর্তা আর তাঁর দায়িত্ব মেলাও।'), '\s+', ' ', 'g'));

-- level 16: সংসদ বিষয়ক অনুচ্ছেদ আর বিষয় মেলান।
UPDATE questions SET prompt_bn = 'সংসদ বিষয়ক অনুচ্ছেদ আর বিষয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংসদ বিষয়ক অনুচ্ছেদ আর বিষয় মেলাও।'), '\s+', ' ', 'g'));

-- level 16: পদ আর তাঁর কাজ মেলান।
UPDATE questions SET prompt_bn = 'পদ আর তাঁর কাজ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পদ আর তাঁর কাজ মেলাও।'), '\s+', ' ', 'g'));

-- level 17: রাষ্ট্রপতির মেয়াদ কত বছর?
UPDATE questions SET explanation_bn = '৫০ অনুচ্ছেদ: দায়িত্ব নেওয়ার দিন থেকে ৫ বছর।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাষ্ট্রপতির মেয়াদ কত বছর?'), '\s+', ' ', 'g'));

-- level 17: রাষ্ট্রপতি হতে বয়স কমপক্ষে কত?
UPDATE questions SET prompt_bn = 'রাষ্ট্রপতি হতে বয়স কমপক্ষে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাষ্ট্রপতি হতে ন্যূনতম বয়স কত?'), '\s+', ' ', 'g'));

-- level 17: মন্ত্রণালয়ের পদগুলো ওপর থেকে নিচে সাজান।
UPDATE questions SET prompt_bn = 'মন্ত্রণালয়ের পদগুলো ওপর থেকে নিচে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মন্ত্রণালয়ের পদগুলো ওপর থেকে নিচে সাজাও।'), '\s+', ' ', 'g'));

-- level 17: বিসিএস পরীক্ষার ধাপগুলো ক্রমানুসারে সাজান।
UPDATE questions SET prompt_bn = 'বিসিএস পরীক্ষার ধাপগুলো ক্রমানুসারে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বিসিএস পরীক্ষার ধাপগুলো ক্রমানুসারে সাজাও।'), '\s+', ' ', 'g'));

-- level 17: প্রশাসনিক এলাকা বড় থেকে ছোট সাজান।
UPDATE questions SET prompt_bn = 'প্রশাসনিক এলাকা বড় থেকে ছোট সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রশাসনিক এলাকা বড় থেকে ছোট সাজাও।'), '\s+', ' ', 'g'));

-- level 17: এলাকা আর তার প্রশাসনিক প্রধান মেলান।
UPDATE questions SET prompt_bn = 'এলাকা আর তার প্রশাসনিক প্রধান মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এলাকা আর তার প্রশাসনিক প্রধান মেলাও।'), '\s+', ' ', 'g'));

-- level 17: প্রতিষ্ঠান আর সংবিধানের অনুচ্ছেদ মেলান।
UPDATE questions SET prompt_bn = 'প্রতিষ্ঠান আর সংবিধানের অনুচ্ছেদ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রতিষ্ঠান আর সংবিধানের অনুচ্ছেদ মেলাও।'), '\s+', ' ', 'g'));

-- level 17: প্রতিটি সরকারি দপ্তরে অভিযোগ নেওয়ার জন্য কোন কর্মকর্তা মনোনীত থাকেন?
UPDATE questions SET prompt_bn = 'প্রতিটি সরকারি দপ্তরে অভিযোগ নেওয়ার জন্য কোন কর্মকর্তা মনোনীত থাকেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রতিটি সরকারি দপ্তরে অভিযোগ গ্রহণের জন্য কোন কর্মকর্তা মনোনীত থাকেন?'), '\s+', ' ', 'g'));

-- level 17: সরকারি দপ্তরে শুদ্ধাচার চর্চার জন্য কোন কৌশল নেওয়া হয় ২০১২ সালে?
UPDATE questions SET prompt_bn = 'সরকারি দপ্তরে শুদ্ধাচার চর্চার জন্য কোন কৌশল নেওয়া হয় ২০১২ সালে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সরকারি দপ্তরে শুদ্ধাচার চর্চার জন্য কোন কৌশল গ্রহণ করা হয় ২০১২ সালে?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, উপজেলায় সরকারি সেবা পেতে দেরি হচ্ছে। উপজেলা প্রশাসনের প্রধান হিসেবে কাকে জানাবেন?
UPDATE questions SET prompt_bn = 'ধরুন, উপজেলায় সরকারি সেবা পেতে দেরি হচ্ছে। উপজেলা প্রশাসনের প্রধান হিসেবে কাকে জানাবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: উপজেলায় সরকারি সেবা পেতে দেরি হচ্ছে। উপজেলা প্রশাসনের প্রধান হিসেবে কাকে জানাবেন?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, একটি সরকারি অফিসে সেবার জন্য ঘুষ চাওয়া হলো। কোন প্রতিষ্ঠানে জানাবেন?
UPDATE questions SET prompt_bn = 'ধরুন, একটি সরকারি অফিসে সেবার জন্য ঘুষ চাওয়া হলো। কোন প্রতিষ্ঠানে জানাবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: একটি সরকারি অফিসে সেবার জন্য ঘুষ চাওয়া হলো। কোন প্রতিষ্ঠানে জানাবেন?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, স্নাতক পাস তানিয়া প্রশাসন ক্যাডারে যোগ দিতে চান। তাঁকে কোন পরীক্ষা দিতে হবে?
UPDATE questions SET prompt_bn = 'ধরুন, স্নাতক পাস তানিয়া প্রশাসন ক্যাডারে যোগ দিতে চান। তাঁকে কোন পরীক্ষা দিতে হবে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: স্নাতক পাস তানিয়া প্রশাসন ক্যাডারে যোগ দিতে চান। তাঁকে কোন পরীক্ষা দিতে হবে?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, জেলায় বন্যার ত্রাণ বিতরণ সমন্বয় করেন কে?
UPDATE questions SET prompt_bn = 'ধরুন, জেলায় বন্যার ত্রাণ বিতরণ সমন্বয় করেন কে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: জেলায় বন্যার ত্রাণ বিতরণ সমন্বয় করেন কে?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, বাণিজ্যিক ব্যাংকের নিয়ম মানা হচ্ছে কি না দেখে কে?
UPDATE questions SET prompt_bn = 'ধরুন, বাণিজ্যিক ব্যাংকের নিয়ম মানা হচ্ছে কি না দেখে কে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: বাণিজ্যিক ব্যাংকের নিয়ম মানা হচ্ছে কি না দেখে কে?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, কারখানার মালিক ভ্যাট দিতে চান। কোন প্রতিষ্ঠানে নিবন্ধন করবেন?
UPDATE questions SET prompt_bn = 'ধরুন, কারখানার মালিক ভ্যাট দিতে চান। কোন প্রতিষ্ঠানে নিবন্ধন করবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কারখানার মালিক ভ্যাট দিতে চান। কোন প্রতিষ্ঠানে নিবন্ধন করবেন?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, বিদেশে বাংলাদেশের দূতাবাসে পাসপোর্ট সেবা নিতে হলে দূতাবাস কোন মন্ত্রণালয়ের অধীন?
UPDATE questions SET prompt_bn = 'ধরুন, বিদেশে বাংলাদেশের দূতাবাসে পাসপোর্ট সেবা নিতে হলে দূতাবাস কোন মন্ত্রণালয়ের অধীন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: বিদেশে বাংলাদেশের দূতাবাসে পাসপোর্ট সেবা নিতে হলে দূতাবাস কোন মন্ত্রণালয়ের অধীন?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, জেলা সদর হাসপাতালের সেবা নিয়ে অভিযোগ। জেলার স্বাস্থ্য বিভাগের প্রধান কে?
UPDATE questions SET prompt_bn = 'ধরুন, জেলা সদর হাসপাতালের সেবা নিয়ে অভিযোগ। জেলার স্বাস্থ্য বিভাগের প্রধান কে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: জেলা সদর হাসপাতালের সেবা নিয়ে অভিযোগ। জেলার স্বাস্থ্য বিভাগের প্রধান কে?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, গণনাকারী এসে পরিবারের সদস্যসংখ্যা জানতে চাইলেন। এটা কোন কাজের অংশ?
UPDATE questions SET prompt_bn = 'ধরুন, গণনাকারী এসে পরিবারের সদস্যসংখ্যা জানতে চাইলেন। এটা কোন কাজের অংশ?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: গণনাকারী এসে পরিবারের সদস্যসংখ্যা জানতে চাইলেন। এটা কোন কাজের অংশ?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, একটি বড় সেতু প্রকল্প চূড়ান্ত অনুমোদন পেল প্রধানমন্ত্রীর সভাপতিত্বে কোন সভায়?
UPDATE questions SET prompt_bn = 'ধরুন, একটি বড় সেতু প্রকল্প চূড়ান্ত অনুমোদন পেল প্রধানমন্ত্রীর সভাপতিত্বে কোন সভায়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: একটি বড় সেতু প্রকল্প চূড়ান্ত অনুমোদন পেল প্রধানমন্ত্রীর সভাপতিত্বে কোন সভায়?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, সংসদ অধিবেশন নেই, কিন্তু জরুরি আইন দরকার। রাষ্ট্রপতি কী করতে পারেন?
UPDATE questions SET prompt_bn = 'ধরুন, সংসদ অধিবেশন নেই, কিন্তু জরুরি আইন দরকার। রাষ্ট্রপতি কী করতে পারেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: সংসদ অধিবেশন নেই, কিন্তু জরুরি আইন দরকার। রাষ্ট্রপতি কী করতে পারেন?'), '\s+', ' ', 'g'));

-- level 17: ধরুন, মহাহিসাব-নিরীক্ষকের প্রতিবেদনে একটি মন্ত্রণালয়ের অনিয়ম ধরা পড়ল। সংসদের কোন কমিটি এটি খতিয়ে দেখে?
UPDATE questions SET prompt_bn = 'ধরুন, মহাহিসাব-নিরীক্ষকের প্রতিবেদনে একটি মন্ত্রণালয়ের অনিয়ম ধরা পড়ল। সংসদের কোন কমিটি এটি খতিয়ে দেখে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: মহাহিসাব-নিরীক্ষকের প্রতিবেদনে একটি মন্ত্রণালয়ের অনিয়ম ধরা পড়ল। সংসদের কোন কমিটি এটি খতিয়ে দেখে?'), '\s+', ' ', 'g'));

-- level 17: কাজ আর মন্ত্রণালয় মেলান।
UPDATE questions SET prompt_bn = 'কাজ আর মন্ত্রণালয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('কাজ আর মন্ত্রণালয় মেলাও।'), '\s+', ' ', 'g'));

-- level 17: পদ আর সংক্ষিপ্ত নাম মেলান।
UPDATE questions SET prompt_bn = 'পদ আর সংক্ষিপ্ত নাম মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পদ আর সংক্ষিপ্ত নাম মেলাও।'), '\s+', ' ', 'g'));

-- level 17: প্রতিষ্ঠান আর তার কাজ মেলান।
UPDATE questions SET prompt_bn = 'প্রতিষ্ঠান আর তার কাজ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রতিষ্ঠান আর তার কাজ মেলাও।'), '\s+', ' ', 'g'));

-- level 18: নজরুল কোন সালে জন্ম নেন?
UPDATE questions SET prompt_bn = 'নজরুল কোন সালে জন্ম নেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নজরুল কোন সালে জন্মগ্রহণ করেন?'), '\s+', ' ', 'g'));

-- level 18: 'মহাশ্মশান' মহাকাব্য কে লিখেছেন?
UPDATE questions SET prompt_bn = '''মহাশ্মশান'' মহাকাব্য কে লিখেছেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('''মহাশ্মশান'' মহাকাব্যের রচয়িতা কে?'), '\s+', ' ', 'g'));

-- level 18: ইউনেস্কোর অস্পৃশ্য ঐতিহ্যের তালিকায় ওঠার ক্রমে সাজান।
UPDATE questions SET prompt_bn = 'ইউনেস্কোর অস্পৃশ্য ঐতিহ্যের তালিকায় ওঠার ক্রমে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনেস্কোর অস্পৃশ্য ঐতিহ্যের তালিকায় ওঠার ক্রমে সাজাও।'), '\s+', ' ', 'g'));

-- level 18: ঐতিহ্য আর ইউনেস্কো তালিকাভুক্তির বছর মেলান।
UPDATE questions SET prompt_bn = 'ঐতিহ্য আর ইউনেস্কো তালিকাভুক্তির বছর মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঐতিহ্য আর ইউনেস্কো তালিকাভুক্তির বছর মেলাও।'), '\s+', ' ', 'g'));

-- level 18: পূর্ববঙ্গে তৈরি প্রথম পূর্ণদৈর্ঘ্য বাংলা সবাক চলচ্চিত্র কোনটি?
UPDATE questions SET prompt_bn = 'পূর্ববঙ্গে তৈরি প্রথম পূর্ণদৈর্ঘ্য বাংলা সবাক চলচ্চিত্র কোনটি?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পূর্ববঙ্গে নির্মিত প্রথম পূর্ণদৈর্ঘ্য বাংলা সবাক চলচ্চিত্র কোনটি?'), '\s+', ' ', 'g'));

-- level 18: লেখক আর উপাধি মেলান।
UPDATE questions SET prompt_bn = 'লেখক আর উপাধি মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('লেখক আর উপাধি মেলাও।'), '\s+', ' ', 'g'));

-- level 18: বই আর লেখক মেলান।
UPDATE questions SET prompt_bn = 'বই আর লেখক মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বই আর লেখক মেলাও।'), '\s+', ' ', 'g'));

-- level 18: লোকগান আর অঞ্চল বা বিষয় মেলান।
UPDATE questions SET prompt_bn = 'লোকগান আর অঞ্চল বা বিষয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('লোকগান আর অঞ্চল বা বিষয় মেলাও।'), '\s+', ' ', 'g'));

-- level 18: জেলা আর বিখ্যাত মিষ্টি মেলান।
UPDATE questions SET prompt_bn = 'জেলা আর বিখ্যাত মিষ্টি মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 18 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জেলা আর বিখ্যাত মিষ্টি মেলাও।'), '\s+', ' ', 'g'));

-- level 19: রিট আর তার কাজ মেলান।
UPDATE questions SET prompt_bn = 'রিট আর তার কাজ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রিট আর তার কাজ মেলাও।'), '\s+', ' ', 'g'));

-- level 19: দেওয়ানি আদালতের বিচারকের পদগুলো নিচ থেকে ওপরে সাজান।
UPDATE questions SET prompt_bn = 'দেওয়ানি আদালতের বিচারকের পদগুলো নিচ থেকে ওপরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('দেওয়ানি আদালতের বিচারকের পদগুলো নিচ থেকে ওপরে সাজাও।'), '\s+', ' ', 'g'));

-- level 19: ধারা আর বিষয় মেলান।
UPDATE questions SET prompt_bn = 'ধারা আর বিষয় মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ধারা আর বিষয় মেলাও।'), '\s+', ' ', 'g'));

-- level 19: ব্রিটিশ আমলের চারটি আইন আর তাদের সাল মেলান।
UPDATE questions SET prompt_bn = 'ব্রিটিশ আমলের চারটি আইন আর তাদের সাল মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ব্রিটিশ আমলের চারটি আইন আর তাদের সাল মেলাও।'), '\s+', ' ', 'g'));

-- level 19: একটি ফৌজদারি মামলার সাধারণ ধাপগুলো সাজান।
UPDATE questions SET prompt_bn = 'একটি ফৌজদারি মামলার সাধারণ ধাপগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('একটি ফৌজদারি মামলার সাধারণ ধাপগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 19: ধরুন, রাস্তায় মোবাইল ছিনতাই হলো। প্রথমে কোথায় জানাবেন?
UPDATE questions SET prompt_bn = 'ধরুন, রাস্তায় মোবাইল ছিনতাই হলো। প্রথমে কোথায় জানাবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: রাস্তায় মোবাইল ছিনতাই হলো। প্রথমে কোথায় জানাবেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, জাতীয় পরিচয়পত্র হারিয়ে গেছে। নতুন কপির জন্য আগে থানায় কী করবেন?
UPDATE questions SET prompt_bn = 'ধরুন, জাতীয় পরিচয়পত্র হারিয়ে গেছে। নতুন কপির জন্য আগে থানায় কী করবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: জাতীয় পরিচয়পত্র হারিয়ে গেছে। নতুন কপির জন্য আগে থানায় কী করবেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, স্বামী ভরণপোষণ দিচ্ছেন না। স্ত্রী কোন আদালতে মামলা করবেন?
UPDATE questions SET prompt_bn = 'ধরুন, স্বামী ভরণপোষণ দিচ্ছেন না। স্ত্রী কোন আদালতে মামলা করবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: স্বামী ভরণপোষণ দিচ্ছেন না। স্ত্রী কোন আদালতে মামলা করবেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, প্রতিবেশীর গরু ফসল খেয়ে ফেলেছে, ক্ষতি সামান্য। দ্রুত মীমাংসার জন্য কোথায় যাবেন?
UPDATE questions SET prompt_bn = 'ধরুন, প্রতিবেশীর গরু ফসল খেয়ে ফেলেছে, ক্ষতি সামান্য। দ্রুত মীমাংসার জন্য কোথায় যাবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: প্রতিবেশীর গরু ফসল খেয়ে ফেলেছে, ক্ষতি সামান্য। দ্রুত মীমাংসার জন্য কোথায় যাবেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, কারখানা মালিক বকেয়া মজুরি দিচ্ছেন না। শ্রমিক কোন আদালতে যাবেন?
UPDATE questions SET prompt_bn = 'ধরুন, কারখানা মালিক বকেয়া মজুরি দিচ্ছেন না। শ্রমিক কোন আদালতে যাবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কারখানা মালিক বকেয়া মজুরি দিচ্ছেন না। শ্রমিক কোন আদালতে যাবেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, ফেসবুকে কেউ ভুয়া আইডি খুলে হয়রানি করছে। বিচার কোন ট্রাইব্যুনালে?
UPDATE questions SET prompt_bn = 'ধরুন, ফেসবুকে কেউ ভুয়া আইডি খুলে হয়রানি করছে। বিচার কোন ট্রাইব্যুনালে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: ফেসবুকে কেউ ভুয়া আইডি খুলে হয়রানি করছে। বিচার কোন ট্রাইব্যুনালে?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, জমির সীমানা নিয়ে বিরোধ, ভাই আদালতে যেতে চান। কোন ধরনের মামলা হবে?
UPDATE questions SET prompt_bn = 'ধরুন, জমির সীমানা নিয়ে বিরোধ, ভাই আদালতে যেতে চান। কোন ধরনের মামলা হবে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: জমির সীমানা নিয়ে বিরোধ, ভাই আদালতে যেতে চান। কোন ধরনের মামলা হবে?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, কাউকে বিনা কারণে আটকে রাখা হয়েছে, পরিবার তাঁর খোঁজ চায়। কোন আদালতে রিট করা যায়?
UPDATE questions SET prompt_bn = 'ধরুন, কাউকে বিনা কারণে আটকে রাখা হয়েছে, পরিবার তাঁর খোঁজ চায়। কোন আদালতে রিট করা যায়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: কাউকে বিনা কারণে আটকে রাখা হয়েছে, পরিবার তাঁর খোঁজ চায়। কোন আদালতে রিট করা যায়?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, একজন কিশোর মারামারির মামলায় অভিযুক্ত, বয়স ১৬। তার বিচার কোথায় হবে?
UPDATE questions SET prompt_bn = 'ধরুন, একজন কিশোর মারামারির মামলায় অভিযুক্ত, বয়স ১৬। তার বিচার কোথায় হবে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: একজন কিশোর মারামারির মামলায় অভিযুক্ত, বয়স ১৬। তার বিচার কোথায় হবে?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, থানা এজাহার নিতে চাইছে না। ভুক্তভোগী সরাসরি কোথায় নালিশ করতে পারেন?
UPDATE questions SET prompt_bn = 'ধরুন, থানা এজাহার নিতে চাইছে না। ভুক্তভোগী সরাসরি কোথায় নালিশ করতে পারেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: থানা এজাহার নিতে চাইছে না। ভুক্তভোগী সরাসরি কোথায় নালিশ করতে পারেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, ব্যাংক ঋণখেলাপির বিরুদ্ধে টাকা আদায়ের মামলা করবে। কোন আদালতে?
UPDATE questions SET prompt_bn = 'ধরুন, ব্যাংক ঋণখেলাপির বিরুদ্ধে টাকা আদায়ের মামলা করবে। কোন আদালতে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: ব্যাংক ঋণখেলাপির বিরুদ্ধে টাকা আদায়ের মামলা করবে। কোন আদালতে?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, বিচ্ছেদের পর সন্তান কার কাছে থাকবে, তা নিয়ে বিরোধ। কোন আদালত?
UPDATE questions SET prompt_bn = 'ধরুন, বিচ্ছেদের পর সন্তান কার কাছে থাকবে, তা নিয়ে বিরোধ। কোন আদালত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: বিচ্ছেদের পর সন্তান কার কাছে থাকবে, তা নিয়ে বিরোধ। কোন আদালত?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, একজন সরকারি কর্মচারীকে অন্যায়ভাবে পদোন্নতি থেকে বাদ দেওয়া হলো। তিনি কোথায় প্রতিকার চাইবেন?
UPDATE questions SET prompt_bn = 'ধরুন, একজন সরকারি কর্মচারীকে অন্যায়ভাবে পদোন্নতি থেকে বাদ দেওয়া হলো। তিনি কোথায় প্রতিকার চাইবেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: একজন সরকারি কর্মচারীকে অন্যায়ভাবে পদোন্নতি থেকে বাদ দেওয়া হলো। তিনি কোথায় প্রতিকার চাইবেন?'), '\s+', ' ', 'g'));

-- level 19: ধরুন, আসামি জেলা ম্যাজিস্ট্রেট আদালতে জামিন পাননি। তিনি পরের ধাপে কোথায় জামিন চাইতে পারেন?
UPDATE questions SET prompt_bn = 'ধরুন, আসামি জেলা ম্যাজিস্ট্রেট আদালতে জামিন পাননি। তিনি পরের ধাপে কোথায় জামিন চাইতে পারেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পরিস্থিতি: আসামি জেলা ম্যাজিস্ট্রেট আদালতে জামিন পাননি। তিনি পরের ধাপে কোথায় জামিন চাইতে পারেন?'), '\s+', ' ', 'g'));

-- level 19: বিরোধ আর আদালত মেলান।
UPDATE questions SET prompt_bn = 'বিরোধ আর আদালত মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বিরোধ আর আদালত মেলাও।'), '\s+', ' ', 'g'));

-- level 19: শব্দ আর অর্থ মেলান।
UPDATE questions SET prompt_bn = 'শব্দ আর অর্থ মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('শব্দ আর অর্থ মেলাও।'), '\s+', ' ', 'g'));

-- level 19: মামলার পক্ষ আর নাম মেলান।
UPDATE questions SET prompt_bn = 'মামলার পক্ষ আর নাম মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 19 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মামলার পক্ষ আর নাম মেলাও।'), '\s+', ' ', 'g'));

-- level 20: পাহাড়পুরের সোমপুর মহাবিহার কোন পাল রাজার আমলে তৈরি বলে ধরা হয়?
UPDATE questions SET prompt_bn = 'পাহাড়পুরের সোমপুর মহাবিহার কোন পাল রাজার আমলে তৈরি বলে ধরা হয়?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পাহাড়পুরের সোমপুর মহাবিহার কোন পাল রাজার আমলে নির্মিত বলে ধরা হয়?'), '\s+', ' ', 'g'));

-- level 20: ব্রিটিশ আমলের ঘটনাগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'ব্রিটিশ আমলের ঘটনাগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ব্রিটিশ আমলের ঘটনাগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

-- level 20: পাকিস্তান আমলের ঘটনাগুলো সাজান।
UPDATE questions SET prompt_bn = 'পাকিস্তান আমলের ঘটনাগুলো সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('পাকিস্তান আমলের ঘটনাগুলো সাজাও।'), '\s+', ' ', 'g'));

-- level 20: বাল্যবিবাহ নিরোধ আইনে ছেলে ও মেয়ের বিয়ের সর্বনিম্ন বয়সের পার্থক্য কত বছর?
UPDATE questions SET prompt_bn = 'বাল্যবিবাহ নিরোধ আইনে ছেলে ও মেয়ের বিয়ের সর্বনিম্ন বয়সের পার্থক্য কত বছর?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বাল্যবিবাহ নিরোধ আইনে ছেলে ও মেয়ের বিয়ের ন্যূনতম বয়সের পার্থক্য কত বছর?'), '\s+', ' ', 'g'));

-- level 20: সংসদ নির্বাচনে ভোট দিতে আর প্রার্থী হতে সর্বনিম্ন বয়স যথাক্রমে কত?
UPDATE questions SET prompt_bn = 'সংসদ নির্বাচনে ভোট দিতে আর প্রার্থী হতে সর্বনিম্ন বয়স যথাক্রমে কত?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংসদ নির্বাচনে ভোট দিতে আর প্রার্থী হতে ন্যূনতম বয়স যথাক্রমে কত?'), '\s+', ' ', 'g'));

-- level 20: রাষ্ট্রপতিকে অভিশংসনের প্রস্তাব পাস করতে ৩৫০ সদস্যের সংসদে সর্বনিম্ন কতজনের ভোট লাগে?
UPDATE questions SET prompt_bn = 'রাষ্ট্রপতিকে অভিশংসনের প্রস্তাব পাস করতে ৩৫০ সদস্যের সংসদে সর্বনিম্ন কতজনের ভোট লাগে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('রাষ্ট্রপতিকে অভিশংসনের প্রস্তাব পাস করতে ৩৫০ সদস্যের সংসদে ন্যূনতম কতজনের ভোট লাগে?'), '\s+', ' ', 'g'));

-- level 20: স্থাপনা আর জেলা মেলান।
UPDATE questions SET prompt_bn = 'স্থাপনা আর জেলা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('স্থাপনা আর জেলা মেলাও।'), '\s+', ' ', 'g'));

-- level 20: হটলাইন আর সংস্থা মেলান।
UPDATE questions SET prompt_bn = 'হটলাইন আর সংস্থা মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('হটলাইন আর সংস্থা মেলাও।'), '\s+', ' ', 'g'));

-- level 20: বিরোধ আর কোথায় যাবেন মেলান।
UPDATE questions SET prompt_bn = 'বিরোধ আর কোথায় যাবেন মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('বিরোধ আর কোথায় যাবেন মেলাও।'), '\s+', ' ', 'g'));

-- level 20: ঘটনা আর বছর মেলান।
UPDATE questions SET prompt_bn = 'ঘটনা আর বছর মেলান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ঘটনা আর বছর মেলাও।'), '\s+', ' ', 'g'));

-- level 20: এই যুগগুলো আগে থেকে পরে সাজান।
UPDATE questions SET prompt_bn = 'এই যুগগুলো আগে থেকে পরে সাজান।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 20 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('এই যুগগুলো আগে থেকে পরে সাজাও।'), '\s+', ' ', 'g'));

COMMIT;
