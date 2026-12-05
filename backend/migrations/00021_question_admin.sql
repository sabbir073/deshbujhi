-- +goose Up
ALTER TABLE questions
    -- The short number people use for a question, shown as "Q-1182".
    ADD COLUMN number         integer NOT NULL GENERATED ALWAYS AS IDENTITY,
    -- How often the question was answered in rounds, and how often rightly.
    -- The admin panel shows the share as the "correct rate".
    ADD COLUMN times_answered integer NOT NULL DEFAULT 0 CHECK (times_answered >= 0),
    ADD COLUMN times_correct  integer NOT NULL DEFAULT 0 CHECK (times_correct >= 0);

CREATE UNIQUE INDEX questions_number_key ON questions (number);

-- +goose Down
DROP INDEX questions_number_key;
ALTER TABLE questions
    DROP COLUMN number,
    DROP COLUMN times_answered,
    DROP COLUMN times_correct;
