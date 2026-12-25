package adminapi

import (
	"encoding/json"
	"net/http"
	"strings"
	"testing"
	"time"

	"github.com/google/uuid"
)

const (
	ayesha   = "00000000-0000-0000-0000-00000000000a"
	guest    = "00000000-0000-0000-0000-00000000000b"
	speedy   = "00000000-0000-0000-0000-00000000000c"
	karimSir = "00000000-0000-0000-0000-00000000000d"
	gone     = "00000000-0000-0000-0000-00000000000e"
)

// seedPlayers adds four players and one deleted account. The clock of the tests stands
// at noon in Dhaka on Friday 4 December 2026, so the week began on Sunday 29 November.
// It gives the moment the players were added.
func seedPlayers(t *testing.T, env *testEnv) time.Time {
	t.Helper()
	now := env.clock.Now()
	env.exec(t, `INSERT INTO levels (number, title_bn, title_en, is_published) VALUES (1, 'জরুরি সেবা', 'Emergency', true)`)
	env.exec(t, `
		INSERT INTO users (id, is_guest, status, created_at) VALUES
			('`+ayesha+`', false, 'active', $1::timestamptz - interval '50 days'),
			('`+guest+`', true, 'active', $1::timestamptz - interval '2 days'),
			('`+speedy+`', false, 'active', $1::timestamptz - interval '9 days'),
			('`+karimSir+`', false, 'active', $1::timestamptz - interval '20 days'),
			('`+gone+`', false, 'deleted', $1::timestamptz - interval '90 days')`, now)
	env.exec(t, `
		INSERT INTO profiles (user_id, username, display_name, current_level, streak_current, streak_best, coins, shields, stars_total,
		                      xp_total, league_tier, district_id, area_type) VALUES
			('`+ayesha+`', 'ayesha_ctg', 'Ayesha Siddika', 5, 13, 20, 340, 1, 31, 900, 2, (SELECT min(id) FROM districts), 'pourashava'),
			('`+guest+`', 'guest_7q2k', 'Guest 7Q2K', 1, 1, 1, 0, 0, 0, 0, 1, NULL, NULL),
			('`+speedy+`', 'speedrun_99', 'speedrun_99', 18, 2, 2, 10, 5, 90, 5000, 3, NULL, NULL),
			('`+karimSir+`', 'karim_teacher', 'Karim Sir', 7, 20, 20, 50, 0, 40, 1500, 1, NULL, NULL),
			('`+gone+`', 'gone_one', 'Gone', 3, 0, 0, 0, 0, 0, 0, 1, NULL, NULL)`)
	env.exec(t, `
		INSERT INTO user_identities (user_id, provider, subject, email) VALUES
			('`+ayesha+`', 'google', 'g-ayesha', 'ayesha@example.com'),
			('`+speedy+`', 'google', 'g-speedy', 'fast_one@example.com'),
			('`+karimSir+`', 'google', 'g-karim', 'karim@example.com')`)
	env.exec(t, `
		INSERT INTO devices (id, user_id, install_id, app_version, os_version, model, last_seen_at) VALUES
			('`+ayesha+`', '`+ayesha+`', gen_random_uuid(), 4, '13', 'RMX3195', $1::timestamptz - interval '2 minutes'),
			(gen_random_uuid(), '`+ayesha+`', gen_random_uuid(), 3, '12', 'Old phone', $1::timestamptz - interval '40 days'),
			(gen_random_uuid(), '`+guest+`', gen_random_uuid(), 4, '14', 'Pixel', $1::timestamptz - interval '1 hour'),
			(gen_random_uuid(), '`+speedy+`', gen_random_uuid(), 4, '15', 'Fast', $1::timestamptz - interval '3 hours'),
			(gen_random_uuid(), '`+karimSir+`', gen_random_uuid(), 4, '13', 'Desk', $1::timestamptz - interval '9 days')`, now)
	env.exec(t, `
		INSERT INTO weekly_xp (week_start, user_id, xp) VALUES
			('2026-11-29', '`+ayesha+`', 540), ('2026-11-29', '`+speedy+`', 2990), ('2026-11-22', '`+karimSir+`', 800)`)
	env.exec(t, `INSERT INTO player_flags (user_id, signal, flagged_at) VALUES ('`+speedy+`', '40 rounds of 10/10 in under 90 seconds each', $1)`, now)
	env.exec(t, `INSERT INTO classes (id, code, teacher_id, name, school) VALUES ('`+karimSir+`', 'K7P4Q2', '`+karimSir+`', 'নবম শ্রেণি · খ', 'চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়')`)
	env.exec(t, `INSERT INTO class_members (class_id, user_id) VALUES ('`+karimSir+`', '`+ayesha+`')`)

	// Ayesha played two rounds of level 1 and the daily challenge, and reported two questions.
	env.exec(t, `INSERT INTO user_level_sets (id, user_id, level_id, set_no, question_ids) SELECT '`+ayesha+`', '`+ayesha+`', id, 1, '{}' FROM levels`)
	env.exec(t, `
		INSERT INTO round_attempts (user_id, level_id, set_id, round_no, question_ids, started_at, deadline_at, submitted_at, correct_count, passed, stars)
		SELECT '`+ayesha+`', l.id, '`+ayesha+`', played.round_no, array_fill(gen_random_uuid(), ARRAY[10]),
		       $1::timestamptz - played.ago, $1, $1::timestamptz - played.ago + played.took, played.correct, true, played.stars
		FROM levels l,
		     (VALUES (4, interval '3 hours', interval '4 minutes 38 seconds', 10, 3),
		             (5, interval '2 hours', interval '7 minutes 2 seconds', 9, 1)) AS played (round_no, ago, took, correct, stars)`, now)
	env.exec(t, `INSERT INTO questions (id, level_id, type, prompt_bn, explanation_bn, status) SELECT '`+ayesha+`', id, 'mcq', 'ক', 'খ', 'published' FROM levels`)
	env.exec(t, `INSERT INTO questions (id, level_id, type, prompt_bn, explanation_bn, status) SELECT '`+guest+`', id, 'mcq', 'গ', 'ঘ', 'published' FROM levels`)
	env.exec(t, `INSERT INTO daily_challenges (day, question_ids) VALUES ('2026-12-04', array_fill('`+ayesha+`'::uuid, ARRAY[5]))`)
	env.exec(t, `
		INSERT INTO daily_attempts (user_id, day, started_at, deadline_at, submitted_at, correct_count)
		VALUES ('`+ayesha+`', '2026-12-04', $1::timestamptz - interval '5 hours', $1, $1::timestamptz - interval '5 hours' + interval '130 seconds', 4)`, now)
	env.exec(t, `
		INSERT INTO question_reports (question_id, user_id, reason, status, question_version) VALUES
			('`+ayesha+`', '`+ayesha+`', 'outdated', 'resolved', 1), ('`+guest+`', '`+ayesha+`', 'unclear', 'open', 1)`)
	env.exec(t, `
		INSERT INTO refresh_tokens (user_id, device_id, family_id, token_hash, expires_at)
		VALUES ('`+ayesha+`', '`+ayesha+`', gen_random_uuid(), 'hash', $1::timestamptz + interval '30 days')`, now)
	env.exec(t, `INSERT INTO user_level_progress (user_id, level_id, passed_at) SELECT '`+ayesha+`', id, $1 FROM levels`, now)
	env.exec(t, `INSERT INTO coin_transactions (user_id, amount, reason) VALUES ('`+ayesha+`', 340, 'round')`)
	return now
}

