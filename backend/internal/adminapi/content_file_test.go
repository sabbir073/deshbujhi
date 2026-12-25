package adminapi

import (
	"context"
	"encoding/csv"
	"encoding/json"
	"net/http"
	"os"
	"path/filepath"
	"strings"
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

// TestContentOffices loads the whole question bank, then the office cards and the links
// from content/offices, the way they go onto a live server. Every card must save unchanged
// through the admin panel, and every link must find its question.
// Run it with CONTENT_DIR set to the content folder, such as ../../../content.
func TestContentOffices(t *testing.T) {
	dir := os.Getenv("CONTENT_DIR")
	if dir == "" {
		t.Skip("CONTENT_DIR is not set")
	}
	read := func(path ...string) string {
		raw, err := os.ReadFile(filepath.Join(append([]string{dir}, path...)...))
		if err != nil {
			t.Fatal(err)
		}
		return string(raw)
	}
	ctx := context.Background()
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	editor := env.signIn(t, "editor")

	levels, err := filepath.Glob(filepath.Join(dir, "levels", "[0-9][0-9]"))
	if err != nil {
		t.Fatal(err)
	}
	for range levels {
		level := LevelInput{TitleBn: "লেভেল", TitleEn: "Level", Difficulty: 1, Topic: Mixed}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", level), http.StatusCreated, "")
	}
	for _, level := range levels {
		name := filepath.Base(level)
		env.exec(t, read("levels", name, "sources.sql"))
		var upload QuestionImport
		res := editor.upload(t, "/admin/v1/question-imports", "questions.csv", []byte(read("levels", name, "questions.csv")))
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &upload)
		if len(upload.Problems) > 0 {
			t.Fatalf("level %s: %d rows refused, first: %+v", name, len(upload.Problems), upload.Problems[0])
		}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/question-imports/"+upload.Id.String()+"/commit", nil), http.StatusOK, "")
	}

	// A second run of offices.sql leaves the cards as they are.
	offices := read("offices", "offices.sql")
	env.exec(t, offices)
	env.exec(t, offices)
	var list OfficeList
	editor.do(t, http.MethodGet, "/admin/v1/offices", nil).decode(t, &list)
	for _, item := range list.Items {
		var o Office
		editor.do(t, http.MethodGet, "/admin/v1/offices/"+item.Key, nil).decode(t, &o)
		input := OfficeInput{
			NameBn: o.NameBn, NameEn: o.NameEn, SummaryBn: o.SummaryBn, SummaryEn: o.SummaryEn, Hotline: o.Hotline,
			Area: o.Area, ReachBn: o.ReachBn, ReachEn: o.ReachEn, LevelNumber: o.LevelNumber, Rarity: o.Rarity,
			DoesBn: o.DoesBn, DoesEn: o.DoesEn, DoesNotBn: o.DoesNotBn, DoesNotEn: o.DoesNotEn,
			ConfusedWithBn: o.ConfusedWithBn, ConfusedWithEn: o.ConfusedWithEn,
			WhenTitleBn: o.WhenTitleBn, WhenTitleEn: o.WhenTitleEn, WhenBn: o.WhenBn, WhenEn: o.WhenEn,
			SourceTitleBn: o.SourceTitleBn, SourceTitleEn: o.SourceTitleEn, SourceUrl: o.SourceUrl, Live: o.Live,
		}
		expect(t, editor.do(t, http.MethodPut, "/admin/v1/offices/"+item.Key, input), http.StatusOK, "")
	}

	// Spare questions are not loaded here, so only the links to the main questions can match.
	want := 0
	rows, err := csv.NewReader(strings.NewReader(read("offices", "question_offices.csv"))).ReadAll()
	if err != nil {
		t.Fatal(err)
	}
	for _, row := range rows[1:] {
		if row[3] == "questions.csv" {
			want++
		}
	}
	links := read("offices", "question_offices.sql")
	for range 2 {
		env.exec(t, links)
		var linked int
		if err := env.db.QueryRow(ctx, `SELECT count(*) FROM questions WHERE office_key IS NOT NULL`).Scan(&linked); err != nil {
			t.Fatal(err)
		}
		if linked != want {
			t.Fatalf("%d questions linked to an office, want %d", linked, want)
		}
	}
	t.Logf("%d offices saved, %d questions linked", len(list.Items), want)
}

