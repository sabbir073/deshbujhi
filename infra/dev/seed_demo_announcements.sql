-- Demo messages for the inbox behind the bell on the home screen. Safe to run again.
DELETE FROM announcements WHERE created_by IS NULL AND user_id IS NULL;

INSERT INTO announcements (kind, title_bn, title_en, summary_bn, summary_en, body_bn, body_en, action, popup, publish_at) VALUES
('levels', '৩টি নতুন লেভেল!', '3 new levels!',
 'ভূমি, কর ও পাসপোর্ট নিয়ে নতুন লেভেল খুলেছে।', 'New levels on land, tax and passports are open.',
 'ভূমি অফিস, আয়কর আর পাসপোর্ট নিয়ে ৩টি নতুন লেভেল যোগ হয়েছে। প্রতিটি লেভেলে ৫টি রাউন্ড, আগের মতোই ১০টির মধ্যে ৯টি ঠিক হলে পাস।',
 'Three new levels on the land office, income tax and passports have been added. Each has 5 rounds, and 9 right out of 10 still passes.',
 'play', true, now() - interval '1 hour'),
('event', 'বিজয় দিবসের বিশেষ কুইজ', 'Victory Day special quiz',
 '১৬ ডিসেম্বর সারাদিন। সীমিত ব্যাজ জিতে নিন।', 'All day on 16 December. Win the limited badge.',
 '১৬ ডিসেম্বর সারাদিন মুক্তিযুদ্ধ ও বিজয় নিয়ে বিশেষ কুইজ চলবে। অংশ নিলেই বিজয় দিবসের সীমিত ব্যাজ, আর ভালো করলে বাড়তি কয়েন।',
 'On 16 December a special quiz on the Liberation War and victory runs all day. Taking part earns the limited Victory Day badge, and a good score earns extra coins.',
 'reminder', false, now() - interval '1 day'),
('maintenance', 'শুক্রবার রাতে রক্ষণাবেক্ষণ', 'Maintenance on Friday night',
 'রাত ২টা থেকে ২:৩০ পর্যন্ত অ্যাপ বন্ধ থাকবে।', 'The app will be closed from 2:00 to 2:30 at night.',
 'শুক্রবার রাত ২টা থেকে ২:৩০ পর্যন্ত সার্ভারের কাজ চলবে। এই সময়ে খেলা যাবে না, তবে আপনার ধারা ভাঙবে না।',
 'Server work runs from 2:00 to 2:30 on Friday night. You cannot play during that time, but your streak will not break.',
 NULL, false, now() - interval '2 days'),
('news', 'আপনাদের রিপোর্টে ১২টি প্রশ্ন ঠিক হয়েছে', '12 questions fixed thanks to your reports',
 'ভুল ধরিয়ে দেওয়ার জন্য ধন্যবাদ।', 'Thank you for pointing out the mistakes.',
 'গত সপ্তাহে খেলোয়াড়দের রিপোর্ট দেখে ১২টি প্রশ্নের ভাষা ও সূত্র ঠিক করা হয়েছে। কোনো প্রশ্নে ভুল পেলে রিভিউ পাতার পতাকা চিহ্নে চাপুন।',
 'Last week 12 questions had their wording and sources fixed after players reported them. If you find a mistake, tap the flag on the review page.',
 NULL, false, now() - interval '5 days');
