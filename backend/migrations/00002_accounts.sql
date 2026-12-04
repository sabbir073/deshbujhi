-- +goose Up
CREATE TABLE districts (
    id          smallint PRIMARY KEY,
    name_bn     text NOT NULL,
    name_en     text NOT NULL UNIQUE,
    division_bn text NOT NULL,
    division_en text NOT NULL
);

INSERT INTO districts (id, name_en, name_bn, division_en, division_bn) VALUES
    (1,  'Barguna',          'বরগুনা',          'Barishal',   'বরিশাল'),
    (2,  'Barishal',         'বরিশাল',          'Barishal',   'বরিশাল'),
    (3,  'Bhola',            'ভোলা',            'Barishal',   'বরিশাল'),
    (4,  'Jhalokathi',       'ঝালকাঠি',         'Barishal',   'বরিশাল'),
    (5,  'Patuakhali',       'পটুয়াখালী',       'Barishal',   'বরিশাল'),
    (6,  'Pirojpur',         'পিরোজপুর',        'Barishal',   'বরিশাল'),
    (7,  'Bandarban',        'বান্দরবান',        'Chattogram', 'চট্টগ্রাম'),
    (8,  'Brahmanbaria',     'ব্রাহ্মণবাড়িয়া',    'Chattogram', 'চট্টগ্রাম'),
    (9,  'Chandpur',         'চাঁদপুর',          'Chattogram', 'চট্টগ্রাম'),
    (10, 'Chattogram',       'চট্টগ্রাম',        'Chattogram', 'চট্টগ্রাম'),
    (11, 'Cumilla',          'কুমিল্লা',         'Chattogram', 'চট্টগ্রাম'),
    (12, 'Cox''s Bazar',     'কক্সবাজার',        'Chattogram', 'চট্টগ্রাম'),
    (13, 'Feni',             'ফেনী',            'Chattogram', 'চট্টগ্রাম'),
    (14, 'Khagrachhari',     'খাগড়াছড়ি',        'Chattogram', 'চট্টগ্রাম'),
    (15, 'Lakshmipur',       'লক্ষ্মীপুর',        'Chattogram', 'চট্টগ্রাম'),
    (16, 'Noakhali',         'নোয়াখালী',        'Chattogram', 'চট্টগ্রাম'),
    (17, 'Rangamati',        'রাঙ্গামাটি',        'Chattogram', 'চট্টগ্রাম'),
    (18, 'Dhaka',            'ঢাকা',            'Dhaka',      'ঢাকা'),
    (19, 'Faridpur',         'ফরিদপুর',         'Dhaka',      'ঢাকা'),
    (20, 'Gazipur',          'গাজীপুর',         'Dhaka',      'ঢাকা'),
    (21, 'Gopalganj',        'গোপালগঞ্জ',        'Dhaka',      'ঢাকা'),
    (22, 'Kishoreganj',      'কিশোরগঞ্জ',        'Dhaka',      'ঢাকা'),
    (23, 'Madaripur',        'মাদারীপুর',        'Dhaka',      'ঢাকা'),
    (24, 'Manikganj',        'মানিকগঞ্জ',        'Dhaka',      'ঢাকা'),
    (25, 'Munshiganj',       'মুন্সীগঞ্জ',        'Dhaka',      'ঢাকা'),
    (26, 'Narayanganj',      'নারায়ণগঞ্জ',       'Dhaka',      'ঢাকা'),
    (27, 'Narsingdi',        'নরসিংদী',         'Dhaka',      'ঢাকা'),
    (28, 'Rajbari',          'রাজবাড়ী',         'Dhaka',      'ঢাকা'),
    (29, 'Shariatpur',       'শরীয়তপুর',        'Dhaka',      'ঢাকা'),
    (30, 'Tangail',          'টাঙ্গাইল',         'Dhaka',      'ঢাকা'),
    (31, 'Bagerhat',         'বাগেরহাট',        'Khulna',     'খুলনা'),
    (32, 'Chuadanga',        'চুয়াডাঙ্গা',        'Khulna',     'খুলনা'),
    (33, 'Jashore',          'যশোর',            'Khulna',     'খুলনা'),
    (34, 'Jhenaidah',        'ঝিনাইদহ',         'Khulna',     'খুলনা'),
    (35, 'Khulna',           'খুলনা',           'Khulna',     'খুলনা'),
    (36, 'Kushtia',          'কুষ্টিয়া',         'Khulna',     'খুলনা'),
    (37, 'Magura',           'মাগুরা',          'Khulna',     'খুলনা'),
    (38, 'Meherpur',         'মেহেরপুর',        'Khulna',     'খুলনা'),
    (39, 'Narail',           'নড়াইল',          'Khulna',     'খুলনা'),
    (40, 'Satkhira',         'সাতক্ষীরা',        'Khulna',     'খুলনা'),
    (41, 'Jamalpur',         'জামালপুর',        'Mymensingh', 'ময়মনসিংহ'),
    (42, 'Mymensingh',       'ময়মনসিংহ',        'Mymensingh', 'ময়মনসিংহ'),
    (43, 'Netrokona',        'নেত্রকোণা',        'Mymensingh', 'ময়মনসিংহ'),
    (44, 'Sherpur',          'শেরপুর',          'Mymensingh', 'ময়মনসিংহ'),
    (45, 'Bogura',           'বগুড়া',           'Rajshahi',   'রাজশাহী'),
    (46, 'Chapainawabganj',  'চাঁপাইনবাবগঞ্জ',    'Rajshahi',   'রাজশাহী'),
    (47, 'Joypurhat',        'জয়পুরহাট',        'Rajshahi',   'রাজশাহী'),
    (48, 'Naogaon',          'নওগাঁ',           'Rajshahi',   'রাজশাহী'),
    (49, 'Natore',           'নাটোর',           'Rajshahi',   'রাজশাহী'),
    (50, 'Pabna',            'পাবনা',           'Rajshahi',   'রাজশাহী'),
    (51, 'Rajshahi',         'রাজশাহী',         'Rajshahi',   'রাজশাহী'),
    (52, 'Sirajganj',        'সিরাজগঞ্জ',        'Rajshahi',   'রাজশাহী'),
    (53, 'Dinajpur',         'দিনাজপুর',        'Rangpur',    'রংপুর'),
    (54, 'Gaibandha',        'গাইবান্ধা',        'Rangpur',    'রংপুর'),
    (55, 'Kurigram',         'কুড়িগ্রাম',        'Rangpur',    'রংপুর'),
    (56, 'Lalmonirhat',      'লালমনিরহাট',      'Rangpur',    'রংপুর'),
    (57, 'Nilphamari',       'নীলফামারী',       'Rangpur',    'রংপুর'),
    (58, 'Panchagarh',       'পঞ্চগড়',          'Rangpur',    'রংপুর'),
    (59, 'Rangpur',          'রংপুর',           'Rangpur',    'রংপুর'),
    (60, 'Thakurgaon',       'ঠাকুরগাঁও',        'Rangpur',    'রংপুর'),
    (61, 'Habiganj',         'হবিগঞ্জ',         'Sylhet',     'সিলেট'),
    (62, 'Moulvibazar',      'মৌলভীবাজার',      'Sylhet',     'সিলেট'),
    (63, 'Sunamganj',        'সুনামগঞ্জ',        'Sylhet',     'সিলেট'),
    (64, 'Sylhet',           'সিলেট',           'Sylhet',     'সিলেট');

