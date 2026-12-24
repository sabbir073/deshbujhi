package adminapi

import (
	"bytes"
	"io"
	"mime/multipart"
	"net/http"
	"strings"
	"testing"

	"github.com/google/uuid"
)

// upload sends a file the way the import page does.
func (b *browser) upload(t *testing.T, path, fileName string, content []byte) response {
	t.Helper()
	var body bytes.Buffer
	form := multipart.NewWriter(&body)
	part, err := form.CreateFormFile("file", fileName)
	if err != nil {
		t.Fatal(err)
	}
	if _, err := part.Write(content); err != nil {
		t.Fatal(err)
	}
	if err := form.Close(); err != nil {
		t.Fatal(err)
	}
	req, err := http.NewRequest(http.MethodPost, b.env.url+path, &body)
	if err != nil {
		t.Fatal(err)
	}
	req.Header.Set("Content-Type", form.FormDataContentType())
	req.Header.Set(headerAdminRequest, "1")
	res, err := b.client.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	defer res.Body.Close()
	raw, err := io.ReadAll(res.Body)
	if err != nil {
		t.Fatal(err)
	}
	return response{status: res.StatusCode, header: res.Header, body: raw}
}

func TestCheckImport(t *testing.T) {
	sourceID := uuid.New()
	known := importLookup{
		levels:  map[int]bool{21: true},
		sources: map[string]uuid.UUID{"ভূমি ম্যানুয়াল": sourceID},
		offices: map[string]string{"land office": "land_office"},
		prompts: map[string]int32{sameText("দলিল রেজিস্ট্রি কোথায় হয়?"): 2104},
	}
	header := []string{"Level", "Type", "Question", "Option A", "option_b", "option_c", "option_d", "option_e", "option_f",
		"correct", "explanation", "source", "office", "difficulty"}
	// row builds a row of the file. Cells after the given ones stay empty.
	row := func(level, kind, question string, options []string, rest ...string) []string {
		cells := []string{level, kind, question}
		cells = append(cells, options...)
		for len(cells) < 9 {
			cells = append(cells, "")
		}
		return append(cells, rest...)
	}
	four := []string{"আদালতে", "ভূমি অফিসে", "ইউনিয়ন পরিষদে", "থানায়"}

	rows := [][]string{
		{"# Notes come first and are skipped"},
		header,
		row("২১", "mcq", "নামজারির আবেদন কোথায় করতে হয়?", four, "খ", "ভূমি অফিসে করতে হয়।", "ভূমি ম্যানুয়াল", "Land Office", "3"),
		nil,
		row("21", "MCQ", "খতিয়ান কী?", four[:3], "A", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "mcq", "নামজারির ফি কত?", four, "A", "ব্যাখ্যা", ""),
		row("21", "mcq", "ভূমি অফিসের হটলাইন কোনটি?", four, "E", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "mcq", "দলিল রেজিস্ট্রি  কোথায় হয়", four, "A", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "mcq", "মৌজা ম্যাপ কোথায় পাবেন?", four, "A", "", "ভূমি ম্যানুয়াল"),
		row("21", "true_false", "নামজারি অনলাইনে করা যায়।", nil, "সত্য", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "order", "নামজারির ধাপগুলো সাজান", []string{"আবেদন", "শুনানি", "খতিয়ান"}, "", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "match", "কোন কাজ কোথায়?", []string{"নামজারি = ভূমি অফিস", "দলিল = সাব-রেজিস্ট্রি", "মামলা = আদালত"}, "", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "match", "জোড়া মেলান", []string{"নামজারি = ভূমি অফিস", "দলিল", "মামলা = আদালত"}, "", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "scenario", "নামজারির আবেদন কোথায় করতে হয়", four[:2], "B", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("40", "mcq", "অন্য লেভেলের প্রশ্ন?", four, "A", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "essay", "রচনা লিখুন", four, "A", "ব্যাখ্যা", "ভূমি ম্যানুয়াল"),
		row("21", "mcq", "অফিস কোনটি?", four, "A", "ব্যাখ্যা", "ভূমি ম্যানুয়াল", "No such office"),
	}

	result, err := checkImport(rows, known)
	if err != nil {
		t.Fatal(err)
	}
	if result.rowsRead != 14 || len(result.good) != 4 {
		t.Fatalf("read %d rows with %d good, want 14 and 4", result.rowsRead, len(result.good))
	}

	first := result.good[0]
	if first.LevelNumber != 21 || first.Type != Mcq || len(first.Options) != 4 || !first.Options[1].Correct || first.Options[0].Correct ||
		first.SourceId == nil || *first.SourceId != sourceID || first.OfficeKey == nil || *first.OfficeKey != "land_office" ||
		first.Difficulty != 3 {
		t.Errorf("multiple choice row = %+v", first)
	}
	if truth := result.good[1]; truth.Type != TrueFalse || len(truth.Options) != 2 || !truth.Options[0].Correct || truth.Difficulty != 1 {
		t.Errorf("true or false row = %+v", truth)
	}
	if order := result.good[2]; order.Type != Order || len(order.Steps) != 3 || order.Steps[2] != "খতিয়ান" {
		t.Errorf("order row = %+v", order)
	}
	if match := result.good[3]; match.Type != Match || len(match.Pairs) != 3 || match.Pairs[1].RightBn != "সাব-রেজিস্ট্রি" {
		t.Errorf("match row = %+v", match)
	}

	want := []ImportProblem{
		{Row: 5, Question: "খতিয়ান কী?", Problem: "Only 3 options; multiple choice needs 4", Column: "option_d"},
		{Row: 6, Question: "নামজারির ফি কত?", Problem: "No official source given", Column: "source"},
		{Row: 7, Question: "ভূমি অফিসের হটলাইন কোনটি?", Problem: `Correct answer "E" is not one of the options`, Column: "correct"},
		{Row: 8, Question: "দলিল রেজিস্ট্রি  কোথায় হয়", Problem: "Same as an existing question (Q-2104)", Column: "question"},
		{Row: 9, Question: "মৌজা ম্যাপ কোথায় পাবেন?", Problem: "Explanation is empty", Column: "explanation"},
		{Row: 13, Question: "জোড়া মেলান", Problem: `Write the pair as "left = right"`, Column: "option_b"},
		{Row: 14, Question: "নামজারির আবেদন কোথায় করতে হয়", Problem: "Same as row 3", Column: "question"},
		{Row: 15, Question: "অন্য লেভেলের প্রশ্ন?", Problem: "Level 40 does not exist", Column: "level"},
		{Row: 16, Question: "রচনা লিখুন", Problem: `Unknown question type "essay"`, Column: "type"},
		{Row: 17, Question: "অফিস কোনটি?", Problem: "Office is not in the offices directory", Column: "office"},
	}
	if len(result.problems) != len(want) {
		t.Fatalf("problems = %+v, want %d of them", result.problems, len(want))
	}
	for i, problem := range result.problems {
		if problem != want[i] {
			t.Errorf("problem %d = %+v, want %+v", i, problem, want[i])
		}
	}

	t.Run("a file without the needed columns is refused", func(t *testing.T) {
		for _, rows := range [][][]string{nil, {{"# only a note"}}, {{"level", "question"}, {"21", "খতিয়ান কী?"}}} {
			if _, err := checkImport(rows, known); err == nil {
				t.Errorf("rows %q were accepted", rows)
			}
		}
	})
}

func TestQuestionImport(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "other", "editor")
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "support", "support")
	editor := env.signIn(t, "editor")
	reviewer := env.signIn(t, "reviewer")

	level := LevelInput{TitleBn: "জরুরি সেবা", TitleEn: "Emergency", Difficulty: 1, Topic: Emergency}
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", level), http.StatusCreated, "")
	var source Source
	editor.do(t, http.MethodPost, "/admin/v1/sources",
		SourceInput{TitleBn: "স্থানীয় সরকার আইন", Url: "https://lgd.gov.bd/act", Kind: Act}).decode(t, &source)

	const file = "\xEF\xBB\xBFlevel,type,question,option_a,option_b,option_c,option_d,correct,explanation,source\n" +
		"# a note\n" +
		"1,mcq,রাস্তার বাতি নষ্ট হলে কে ঠিক করে?,জেলা প্রশাসক,পৌরসভা,মন্ত্রণালয়,থানা,B,এটি স্থানীয় সরকারের কাজ।,স্থানীয় সরকার আইন\n" +
		"1,true_false,৯৯৯ নম্বরে কল বিনামূল্যে।,,,,,true,কল করতে টাকা লাগে না।,https://lgd.gov.bd/act\n" +
		"1,mcq,ট্রেড লাইসেন্স কে দেয়?,জেলা প্রশাসক,পৌরসভা,মন্ত্রণালয়,,B,ব্যাখ্যা,স্থানীয় সরকার আইন\n"

	t.Run("the template has the columns and its notes", func(t *testing.T) {
		res := editor.do(t, http.MethodGet, "/admin/v1/question-imports/template", nil)
		expect(t, res, http.StatusOK, "")
		lines := strings.Split(strings.TrimPrefix(string(res.body), "\xEF\xBB\xBF"), "\n")
		if lines[0] != strings.Join(importColumns, ",") || !strings.Contains(lines[1], "# Rows that start with #") {
			t.Errorf("template starts with %q and %q", lines[0], lines[1])
		}
		if !strings.HasPrefix(res.header.Get("Content-Type"), "text/csv") {
			t.Errorf("content type = %q", res.header.Get("Content-Type"))
		}
		// The template can be uploaded as it is: it then holds no questions.
		expect(t, editor.upload(t, "/admin/v1/question-imports", "template.csv", res.body), http.StatusUnprocessableEntity, "invalid_import_file")
	})

	t.Run("files that cannot be used are refused", func(t *testing.T) {
		expect(t, editor.upload(t, "/admin/v1/question-imports", "batch.pdf", []byte("x")), http.StatusUnprocessableEntity, "invalid_import_file")
		expect(t, editor.upload(t, "/admin/v1/question-imports", "batch.xlsx", []byte("not a zip")), http.StatusUnprocessableEntity, "invalid_import_file")
		expect(t, editor.upload(t, "/admin/v1/question-imports", "batch.csv", []byte("question\nখতিয়ান কী?\n")), http.StatusUnprocessableEntity, "invalid_import_file")
		support := env.signIn(t, "support")
		expect(t, support.upload(t, "/admin/v1/question-imports", "batch.csv", []byte(file)), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodGet, "/admin/v1/question-imports/open", nil), http.StatusNoContent, "")
	})

	var first, upload QuestionImport
	t.Run("an upload is checked and waits", func(t *testing.T) {
		res := editor.upload(t, "/admin/v1/question-imports", `C:\batches\first.csv`, []byte(file))
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &first)

		res = editor.upload(t, "/admin/v1/question-imports", "level1_batch.csv", []byte(file))
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &upload)
		if first.FileName != "first.csv" || upload.FileName != "level1_batch.csv" || upload.RowsRead != 3 || upload.Ready != 2 ||
			upload.WithErrors != 1 || len(upload.Problems) != 1 || upload.Problems[0].Row != 5 || upload.Problems[0].Column != "option_d" {
			t.Fatalf("upload = %+v after %+v", upload, first)
		}

		var open QuestionImport
		editor.do(t, http.MethodGet, "/admin/v1/question-imports/open", nil).decode(t, &open)
		if open.Id != upload.Id || open.Ready != 2 {
			t.Errorf("open import = %+v", open)
		}
		// The second upload replaced the first.
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/question-imports/"+first.Id.String()+"/commit", nil), http.StatusNotFound, "import_not_found")

		report := editor.do(t, http.MethodGet, "/admin/v1/question-imports/"+upload.Id.String()+"/problems", nil)
		expect(t, report, http.StatusOK, "")
		if !strings.Contains(string(report.body), "5,ট্রেড লাইসেন্স কে দেয়?,Only 3 options; multiple choice needs 4,option_d") {
			t.Errorf("error report = %q", report.body)
		}
	})

	path := "/admin/v1/question-imports/" + upload.Id.String()
	t.Run("another member cannot touch the file", func(t *testing.T) {
		other := env.signIn(t, "other")
		expect(t, other.do(t, http.MethodPost, path+"/commit", nil), http.StatusNotFound, "import_not_found")
		expect(t, other.do(t, http.MethodGet, path+"/problems", nil), http.StatusNotFound, "import_not_found")
		expect(t, other.do(t, http.MethodDelete, path, nil), http.StatusNoContent, "")
		expect(t, other.do(t, http.MethodGet, "/admin/v1/question-imports/open", nil), http.StatusNoContent, "")
		expect(t, editor.do(t, http.MethodGet, "/admin/v1/question-imports/open", nil), http.StatusOK, "")
	})

	t.Run("the good rows go to the review queue", func(t *testing.T) {
		var done ImportDone
		res := editor.do(t, http.MethodPost, path+"/commit", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &done)
		if done.Imported != 2 {
			t.Fatalf("imported %d questions, want 2", done.Imported)
		}

		var queue ReviewQueue
		reviewer.do(t, http.MethodGet, "/admin/v1/review-queue", nil).decode(t, &queue)
		if len(queue.Items) != 2 {
			t.Fatalf("review queue = %+v", queue)
		}
		var question Question
		reviewer.do(t, http.MethodGet, "/admin/v1/questions/"+queue.Items[0].Id.String(), nil).decode(t, &question)
		if question.Origin != QuestionOriginImport || question.Status != QuestionStatusInReview || question.WrittenBy == nil ||
			question.WrittenBy.Name != "editor" || len(question.History) != 2 || question.SourceId == nil || *question.SourceId != source.Id {
			t.Errorf("imported question = %+v", question)
		}
		// The importer wrote the questions, so someone else approves them.
		decision := ReviewDecision{Decision: Approve}
		expect(t, reviewer.do(t, http.MethodPost, "/admin/v1/questions/"+question.Id.String()+"/review", decision), http.StatusOK, "")

		if summaries := env.auditSummaries(t); !strings.Contains(strings.Join(summaries, "\n"), "Imported 2 questions from level1_batch.csv") {
			t.Errorf("audit log = %q", summaries)
		}
		expect(t, editor.do(t, http.MethodPost, path+"/commit", nil), http.StatusNotFound, "import_not_found")
		expect(t, editor.do(t, http.MethodGet, "/admin/v1/question-imports/open", nil), http.StatusNoContent, "")
	})

	t.Run("the same file again has nothing new", func(t *testing.T) {
		var again QuestionImport
		res := editor.upload(t, "/admin/v1/question-imports", "level1_batch.csv", []byte(file))
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &again)
		if again.Ready != 0 || again.WithErrors != 3 || !strings.HasPrefix(again.Problems[0].Problem, "Same as an existing question (Q-") {
			t.Fatalf("second upload = %+v", again)
		}
		againPath := "/admin/v1/question-imports/" + again.Id.String()
		expect(t, editor.do(t, http.MethodPost, againPath+"/commit", nil), http.StatusUnprocessableEntity, "nothing_to_import")
		expect(t, editor.do(t, http.MethodDelete, againPath, nil), http.StatusNoContent, "")
		expect(t, editor.do(t, http.MethodGet, "/admin/v1/question-imports/open", nil), http.StatusNoContent, "")
	})
}

