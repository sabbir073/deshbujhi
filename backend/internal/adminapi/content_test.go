package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strings"
	"testing"
	"time"
)

// exec runs SQL against the test database.
func (e *testEnv) exec(t *testing.T, sql string, args ...any) {
	t.Helper()
	if _, err := e.db.Exec(context.Background(), sql, args...); err != nil {
		t.Fatalf("exec: %v", err)
	}
}

func TestSources(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	editor := env.signIn(t, "editor")

	input := SourceInput{TitleBn: " জন্ম ও মৃত্যু নিবন্ধন আইন, ২০০৪ ", Url: "https://bdlaws.minlaw.gov.bd/act-921.html", Kind: Act}
	var source Source

	t.Run("an editor adds a source", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, "/admin/v1/sources", input)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &source)
		if source.TitleBn != "জন্ম ও মৃত্যু নিবন্ধন আইন, ২০০৪" || source.Status != UpToDate || source.LastCheckedOn.Format(time.DateOnly) != "2026-12-04" {
			t.Fatalf("source = %+v", source)
		}
	})

	t.Run("a link must be https and a title is needed", func(t *testing.T) {
		bad := input
		bad.Url = "http://example.com"
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/sources", bad), http.StatusUnprocessableEntity, "invalid_source")
		bad = input
		bad.TitleBn = "  "
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/sources", bad), http.StatusUnprocessableEntity, "invalid_source")
	})

	t.Run("support may read but not write", func(t *testing.T) {
		support := env.signIn(t, "support")
		expect(t, support.do(t, http.MethodGet, "/admin/v1/sources", nil), http.StatusOK, "")
		expect(t, support.do(t, http.MethodPost, "/admin/v1/sources", input), http.StatusForbidden, "not_allowed")
	})

	path := "/admin/v1/sources/" + source.Id.String()

	t.Run("the text is kept but left out of the list", func(t *testing.T) {
		text := "ধারা ৫: জন্মের ৪৫ দিনের মধ্যে নিবন্ধন করিতে হইবে।"
		withText := input
		withText.BodyText = &text
		res := editor.do(t, http.MethodPut, path, withText)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &source)
		if source.BodyText != text {
			t.Fatalf("text = %q", source.BodyText)
		}
		var list SourceList
		editor.do(t, http.MethodGet, "/admin/v1/sources", nil).decode(t, &list)
		if len(list.Items) != 1 || list.Items[0].BodyText != "" {
			t.Fatalf("list = %+v", list)
		}
	})

	t.Run("a check falls due after 30 days", func(t *testing.T) {
		env.clock.Advance(30 * 24 * time.Hour)
		editor = env.signIn(t, "editor")
		editor.do(t, http.MethodGet, path, nil).decode(t, &source)
		if source.Status != CheckDue {
			t.Fatalf("status = %s", source.Status)
		}
		res := editor.do(t, http.MethodPost, path+"/checked", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &source)
		if source.Status != UpToDate || source.LastCheckedOn.Format(time.DateOnly) != "2027-01-03" {
			t.Fatalf("source = %+v", source)
		}
	})

	env.exec(t, `INSERT INTO levels (number, title_bn, title_en) VALUES (1, 'ক', 'A')`)
	env.exec(t, `INSERT INTO questions (level_id, type, prompt_bn, explanation_bn, status, source_id) VALUES
		(1, 'mcq', 'ক', 'খ', 'published', $1), (1, 'mcq', 'গ', 'ঘ', 'draft', $1), (1, 'mcq', 'ঙ', 'চ', 'retired', $1)`, source.Id)

	t.Run("a cited source cannot be removed", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodDelete, path, nil), http.StatusConflict, "source_in_use")
	})

	t.Run("a changed source flags its questions", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, path+"/changed", SourceChangedRequest{PullQuestions: false})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &source)
		if source.Status != Changed || source.Questions != 2 || source.ToRecheck != 2 {
			t.Fatalf("source = %+v", source)
		}
		if got := env.count(t, `SELECT count(*) FROM questions WHERE status = 'published'`); got != 1 {
			t.Fatalf("published = %d, want 1: flagging alone pulls nothing", got)
		}
	})

	t.Run("pulling takes the published questions to the review queue", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodPost, path+"/changed", SourceChangedRequest{PullQuestions: true}), http.StatusOK, "")
		if got := env.count(t, `SELECT count(*) FROM questions WHERE status = 'in_review' AND submitted_at IS NOT NULL`); got != 1 {
			t.Fatalf("in review = %d, want 1", got)
		}
		if got := env.count(t, `SELECT count(*) FROM questions WHERE status = 'draft'`); got != 1 {
			t.Fatalf("drafts = %d, want 1: a draft stays a draft", got)
		}
	})

	t.Run("an unused source can be removed", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, "/admin/v1/sources", SourceInput{TitleBn: "৯৯৯", Url: "", Kind: Website})
		expect(t, res, http.StatusCreated, "")
		var other Source
		res.decode(t, &other)
		expect(t, editor.do(t, http.MethodDelete, "/admin/v1/sources/"+other.Id.String(), nil), http.StatusNoContent, "")
		expect(t, editor.do(t, http.MethodGet, "/admin/v1/sources/"+other.Id.String(), nil), http.StatusNotFound, "source_not_found")
	})

	if got := strings.Join(env.auditSummaries(t), "\n"); !strings.Contains(got, "2 questions to recheck, 1 pulled from rounds") {
		t.Fatalf("audit log lacks the pull:\n%s", got)
	}
}

