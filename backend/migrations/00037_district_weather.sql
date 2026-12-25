-- +goose Up

-- The forecast of each district for the living sky of the app, kept so that the weather
-- service is asked only as often as its rules allow.
CREATE TABLE district_weather (
    district_id   smallint PRIMARY KEY REFERENCES districts (id) ON DELETE CASCADE,
    -- The coming hours: [{"at": ..., "sky": "rain", "temperature": 24.1, "wind": 3.2}]
    hours         jsonb       NOT NULL DEFAULT '[]',
    -- Sent back to the weather service, which then only answers when it has something new.
    last_modified text        NOT NULL DEFAULT '',
    -- When the service last gave this forecast or said that it still holds.
    fetched_at    timestamptz,
    next_fetch_at timestamptz NOT NULL
);

-- +goose Down
DROP TABLE district_weather;
