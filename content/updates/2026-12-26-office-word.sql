-- 16 questions reworded into everyday Bangla (দপ্তর becomes অফিস outside official names). Facts and answers are unchanged.
-- Each question is found by its level number and old text. Safe to run twice:
-- a question already reworded no longer matches its old text.

BEGIN;

-- level 2: চাইল্ড হেল্পলাইন ১০৯৮ কোন সরকারি অফিসের তত্ত্বাবধানে চলে?
UPDATE questions SET prompt_bn = 'চাইল্ড হেল্পলাইন ১০৯৮ কোন সরকারি অফিসের তত্ত্বাবধানে চলে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 2 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('চাইল্ড হেল্পলাইন ১০৯৮ কোন সরকারি দপ্তরের তত্ত্বাবধানে চলে?'), '\s+', ' ', 'g'));

-- level 6: সারা দেশের জন্ম ও মৃত্যু নিবন্ধন কেন্দ্রীয়ভাবে দেখে কোন অফিস?
UPDATE questions SET prompt_bn = 'সারা দেশের জন্ম ও মৃত্যু নিবন্ধন কেন্দ্রীয়ভাবে দেখে কোন অফিস?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 6 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সারা দেশের জন্ম ও মৃত্যু নিবন্ধন কেন্দ্রীয়ভাবে দেখে কোন দপ্তর?'), '\s+', ' ', 'g'));

-- level 8: উপজেলা পর্যায়ের সরকারি অফিসগুলোর কাজ সমন্বয়ে শীর্ষ সরকারি কর্মকর্তা কে?
UPDATE questions SET prompt_bn = 'উপজেলা পর্যায়ের সরকারি অফিসগুলোর কাজ সমন্বয়ে শীর্ষ সরকারি কর্মকর্তা কে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('উপজেলা পর্যায়ের সরকারি দপ্তরগুলোর কাজ সমন্বয়ে শীর্ষ সরকারি কর্মকর্তা কে?'), '\s+', ' ', 'g'));

-- level 8: ইউনিয়ন পরিষদের বার্ষিক হিসাব শুধু সরকারি অফিসে জমা দিলেই হয়, জনগণকে জানানোর দরকার নেই।
UPDATE questions SET prompt_bn = 'ইউনিয়ন পরিষদের বার্ষিক হিসাব শুধু সরকারি অফিসে জমা দিলেই হয়, জনগণকে জানানোর দরকার নেই।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 8 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('ইউনিয়ন পরিষদের বার্ষিক হিসাব শুধু সরকারি দপ্তরে জমা দিলেই হয়, জনগণকে জানানোর দরকার নেই।'), '\s+', ' ', 'g'));

-- level 9: জুলাই-আগস্ট ২০২৪ এর ঘটনা নিয়ে তথ্যানুসন্ধান প্রতিবেদন প্রকাশ করে জাতিসংঘের কোন অফিস?
UPDATE questions SET prompt_bn = 'জুলাই-আগস্ট ২০২৪ এর ঘটনা নিয়ে তথ্যানুসন্ধান প্রতিবেদন প্রকাশ করে জাতিসংঘের কোন অফিস?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 9 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('জুলাই-আগস্ট ২০২৪ এর ঘটনা নিয়ে তথ্যানুসন্ধান প্রতিবেদন প্রকাশ করে জাতিসংঘের কোন দপ্তর?'), '\s+', ' ', 'g'));

-- level 10: সমুদ্রবন্দরে ১১ নম্বর সংকেত কী বোঝায়?
UPDATE question_items SET text_bn = 'আবহাওয়া অফিসের সঙ্গে যোগাযোগ বিচ্ছিন্ন' WHERE text_bn = 'আবহাওয়া দপ্তরের সঙ্গে যোগাযোগ বিচ্ছিন্ন' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 10 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সমুদ্রবন্দরে ১১ নম্বর সংকেত কী বোঝায়?'), '\s+', ' ', 'g'));

-- level 15: সরকারি অফিসের কাছে তথ্য চাওয়ার অধিকার দেয় কোন আইন?
UPDATE questions SET prompt_bn = 'সরকারি অফিসের কাছে তথ্য চাওয়ার অধিকার দেয় কোন আইন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সরকারি দপ্তরের কাছে তথ্য চাওয়ার অধিকার দেয় কোন আইন?'), '\s+', ' ', 'g'));

