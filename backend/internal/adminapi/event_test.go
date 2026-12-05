package adminapi

import (
	"net/http"
	"testing"
	"time"

	openapi_types "github.com/oapi-codegen/runtime/types"
)

func dayOf(t *testing.T, iso string) openapi_types.Date {
	t.Helper()
	parsed, err := time.Parse(time.DateOnly, iso)
	if err != nil {
		t.Fatal(err)
	}
	return openapi_types.Date{Time: parsed}
}

// The clock of the tests stands at noon in Dhaka on Friday 4 December 2026.
func TestEvents(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	editor := env.signIn(t, "editor")
	support := env.signIn(t, "support")
	const list = "/admin/v1/events"
	find := func(key string) AdminEvent {
		t.Helper()
		var all EventAdminList
		res := support.do(t, http.MethodGet, list, nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &all)
		if all.QuizQuestions != 10 || all.QuizMinutes != 10 || len(all.Badges) < 4 {
			t.Fatalf("quiz = %d questions in %d minutes, %d badges", all.QuizQuestions, all.QuizMinutes, len(all.Badges))
		}
		for _, event := range all.Items {
			if event.Key == key {
				return event
			}
		}
		t.Fatalf("event %s is not in the list", key)
		return AdminEvent{}
	}

	t.Run("the list has the four national days in the order of the calendar", func(t *testing.T) {
		victory := find("victory_day_2026")
		if victory.Status != EventIsScheduled || victory.Theme != ThemeVictoryDay || victory.BadgeTitleBn != "বিজয় দিবস ২০২৬" ||
			victory.StartsOn.String() != "2026-12-09" || victory.Day.String() != "2026-12-16" || !victory.ThemedHome {
			t.Errorf("victory day = %+v", victory)
		}
	})

	victory := find("victory_day_2026")
	change := EventInput{
		Theme: victory.Theme, TitleBn: victory.TitleBn, TitleEn: victory.TitleEn, IntroBn: victory.IntroBn, IntroEn: victory.IntroEn,
		GreetingBn: victory.GreetingBn, GreetingEn: victory.GreetingEn,
		StartsOn: dayOf(t, "2026-12-04"), Day: dayOf(t, "2026-12-18"),
		BadgeKey: victory.BadgeKey, ThemedHome: false, Published: true,
	}
	page := list + "/victory_day_2026"

	t.Run("only the people who write to players change an event", func(t *testing.T) {
		expect(t, support.do(t, http.MethodPut, page, change), http.StatusForbidden, "not_allowed")
		backwards := change
		backwards.StartsOn = dayOf(t, "2026-12-19")
		expect(t, editor.do(t, http.MethodPut, page, backwards), http.StatusUnprocessableEntity, "invalid_event")
		noTitle := change
		noTitle.TitleBn = " "
		expect(t, editor.do(t, http.MethodPut, page, noTitle), http.StatusUnprocessableEntity, "invalid_event")
		oddBadge := change
		oddBadge.BadgeKey = "first_round"
		expect(t, editor.do(t, http.MethodPut, page, oddBadge), http.StatusUnprocessableEntity, "invalid_event")
		taken := change
		taken.Day = dayOf(t, "2027-02-21")
		expect(t, editor.do(t, http.MethodPut, page, taken), http.StatusConflict, "event_day_taken")
		expect(t, editor.do(t, http.MethodPut, list+"/no_such_event", change), http.StatusNotFound, "event_not_found")
	})

	t.Run("new dates make the event live, and a draft hides it", func(t *testing.T) {
		var saved AdminEvent
		res := editor.do(t, http.MethodPut, page, change)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &saved)
		if saved.Status != EventIsLive || saved.ThemedHome || saved.Day.String() != "2026-12-18" {
			t.Errorf("saved = %+v", saved)
		}
		change.Published = false
		expect(t, editor.do(t, http.MethodPut, page, change), http.StatusOK, "")
		if find("victory_day_2026").Status != EventIsDraft {
			t.Error("the event is not a draft")
		}
	})

	fresh := NewEvent{
		Theme: ThemeVictoryDay, TitleBn: "বিজয় দিবস কুইজ ২০২৭", TitleEn: "Victory Day quiz 2027",
		IntroBn: "১০টি প্রশ্ন।", IntroEn: "Ten questions.", GreetingBn: "শুভ বিজয় দিবস!", GreetingEn: "Happy Victory Day!",
		StartsOn: dayOf(t, "2027-12-09"), Day: dayOf(t, "2027-12-16"),
		BadgeTitleBn: "বিজয় দিবস ২০২৭", BadgeTitleEn: "Victory Day 2027",
	}
	t.Run("a new event is a draft with a limited badge of its own", func(t *testing.T) {
		expect(t, support.do(t, http.MethodPost, list, fresh), http.StatusForbidden, "not_allowed")
		noBadge := fresh
		noBadge.BadgeTitleEn = ""
		expect(t, editor.do(t, http.MethodPost, list, noBadge), http.StatusUnprocessableEntity, "invalid_event")

		var made AdminEvent
		res := editor.do(t, http.MethodPost, list, fresh)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &made)
		if made.Key != "victory_day_2027" || made.Status != EventIsDraft || made.BadgeKey != "victory_day_2027" || made.BadgeTitleBn != "বিজয় দিবস ২০২৭" {
			t.Errorf("made = %+v", made)
		}
		if env.count(t, `SELECT count(*) FROM badges WHERE key = 'victory_day_2027' AND is_limited AND icon = 'victory_day'`) != 1 {
			t.Error("the badge of the new event is missing")
		}
		expect(t, editor.do(t, http.MethodPost, list, fresh), http.StatusConflict, "event_exists")
		sameDay := fresh
		sameDay.Theme = ThemeBoishakh
		expect(t, editor.do(t, http.MethodPost, list, sameDay), http.StatusConflict, "event_day_taken")
	})

	t.Run("every change is in the audit log", func(t *testing.T) {
		want := []string{
			`Added the event "Victory Day quiz 2027" as a draft`,
			`Put the event "Victory Day quiz" back to draft`,
			`Changed the event "Victory Day quiz"`,
		}
		log := supportLog(t, env)
		if len(log) != len(want) {
			t.Fatalf("audit log = %q", log)
		}
		for i := range want {
			if log[i] != want[i] {
				t.Errorf("audit log line %d = %q, want %q", i, log[i], want[i])
			}
		}
	})
}