// TestContentUpdate loads the levels as they were (CONTENT_OLD), runs a wording update
// from content/updates (CONTENT_UPDATE) twice, and checks that every question then reads
// as it does in content/levels, with the same answers.
func TestContentUpdate(t *testing.T) {
	oldDir, update, dir := os.Getenv("CONTENT_OLD"), os.Getenv("CONTENT_UPDATE"), os.Getenv("CONTENT_DIR")
	if oldDir == "" || update == "" || dir == "" {
		t.Skip("CONTENT_OLD, CONTENT_UPDATE or CONTENT_DIR is not set")
	}
	ctx := context.Background()
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	editor := env.signIn(t, "editor")
	levels, err := filepath.Glob(filepath.Join(oldDir, "[0-9][0-9]"))
	if err != nil {
		t.Fatal(err)
	}
	for range levels {
		level := LevelInput{TitleBn: "লেভেল", TitleEn: "Level", Difficulty: 1, Topic: Mixed}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", level), http.StatusCreated, "")
	}
	for _, level := range levels {
		sources, err := os.ReadFile(filepath.Join(level, "sources.sql"))
		if err != nil {
			t.Fatal(err)
		}
		env.exec(t, string(sources))
		questions, err := os.ReadFile(filepath.Join(level, "questions.csv"))
		if err != nil {
			t.Fatal(err)
		}
		var upload QuestionImport
		res := editor.upload(t, "/admin/v1/question-imports", "questions.csv", questions)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &upload)
		if len(upload.Problems) > 0 {
			t.Fatalf("level %s: %+v", filepath.Base(level), upload.Problems[0])
		}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/question-imports/"+upload.Id.String()+"/commit", nil), http.StatusOK, "")
	}
	oldOffices := os.Getenv("CONTENT_OLD_OFFICES")
	if oldOffices != "" {
		raw, err := os.ReadFile(oldOffices)
		if err != nil {
			t.Fatal(err)
		}
		env.exec(t, string(raw))
	}
	sql, err := os.ReadFile(update)
	if err != nil {
		t.Fatal(err)
	}
	env.exec(t, string(sql))
	env.exec(t, string(sql))
	if oldOffices != "" {
		// The updated cards must read exactly as a fresh load of content/offices does.
		raw, err := os.ReadFile(filepath.Join(dir, "offices", "offices.sql"))
		if err != nil {
			t.Fatal(err)
		}
		env.exec(t, "CREATE TABLE updated_offices AS SELECT * FROM offices; DELETE FROM offices;")
		env.exec(t, string(raw))
		var differ int
		if err := env.db.QueryRow(ctx, `SELECT count(*) FROM
			((SELECT * FROM offices EXCEPT SELECT * FROM updated_offices)
			 UNION ALL (SELECT * FROM updated_offices EXCEPT SELECT * FROM offices)) d`).Scan(&differ); err != nil {
			t.Fatal(err)
		}
		if differ != 0 {
			t.Errorf("%d office rows differ from content/offices after the update", differ)
		}
	}

	checked := 0
	for _, level := range levels {
		raw, err := os.ReadFile(filepath.Join(dir, "levels", filepath.Base(level), "questions.csv"))
		if err != nil {
			t.Fatal(err)
		}
		rows, err := csv.NewReader(strings.NewReader(string(raw))).ReadAll()
		if err != nil {
			t.Fatal(err)
		}
		for _, row := range rows[1:] {
			var explanation string
			var items, correct int
			err := env.db.QueryRow(ctx, `
				SELECT q.explanation_bn,
				       (SELECT count(*) FROM question_items i WHERE i.question_id = q.id),
				       (SELECT count(*) FROM question_items i WHERE i.question_id = q.id AND i.is_correct)
				FROM questions q JOIN levels l ON l.id = q.level_id
				WHERE l.number = $1 AND q.prompt_bn = $2`, row[0], row[2]).Scan(&explanation, &items, &correct)
			if err != nil {
				t.Fatalf("level %s: %q not found: %v", row[0], row[2], err)
			}
			if explanation != row[10] {
				t.Errorf("level %s: %q explains %q, want %q", row[0], row[2], explanation, row[10])
			}
			for _, option := range row[3:9] {
				if option == "" || row[1] == "true_false" {
					continue
				}
				left := option
				if row[1] == "match" {
					left, _, _ = strings.Cut(option, "=")
				}
				var found int
				if err := env.db.QueryRow(ctx, `
					SELECT count(*) FROM question_items i JOIN questions q ON q.id = i.question_id
					JOIN levels l ON l.id = q.level_id
					WHERE l.number = $1 AND q.prompt_bn = $2 AND i.text_bn = $3`,
					row[0], row[2], strings.TrimSpace(left)).Scan(&found); err != nil || found == 0 {
					t.Errorf("level %s: %q has no option %q", row[0], row[2], left)
				}
			}
			checked++
		}
	}
	t.Logf("%d questions read as they do in content/levels", checked)
}
