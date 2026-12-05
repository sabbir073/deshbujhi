package adminapi

import (
	"fmt"
	"net/http"
	"net/url"
	"testing"

	"github.com/google/uuid"
)

// seedDailyBank gives two published levels twelve questions the daily challenge may ask,
// and one draft it may not. It returns the ids of the questions that fit.
func seedDailyBank(t *testing.T, env *testEnv) []uuid.UUID {
	t.Helper()
	env.exec(t, `INSERT INTO levels (number, title_bn, title_en, is_published) VALUES (1, 'জরুরি সেবা', 'Emergency', true), (2, 'ভূমি', 'Land', true)`)
	ids := make([]uuid.UUID, 0, 12)
	for i := range 13 {
		id := uuid.MustParse(fmt.Sprintf("00000000-0000-7000-8000-%012d", i+1))
		status := "published"
		if i == 12 {
			status = "draft"
		} else {
			ids = append(ids, id)
		}
		env.exec(t, `
			INSERT INTO questions (id, level_id, type, status, prompt_bn, explanation_bn, times_answered, times_correct)
			SELECT $1, l.id, 'mcq', $2::question_status, $3, 'ব্যাখ্যা', 4, 3
			FROM levels l WHERE l.number = $4`, id, status, fmt.Sprintf("প্রশ্ন %d", i+1), i%2+1)
	}
	return ids
}

// The clock of the tests stands at noon in Dhaka on Friday 4 December 2026.
func TestDailyPlan(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	ids := seedDailyBank(t, env)
	draft := uuid.MustParse("00000000-0000-7000-8000-000000000013")
	editor := env.signIn(t, "editor")
	support := env.signIn(t, "support")
	const plan = "/admin/v1/daily-plan"
	week := func() DailyWeek {
		t.Helper()
		var out DailyWeek
		res := support.do(t, http.MethodGet, plan, nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &out)
		return out
	}

	t.Run("the week starts today and is empty", func(t *testing.T) {
		got := week()
		if got.Size != 5 || got.RepeatAfterDays != 60 || len(got.Days) != 7 || got.Days[0].Day.String() != "2026-12-04" || got.Days[6].Day.String() != "2026-12-10" {
			t.Fatalf("week = %+v", got)
		}
		for _, day := range got.Days {
			if day.Locked || len(day.Questions) != 0 {
				t.Errorf("day = %+v", day)
			}
		}
	})

	monday := plan + "/2026-12-07"
	t.Run("only the people who write questions plan a day", func(t *testing.T) {
		picked := DailyPlanInput{QuestionIds: ids[:3]}
		expect(t, support.do(t, http.MethodPut, monday, picked), http.StatusForbidden, "not_allowed")
		expect(t, editor.do(t, http.MethodPut, monday, DailyPlanInput{QuestionIds: ids[:6]}), http.StatusUnprocessableEntity, "invalid_daily_plan")
		expect(t, editor.do(t, http.MethodPut, monday, DailyPlanInput{QuestionIds: []uuid.UUID{ids[0], ids[0]}}), http.StatusUnprocessableEntity, "invalid_daily_plan")
		expect(t, editor.do(t, http.MethodPut, monday, DailyPlanInput{QuestionIds: []uuid.UUID{draft}}), http.StatusUnprocessableEntity, "invalid_daily_plan")
		expect(t, editor.do(t, http.MethodPut, plan+"/2026-12-03", picked), http.StatusUnprocessableEntity, "invalid_daily_plan")

		var day DailyDay
		res := editor.do(t, http.MethodPut, monday, picked)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &day)
		if len(day.Questions) != 3 || day.Questions[0].Id != ids[0] || day.Questions[0].Level != 1 ||
			day.Questions[0].CorrectPercent == nil || *day.Questions[0].CorrectPercent != 75 {
			t.Errorf("day = %+v", day)
		}
	})

	t.Run("the candidates leave out what is picked, on this day or another", func(t *testing.T) {
		var list DailyCandidates
		res := support.do(t, http.MethodGet, plan+"/2026-12-08/candidates", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &list)
		if len(list.Items) != 9 {
			t.Fatalf("%d candidates for Tuesday, want 9", len(list.Items))
		}
		for _, item := range list.Items {
			if item.Id == ids[0] || item.Id == ids[1] || item.Id == ids[2] || item.Id == draft {
				t.Errorf("candidate %s is taken or not fit", item.Id)
			}
		}
		res = support.do(t, http.MethodGet, plan+"/2026-12-08/candidates?search="+url.QueryEscape("প্রশ্ন 12"), nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &list)
		if len(list.Items) != 1 || list.Items[0].Id != ids[11] {
			t.Errorf("search = %+v", list.Items)
		}
	})

	t.Run("auto-fill tops the days up without a repeat, as far as the bank goes", func(t *testing.T) {
		expect(t, support.do(t, http.MethodPost, plan+"/auto-fill", nil), http.StatusForbidden, "not_allowed")
		var got DailyWeek
		res := editor.do(t, http.MethodPost, plan+"/auto-fill", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &got)

		seen := map[uuid.UUID]bool{}
		total := 0
		for _, day := range got.Days {
			levels := map[int]bool{}
			for _, question := range day.Questions {
				if seen[question.Id] {
					t.Errorf("question %s is on two days", question.Id)
				}
				seen[question.Id] = true
				levels[question.Level] = true
				total++
			}
			if len(day.Questions) > 1 && len(levels) < 2 {
				t.Errorf("%s asks one level only", day.Day)
			}
		}
		// Monday keeps its three. The nine left fill today, and Saturday gets the last four.
		if total != 12 || len(got.Days[0].Questions) != 5 || len(got.Days[1].Questions) != 4 || len(got.Days[3].Questions) != 3 {
			t.Errorf("total = %d, days = %d %d %d %d", total, len(got.Days[0].Questions), len(got.Days[1].Questions), len(got.Days[2].Questions), len(got.Days[3].Questions))
		}
	})

	t.Run("a day players already got is locked", func(t *testing.T) {
		env.exec(t, `INSERT INTO daily_challenges (day, question_ids) VALUES ('2026-12-04', $1)`, ids[:5])
		expect(t, editor.do(t, http.MethodPut, plan+"/2026-12-04", DailyPlanInput{QuestionIds: ids[:2]}), http.StatusConflict, "daily_day_locked")
		if today := week().Days[0]; !today.Locked || len(today.Questions) != 5 {
			t.Errorf("today = %+v", today)
		}
		want := []string{"Auto-filled the daily challenge of 2 days", "Picked 3 of 5 questions for the daily challenge of 2026-12-07"}
		log := supportLog(t, env)
		if len(log) != len(want) || log[0] != want[0] || log[1] != want[1] {
			t.Errorf("audit log = %q", log)
		}
	})
}