// supportLog gives the audit log without the entries of the members signing in.
func supportLog(t *testing.T, env *testEnv) []string {
	t.Helper()
	lines := []string{}
	for _, summary := range env.auditSummaries(t) {
		if summary != "Set up two-step verification" {
			lines = append(lines, summary)
		}
	}
	return lines
}

func playerNames(list PlayerList) string {
	names := make([]string, 0, len(list.Items))
	for _, item := range list.Items {
		names = append(names, item.Username)
	}
	return strings.Join(names, ",")
}

func TestPlayerList(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "support", "support")
	seeded := seedPlayers(t, env)
	reviewer := env.signIn(t, "reviewer")

	list := func(t *testing.T, query string) PlayerList {
		t.Helper()
		var shown PlayerList
		res := reviewer.do(t, http.MethodGet, "/admin/v1/players"+query, nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &shown)
		return shown
	}

	t.Run("everyone is listed by last activity, without deleted accounts", func(t *testing.T) {
		shown := list(t, "")
		if shown.Players != 4 || shown.WithGoogle != 3 || shown.Total != 4 || playerNames(shown) != "ayesha_ctg,guest_7q2k,speedrun_99,karim_teacher" {
			t.Fatalf("list = %d players, %d with Google, %d matching: %s", shown.Players, shown.WithGoogle, shown.Total, playerNames(shown))
		}
		first := shown.Items[0]
		if first.Name != "Ayesha Siddika" || first.Level != 5 || first.Streak != 13 || first.WeeklyXp != 540 || first.Account != PlayerAccountGoogle ||
			first.DistrictBn == "" || first.Flagged || first.Teacher || first.Suspended ||
			!first.LastActiveAt.Equal(seeded.Add(-2*time.Minute)) {
			t.Errorf("first row = %+v", first)
		}
		if guestRow := shown.Items[1]; guestRow.Account != PlayerAccountGuest || guestRow.DistrictBn != "" {
			t.Errorf("guest row = %+v", guestRow)
		}
		if !shown.Items[2].Flagged || !shown.Items[3].Teacher || shown.Items[3].WeeklyXp != 0 {
			t.Errorf("flagged row = %+v, teacher row = %+v", shown.Items[2], shown.Items[3])
		}
	})

	t.Run("filters, sorts, search and pages", func(t *testing.T) {
		cases := map[string]string{
			"?filter=guests":             "guest_7q2k",
			"?filter=google":             "ayesha_ctg,speedrun_99,karim_teacher",
			"?filter=flagged":            "speedrun_99",
			"?filter=teachers":           "karim_teacher",
			"?filter=nonsense":           "ayesha_ctg,guest_7q2k,speedrun_99,karim_teacher",
			"?sort=level":                "speedrun_99,karim_teacher,ayesha_ctg,guest_7q2k",
			"?sort=weekly_xp":            "speedrun_99,ayesha_ctg,guest_7q2k,karim_teacher",
			"?sort=streak":               "karim_teacher,ayesha_ctg,speedrun_99,guest_7q2k",
			"?sort=joined":               "guest_7q2k,speedrun_99,karim_teacher,ayesha_ctg",
			"?search=AYESHA":             "ayesha_ctg",
			"?search=%20sir%20":          "karim_teacher",
			"?search=fast_one%40example": "speedrun_99",
			"?search=_":                  "ayesha_ctg,guest_7q2k,speedrun_99,karim_teacher",
			"?search=%25":                "",
			"?search=gone":               "",
			"?limit=2&offset=1":          "guest_7q2k,speedrun_99",
		}
		for query, want := range cases {
			if got := playerNames(list(t, query)); got != want {
				t.Errorf("%s gave %q, want %q", query, got, want)
			}
		}
		if paged := list(t, "?limit=2&offset=1"); paged.Total != 4 {
			t.Errorf("total of a page = %d, want 4", paged.Total)
		}
	})

	t.Run("the export is a file for support, and is written down", func(t *testing.T) {
		expect(t, reviewer.do(t, http.MethodGet, "/admin/v1/players/export", nil), http.StatusForbidden, "not_allowed")
		res := env.signIn(t, "support").do(t, http.MethodGet, "/admin/v1/players/export?filter=google&sort=level", nil)
		expect(t, res, http.StatusOK, "")
		lines := strings.Split(strings.TrimSpace(strings.TrimPrefix(string(res.body), string(byteOrderMark))), "\n")
		if len(lines) != 4 || lines[0] != "name,username,district,level,streak,weekly_xp,account,last_active,status" ||
			!strings.HasPrefix(lines[1], "speedrun_99,speedrun_99,,18,2,2990,google,") || !strings.HasSuffix(lines[1], ",flagged") ||
			!strings.HasSuffix(lines[2], ",teacher") || !strings.HasSuffix(lines[3], ",active") {
			t.Errorf("export = %q", lines)
		}
		if strings.Contains(string(res.body), "@example.com") {
			t.Error("the export holds e-mail addresses")
		}
		if summaries := supportLog(t, env); len(summaries) != 1 || summaries[0] != "Exported the list of players (google)" {
			t.Errorf("audit log = %q", summaries)
		}
	})
}

