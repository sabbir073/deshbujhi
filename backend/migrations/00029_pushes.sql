-- +goose Up
-- A one-off push the team writes in the admin panel. The automatic pushes have no rows:
-- their switches live in app_config under "push".
CREATE TABLE pushes (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    title_bn   text        NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 65),
    audience   text        NOT NULL CHECK (audience IN ('all', 'streak_7', 'idle_today', 'teachers')),
    -- The screen a tap on the push opens.
    opens      text        NOT NULL CHECK (opens IN ('next_round', 'daily', 'event', 'home')),
    send_at    timestamptz NOT NULL,
    -- Set once the push went out, with the number of players it reached.
    sent_at    timestamptz,
    reached    integer CHECK (reached >= 0),
    written_by uuid        REFERENCES admin_members (id) ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX pushes_waiting_idx ON pushes (send_at) WHERE sent_at IS NULL;

-- +goose Down
DROP TABLE pushes;