-- level 15: তথ্যের আবেদন কার কাছে করতে হয়?
UPDATE question_items SET text_bn = 'অফিসের দায়িত্বপ্রাপ্ত কর্মকর্তা' WHERE text_bn = 'দপ্তরের দায়িত্বপ্রাপ্ত কর্মকর্তা' AND question_id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('তথ্যের আবেদন কার কাছে করতে হয়?'), '\s+', ' ', 'g'));
UPDATE questions SET explanation_bn = 'প্রতিটি অফিসে তথ্য দেওয়ার জন্য দায়িত্বপ্রাপ্ত কর্মকর্তা থাকেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('তথ্যের আবেদন কার কাছে করতে হয়?'), '\s+', ' ', 'g'));

-- level 15: একাধিক অফিস থেকে তথ্য জোগাড় করতে হলে সময় কত পর্যন্ত বাড়তে পারে?
UPDATE questions SET prompt_bn = 'একাধিক অফিস থেকে তথ্য জোগাড় করতে হলে সময় কত পর্যন্ত বাড়তে পারে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('একাধিক দপ্তর থেকে তথ্য জোগাড় করতে হলে সময় কত পর্যন্ত বাড়তে পারে?'), '\s+', ' ', 'g'));

-- level 15: নাগরিক সরকারি অফিসের কাছে লিখিতভাবে তথ্য চাইতে পারেন।
UPDATE questions SET prompt_bn = 'নাগরিক সরকারি অফিসের কাছে লিখিতভাবে তথ্য চাইতে পারেন।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('নাগরিক সরকারি দপ্তরের কাছে লিখিতভাবে তথ্য চাইতে পারেন।'), '\s+', ' ', 'g'));

-- level 15: সরকারি অফিসের কাছে তথ্য চাওয়া অপরাধ।
UPDATE questions SET prompt_bn = 'সরকারি অফিসের কাছে তথ্য চাওয়া অপরাধ।', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 15 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সরকারি দপ্তরের কাছে তথ্য চাওয়া অপরাধ।'), '\s+', ' ', 'g'));

-- level 16: সংসদের প্রশাসনিক কাজ চালায় কোন অফিস?
UPDATE questions SET prompt_bn = 'সংসদের প্রশাসনিক কাজ চালায় কোন অফিস?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 16 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সংসদের প্রশাসনিক কাজ চালায় কোন দপ্তর?'), '\s+', ' ', 'g'));

-- level 17: মন্ত্রণালয়ের অধীনে মাঠপর্যায়ে কাজ বাস্তবায়ন করে সাধারণত কোন ধরনের অফিস?
UPDATE questions SET prompt_bn = 'মন্ত্রণালয়ের অধীনে মাঠপর্যায়ে কাজ বাস্তবায়ন করে সাধারণত কোন ধরনের অফিস?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('মন্ত্রণালয়ের অধীনে মাঠপর্যায়ে কাজ বাস্তবায়ন করে সাধারণত কোন ধরনের দপ্তর?'), '\s+', ' ', 'g'));

-- level 17: সব সরকারি অফিসের ওয়েবসাইট একসঙ্গে পাওয়া যায় কোন পোর্টালে?
UPDATE questions SET prompt_bn = 'সব সরকারি অফিসের ওয়েবসাইট একসঙ্গে পাওয়া যায় কোন পোর্টালে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সব সরকারি দপ্তরের ওয়েবসাইট একসঙ্গে পাওয়া যায় কোন পোর্টালে?'), '\s+', ' ', 'g'));

-- level 17: প্রতিটি সরকারি অফিসে অভিযোগ নেওয়ার জন্য কোন কর্মকর্তা মনোনীত থাকেন?
UPDATE questions SET prompt_bn = 'প্রতিটি সরকারি অফিসে অভিযোগ নেওয়ার জন্য কোন কর্মকর্তা মনোনীত থাকেন?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('প্রতিটি সরকারি দপ্তরে অভিযোগ নেওয়ার জন্য কোন কর্মকর্তা মনোনীত থাকেন?'), '\s+', ' ', 'g'));

-- level 17: সরকারি অফিসে শুদ্ধাচার চর্চার জন্য কোন কৌশল নেওয়া হয় ২০১২ সালে?
UPDATE questions SET prompt_bn = 'সরকারি অফিসে শুদ্ধাচার চর্চার জন্য কোন কৌশল নেওয়া হয় ২০১২ সালে?', updated_at = now() WHERE id IN (SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id WHERE l.number = 17 AND regexp_replace(btrim(q.prompt_bn), '\s+', ' ', 'g') = regexp_replace(btrim('সরকারি দপ্তরে শুদ্ধাচার চর্চার জন্য কোন কৌশল নেওয়া হয় ২০১২ সালে?'), '\s+', ' ', 'g'));

