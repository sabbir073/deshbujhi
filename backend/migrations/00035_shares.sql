-- +goose Up

-- What a player shared, reached at /s/<code> by anyone who has the link. The words and the
-- score are written by the server, so a shared score is one that was really reached. The name
-- and the picture are read from the profile each time, so they go when the player goes.
CREATE TABLE shares (
    code       text PRIMARY KEY CHECK (code ~ '^[A-Za-z0-9]{10}$'),
    user_id    uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind       text         NOT NULL CHECK (kind ~ '^[a-z]{1,16}$'),
    -- Which round, day, badge and so on. Empty for the profile.
    ref        text         NOT NULL DEFAULT '' CHECK (char_length(ref) <= 64),
    language   app_language NOT NULL,
    content    jsonb        NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now(),
    updated_at timestamptz  NOT NULL DEFAULT now(),
    -- Sharing the same thing again gives the same link.
    UNIQUE (user_id, kind, ref, language)
);

-- +goose Down
DROP TABLE shares;
