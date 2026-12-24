package adminapi

import (
	"context"
	"encoding/json"
	"net/http"
	"os"
	"path/filepath"
	"testing"
)

// TestContentLevel imports a level of the question bank from content/levels into a fresh
// database, the way an editor would, and fails on any row the import refuses.
// Run it with CONTENT_LEVEL set to the level's folder, such as ../../../content/levels/01.
func TestContentLevel(t *testing.T) {
	dir := os.Getenv("CONTENT_LEVEL")
	if dir == "" {
		t.Skip("CONTENT_LEVEL is not set")
	}
	sources, err := os.ReadFile(filepath.Join(dir, "sources.sql"))
	if err != nil {
		t.Fatal(err)
	}
	questions, err := os.ReadFile(filepath.Join(dir, "questions.csv"))
	if err != nil {
		t.Fatal(err)
	}

	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	editor := env.signIn(t, "editor")
	if _, err := env.db.Exec(context.Background(), string(sources)); err != nil {
		t.Fatalf("sources.sql: %v", err)
	}
	var meta struct {
		Number   int      `json:"number"`
		Comments []string `json:"comments"`
	}
	if raw, err := os.ReadFile(filepath.Join(dir, "level.json")); err != nil {
		t.Fatal(err)
	} else if err := json.Unmarshal(raw, &meta); err != nil {
		t.Fatalf("level.json: %v", err)
	}
	if len(meta.Comments) != 5 {
		t.Errorf("level.json has %d level-up comments, want 5", len(meta.Comments))
	}
	// The rows name their level by number, so the levels before it must exist too.
	for range meta.Number {
		level := LevelInput{TitleBn: "লেভেল", TitleEn: "Level", Difficulty: 1, Topic: Mixed}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", level), http.StatusCreated, "")
	}

	var upload QuestionImport
	res := editor.upload(t, "/admin/v1/question-imports", "questions.csv", questions)
	expect(t, res, http.StatusCreated, "")
	res.decode(t, &upload)
	for _, p := range upload.Problems {
		t.Errorf("row %d (%s): %s [%s]", p.Row, p.Question, p.Problem, p.Column)
	}
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/question-imports/"+upload.Id.String()+"/commit", nil), http.StatusOK, "")

	var saved, withSubject int
	err = env.db.QueryRow(context.Background(),
		`SELECT count(*), count(subject_id) FROM questions`).Scan(&saved, &withSubject)
	if err != nil {
		t.Fatal(err)
	}
	if saved != upload.Ready || withSubject != saved {
		t.Errorf("saved %d questions, %d with a subject, of %d ready", saved, withSubject, upload.Ready)
	}
	t.Logf("%d rows read, %d saved", upload.RowsRead, saved)
}
