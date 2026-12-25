-- +goose Up
-- The map of light: every district shines with the right answers of the players who are in it
-- now. A player carries one lifetime total, so moving takes the whole of it along.
ALTER TABLE profiles
    ADD COLUMN light_total integer NOT NULL DEFAULT 0 CHECK (light_total >= 0);

CREATE INDEX profiles_light_idx ON profiles (district_id) INCLUDE (light_total) WHERE light_total > 0;

-- The questions a player gave light with on their last day of play. A question counts once a day.
CREATE TABLE light_days (
    user_id      uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    day          date   NOT NULL,
    question_ids uuid[] NOT NULL
);

-- The districts that got light on a day. A district stays marked when its players move away.
CREATE TABLE district_lit_days (
    day         date     NOT NULL,
    district_id smallint NOT NULL REFERENCES districts (id),
    PRIMARY KEY (day, district_id)
);

-- The most lights a district ever reached, so reaching one is celebrated only once.
CREATE TABLE district_lights (
    district_id smallint PRIMARY KEY REFERENCES districts (id),
    lights      integer     NOT NULL CHECK (lights > 0),
    reached_at  timestamptz NOT NULL
);

-- On a national day the map can also show which districts gave light on that very day.
ALTER TABLE events
    ADD COLUMN map_day boolean NOT NULL DEFAULT false;

-- People: Population and Housing Census 2022, Bangladesh Bureau of Statistics.
-- The place is a point inside the district, for its weather.
ALTER TABLE districts
    ADD COLUMN population integer,
    ADD COLUMN latitude   numeric(6, 4),
    ADD COLUMN longitude  numeric(7, 4);

UPDATE districts d
SET population = v.population,
    latitude   = v.latitude,
    longitude  = v.longitude
FROM (VALUES
    (1, 1010531, 22.1592, 90.1256),
    (2, 2570446, 22.7004, 90.3732),
    (3, 1932518, 22.6859, 90.6482),
    (4, 661160, 22.6423, 90.2004),
    (5, 1727254, 22.3596, 90.3299),
    (6, 1198195, 22.5781, 89.9984),
    (7, 481106, 22.1953, 92.2184),
    (8, 3306563, 23.9571, 91.1119),
    (9, 2635748, 23.2333, 90.6713),
    (10, 9169465, 22.3351, 91.8341),
    (11, 6212216, 23.4683, 91.1788),
    (12, 2823268, 21.4432, 91.9738),
    (13, 1648896, 23.0232, 91.3841),
    (14, 714119, 23.1193, 91.9847),
    (15, 1937948, 22.9425, 90.8412),
    (16, 3625442, 22.8696, 91.0994),
    (17, 647586, 22.6556, 92.1754),
    (18, 14734701, 23.7115, 90.4111),
    (19, 2162879, 23.6071, 89.8429),
    (20, 5263450, 24.0023, 90.4264),
    (21, 1295057, 23.0051, 89.8266),
    (22, 3267626, 24.4449, 90.7766),
    (23, 1293027, 23.1641, 90.1897),
    (24, 1558025, 23.8602, 90.0018),
    (25, 1625416, 23.5436, 90.5354),
    (26, 3909138, 23.6337, 90.4965),
    (27, 2584452, 23.9322, 90.7154),
    (28, 1189818, 23.7574, 89.6445),
    (29, 1294562, 23.2060, 90.3478),
    (30, 4037608, 24.2641, 89.9180),
    (31, 1613076, 22.6516, 89.7859),
    (32, 1234054, 23.6402, 88.8418),
    (33, 3076144, 23.1664, 89.2081),
    (34, 2005849, 23.5448, 89.1539),
    (35, 2613385, 22.8158, 89.5687),
    (36, 2149692, 23.9013, 89.1205),
    (37, 1033115, 23.4873, 89.4200),
    (38, 705356, 23.7622, 88.6318),
    (39, 788671, 23.1725, 89.5127),
    (40, 2196582, 22.7181, 89.0687),
    (41, 2499738, 24.9375, 89.9378),
    (42, 5899005, 24.7466, 90.4072),
    (43, 2324853, 24.8710, 90.7279),
    (44, 1501853, 25.0205, 90.0153),
    (45, 3734297, 24.8465, 89.3778),
    (46, 1835528, 24.5965, 88.2775),
    (47, 956431, 25.0964, 89.0400),
    (48, 2784599, 24.8326, 88.9249),
    (49, 1859922, 24.4206, 89.0003),
    (50, 2909624, 23.9985, 89.2336),
    (51, 2915009, 24.3723, 88.5631),
    (52, 3357706, 24.4534, 89.7007),
    (53, 3315236, 25.6217, 88.6355),
    (54, 2562233, 25.3288, 89.5281),
    (55, 2329160, 25.8054, 89.6362),
    (56, 1428406, 25.9165, 89.4532),
    (57, 2092568, 25.9318, 88.8560),
    (58, 1179843, 26.3411, 88.5542),
    (59, 3169614, 25.7558, 89.2445),
    (60, 1533895, 26.0337, 88.4617),
    (61, 2358886, 24.3749, 91.4155),
    (62, 2123447, 24.4829, 91.7774),
    (63, 2695496, 25.0658, 91.3950),
    (64, 3857123, 24.8898, 91.8698)
) AS v (id, population, latitude, longitude)
WHERE d.id = v.id;

ALTER TABLE districts
    ALTER COLUMN population SET NOT NULL,
    ALTER COLUMN latitude SET NOT NULL,
    ALTER COLUMN longitude SET NOT NULL;

-- Answers given before the map existed count too. Which questions were repeated on a day is not
-- known any more, so only the best try of a round on a day counts.
UPDATE profiles p
SET light_total = old.total
FROM (SELECT user_id, sum(correct)::integer AS total
      FROM (SELECT user_id, max(correct_count) AS correct
            FROM round_attempts
            WHERE submitted_at IS NOT NULL
            GROUP BY user_id, set_id, round_no, (submitted_at AT TIME ZONE 'Asia/Dhaka')::date
            UNION ALL
            SELECT user_id, correct_count
            FROM daily_attempts
            WHERE submitted_at IS NOT NULL) AS days
      GROUP BY user_id) AS old
WHERE p.user_id = old.user_id;

-- +goose Down
ALTER TABLE districts
    DROP COLUMN population,
    DROP COLUMN latitude,
    DROP COLUMN longitude;
ALTER TABLE events
    DROP COLUMN map_day;
DROP TABLE district_lights;
DROP TABLE district_lit_days;
DROP TABLE light_days;
ALTER TABLE profiles
    DROP COLUMN light_total;
