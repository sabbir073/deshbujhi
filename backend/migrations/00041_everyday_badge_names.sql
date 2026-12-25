-- +goose Up
-- The badges of a streak use the word the app uses. A name the team has changed stays.
UPDATE badges SET title_bn = '৭ দিনের স্ট্রিক' WHERE key = 'streak_7' AND title_bn = '৭ দিনের ধারা';
UPDATE badges SET title_bn = '৩০ দিনের স্ট্রিক' WHERE key = 'streak_30' AND title_bn = '৩০ দিনের ধারা';
UPDATE badges SET title_bn = 'পারফেক্ট রাউন্ড' WHERE key = 'perfect_round' AND title_bn = 'নিখুঁত রাউন্ড';

-- +goose Down
UPDATE badges SET title_bn = '৭ দিনের ধারা' WHERE key = 'streak_7' AND title_bn = '৭ দিনের স্ট্রিক';
UPDATE badges SET title_bn = '৩০ দিনের ধারা' WHERE key = 'streak_30' AND title_bn = '৩০ দিনের স্ট্রিক';
UPDATE badges SET title_bn = 'নিখুঁত রাউন্ড' WHERE key = 'perfect_round' AND title_bn = 'পারফেক্ট রাউন্ড';
