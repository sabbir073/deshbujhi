-- +goose Up
-- How the scene of a special day is drawn and how it feels. Every column has a default that
-- keeps the look a day had before, so an older server and an older app go on as they were.
ALTER TABLE events
    -- A calm day goes without confetti, sound and cheering.
    ADD COLUMN mood           text             NOT NULL DEFAULT 'festive' CHECK (mood IN ('festive', 'calm')),
    -- The point of the picture that stays visible when it is cropped, from the top left corner.
    ADD COLUMN focus_x        double precision NOT NULL DEFAULT 0.5 CHECK (focus_x BETWEEN 0 AND 1),
    ADD COLUMN focus_y        double precision NOT NULL DEFAULT 0.5 CHECK (focus_y BETWEEN 0 AND 1),
    -- A see-through picture that stands on the scene, bottom right.
    ADD COLUMN front_image_id uuid REFERENCES media (id),
    -- The shade behind the texts on the picture. Empty means it is mixed from the accent.
    ADD COLUMN shade_color    text             NOT NULL DEFAULT '' CHECK (shade_color ~ '^(#[0-9a-f]{6})?$'),
    ADD COLUMN text_on_image  text             NOT NULL DEFAULT 'light' CHECK (text_on_image IN ('light', 'dark'));

-- The day of the language martyrs is a day of mourning.
UPDATE events SET mood = 'calm' WHERE theme = 'ekushe';

-- +goose Down
ALTER TABLE events
    DROP COLUMN text_on_image,
    DROP COLUMN shade_color,
    DROP COLUMN front_image_id,
    DROP COLUMN focus_y,
    DROP COLUMN focus_x,
    DROP COLUMN mood;