func TestPlainCell(t *testing.T) {
	for text, want := range map[string]string{"=1+1": "'=1+1", "@sum": "'@sum", "-2": "'-2", "Rafi": "Rafi", "": "", "আয়েশা": "আয়েশা"} {
		if got := plainCell(text); got != want {
			t.Errorf("plainCell(%q) = %q, want %q", text, got, want)
		}
	}
}

func TestPlayerPage(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "support", "support")
	seedPlayers(t, env)
	reviewer := env.signIn(t, "reviewer")
	support := env.signIn(t, "support")

	var seen Player
	res := support.do(t, http.MethodGet, "/admin/v1/players/"+ayesha, nil)
	expect(t, res, http.StatusOK, "")
	res.decode(t, &seen)

	if seen.Name != "Ayesha Siddika" || seen.Username != "ayesha_ctg" || seen.Account != PlayerAccountGoogle || seen.Email != "ayesha@example.com" ||
		seen.Level != 5 || seen.Streak != 13 || seen.StreakBest != 20 || seen.WeeklyXp != 540 || seen.LeagueTier != 2 || seen.Coins != 340 ||
		seen.Shields != 1 || seen.Stars != 31 || seen.DistrictBn == "" || seen.AreaType != "pourashava" || seen.Language != "bn" ||
		seen.ClassName != "নবম শ্রেণি · খ" || seen.ReportsSent != 2 || seen.ReportsAccepted != 1 || seen.Suspended || seen.FlagSignal != "" || seen.Teacher {
		t.Errorf("player = %+v", seen)
	}
	if seen.Device == nil || seen.Device.OsVersion != "13" || seen.Device.Model != "RMX3195" || seen.Device.AppVersion != 4 {
		t.Errorf("device = %+v", seen.Device)
	}
	if len(seen.RecentRounds) != 3 {
		t.Fatalf("recent rounds = %+v", seen.RecentRounds)
	}
	newest, daily := seen.RecentRounds[0], seen.RecentRounds[2]
	if newest.Kind != PlayerRoundKindLevel || newest.LevelNumber != 1 || newest.RoundNumber != 5 || newest.Correct != 9 || newest.Total != 10 ||
		newest.Stars != 1 || newest.Seconds != 422 {
		t.Errorf("newest round = %+v", newest)
	}
	if daily.Kind != PlayerRoundKindDaily || daily.Correct != 4 || daily.Total != 5 || daily.Seconds != 130 || daily.LevelNumber != 0 {
		t.Errorf("daily challenge = %+v", daily)
	}

	// A member who does not help players sees the page without the e-mail address.
	reviewer.do(t, http.MethodGet, "/admin/v1/players/"+ayesha, nil).decode(t, &seen)
	if seen.Email != "" || seen.Name != "Ayesha Siddika" {
		t.Errorf("a reviewer sees %+v", seen)
	}
	support.do(t, http.MethodGet, "/admin/v1/players/"+speedy, nil).decode(t, &seen)
	if seen.FlagSignal != "40 rounds of 10/10 in under 90 seconds each" || seen.Device == nil {
		t.Errorf("flagged player = %+v", seen)
	}
	support.do(t, http.MethodGet, "/admin/v1/players/"+karimSir, nil).decode(t, &seen)
	if !seen.Teacher || seen.ClassName != "" || len(seen.RecentRounds) != 0 {
		t.Errorf("teacher = %+v", seen)
	}
	expect(t, support.do(t, http.MethodGet, "/admin/v1/players/"+gone, nil), http.StatusNotFound, "player_not_found")
	expect(t, support.do(t, http.MethodGet, "/admin/v1/players/"+uuid.NewString(), nil), http.StatusNotFound, "player_not_found")
}

