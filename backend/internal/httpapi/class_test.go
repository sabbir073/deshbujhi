package httpapi

import (
	"net/http"
	"testing"

	"github.com/google/uuid"
)

func (e *testEnv) classRoom(t *testing.T, token string, id uuid.UUID) ClassRoom {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/classes/"+id.String(), nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("class: status = %d, body = %s", res.status, res.body)
	}
	var room ClassRoom
	res.decode(t, &room)
	return room
}

func (e *testEnv) classReport(t *testing.T, token string, id uuid.UUID) ClassReport {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/classes/"+id.String()+"/progress", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("class progress: status = %d, body = %s", res.status, res.body)
	}
	var report ClassReport
	res.decode(t, &report)
	return report
}

func (e *testEnv) myClasses(t *testing.T, token string) MyClasses {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/classes", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("classes: status = %d, body = %s", res.status, res.body)
	}
	var mine MyClasses
	res.decode(t, &mine)
	return mine
}

func (e *testEnv) joinClass(t *testing.T, token, code string) response {
	t.Helper()
	return e.do(t, http.MethodPost, "/v1/classes/join", JoinClassRequest{Code: code}, bearer(token))
}

func TestClasses(t *testing.T) {
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	env.seedLevel(t, 2, true)

	var teacher GoogleSignInSession
	env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "teacher-1", nil), nil).decode(t, &teacher)
	teacherToken := teacher.Tokens.AccessToken
	asha, babul, outsider := env.signInGuest(t), env.signInGuest(t), env.signInGuest(t)
	ashaToken, babulToken := asha.Tokens.AccessToken, babul.Tokens.AccessToken

	levels := []int{1}
	school := "চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়"
	body := NewClass{Name: "নবম শ্রেণি · খ শাখা", School: &school, Levels: &levels}

	t.Run("a guest cannot open a class", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/classes", body, bearer(ashaToken))
		if res.status != http.StatusForbidden || res.problemCode(t) != "sign_in_required" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a class needs a name and levels that are open", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/classes", NewClass{Name: "ক"}, bearer(teacherToken))
		if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "invalid_class" {
			t.Fatalf("short name: status = %d, body = %s", res.status, res.body)
		}
		closed := []int{9}
		res = env.do(t, http.MethodPost, "/v1/classes", NewClass{Name: "দশম শ্রেণি", Levels: &closed}, bearer(teacherToken))
		if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "invalid_class" {
			t.Fatalf("closed level: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the levels a class can work on are the open ones", func(t *testing.T) {
		env.seedLevel(t, 3, false)
		var levels ClassLevels
		env.do(t, http.MethodGet, "/v1/classes/levels", nil, bearer(teacherToken)).decode(t, &levels)
		if len(levels.Levels) != 2 || levels.Levels[0].Number != 1 || levels.Levels[1].Number != 2 {
			t.Fatalf("levels = %+v", levels)
		}
	})

	var class ClassCard
	t.Run("a signed-in player opens a class and gets its code", func(t *testing.T) {
		res := env.do(t, http.MethodPost, "/v1/classes", body, bearer(teacherToken))
		if res.status != http.StatusCreated {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		res.decode(t, &class)
		if class.Code == nil || len(*class.Code) != 6 || class.Name != body.Name || class.School != school {
			t.Fatalf("class = %+v", class)
		}
		mine := env.myClasses(t, teacherToken)
		if len(mine.Teaching) != 1 || mine.Teaching[0].Id != class.Id || mine.Joined != nil {
			t.Fatalf("classes = %+v", mine)
		}
	})
	code := *class.Code

	t.Run("a student checks the class and joins with the code", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/classes/preview?code="+code, nil, bearer(ashaToken))
		if res.status != http.StatusOK {
			t.Fatalf("preview: status = %d, body = %s", res.status, res.body)
		}
		var preview ClassCard
		res.decode(t, &preview)
		if preview.Id != class.Id || preview.Code != nil || preview.TeacherName != teacher.Me.DisplayName {
			t.Fatalf("preview = %+v", preview)
		}

		for _, token := range []string{ashaToken, babulToken, ashaToken} {
			if res := env.joinClass(t, token, " "+code[:3]+" "+code[3:]); res.status != http.StatusOK {
				t.Fatalf("join: status = %d, body = %s", res.status, res.body)
			}
		}
		mine := env.myClasses(t, ashaToken)
		if mine.Joined == nil || mine.Joined.Id != class.Id || mine.Joined.Students != 2 {
			t.Fatalf("classes = %+v", mine)
		}
	})

	t.Run("joining has its limits", func(t *testing.T) {
		res := env.joinClass(t, ashaToken, "ZZZZZZ")
		if res.status != http.StatusNotFound || res.problemCode(t) != "class_not_found" {
			t.Fatalf("unknown code: status = %d, body = %s", res.status, res.body)
		}
		res = env.joinClass(t, teacherToken, code)
		if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "class_own" {
			t.Fatalf("own class: status = %d, body = %s", res.status, res.body)
		}

		var second ClassCard
		env.do(t, http.MethodPost, "/v1/classes", NewClass{Name: "দশম শ্রেণি"}, bearer(teacherToken)).decode(t, &second)
		res = env.joinClass(t, ashaToken, *second.Code)
		if res.status != http.StatusConflict || res.problemCode(t) != "already_in_class" {
			t.Fatalf("second class: status = %d, body = %s", res.status, res.body)
		}
	})

	env.playRound(t, ashaToken, 1, 1, 0)
	env.playRound(t, babulToken, 1, 1, 4)

	t.Run("a student sees the work, the note and the board", func(t *testing.T) {
		note := "শুক্রবার ক্লাসে জন্ম নিবন্ধন নিয়ে আলোচনা হবে।"
		res := env.do(t, http.MethodPatch, "/v1/classes/"+class.Id.String(), ClassChange{Note: &note}, bearer(teacherToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("set note: status = %d, body = %s", res.status, res.body)
		}

		room := env.classRoom(t, ashaToken, class.Id)
		if room.Note != note || !room.BoardShown || room.Class.Students != 2 || room.Class.Code != nil {
			t.Fatalf("room = %+v", room)
		}
		if room.Work == nil || room.Work.LevelNumber != 1 || room.Work.RoundsPassed != 1 || room.Work.Rounds != testRounds {
			t.Fatalf("work = %+v", room.Work)
		}
		if len(room.Board) != 2 || room.Board[0].UserId != asha.Me.Id || room.Board[0].Rank != 1 || room.Board[0].WeekXp == 0 {
			t.Fatalf("board = %+v", room.Board)
		}

		res = env.do(t, http.MethodGet, "/v1/classes/"+class.Id.String(), nil, bearer(outsider.Tokens.AccessToken))
		if res.status != http.StatusForbidden || res.problemCode(t) != "not_in_class" {
			t.Fatalf("outsider: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the teacher sees how the class is doing", func(t *testing.T) {
		report := env.classReport(t, teacherToken, class.Id)
		if report.Class.Students != 2 || report.PlayedThisWeek != 2 || report.Class.Code == nil || *report.Class.Code != code {
			t.Fatalf("report = %+v", report)
		}
		// One round of ten right and one of six right.
		if report.AverageScore < 7.9 || report.AverageScore > 8.1 {
			t.Fatalf("average = %v", report.AverageScore)
		}
		if report.Work == nil || report.Work.LevelNumber != 1 || report.Work.StudentsPassed != 0 {
			t.Fatalf("work = %+v", report.Work)
		}
		if len(report.MostMissed) == 0 || report.MostMissed[0].WrongPercent < 50 || report.MostMissed[0].WrongPercent > 100 {
			t.Fatalf("most missed = %+v", report.MostMissed)
		}
		if len(report.Students) != 2 || report.Students[0].UserId != asha.Me.Id || report.Students[0].RoundsPassed != 1 ||
			report.Students[1].RoundsPassed != 0 {
			t.Fatalf("students = %+v", report.Students)
		}

		res := env.do(t, http.MethodGet, "/v1/classes/"+class.Id.String()+"/progress", nil, bearer(ashaToken))
		if res.status != http.StatusForbidden || res.problemCode(t) != "not_class_teacher" {
			t.Fatalf("student: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the teacher sets the next work", func(t *testing.T) {
		path := "/v1/classes/" + class.Id.String() + "/assignments"
		res := env.do(t, http.MethodPost, path, ClassWorkRequest{LevelNumber: 9}, bearer(teacherToken))
		if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "invalid_class" {
			t.Fatalf("closed level: status = %d, body = %s", res.status, res.body)
		}
		past := "2020-01-01"
		res = env.do(t, http.MethodPost, path, ClassWorkRequest{LevelNumber: 2, DueOn: &past}, bearer(teacherToken))
		if res.status != http.StatusUnprocessableEntity {
			t.Fatalf("past day: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPost, path, ClassWorkRequest{LevelNumber: 2}, bearer(ashaToken))
		if res.status != http.StatusForbidden {
			t.Fatalf("student: status = %d, body = %s", res.status, res.body)
		}

		// Level 2 is due sooner than level 1, so it becomes the work of the class.
		soon := env.clock.Now().AddDate(0, 0, 2).Format(dayLayout)
		res = env.do(t, http.MethodPost, path, ClassWorkRequest{LevelNumber: 2, DueOn: &soon}, bearer(teacherToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		work := env.classRoom(t, ashaToken, class.Id).Work
		if work == nil || work.LevelNumber != 2 || work.RoundsPassed != 0 {
			t.Fatalf("work = %+v", work)
		}
	})

	t.Run("the teacher hides the board, closes the class and resets the code", func(t *testing.T) {
		no, yes := false, true
		change := ClassChange{ShowBoard: &no, JoiningOpen: &no}
		res := env.do(t, http.MethodPatch, "/v1/classes/"+class.Id.String(), change, bearer(teacherToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		room := env.classRoom(t, babulToken, class.Id)
		if room.BoardShown || len(room.Board) != 1 || room.Board[0].UserId != babul.Me.Id || room.Board[0].Rank != 2 {
			t.Fatalf("room = %+v", room)
		}
		res = env.do(t, http.MethodGet, "/v1/classes/preview?code="+code, nil, bearer(outsider.Tokens.AccessToken))
		if res.status != http.StatusConflict || res.problemCode(t) != "class_closed" {
			t.Fatalf("preview: status = %d, body = %s", res.status, res.body)
		}
		if res = env.joinClass(t, outsider.Tokens.AccessToken, code); res.status != http.StatusConflict {
			t.Fatalf("join: status = %d, body = %s", res.status, res.body)
		}

		change = ClassChange{JoiningOpen: &yes, ResetCode: &yes}
		res = env.do(t, http.MethodPatch, "/v1/classes/"+class.Id.String(), change, bearer(ashaToken))
		if res.status != http.StatusForbidden {
			t.Fatalf("student: status = %d, body = %s", res.status, res.body)
		}
		env.do(t, http.MethodPatch, "/v1/classes/"+class.Id.String(), change, bearer(teacherToken))
		fresh := *env.classReport(t, teacherToken, class.Id).Class.Code
		if fresh == code {
			t.Fatal("the code did not change")
		}
		if res = env.joinClass(t, outsider.Tokens.AccessToken, code); res.status != http.StatusNotFound {
			t.Fatalf("old code: status = %d, body = %s", res.status, res.body)
		}
		if res = env.joinClass(t, outsider.Tokens.AccessToken, fresh); res.status != http.StatusOK {
			t.Fatalf("new code: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("a student is not tied to the class of a suspended teacher", func(t *testing.T) {
		var second GoogleSignInSession
		env.googleSignIn(t, env.google.idToken(t, env.clock.Now(), "teacher-2", nil), nil).decode(t, &second)
		var closed, open ClassCard
		env.do(t, http.MethodPost, "/v1/classes", NewClass{Name: "অষ্টম শ্রেণি"}, bearer(second.Tokens.AccessToken)).decode(t, &closed)
		env.do(t, http.MethodPost, "/v1/classes", NewClass{Name: "সপ্তম শ্রেণি"}, bearer(teacherToken)).decode(t, &open)
		student := env.signInGuest(t).Tokens.AccessToken
		if res := env.joinClass(t, student, *closed.Code); res.status != http.StatusOK {
			t.Fatalf("join: status = %d, body = %s", res.status, res.body)
		}
		if _, err := env.db.Exec(t.Context(), `UPDATE users SET status = 'banned' WHERE id = $1`, second.Me.Id); err != nil {
			t.Fatal(err)
		}
		if res := env.joinClass(t, student, *open.Code); res.status != http.StatusOK {
			t.Fatalf("join another: status = %d, body = %s", res.status, res.body)
		}
		if mine := env.myClasses(t, student); mine.Joined == nil || mine.Joined.Id != open.Id {
			t.Fatalf("classes = %+v", mine)
		}
	})

	t.Run("students leave, are removed, and the class closes", func(t *testing.T) {
		base := "/v1/classes/" + class.Id.String()
		res := env.do(t, http.MethodDelete, base+"/members/me", nil, bearer(babulToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("leave: status = %d, body = %s", res.status, res.body)
		}
		if mine := env.myClasses(t, babulToken); mine.Joined != nil {
			t.Fatalf("classes = %+v", mine)
		}
		res = env.do(t, http.MethodDelete, base+"/members/me", nil, bearer(babulToken))
		if res.status != http.StatusForbidden || res.problemCode(t) != "not_in_class" {
			t.Fatalf("leave twice: status = %d, body = %s", res.status, res.body)
		}

		res = env.do(t, http.MethodDelete, base+"/members/"+asha.Me.Id.String(), nil, bearer(outsider.Tokens.AccessToken))
		if res.status != http.StatusForbidden {
			t.Fatalf("remove by a student: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodDelete, base+"/members/"+asha.Me.Id.String(), nil, bearer(teacherToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("remove: status = %d, body = %s", res.status, res.body)
		}

		res = env.do(t, http.MethodDelete, base, nil, bearer(ashaToken))
		if res.status != http.StatusForbidden {
			t.Fatalf("delete by a student: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodDelete, base, nil, bearer(teacherToken))
		if res.status != http.StatusNoContent {
			t.Fatalf("delete: status = %d, body = %s", res.status, res.body)
		}
		if mine := env.myClasses(t, outsider.Tokens.AccessToken); mine.Joined != nil {
			t.Fatalf("classes = %+v", mine)
		}
		res = env.do(t, http.MethodGet, base+"/progress", nil, bearer(teacherToken))
		if res.status != http.StatusNotFound || res.problemCode(t) != "class_not_found" {
			t.Fatalf("progress: status = %d, body = %s", res.status, res.body)
		}
	})
}