CREATE TYPE user_status AS ENUM ('active', 'banned', 'deleted');
CREATE TYPE app_language AS ENUM ('bn', 'en');
CREATE TYPE area_type AS ENUM ('city_corporation', 'pourashava', 'union_parishad');

CREATE TABLE users (
    id         uuid PRIMARY KEY DEFAULT uuidv7(),
    status     user_status NOT NULL DEFAULT 'active',
    is_guest   boolean     NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);

-- A sign-in method linked to a user. Guests have none.
CREATE TABLE user_identities (
    user_id   uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider  text        NOT NULL CHECK (provider IN ('google')),
    subject   text        NOT NULL,
    email     text,
    linked_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (provider, subject),
    UNIQUE (user_id, provider)
);

CREATE TABLE profiles (
    user_id          uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    username         text         NOT NULL CHECK (username ~ '^[a-z0-9_]{3,20}$'),
    display_name     text         NOT NULL CHECK (char_length(display_name) BETWEEN 1 AND 40),
    district_id      smallint     REFERENCES districts (id),
    area_type        area_type,
    language         app_language NOT NULL DEFAULT 'bn',
    xp_total         bigint       NOT NULL DEFAULT 0 CHECK (xp_total >= 0),
    xp_week          integer      NOT NULL DEFAULT 0 CHECK (xp_week >= 0),
    coins            integer      NOT NULL DEFAULT 0 CHECK (coins >= 0),
    current_level    integer      NOT NULL DEFAULT 1 CHECK (current_level >= 1),
    streak_current   integer      NOT NULL DEFAULT 0 CHECK (streak_current >= 0),
    streak_best      integer      NOT NULL DEFAULT 0 CHECK (streak_best >= 0),
    shields          integer      NOT NULL DEFAULT 0 CHECK (shields >= 0),
    last_played_date date,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX profiles_username_key ON profiles (username);

CREATE TABLE devices (
    id           uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id      uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    install_id   uuid        NOT NULL,
    fcm_token    text,
    app_version  integer     NOT NULL,
    os_version   text        NOT NULL,
    model        text        NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    last_seen_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (user_id, install_id)
);

CREATE INDEX devices_install_id_idx ON devices (install_id);

-- Only the SHA-256 hash of a refresh token is stored. Tokens rotate on every use;
-- family_id ties all tokens of one sign-in together so reuse of an old one revokes them all.
CREATE TABLE refresh_tokens (
    id          uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id     uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    device_id   uuid        NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    family_id   uuid        NOT NULL,
    token_hash  bytea       NOT NULL UNIQUE,
    expires_at  timestamptz NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    revoked_at  timestamptz,
    replaced_by uuid REFERENCES refresh_tokens (id) ON DELETE SET NULL
);

CREATE INDEX refresh_tokens_family_idx ON refresh_tokens (family_id);
CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);

-- +goose Down
DROP TABLE refresh_tokens;
DROP TABLE devices;
DROP TABLE profiles;
DROP TABLE user_identities;
DROP TABLE users;
DROP TYPE area_type;
DROP TYPE app_language;
DROP TYPE user_status;
DROP TABLE districts;
