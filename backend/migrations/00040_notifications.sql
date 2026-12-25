-- +goose Up
-- A duel begins once the called player says yes. The duels from before that rule go on as they were.
ALTER TABLE duels
    ADD COLUMN accepted_at timestamptz,
    ADD COLUMN declined_at timestamptz;
UPDATE duels SET accepted_at = created_at;

-- The server closes duels and parts whose time ran out by itself, so it looks for them all the time.
CREATE INDEX duels_running_out_idx ON duels (expires_at) WHERE settled_at IS NULL;
CREATE INDEX duel_parts_running_idx ON duel_parts (deadline_at) WHERE finished_at IS NULL;

-- What the app lists under the bell: things other players did that concern this one. Kept 30 days.
CREATE TABLE notifications (
    id         uuid PRIMARY KEY     DEFAULT uuidv7(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind       text        NOT NULL CHECK (kind IN
                                           ('friend_request', 'friend_accepted', 'duel_invite', 'duel_accepted',
                                            'duel_declined', 'duel_turn', 'duel_result', 'class_joined', 'class_work',
                                            'class_note', 'class_due', 'class_removed')),
    -- The player who caused it. Empty when it comes from a class.
    actor_id   uuid REFERENCES users (id) ON DELETE CASCADE,
    -- What it is about: a player, the code of a duel or a class.
    ref        text,
    title_bn   text        NOT NULL CHECK (char_length(title_bn) BETWEEN 1 AND 65),
    title_en   text        NOT NULL CHECK (char_length(title_en) BETWEEN 1 AND 65),
    body_bn    text        NOT NULL DEFAULT '',
    body_en    text        NOT NULL DEFAULT '',
    created_at timestamptz NOT NULL,
    read_at    timestamptz
);
CREATE INDEX notifications_user_idx ON notifications (user_id, created_at DESC);
CREATE INDEX notifications_actor_idx ON notifications (actor_id) WHERE actor_id IS NOT NULL;
CREATE INDEX notifications_ref_idx ON notifications (ref) WHERE ref IS NOT NULL;
CREATE INDEX notifications_created_idx ON notifications (created_at);

-- The push of a notification leaves with it: a request taken back before the push went out is never sent.
ALTER TABLE push_outbox
    ADD COLUMN notification_id uuid REFERENCES notifications (id) ON DELETE CASCADE,
    DROP CONSTRAINT push_outbox_kind_check,
    DROP CONSTRAINT push_outbox_opens_check;
ALTER TABLE push_outbox
    ADD CONSTRAINT push_outbox_kind_check
        CHECK (kind IN ('duels', 'new_levels', 'report_fixed', 'league_result', 'friends', 'classes')),
    -- A notification can open a player, a duel or a class as well.
    ADD CONSTRAINT push_outbox_opens_check
        CHECK (notification_id IS NOT NULL OR opens IN ('next_round', 'daily', 'event', 'home'));
CREATE INDEX push_outbox_notification_idx ON push_outbox (notification_id) WHERE notification_id IS NOT NULL;

-- Pushes about other players have a limit of their own, so they are counted apart.
ALTER TABLE push_counts
    ADD COLUMN personal integer NOT NULL DEFAULT 0 CHECK (personal >= 0),
    DROP CONSTRAINT push_counts_sent_check;
ALTER TABLE push_counts
    ADD CONSTRAINT push_counts_sent_check CHECK (sent >= 0);

-- +goose Down
DELETE FROM push_counts WHERE sent = 0;
ALTER TABLE push_counts
    DROP COLUMN personal,
    DROP CONSTRAINT push_counts_sent_check;
ALTER TABLE push_counts
    ADD CONSTRAINT push_counts_sent_check CHECK (sent > 0);
DELETE FROM push_outbox WHERE notification_id IS NOT NULL OR kind IN ('friends', 'classes');
ALTER TABLE push_outbox
    DROP CONSTRAINT push_outbox_kind_check,
    DROP CONSTRAINT push_outbox_opens_check;
ALTER TABLE push_outbox
    DROP COLUMN notification_id,
    ADD CONSTRAINT push_outbox_kind_check CHECK (kind IN ('duels', 'new_levels', 'report_fixed', 'league_result')),
    ADD CONSTRAINT push_outbox_opens_check CHECK (opens IN ('next_round', 'daily', 'event', 'home'));
DROP TABLE notifications;
DROP INDEX duel_parts_running_idx;
DROP INDEX duels_running_out_idx;
ALTER TABLE duels
    DROP COLUMN declined_at,
    DROP COLUMN accepted_at;
