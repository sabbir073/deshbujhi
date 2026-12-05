-- +goose Up
-- What the coin shop sells. Coins are only earned by playing; nothing here costs money.
CREATE TYPE shop_item_kind AS ENUM ('shield', 'frame');

CREATE TABLE shop_items (
    key        text PRIMARY KEY CHECK (key ~ '^[a-z0-9_]{1,32}$'),
    kind       shop_item_kind NOT NULL,
    price      integer        NOT NULL CHECK (price > 0),
    -- How many streak shields a pack holds. Always 1 for a frame.
    quantity   integer        NOT NULL DEFAULT 1 CHECK (quantity >= 1),
    -- The key of the ring a frame draws around the avatar. Empty for a shield pack.
    color      text           NOT NULL DEFAULT '' CHECK (color ~ '^[a-z0-9_]{0,32}$'),
    -- The pack the shop points out as the cheapest per shield.
    best_value boolean        NOT NULL DEFAULT false,
    is_active  boolean        NOT NULL DEFAULT true,
    sort_order integer        NOT NULL DEFAULT 0,
    CHECK (kind = 'shield' OR (quantity = 1 AND color <> ''))
);

CREATE TABLE user_frames (
    user_id   uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    frame_key text        NOT NULL REFERENCES shop_items (key) ON DELETE CASCADE,
    bought_at timestamptz NOT NULL,
    PRIMARY KEY (user_id, frame_key)
);

-- The colour key of the frame the player wears, or null for none.
ALTER TABLE profiles
    ADD COLUMN frame text CHECK (frame ~ '^[a-z0-9_]{1,32}$');

INSERT INTO shop_items (key, kind, price, quantity, color, best_value, sort_order)
VALUES ('shield_1', 'shield', 150, 1, '', false, 10),
       ('shield_3', 'shield', 400, 3, '', true, 20),
       ('frame_gold', 'frame', 300, 1, 'gold', false, 30),
       ('frame_green', 'frame', 200, 1, 'green', false, 40),
       ('frame_purple', 'frame', 250, 1, 'purple', false, 50);

-- +goose Down
ALTER TABLE profiles
    DROP COLUMN frame;
DROP TABLE user_frames;
DROP TABLE shop_items;
DROP TYPE shop_item_kind;
