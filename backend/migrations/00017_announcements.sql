-- +goose Up
-- Messages the admin panel sends to players: news, events, new levels and planned downtime.
-- A message with a user_id is a personal one, such as thanks for a report that fixed a question.
CREATE TABLE announcements (
    id         uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id    uuid REFERENCES users (id) ON DELETE CASCADE,
    kind       text        NOT NULL DEFAULT 'news' CHECK (kind IN ('news', 'event', 'levels', 'maintenance')),
    title_bn   text        NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 80),
    title_en   text CHECK (char_length(title_en) BETWEEN 1 AND 80),
    summary_bn text        NOT NULL CHECK (char_length(summary_bn) BETWEEN 1 AND 160),
    summary_en text CHECK (char_length(summary_en) BETWEEN 1 AND 160),
    body_bn    text        NOT NULL CHECK (char_length(body_bn) BETWEEN 1 AND 2000),
    body_en    text CHECK (char_length(body_en) BETWEEN 1 AND 2000),
    -- What the button under the message does; null for a message that is only read.
    action     text CHECK (action IN ('play', 'event', 'reminder')),
    -- A pop-up message opens by itself on the home screen, once.
    popup      boolean     NOT NULL DEFAULT false,
    publish_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    created_by uuid        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX announcements_publish_idx ON announcements (publish_at DESC);
CREATE INDEX announcements_user_idx ON announcements (user_id) WHERE user_id IS NOT NULL;

CREATE TABLE announcement_reads (
    user_id         uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    announcement_id uuid        NOT NULL REFERENCES announcements (id) ON DELETE CASCADE,
    read_at         timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, announcement_id)
);

-- Deleted accounts wait here for a week before they are removed for good.
CREATE INDEX users_deleted_idx ON users (deleted_at) WHERE status = 'deleted';

-- +goose Down
DROP INDEX users_deleted_idx;
DROP TABLE announcement_reads;
DROP TABLE announcements;