func TestPlayerSupport(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "support", "support")
	seedPlayers(t, env)
	reviewer := env.signIn(t, "reviewer")
	support := env.signIn(t, "support")
	why := ReasonRequest{Reason: "The player asked for it by e-mail"}
	page := "/admin/v1/players/" + ayesha

	t.Run("every action needs the permission, a reason and a player", func(t *testing.T) {
		actions := map[string]string{
			page + "/suspension":     http.MethodPut,
			page + "/shield":         http.MethodPost,
			page + "/progress-reset": http.MethodPost,
			page + "/data-export":    http.MethodPost,
			page:                     http.MethodDelete,
		}
		for path, method := range actions {
			expect(t, reviewer.do(t, method, path, why), http.StatusForbidden, "not_allowed")
			expect(t, support.do(t, method, path, ReasonRequest{Reason: " x "}), http.StatusUnprocessableEntity, "reason_required")
			missing := strings.Replace(path, ayesha, gone, 1)
			expect(t, support.do(t, method, missing, why), http.StatusNotFound, "player_not_found")
		}
		if summaries := supportLog(t, env); len(summaries) != 0 {
			t.Errorf("audit log = %q", summaries)
		}
	})

	t.Run("a shield is given until the player holds five", func(t *testing.T) {
		var seen Player
		res := support.do(t, http.MethodPost, page+"/shield", why)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &seen)
		if seen.Shields != 2 {
			t.Errorf("shields = %d, want 2", seen.Shields)
		}
		expect(t, support.do(t, http.MethodPost, "/admin/v1/players/"+speedy+"/shield", why), http.StatusConflict, "shields_full")
	})

	t.Run("a suspension signs the player out, and can be lifted", func(t *testing.T) {
		var seen Player
		res := support.do(t, http.MethodPut, page+"/suspension", why)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &seen)
		if !seen.Suspended || env.count(t, `SELECT count(*) FROM refresh_tokens WHERE user_id = $1 AND revoked_at IS NULL`, ayesha) != 0 {
			t.Errorf("suspended player = %+v", seen)
		}
		expect(t, support.do(t, http.MethodPut, page+"/suspension", why), http.StatusConflict, "player_already_suspended")

		var list PlayerList
		support.do(t, http.MethodGet, "/admin/v1/players?search=ayesha", nil).decode(t, &list)
		if len(list.Items) != 1 || !list.Items[0].Suspended {
			t.Errorf("list = %+v", list.Items)
		}

		res = support.do(t, http.MethodDelete, page+"/suspension", why)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &seen)
		if seen.Suspended {
			t.Error("the suspension was not lifted")
		}
		expect(t, support.do(t, http.MethodDelete, page+"/suspension", why), http.StatusConflict, "player_not_suspended")
	})

	t.Run("the data of a player comes as a file", func(t *testing.T) {
		res := support.do(t, http.MethodPost, page+"/data-export", why)
		expect(t, res, http.StatusOK, "")
		if !strings.Contains(res.header.Get("Content-Disposition"), "deshbujhi-player-"+ayesha+".json") {
			t.Errorf("header = %q", res.header.Get("Content-Disposition"))
		}
		var data struct {
			Account string
			Profile map[string]any
			Records map[string][]map[string]any
		}
		if err := json.Unmarshal(res.body, &data); err != nil {
			t.Fatal(err)
		}
		records := data.Records
		if data.Account != "google" || data.Profile["username"] != "ayesha_ctg" || data.Profile["user_id"] != nil ||
			len(records["rounds"]) != 2 || len(records["daily_challenges"]) != 1 || len(records["devices"]) != 2 ||
			len(records["question_reports"]) != 2 || len(records["levels"]) != 1 || len(records["coins"]) != 1 ||
			len(records["classes_joined"]) != 1 || len(records["classes_taught"]) != 0 || records["sign_in"][0]["email"] != "ayesha@example.com" {
			t.Errorf("export = %s", res.body)
		}
	})

	t.Run("a reset puts the player back at level 1 and keeps what they own", func(t *testing.T) {
		var seen Player
		res := support.do(t, http.MethodPost, page+"/progress-reset", why)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &seen)
		if seen.Level != 1 || seen.Stars != 0 || seen.Streak != 0 || seen.WeeklyXp != 0 || len(seen.RecentRounds) != 1 ||
			seen.Coins != 340 || seen.Shields != 2 || seen.StreakBest != 20 || seen.ClassName == "" {
			t.Errorf("player after the reset = %+v", seen)
		}
		left := env.count(t, `
			SELECT (SELECT count(*) FROM round_attempts WHERE user_id = $1) + (SELECT count(*) FROM user_level_sets WHERE user_id = $1)
			     + (SELECT count(*) FROM user_level_progress WHERE user_id = $1)
			     + (SELECT xp_total FROM profiles WHERE user_id = $1)`, ayesha)
		if left != 0 {
			t.Errorf("%d records of progress are left", left)
		}
	})

	t.Run("a deleted account is closed, and a guest goes at once", func(t *testing.T) {
		expect(t, support.do(t, http.MethodDelete, page, why), http.StatusNoContent, "")
		expect(t, support.do(t, http.MethodGet, page, nil), http.StatusNotFound, "player_not_found")
		if env.count(t, `SELECT count(*) FROM users WHERE id = $1 AND status = 'deleted' AND deleted_at = $2`, ayesha, env.clock.Now()) != 1 {
			t.Error("the account was not closed")
		}
		expect(t, support.do(t, http.MethodDelete, "/admin/v1/players/"+guest, why), http.StatusNoContent, "")
		if env.count(t, `SELECT count(*) FROM users WHERE id = $1`, guest) != 0 {
			t.Error("the guest is still there")
		}
	})

	want := []string{
		"Deleted the account of Guest 7Q2K (@guest_7q2k)",
		"Deleted the account of Ayesha Siddika (@ayesha_ctg)",
		"Reset the progress of Ayesha Siddika (@ayesha_ctg)",
		"Exported the data of Ayesha Siddika (@ayesha_ctg)",
		"Lifted the suspension of Ayesha Siddika (@ayesha_ctg)",
		"Suspended Ayesha Siddika (@ayesha_ctg)",
		"Gave a streak shield to Ayesha Siddika (@ayesha_ctg)",
	}
	if got := supportLog(t, env); strings.Join(got, "|") != strings.Join(want, "|") {
		t.Errorf("audit log = %q", got)
	}
}