func TestCheckImportNewTypesAndSubject(t *testing.T) {
	sourceID := uuid.New()
	known := importLookup{
		levels:   map[int]bool{1: true},
		sources:  map[string]uuid.UUID{"বাংলাপিডিয়া": sourceID},
		offices:  map[string]string{},
		subjects: map[string]string{"liberation_war": "liberation_war", "মুক্তিযুদ্ধ ১৯৭১": "liberation_war"},
		prompts:  map[string]int32{},
	}
	header := []string{"level", "type", "question", "option_a", "option_b", "option_c", "option_d",
		"correct", "explanation", "source", "subject", "source_quote", "difficulty"}
	rows := [][]string{
		header,
		{"1", "gap", "মুজিবনগর সরকার শপথ নেয় ____ এপ্রিল ১৯৭১।", "১০", "১৭", "২৬", "৩০", "B", "১৭ এপ্রিল শপথ নেয়।", "বাংলাপিডিয়া", "মুক্তিযুদ্ধ ১৯৭১", "১৭ এপ্রিল ১৯৭১ শপথ গ্রহণ করে", "2"},
		{"1", "odd_one_out", "কোনটি বীরশ্রেষ্ঠ নন?", "ক", "খ", "গ", "ঘ", "D", "ব্যাখ্যা", "বাংলাপিডিয়া", "liberation_war", "", ""},
		{"1", "year", "বিজয় দিবস কোন সালে?", "১৯৬৯", "১৯৭০", "১৯৭১", "১৯৭২", "C", "ব্যাখ্যা", "বাংলাপিডিয়া", "", "", ""},
		{"1", "number", "কতটি সেক্টর ছিল?", "৯", "১০", "১১", "১২", "C", "ব্যাখ্যা", "বাংলাপিডিয়া", "no_such_subject", "", ""},
		{"1", "gap", "তিনটি মাত্র?", "ক", "খ", "গ", "", "A", "ব্যাখ্যা", "বাংলাপিডিয়া", "", "", ""},
	}
	result, err := checkImport(rows, known)
	if err != nil {
		t.Fatal(err)
	}
	if len(result.good) != 3 || len(result.problems) != 2 {
		t.Fatalf("got %d good and %d problems: %+v", len(result.good), len(result.problems), result.problems)
	}
	gap := result.good[0]
	if gap.Type != Gap || !gap.Options[1].Correct || gap.SubjectKey == nil || *gap.SubjectKey != "liberation_war" ||
		gap.SourceQuote != "১৭ এপ্রিল ১৯৭১ শপথ গ্রহণ করে" || gap.Difficulty != 2 {
		t.Errorf("gap row = %+v", gap)
	}
	if odd := result.good[1]; odd.Type != OddOneOut || !odd.Options[3].Correct {
		t.Errorf("odd one out row = %+v", odd)
	}
	if year := result.good[2]; year.Type != Number || year.SubjectKey != nil {
		t.Errorf("year row = %+v", year)
	}
	if p := result.problems[0]; p.Column != "subject" {
		t.Errorf("first problem = %+v, want the subject", p)
	}
	if p := result.problems[1]; p.Column != "option_d" {
		t.Errorf("second problem = %+v, want the missing fourth option", p)
	}
}