// count runs a query that gives one number.
func (e *testEnv) count(t *testing.T, sql string, args ...any) int {
	t.Helper()
	var n int
	if err := e.db.QueryRow(context.Background(), sql, args...).Scan(&n); err != nil {
		t.Fatalf("count: %v", err)
	}
	return n
}

func TestLevels(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "owner", "owner")
	env.addMember(t, "editor", "editor")
	editor := env.signIn(t, "editor")
	owner := env.signIn(t, "owner")

	input := LevelInput{TitleBn: "জরুরি সেবা", TitleEn: "Emergency services", SubtitleBn: "৯৯৯, ফায়ার সার্ভিস", SubtitleEn: "999, fire service", Difficulty: 1, Topic: Emergency}
	var first, second Level

	t.Run("levels are numbered in the order they are added", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, "/admin/v1/levels", input)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &first)
		res = editor.do(t, http.MethodPost, "/admin/v1/levels", input)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &second)
		if first.Number != 1 || second.Number != 2 || first.Status != LevelStatusNeedsQuestions || second.Status != LevelStatusDraft || first.Rounds != 5 || first.PassPercent != 90 {
			t.Fatalf("first = %+v, second = %+v", first, second)
		}
	})

	t.Run("difficulty has five steps", func(t *testing.T) {
		bad := input
		bad.Difficulty = 6
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", bad), http.StatusUnprocessableEntity, "invalid_level")
	})

	firstPath := fmt.Sprintf("/admin/v1/levels/%d", first.Id)
	secondPath := fmt.Sprintf("/admin/v1/levels/%d", second.Id)

	t.Run("details can be edited", func(t *testing.T) {
		edited := input
		edited.TitleBn = "জরুরি নম্বর"
		edited.Topic = Rights
		res := editor.do(t, http.MethodPut, firstPath, edited)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &first)
		if first.TitleBn != "জরুরি নম্বর" || first.Topic != Rights {
			t.Fatalf("level = %+v", first)
		}
		expect(t, editor.do(t, http.MethodPut, "/admin/v1/levels/999", edited), http.StatusNotFound, "level_not_found")
	})

	t.Run("only an owner publishes", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodPost, firstPath+"/publish", nil), http.StatusForbidden, "not_allowed")
	})

	// Two approved questions are the minimum in this test.
	env.exec(t, `UPDATE levels SET min_to_publish = 2`)
	addQuestions := func(levelID, n int) {
		for range n {
			env.exec(t, `INSERT INTO questions (level_id, type, prompt_bn, explanation_bn, status) VALUES ($1, 'mcq', 'ক', 'খ', 'published')`, levelID)
		}
	}
	addComments := func(path string, n int) Level {
		var level Level
		for i := range n {
			res := editor.do(t, http.MethodPost, path+"/comments", LevelCommentInput{TitleBn: "জরুরি সেবার বন্ধু", TextBn: fmt.Sprintf("মন্তব্য %d", i+1)})
			expect(t, res, http.StatusOK, "")
			res.decode(t, &level)
		}
		return level
	}

	t.Run("publishing waits for questions, then comments", func(t *testing.T) {
		addQuestions(first.Id, 1)
		expect(t, owner.do(t, http.MethodPost, firstPath+"/publish", nil), http.StatusConflict, "not_enough_questions")
		addQuestions(first.Id, 1)
		expect(t, owner.do(t, http.MethodPost, firstPath+"/publish", nil), http.StatusConflict, "not_enough_comments")
		first = addComments(firstPath, 4)
		expect(t, owner.do(t, http.MethodPost, firstPath+"/publish", nil), http.StatusConflict, "not_enough_comments")
	})

	t.Run("a comment needs a name and a text", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, firstPath+"/comments", LevelCommentInput{TitleBn: "", TextBn: "মন্তব্য"})
		expect(t, res, http.StatusUnprocessableEntity, "invalid_comment")
	})

	t.Run("levels open in order", func(t *testing.T) {
		addQuestions(second.Id, 2)
		addComments(secondPath, 5)
		expect(t, owner.do(t, http.MethodPost, secondPath+"/publish", nil), http.StatusConflict, "earlier_level_not_live")
	})

	t.Run("a complete level is published once", func(t *testing.T) {
		first = addComments(firstPath, 1)
		res := owner.do(t, http.MethodPost, firstPath+"/publish", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &first)
		if first.Status != LevelStatusLive || first.Approved != 2 || len(first.Comments) != 5 {
			t.Fatalf("level = %+v", first)
		}
		expect(t, owner.do(t, http.MethodPost, firstPath+"/publish", nil), http.StatusConflict, "level_already_live")
	})

	t.Run("a live level keeps its five comments", func(t *testing.T) {
		commentPath := firstPath + "/comments/" + first.Comments[0].Id.String()
		expect(t, editor.do(t, http.MethodDelete, commentPath, nil), http.StatusConflict, "not_enough_comments")

		res := editor.do(t, http.MethodPut, commentPath, LevelCommentInput{TitleBn: "নতুন নাম", TextBn: "নতুন মন্তব্য"})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &first)
		if first.Comments[0].TextBn != "নতুন মন্তব্য" {
			t.Fatalf("comments = %+v", first.Comments)
		}

		first = addComments(firstPath, 1)
		res = editor.do(t, http.MethodDelete, commentPath, nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &first)
		if len(first.Comments) != 5 {
			t.Fatalf("comments = %d, want 5", len(first.Comments))
		}
		gone := editor.do(t, http.MethodPut, commentPath, LevelCommentInput{TitleBn: "নাম", TextBn: "মন্তব্য"})
		expect(t, gone, http.StatusNotFound, "comment_not_found")
	})

	t.Run("the list counts live and unfinished levels", func(t *testing.T) {
		var list LevelList
		res := editor.do(t, http.MethodGet, "/admin/v1/levels", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &list)
		if list.Live != 1 || list.InProgress != 1 || list.MinComments != 5 || len(list.Items) != 2 {
			t.Fatalf("list = %+v", list)
		}
		if got := list.Items[1]; got.Status != LevelStatusDraft || got.Approved != 2 || got.Comments != 5 || got.Missing != 0 {
			t.Fatalf("second = %+v", got)
		}
	})

	if got := strings.Join(env.auditSummaries(t), "\n"); !strings.Contains(got, "Published level 1") {
		t.Fatalf("audit log lacks the publish:\n%s", got)
	}
}
