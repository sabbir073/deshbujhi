package adminapi

import (
	"context"
	"net/http"
	"testing"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// seedReports builds on the players: their two questions get a source that changed, and
// the question with the open report of Ayesha is reported by three more players.
func seedReports(t *testing.T, env *testEnv) {
	t.Helper()
	now := seedPlayers(t, env)
	env.exec(t, `
		INSERT INTO sources (id, title_bn, kind, last_checked_on, changed_at)
		VALUES ('`+ayesha+`', 'পাসপোর্ট ফি ও প্রক্রিয়া', 'other', '2026-09-01', '2026-09-02T06:00:00Z')`)
	env.exec(t, `UPDATE questions SET source_id = '`+ayesha+`', needs_recheck = true`)
	env.exec(t, `UPDATE questions SET prompt_bn = 'পাসপোর্ট ফি কত?' WHERE id = '`+guest+`'`)
	env.exec(t, `
		INSERT INTO question_reports (question_id, user_id, reason, detail, question_version, created_at) VALUES
			('`+guest+`', '`+speedy+`', 'outdated', 'ফি তো বেড়ে গেছে', 1, $1::timestamptz - interval '2 hours'),
			('`+guest+`', '`+karimSir+`', 'outdated', 'উত্তরটা পুরনো মনে হচ্ছে।', 1, $1::timestamptz - interval '1 hour'),
			('`+guest+`', '`+guest+`', 'typo', '', 1, $1::timestamptz - interval '3 hours')`, now)
}

// picked gives the questions of level 1 a new round may ask.
func picked(t *testing.T, env *testEnv) int {
	t.Helper()
	ids, err := store.New(env.db).PickQuestions(context.Background(), store.PickQuestionsParams{
		UserID:     uuid.MustParse(ayesha),
		LevelID:    int32(env.count(t, `SELECT id FROM levels WHERE number = 1`)),
		ExcludeIds: []uuid.UUID{},
		MaxCount:   10,
	})
	if err != nil {
		t.Fatal(err)
	}
	return len(ids)
}

func TestReports(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "editor", "editor")
	seedReports(t, env)
	reviewer := env.signIn(t, "reviewer")
	editor := env.signIn(t, "editor")
	page := "/admin/v1/reports/" + guest

	t.Run("the queue lists questions, with the reason most players gave", func(t *testing.T) {
		var queue ReportQueue
		res := editor.do(t, http.MethodGet, "/admin/v1/reports", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &queue)
		if queue.Open != 1 || queue.Fixed != 1 || queue.Dismissed != 0 || queue.RewardCoins != 20 || len(queue.Items) != 1 {
			t.Fatalf("queue = %+v", queue)
		}
		row := queue.Items[0]
		if row.QuestionId.String() != guest || row.PromptBn != "পাসপোর্ট ফি কত?" || row.Reason != ReasonOutdated || row.Reports != 4 || row.Pulled {
			t.Errorf("row = %+v", row)
		}

		editor.do(t, http.MethodGet, "/admin/v1/reports?state=fixed", nil).decode(t, &queue)
		if len(queue.Items) != 1 || queue.Items[0].QuestionId.String() != ayesha || queue.Items[0].Reports != 1 {
			t.Errorf("fixed tab = %+v", queue.Items)
		}
		editor.do(t, http.MethodGet, "/admin/v1/reports?state=dismissed", nil).decode(t, &queue)
		if len(queue.Items) != 0 {
			t.Errorf("dismissed tab = %+v", queue.Items)
		}
	})

	t.Run("a reported question shows the notes and the change of its source", func(t *testing.T) {
		var question ReportedQuestion
		res := editor.do(t, http.MethodGet, page, nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.LevelNumber != 1 || question.Number == 0 || question.Reports != 4 || question.Pulled || question.RewardCoins != 20 {
			t.Errorf("question = %+v", question)
		}
		change := question.SourceChange
		if change == nil || change.TitleBn != "পাসপোর্ট ফি ও প্রক্রিয়া" || change.Flagged != 2 || change.ChangedAt == nil {
			t.Errorf("source change = %+v", change)
		}
		// Two of the four reports came with a note. The latest is first.
		if len(question.Comments) != 2 || question.Comments[0].PlayerName != "Karim Sir" ||
			question.Comments[1].Detail != "ফি তো বেড়ে গেছে" || question.Comments[1].Reason != ReasonOutdated {
			t.Errorf("comments = %+v", question.Comments)
		}

		expect(t, editor.do(t, http.MethodGet, "/admin/v1/reports/"+gone, nil), http.StatusNotFound, "question_not_found")
	})

	t.Run("only a reviewer acts on reports", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodPut, page+"/pull", PullRequest{Pulled: true}), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodPost, page+"/dismiss", nil), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodPost, page+"/fix", nil), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodPost, "/admin/v1/reports/"+gone+"/fix", nil), http.StatusNotFound, "question_not_found")
		// The other question has no open report left.
		expect(t, reviewer.do(t, http.MethodPost, "/admin/v1/reports/"+ayesha+"/fix", nil), http.StatusConflict, "no_open_reports")
		if summaries := supportLog(t, env); len(summaries) != 0 {
			t.Errorf("audit log = %q", summaries)
		}
	})

	t.Run("a pulled question stays out of new rounds", func(t *testing.T) {
		if got := picked(t, env); got != 2 {
			t.Fatalf("picked = %d, want 2", got)
		}
		var question ReportedQuestion
		res := reviewer.do(t, http.MethodPut, page+"/pull", PullRequest{Pulled: true})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if !question.Pulled || picked(t, env) != 1 {
			t.Errorf("pulled = %v, picked = %d", question.Pulled, picked(t, env))
		}
		// Asking again changes nothing and writes nothing.
		expect(t, reviewer.do(t, http.MethodPut, page+"/pull", PullRequest{Pulled: true}), http.StatusOK, "")
		if summaries := supportLog(t, env); len(summaries) != 1 {
			t.Errorf("audit log = %q", summaries)
		}
	})

	t.Run("a fix pays and thanks every player who reported", func(t *testing.T) {
		var closed ReportsClosed
		res := reviewer.do(t, http.MethodPost, page+"/fix", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &closed)
		if closed.Reports != 4 || closed.CoinsEach != 20 {
			t.Errorf("closed = %+v", closed)
		}
		if coins := env.count(t, `SELECT coins FROM profiles WHERE user_id = $1`, ayesha); coins != 360 {
			t.Errorf("coins of Ayesha = %d, want 360", coins)
		}
		paid := env.count(t, `SELECT count(*) FROM coin_transactions WHERE reason = 'report_reward' AND amount = 20 AND ref_id = $1`, guest)
		thanked := env.count(t, `SELECT count(*) FROM announcements WHERE user_id IS NOT NULL AND summary_bn LIKE '%+২০ কয়েন%'`)
		if paid != 4 || thanked != 4 {
			t.Errorf("paid = %d, thanked = %d, want 4 and 4", paid, thanked)
		}
		// The question is back in rounds, and its reports left the open tab.
		if got := picked(t, env); got != 2 {
			t.Errorf("picked = %d, want 2", got)
		}
		var queue ReportQueue
		reviewer.do(t, http.MethodGet, "/admin/v1/reports", nil).decode(t, &queue)
		if queue.Open != 0 || queue.Fixed != 2 || len(queue.Items) != 0 {
			t.Errorf("queue = %+v", queue)
		}
		expect(t, reviewer.do(t, http.MethodPost, page+"/fix", nil), http.StatusConflict, "no_open_reports")

		log := supportLog(t, env)
		if len(log) != 2 || log[0] != "Marked Q-2 fixed: 4 reports, 20 coins each" {
			t.Errorf("audit log = %q", log)
		}
	})

	t.Run("dismissed reports pay nobody", func(t *testing.T) {
		env.exec(t, `INSERT INTO question_reports (question_id, user_id, reason, question_version) VALUES ('`+guest+`', '`+speedy+`', 'other', 1)`)
		var closed ReportsClosed
		res := reviewer.do(t, http.MethodPost, page+"/dismiss", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &closed)
		if closed.Reports != 1 || closed.CoinsEach != 0 {
			t.Errorf("closed = %+v", closed)
		}
		if paid := env.count(t, `SELECT count(*) FROM coin_transactions WHERE reason = 'report_reward'`); paid != 4 {
			t.Errorf("paid = %d, want 4", paid)
		}
		var queue ReportQueue
		reviewer.do(t, http.MethodGet, "/admin/v1/reports?state=dismissed", nil).decode(t, &queue)
		if queue.Dismissed != 1 || len(queue.Items) != 1 || queue.Items[0].Reason != ReasonOther {
			t.Errorf("queue = %+v", queue)
		}
		if log := supportLog(t, env); log[0] != "Dismissed 1 report on Q-2" {
			t.Errorf("audit log = %q", log)
		}
	})
}

func TestBnNumber(t *testing.T) {
	if got := bnNumber(1205); got != "১২০৫" {
		t.Errorf("bnNumber(1205) = %q", got)
	}
}
