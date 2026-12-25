-- +goose Up

-- The forecast of places outside Bangladesh, for players abroad. An area is a cell of half a
-- degree, about 50 km. Nothing here says who asked: many players share an area.
CREATE TABLE weather_areas (
    -- Latitude and longitude, counted in halves of a degree.
    lat_half      smallint    NOT NULL CHECK (lat_half BETWEEN -180 AND 180),
    lon_half      smallint    NOT NULL CHECK (lon_half BETWEEN -359 AND 360),
    -- The rest is as in district_weather.
    hours         jsonb       NOT NULL DEFAULT '[]',
    last_modified text        NOT NULL DEFAULT '',
    fetched_at    timestamptz,
    next_fetch_at timestamptz NOT NULL,
    -- Kept to about an hour. An area nobody asks for is no longer fetched, and later removed.
    last_asked_at timestamptz NOT NULL,
    PRIMARY KEY (lat_half, lon_half)
);

CREATE INDEX weather_areas_due_idx ON weather_areas (next_fetch_at);

-- +goose Down
DROP TABLE weather_areas;
