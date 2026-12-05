-- +goose Up
-- A reported question can be kept out of new rounds until it is fixed. It stays published,
-- so rounds that already hold it and the mistake lists of the players are not broken.
ALTER TABLE questions
    ADD COLUMN pulled boolean NOT NULL DEFAULT false;

CREATE INDEX question_reports_question_idx ON question_reports (question_id, status);

-- +goose Down
DROP INDEX question_reports_question_idx;

ALTER TABLE questions
    DROP COLUMN pulled;
