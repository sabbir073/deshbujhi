-- +goose Up

-- What players do in the app, as plain events: a screen opened, a link shared.
-- The rows live in one table a month, so a whole old month is dropped at once.
CREATE TABLE analytics_events (
    id          bigint      GENERATED ALWAYS AS IDENTITY,
    -- Empty once the player deleted their account: the event stays, the person does not.
    user_id     uuid        REFERENCES users (id) ON DELETE SET NULL,
    name        text        NOT NULL CHECK (name ~ '^[a-z][a-z0-9_]{1,39}$'),
    props       jsonb       NOT NULL DEFAULT '{}',
    app_version integer     NOT NULL,
    occurred_at timestamptz NOT NULL,
    received_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (id, occurred_at)
) PARTITION BY RANGE (occurred_at);

CREATE INDEX analytics_events_name_idx ON analytics_events (name, occurred_at);
CREATE INDEX analytics_events_user_idx ON analytics_events (user_id) WHERE user_id IS NOT NULL;

-- Catches an event whose month has no table yet, so nothing is ever refused.
CREATE TABLE analytics_events_default PARTITION OF analytics_events DEFAULT;

-- +goose Down
DROP TABLE analytics_events;
