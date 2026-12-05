-- +goose Up
-- A class is a group a teacher opens for their students. Students join with
-- its code, play the level the teacher sets and can see how the class does.
CREATE TABLE classes (
    id           uuid PRIMARY KEY     DEFAULT uuidv7(),
    code         text        NOT NULL UNIQUE CHECK (code ~ '^[A-Z0-9]{6}$'),
    teacher_id   uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name         text        NOT NULL CHECK (char_length(name) BETWEEN 2 AND 40),
    school       text        NOT NULL DEFAULT '' CHECK (char_length(school) <= 60),
    -- The teacher decides whether students see how their classmates rank.
    show_board   boolean     NOT NULL DEFAULT true,
    -- Turned off once everyone is in, so the code stops working.
    joining_open boolean     NOT NULL DEFAULT true,
    note         text        NOT NULL DEFAULT '' CHECK (char_length(note) <= 200),
    created_at   timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX classes_teacher_idx ON classes (teacher_id);

-- A player is a student of one class at a time.
CREATE TABLE class_members (
    class_id  uuid        NOT NULL REFERENCES classes (id) ON DELETE CASCADE,
    user_id   uuid        NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    joined_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (class_id, user_id)
);

-- The level the class works on until a day. The one that is due next is the
-- class's current work.
CREATE TABLE class_assignments (
    id           uuid PRIMARY KEY     DEFAULT uuidv7(),
    class_id     uuid        NOT NULL REFERENCES classes (id) ON DELETE CASCADE,
    level_number integer     NOT NULL,
    due_on       date        NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (class_id, level_number)
);

CREATE INDEX class_assignments_due_idx ON class_assignments (class_id, due_on);

-- +goose Down
DROP TABLE class_assignments;
DROP TABLE class_members;
DROP TABLE classes;
