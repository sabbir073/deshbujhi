-- +goose Up
-- The questions the team picked for the daily challenge of a coming day. When the day
-- comes they are used first, and the server fills up what is missing on its own.
CREATE TABLE daily_plans (
    day          date PRIMARY KEY,
    question_ids uuid[]      NOT NULL DEFAULT '{}' CHECK (cardinality(question_ids) <= 5),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    updated_by   uuid        REFERENCES admin_members (id) ON DELETE SET NULL
);

-- +goose Down
DROP TABLE daily_plans;