func TestReportedPlayersAndPhotos(t *testing.T) {
	env := newTestEnv(t, Options{})
	seedPlayers(t, env)
	env.addMember(t, "support", "support")
	env.addMember(t, "editor", "editor")
	support := env.signIn(t, "support")
	editor := env.signIn(t, "editor")

	env.exec(t, `INSERT INTO player_photos (id, user_id, bytes) VALUES ('`+speedy+`', '`+speedy+`', '\x00')`)
	env.exec(t, `UPDATE profiles SET avatar = 'photo/`+speedy+`' WHERE user_id = '`+speedy+`'`)
	env.exec(t, `
		INSERT INTO player_reports (reporter_id, reported_id, reason, note) VALUES
			('`+ayesha+`', '`+speedy+`', 'photo', 'ছবিটি ঠিক নয়'), ('`+karimSir+`', '`+speedy+`', 'name', ''),
			('`+speedy+`', '`+guest+`', 'other', '')`)

	reported := func() []ReportedPlayer {
		t.Helper()
		var rows []ReportedPlayer
		res := support.do(t, http.MethodGet, "/admin/v1/player-reports", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &rows)
		return rows
	}
	rows := reported()
	if len(rows) != 2 || rows[0].PlayerId.String() != speedy || rows[0].Reports != 2 || len(rows[0].Reasons) != 2 ||
		rows[0].Note != "ছবিটি ঠিক নয়" || rows[0].Avatar != "photo/"+speedy {
		t.Fatalf("reported players = %+v", rows)
	}

	removal := "/admin/v1/players/" + speedy + "/photo-removal"
	reason := ReasonRequest{Reason: "Not a suitable photo"}
	expect(t, editor.do(t, http.MethodPost, removal, reason), http.StatusForbidden, "not_allowed")
	var player Player
	res := support.do(t, http.MethodPost, removal, reason)
	expect(t, res, http.StatusOK, "")
	res.decode(t, &player)
	if player.Avatar != "" {
		t.Errorf("avatar after the removal = %q", player.Avatar)
	}
	expect(t, support.do(t, http.MethodPost, removal, reason), http.StatusConflict, "player_has_no_photo")

	settle := "/admin/v1/players/" + speedy + "/reports-settled"
	expect(t, support.do(t, http.MethodPost, settle, reason), http.StatusNoContent, "")
	expect(t, support.do(t, http.MethodPost, settle, reason), http.StatusConflict, "player_not_reported")
	if rows := reported(); len(rows) != 1 || rows[0].PlayerId.String() != guest {
		t.Errorf("reported players afterwards = %+v", rows)
	}
}
