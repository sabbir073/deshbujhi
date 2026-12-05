package adminapi

import (
	"context"
	"net/http"
	"strings"
	"testing"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// allTimeLeaders gives the usernames a player sees on the all-time board of the app.
func allTimeLeaders(t *testing.T, env *testEnv, viewer string) string {
	t.Helper()
	rows, err := store.New(env.db).ListAllTimeLeaders(context.Background(), store.ListAllTimeLeadersParams{
		Viewer:    uuid.MustParse(viewer),
		WeekStart: time.Date(2026, 11, 29, 0, 0, 0, 0, time.UTC),
		MaxCount:  10,
	})
	if err != nil {
		t.Fatal(err)
	}
	names := make([]string, 0, len(rows))
	for _, row := range rows {
		names = append(names, row.DisplayName)
	}
	return strings.Join(names, ",")
}

func TestFairPlay(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "support", "support")
	seedPlayers(t, env)
	reviewer := env.signIn(t, "reviewer")
	support := env.signIn(t, "support")
	why := ReasonRequest{Reason: "Forty perfect rounds in an hour"}
	flag := "/admin/v1/fair-play/flags/" + speedy
	hidden := "/admin/v1/fair-play/hidden/" + speedy

	fairPlay := func() FairPlay {
		var page FairPlay
		res := reviewer.do(t, http.MethodGet, "/admin/v1/fair-play", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &page)
		return page
	}

	t.Run("the page counts the week and lists the flagged players", func(t *testing.T) {
		page := fairPlay()
		if page.WeekNumber != 49 || page.WeekStart.Format(time.DateOnly) != "2026-11-29" || page.Flagged != 1 ||
			page.FlaggedThisWeek != 1 || page.FlaggedToday != 1 || page.Hidden != 0 || len(page.Flags) != 1 {
			t.Fatalf("page = %+v", page)
		}
		row := page.Flags[0]
		if row.Username != "speedrun_99" || row.Level != 18 || row.WeeklyXp != 2990 || row.Hidden || row.Guest ||
			row.Signal != "40 rounds of 10/10 in under 90 seconds each" {
			t.Errorf("flag = %+v", row)
		}
	})

	t.Run("only support acts on flags, and only on flagged players", func(t *testing.T) {
		expect(t, reviewer.do(t, http.MethodDelete, flag, nil), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodPut, hidden, why), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodDelete, hidden, nil), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodGet, "/admin/v1/fair-play/export", nil), http.StatusForbidden, "not_allowed")

		expect(t, support.do(t, http.MethodPut, hidden, ReasonRequest{Reason: " "}), http.StatusUnprocessableEntity, "reason_required")
		expect(t, support.do(t, http.MethodPut, "/admin/v1/fair-play/hidden/"+ayesha, why), http.StatusConflict, "player_not_flagged")
		expect(t, support.do(t, http.MethodDelete, "/admin/v1/fair-play/flags/"+ayesha, nil), http.StatusConflict, "player_not_flagged")
		expect(t, support.do(t, http.MethodDelete, hidden, nil), http.StatusConflict, "player_not_hidden")
		expect(t, support.do(t, http.MethodDelete, "/admin/v1/fair-play/flags/"+gone, nil), http.StatusNotFound, "player_not_found")
		if log := supportLog(t, env); len(log) != 0 {
			t.Errorf("audit log = %q", log)
		}
	})

	t.Run("a hidden player is off the boards for everyone but themselves", func(t *testing.T) {
		if got := allTimeLeaders(t, env, ayesha); got != "speedrun_99,Karim Sir,Ayesha Siddika,Guest 7Q2K" {
			t.Fatalf("board before = %q", got)
		}
		expect(t, support.do(t, http.MethodPut, hidden, why), http.StatusNoContent, "")
		expect(t, support.do(t, http.MethodPut, hidden, why), http.StatusConflict, "player_already_hidden")

		if got := allTimeLeaders(t, env, ayesha); got != "Karim Sir,Ayesha Siddika,Guest 7Q2K" {
			t.Errorf("board of Ayesha = %q", got)
		}
		if got := allTimeLeaders(t, env, speedy); !strings.HasPrefix(got, "speedrun_99,") {
			t.Errorf("board of the hidden player = %q", got)
		}
		if page := fairPlay(); page.Hidden != 1 || !page.Flags[0].Hidden {
			t.Errorf("page = %+v", page)
		}

		// The team still sees the hidden player on its boards, marked.
		var board PlayerBoard
		reviewer.do(t, http.MethodGet, "/admin/v1/boards/players", nil).decode(t, &board)
		if len(board.Rows) != 2 || board.Rows[0].Username != "speedrun_99" || !board.Rows[0].Hidden || !board.Rows[0].Flagged ||
			board.Rows[0].Score != 2990 || board.Rows[1].Username != "ayesha_ctg" || board.Rows[1].Rank != 2 || board.Rows[1].Hidden {
			t.Errorf("weekly board = %+v", board.Rows)
		}
		reviewer.do(t, http.MethodGet, "/admin/v1/boards/players?board=all_time", nil).decode(t, &board)
		if len(board.Rows) != 4 || board.Rows[0].Level != 18 || board.Rows[0].Score != 5000 || !board.Rows[0].Hidden {
			t.Errorf("all-time board = %+v", board.Rows)
		}

		expect(t, support.do(t, http.MethodDelete, hidden, nil), http.StatusNoContent, "")
		if got := allTimeLeaders(t, env, ayesha); !strings.HasPrefix(got, "speedrun_99,") {
			t.Errorf("board after showing again = %q", got)
		}
	})

	t.Run("the districts are ranked by the XP of the week", func(t *testing.T) {
		var board DistrictBoard
		res := reviewer.do(t, http.MethodGet, "/admin/v1/boards/districts", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &board)
		if len(board.Rows) != 1 || board.Rows[0].Players != 1 || board.Rows[0].WeeklyXp != 540 || board.Rows[0].XpTotal != 900 {
			t.Errorf("district board = %+v", board.Rows)
		}
	})

	t.Run("the week comes as a file", func(t *testing.T) {
		res := support.do(t, http.MethodGet, "/admin/v1/fair-play/export", nil)
		expect(t, res, http.StatusOK, "")
		lines := strings.Split(strings.TrimSpace(strings.TrimPrefix(string(res.body), string(byteOrderMark))), "\n")
		if len(lines) != 3 || lines[0] != "rank,name,username,district,league,level,weekly_xp,flagged,hidden" ||
			lines[1] != "1,speedrun_99,speedrun_99,,3,18,2990,true,false" || !strings.HasPrefix(lines[2], "2,Ayesha Siddika,ayesha_ctg,") {
			t.Errorf("file = %q", lines)
		}
		if name := res.header.Get("Content-Disposition"); !strings.Contains(name, "deshbujhi-week-2026-11-29.csv") {
			t.Errorf("header = %q", name)
		}
	})

	t.Run("clearing a flag also puts the player back on the boards", func(t *testing.T) {
		expect(t, support.do(t, http.MethodPut, hidden, why), http.StatusNoContent, "")
		expect(t, support.do(t, http.MethodDelete, flag, nil), http.StatusNoContent, "")
		if page := fairPlay(); page.Flagged != 0 || page.Hidden != 0 || len(page.Flags) != 0 {
			t.Errorf("page = %+v", page)
		}
		expect(t, support.do(t, http.MethodDelete, flag, nil), http.StatusConflict, "player_not_flagged")

		log := supportLog(t, env)
		want := []string{
			"Cleared the flag of speedrun_99 (@speedrun_99): 40 rounds of 10/10 in under 90 seconds each",
			"Hid speedrun_99 (@speedrun_99) from the boards for the week",
			"Exported the board of week 49",
			"Put speedrun_99 (@speedrun_99) back on the boards",
			"Hid speedrun_99 (@speedrun_99) from the boards for the week",
		}
		if strings.Join(log, "|") != strings.Join(want, "|") {
			t.Errorf("audit log = %q", log)
		}
	})
}