-- 11 office card lines reworded.
UPDATE offices SET summary_bn = 'উপজেলার নির্বাচিত পরিষদ: উন্নয়ন পরিকল্পনা ও সরকারি অফিসের সমন্বয়' WHERE key = 'upazila_parishad' AND summary_bn = 'উপজেলার নির্বাচিত পরিষদ: উন্নয়ন পরিকল্পনা ও সরকারি দপ্তরের সমন্বয়';
UPDATE offices SET does_bn = array_replace(does_bn, 'উপজেলার সরকারি দপ্তরগুলোর কাজ সমন্বয় করে', 'উপজেলার সরকারি অফিসগুলোর কাজ সমন্বয় করে') WHERE key = 'uno_office' AND 'উপজেলার সরকারি দপ্তরগুলোর কাজ সমন্বয় করে' = ANY(does_bn);
UPDATE offices SET does_bn = array_replace(does_bn, 'সরকারি দপ্তরের দায়িত্বপ্রাপ্ত কর্মকর্তা সাধারণত ২০ কার্যদিবসে তথ্য দেবেন', 'সরকারি অফিসের দায়িত্বপ্রাপ্ত কর্মকর্তা সাধারণত ২০ কার্যদিবসে তথ্য দেবেন') WHERE key = 'information_commission' AND 'সরকারি দপ্তরের দায়িত্বপ্রাপ্ত কর্মকর্তা সাধারণত ২০ কার্যদিবসে তথ্য দেবেন' = ANY(does_bn);
UPDATE offices SET does_not_bn = array_replace(does_not_bn, 'আপনার হয়ে তথ্য খুঁজে দেয় না; আগে দপ্তরে আবেদন করতে হয়', 'আপনার হয়ে তথ্য খুঁজে দেয় না; আগে অফিসে আবেদন করতে হয়') WHERE key = 'information_commission' AND 'আপনার হয়ে তথ্য খুঁজে দেয় না; আগে দপ্তরে আবেদন করতে হয়' = ANY(does_not_bn);
UPDATE offices SET when_bn = array_replace(when_bn, 'আবেদন করেও সরকারি দপ্তর তথ্য না দিলে', 'আবেদন করেও সরকারি অফিস তথ্য না দিলে') WHERE key = 'information_commission' AND 'আবেদন করেও সরকারি দপ্তর তথ্য না দিলে' = ANY(when_bn);
UPDATE offices SET does_bn = array_replace(does_bn, 'জেলার সরকারি দপ্তরগুলোর কাজ সমন্বয় করে', 'জেলার সরকারি অফিসগুলোর কাজ সমন্বয় করে') WHERE key = 'dc_office' AND 'জেলার সরকারি দপ্তরগুলোর কাজ সমন্বয় করে' = ANY(does_bn);
UPDATE offices SET does_bn = array_replace(does_bn, 'সরকারি দপ্তরের আয়-ব্যয়ের হিসাব নিরীক্ষা করে', 'সরকারি অফিসের আয়-ব্যয়ের হিসাব নিরীক্ষা করে') WHERE key = 'auditor_general' AND 'সরকারি দপ্তরের আয়-ব্যয়ের হিসাব নিরীক্ষা করে' = ANY(does_bn);
UPDATE offices SET reach_bn = 'অনলাইনে, সারা দেশের সরকারি অফিসের জন্য' WHERE key = 'grievance_redress_grs' AND reach_bn = 'অনলাইনে, সারা দেশের সরকারি দপ্তরের জন্য';
UPDATE offices SET does_bn = array_replace(does_bn, 'যেকোনো সরকারি দপ্তরের সেবা নিয়ে অনলাইনে অভিযোগ নেয়', 'যেকোনো সরকারি অফিসের সেবা নিয়ে অনলাইনে অভিযোগ নেয়') WHERE key = 'grievance_redress_grs' AND 'যেকোনো সরকারি দপ্তরের সেবা নিয়ে অনলাইনে অভিযোগ নেয়' = ANY(does_bn);
UPDATE offices SET does_bn = array_replace(does_bn, 'অভিযোগ দপ্তরের অভিযোগ নিষ্পত্তি কর্মকর্তার কাছে যায়', 'অভিযোগ অফিসের অভিযোগ নিষ্পত্তি কর্মকর্তার কাছে যায়') WHERE key = 'grievance_redress_grs' AND 'অভিযোগ দপ্তরের অভিযোগ নিষ্পত্তি কর্মকর্তার কাছে যায়' = ANY(does_bn);
UPDATE offices SET when_bn = array_replace(when_bn, 'কোনো সরকারি দপ্তরে সেবা না পেলে বা হয়রানির শিকার হলে', 'কোনো সরকারি অফিসে সেবা না পেলে বা হয়রানির শিকার হলে') WHERE key = 'grievance_redress_grs' AND 'কোনো সরকারি দপ্তরে সেবা না পেলে বা হয়রানির শিকার হলে' = ANY(when_bn);

COMMIT;
