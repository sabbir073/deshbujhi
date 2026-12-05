-- +goose Up
-- What a team member may do in the admin panel:
-- owner everything, editor writes questions and messages, reviewer approves questions,
-- support helps players.
CREATE TYPE admin_role AS ENUM ('owner', 'editor', 'reviewer', 'support');

-- The team behind the admin panel. Members are invited by e-mail and sign in with the
-- Google account of that address, then with a code from an authenticator app.
-- They are separate from players: a member has no profile and plays no rounds.
CREATE TABLE admin_members (
    id                uuid PRIMARY KEY     DEFAULT uuidv7(),
    email             text        NOT NULL CHECK (email = lower(email) AND email ~ '^[^@[:space:]]+@[^@[:space:]]+$'),
    name              text        NOT NULL CHECK (char_length(name) BETWEEN 1 AND 60),
    -- What the member does on the team, such as "Writes questions".
    note              text        NOT NULL DEFAULT '' CHECK (char_length(note) <= 80),
    role              admin_role  NOT NULL,
    -- Set at the first sign-in. Null while the invitation has not been used.
    google_subject    text UNIQUE,
    -- The authenticator secret, encrypted. It counts only once the first code confirmed it.
    totp_secret       bytea,
    totp_confirmed_at timestamptz,
    -- The time step of the last accepted code, so a code cannot be used twice.
    totp_last_step    bigint      NOT NULL DEFAULT 0,
    -- Wrong codes in a row. Five of them lock the member out for a while.
    failed_codes      smallint    NOT NULL DEFAULT 0,
    locked_until      timestamptz,
    invited_by        uuid        REFERENCES admin_members (id) ON DELETE SET NULL,
    created_at        timestamptz NOT NULL DEFAULT now(),
    last_seen_at      timestamptz,
    -- A removed member keeps the row, so the audit log can still name them.
    removed_at        timestamptz
);

CREATE UNIQUE INDEX admin_members_email_key ON admin_members (email) WHERE removed_at IS NULL;

-- A browser session of a member. Only the SHA-256 hash of the cookie is stored.
CREATE TABLE admin_sessions (
    token_hash   bytea PRIMARY KEY,
    member_id    uuid        NOT NULL REFERENCES admin_members (id) ON DELETE CASCADE,
    -- When the authenticator code was accepted. Until then the session can do nothing else.
    verified_at  timestamptz,
    created_at   timestamptz NOT NULL,
    last_used_at timestamptz NOT NULL,
    -- The session ends here even when it is used every day.
    expires_at   timestamptz NOT NULL
);

CREATE INDEX admin_sessions_member_idx ON admin_sessions (member_id);

-- Every change made in the admin panel: who, when, what and why.
CREATE TABLE audit_log (
    id          uuid PRIMARY KEY     DEFAULT uuidv7(),
    member_id   uuid        REFERENCES admin_members (id) ON DELETE SET NULL,
    -- Name and role as they were when the change was made.
    member_name text        NOT NULL,
    member_role admin_role  NOT NULL,
    -- A stable key of the kind of change, such as "level.publish".
    action      text        NOT NULL CHECK (action ~ '^[a-z_]+\.[a-z_]+$'),
    -- The change in words, such as "Published level 20".
    summary     text        NOT NULL,
    reason      text        NOT NULL DEFAULT '',
    -- What was changed, such as "user" and the id of the player.
    target_type text        NOT NULL DEFAULT '',
    target_id   text        NOT NULL DEFAULT '',
    created_at  timestamptz NOT NULL
);

CREATE INDEX audit_log_target_idx ON audit_log (target_type, target_id) WHERE target_type <> '';

-- The overview of the admin panel counts players and rounds by day.
CREATE INDEX round_attempts_started_idx ON round_attempts (started_at);

-- +goose Down
DROP INDEX round_attempts_started_idx;
DROP TABLE audit_log;
DROP TABLE admin_sessions;
DROP TABLE admin_members;
DROP TYPE admin_role;
