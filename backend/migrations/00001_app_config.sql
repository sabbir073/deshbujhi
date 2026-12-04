-- +goose Up
-- Runtime settings the admin panel can change without an app release
-- (minimum app version, maintenance message, feature switches, XP and coin values).
CREATE TABLE app_config (
    key        text PRIMARY KEY,
    value      jsonb       NOT NULL,
    updated_at timestamptz NOT NULL DEFAULT now(),
    updated_by uuid
);

INSERT INTO app_config (key, value) VALUES
    ('min_app_version', '1'::jsonb),
    ('maintenance', '{"enabled": false, "message_bn": null, "message_en": null}'::jsonb);

-- +goose Down
DROP TABLE app_config;