func TestFairPlayChecks(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "support", "support")
	seedPlayers(t, env)
	support := env.signIn(t, "support")
	ctx := context.Background()
	q := store.New(env.db)

	// rounds adds finished rounds of ten questions for Ayesha, each taking the given time.
	rounds := func(n, correct int, took time.Duration, endedAt time.Time) {
		t.Helper()
		env.exec(t, `
			INSERT INTO round_attempts (user_id, level_id, set_id, round_no, question_ids, started_at, deadline_at, submitted_at, correct_count, passed, stars)
			SELECT '`+ayesha+`', l.id, '`+ayesha+`', 1, array_fill(gen_random_uuid(), ARRAY[10]),
			       $1::timestamptz - $2::interval, $1, $1, $3, true, 3
			FROM levels l, generate_series(1, $4)`, endedAt, took.String(), correct, n)
	}
	check := func(user string, now time.Time) string {
		t.Helper()
		if err := game.CheckFairPlay(ctx, q, uuid.MustParse(user), now); err != nil {
			t.Fatal(err)
		}
		signal, err := q.AdminGetFlagSignal(ctx, uuid.MustParse(user))
		if isNoRows(err) {
			return ""
		}
		if err != nil {
			t.Fatal(err)
		}
		return signal
	}

	now := env.clock.Now()
	// The two rounds the seed gave Ayesha were slow, and nineteen fast ones are a good player.
	rounds(19, 10, time.Minute, now.Add(-time.Hour))
	if got := check(ayesha, now); got != "" {
		t.Fatalf("flag after 19 fast rounds = %q", got)
	}
	// Fast rounds with a mistake do not count, and neither do those of last week.
	rounds(5, 9, time.Minute, now.Add(-time.Hour))
	rounds(5, 10, time.Minute, now.AddDate(0, 0, -7))
	if got := check(ayesha, now); got != "" {
		t.Fatalf("flag = %q", got)
	}
	rounds(1, 10, time.Minute, now.Add(-time.Minute))
	if got := check(ayesha, now); got != "২০ rounds with every answer right in under 90 seconds each" {
		t.Fatalf("flag after 20 fast rounds = %q", got)
	}

	// Once the team clears the flag, the same rounds do not raise it again.
	expect(t, support.do(t, http.MethodDelete, "/admin/v1/fair-play/flags/"+ayesha, nil), http.StatusNoContent, "")
	later := env.clock.Now().Add(time.Hour)
	if got := check(ayesha, later); got != "" {
		t.Fatalf("flag after clearing = %q", got)
	}
	// Ten questions answered right in five seconds is not a person.
	rounds(1, 8, 5*time.Second, later)
	if got := check(ayesha, later); got != "Answers arrive faster than the questions load" {
		t.Fatalf("flag after an instant round = %q", got)
	}

	// The guest plays on a phone three other accounts also used.
	env.exec(t, `
		INSERT INTO devices (user_id, install_id, app_version, os_version, model)
		SELECT u.id, '`+guest+`', 4, '14', 'Pixel' FROM users u WHERE u.id IN ('`+guest+`', '`+speedy+`', '`+karimSir+`')`)
	if got := check(guest, now); got != "" {
		t.Fatalf("flag with two other accounts = %q", got)
	}
	env.exec(t, `INSERT INTO devices (user_id, install_id, app_version, os_version, model) VALUES ('`+ayesha+`', '`+guest+`', 4, '14', 'Pixel')`)
	if got := check(guest, now); got != "Same device as 3 other accounts" {
		t.Fatalf("flag with three other accounts = %q", got)
	}
	// Cleared once, the same phones do not raise the flag again.
	expect(t, support.do(t, http.MethodDelete, "/admin/v1/fair-play/flags/"+guest, nil), http.StatusNoContent, "")
	if got := check(guest, env.clock.Now()); got != "" {
		t.Fatalf("flag after clearing the device sign = %q", got)
	}
}
