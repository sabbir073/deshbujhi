package adminapi

import (
	"net/http"
	"strings"
	"testing"
)

// seedClass builds on the players: the class of Karim Sir, with Ayesha in it, gets work
// for next week, a question Ayesha got wrong, and a report about its teacher.
func seedClass(t *testing.T, env *testEnv) {
	t.Helper()
	now := seedPlayers(t, env)
	env.exec(t, `INSERT INTO class_assignments (class_id, level_number, due_on) VALUES ('`+karimSir+`', 1, '2026-12-11')`)
	env.exec(t, `
		INSERT INTO user_seen_questions (user_id, question_id, last_seen_at, last_correct) VALUES
			('`+ayesha+`', '`+ayesha+`', $1, true), ('`+ayesha+`', '`+guest+`', $1, false)`, now)
	env.exec(t, `
		INSERT INTO player_reports (reporter_id, reported_id, reason, note)
		VALUES ('`+speedy+`', '`+karimSir+`', 'name', 'The name of the class is not a class')`)
}

func TestClasses(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "support", "support")
	seedClass(t, env)
	reviewer := env.signIn(t, "reviewer")
	support := env.signIn(t, "support")
	page := "/admin/v1/classes/" + karimSir
	why := ReasonRequest{Reason: "Not a real class, reported by a player"}
	notices := func() int {
		return env.count(t, `SELECT count(*) FROM announcements WHERE user_id = $1`, karimSir)
	}

	t.Run("the list counts the week and shows each class", func(t *testing.T) {
		var list ClassList
		res := reviewer.do(t, http.MethodGet, "/admin/v1/classes", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &list)
		if list.Classes != 1 || list.Students != 1 || list.ActiveThisWeek != 1 || list.StudentsPlayed != 1 || list.Reported != 1 || len(list.Items) != 1 {
			t.Fatalf("list = %+v", list)
		}
		row := list.Items[0]
		if row.Name != "নবম শ্রেণি · খ" || row.TeacherName != "Karim Sir" || row.Students != 1 || row.PlayedThisWeek != 1 || !row.Reported ||
			row.AssignedLevel == nil || *row.AssignedLevel != 1 || row.DueOn == nil || row.DueOn.String() != "2026-12-11" {
			t.Errorf("row = %+v", row)
		}
	})

	t.Run("a class shows how it played and what it gets wrong", func(t *testing.T) {
		var class ClassDetail
		res := reviewer.do(t, http.MethodGet, page, nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &class)
		// Ayesha finished two rounds this week, with ten and nine right answers.
		if class.Code != "K7P4Q2" || class.TeacherUsername != "karim_teacher" || class.PlayedThisWeek != 1 || class.AverageScore != 9.5 {
			t.Errorf("class = %+v", class)
		}
		if len(class.MostMissed) != 1 || class.MostMissed[0].QuestionId.String() != guest || class.MostMissed[0].WrongPercent != 100 {
			t.Errorf("most missed = %+v", class.MostMissed)
		}
		if len(class.Reports) != 1 || class.Reports[0].Reason != "name" || class.Reports[0].Note == "" {
			t.Errorf("reports = %+v", class.Reports)
		}
		expect(t, reviewer.do(t, http.MethodGet, "/admin/v1/classes/"+gone, nil), http.StatusNotFound, "class_not_found")
	})

	t.Run("only support acts on a class", func(t *testing.T) {
		message := TeacherMessage{TitleBn: "ক্লাসের নাম", BodyBn: "ক্লাসের নামটি বদলে দিন।"}
		expect(t, reviewer.do(t, http.MethodPost, page+"/message", message), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodDelete, page+"/reports", nil), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodDelete, page, why), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodGet, "/admin/v1/classes/export", nil), http.StatusForbidden, "not_allowed")
		expect(t, support.do(t, http.MethodDelete, page, ReasonRequest{Reason: "x"}), http.StatusUnprocessableEntity, "reason_required")
		expect(t, support.do(t, http.MethodPost, page+"/message", TeacherMessage{TitleBn: " ", BodyBn: "ক"}), http.StatusUnprocessableEntity, "invalid_message")
		expect(t, support.do(t, http.MethodPost, "/admin/v1/classes/"+gone+"/message", message), http.StatusNotFound, "class_not_found")
		if log := supportLog(t, env); len(log) != 0 || notices() != 0 {
			t.Errorf("audit log = %q, notices = %d", log, notices())
		}
	})

	t.Run("a message lands in the inbox of the teacher", func(t *testing.T) {
		message := TeacherMessage{TitleBn: " ক্লাসের নাম ", BodyBn: strings.Repeat("ক", 200)}
		expect(t, support.do(t, http.MethodPost, page+"/message", message), http.StatusNoContent, "")
		if notices() != 1 {
			t.Fatalf("notices = %d, want 1", notices())
		}
		// The inbox shows the start of a long message.
		summary := env.count(t, `SELECT char_length(summary_bn) FROM announcements WHERE user_id = $1 AND title_bn = 'ক্লাসের নাম'`, karimSir)
		if summary != 160 {
			t.Errorf("summary length = %d, want 160", summary)
		}
	})

	t.Run("the classes come as a file", func(t *testing.T) {
		res := support.do(t, http.MethodGet, "/admin/v1/classes/export", nil)
		expect(t, res, http.StatusOK, "")
		lines := strings.Split(strings.TrimSpace(strings.TrimPrefix(string(res.body), string(byteOrderMark))), "\n")
		if len(lines) != 2 || !strings.HasPrefix(lines[0], "class,school,code,teacher,") ||
			!strings.Contains(lines[1], ",K7P4Q2,Karim Sir,karim_teacher,1,1,1,2026-12-11,true,") {
			t.Errorf("file = %q", lines)
		}
	})

	t.Run("reports can be dismissed", func(t *testing.T) {
		expect(t, support.do(t, http.MethodDelete, page+"/reports", nil), http.StatusNoContent, "")
		expect(t, support.do(t, http.MethodDelete, page+"/reports", nil), http.StatusConflict, "class_not_reported")
		var list ClassList
		reviewer.do(t, http.MethodGet, "/admin/v1/classes", nil).decode(t, &list)
		if list.Reported != 0 || list.Items[0].Reported {
			t.Errorf("list = %+v", list)
		}
	})

	t.Run("closing a class frees its students and tells the teacher", func(t *testing.T) {
		expect(t, support.do(t, http.MethodDelete, page, why), http.StatusNoContent, "")
		if left := env.count(t, `SELECT (SELECT count(*) FROM classes) + (SELECT count(*) FROM class_members) + (SELECT count(*) FROM class_assignments)`); left != 0 {
			t.Errorf("rows left of the class = %d", left)
		}
		if notices() != 2 {
			t.Errorf("notices = %d, want 2", notices())
		}
		expect(t, support.do(t, http.MethodDelete, page, why), http.StatusNotFound, "class_not_found")
		expect(t, reviewer.do(t, http.MethodGet, page, nil), http.StatusNotFound, "class_not_found")

		want := []string{
			`Closed class "নবম শ্রেণি · খ"`,
			`Dismissed 1 report about class "নবম শ্রেণি · খ"`,
			"Exported the list of classes",
			`Messaged the teacher of class "নবম শ্রেণি · খ": "ক্লাসের নাম"`,
		}
		if log := supportLog(t, env); strings.Join(log, "|") != strings.Join(want, "|") {
			t.Errorf("audit log = %q", log)
		}
	})
}

func TestSummaryOf(t *testing.T) {
	if got := summaryOf("ছোট বার্তা"); got != "ছোট বার্তা" {
		t.Errorf("short message = %q", got)
	}
	long := []rune(summaryOf(strings.Repeat("ক", 400)))
	if len(long) != 160 || long[159] != '…' {
		t.Errorf("long message = %d runes ending in %q", len(long), long[len(long)-1])
	}
}
