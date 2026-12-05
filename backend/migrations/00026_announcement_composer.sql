-- +goose Up
-- What the admin panel decides about a message it writes for everyone.
ALTER TABLE announcements
    -- A draft is saved in the panel and no player sees it.
    ADD COLUMN draft        boolean NOT NULL DEFAULT false,
    ADD COLUMN audience     text    NOT NULL DEFAULT 'all' CHECK (audience IN ('all', 'signed_in', 'guests', 'teachers')),
    -- A pinned message stays above the others in the inbox.
    ADD COLUMN pinned       boolean NOT NULL DEFAULT false,
    -- The message also goes out as a push when it is published.
    ADD COLUMN push         boolean NOT NULL DEFAULT false,
    ADD COLUMN push_sent_at timestamptz,
    ADD COLUMN written_by   uuid REFERENCES admin_members (id) ON DELETE SET NULL;

-- +goose Down
ALTER TABLE announcements
    DROP COLUMN written_by,
    DROP COLUMN push_sent_at,
    DROP COLUMN push,
    DROP COLUMN pinned,
    DROP COLUMN audience,
    DROP COLUMN draft;
