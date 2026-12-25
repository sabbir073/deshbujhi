package httpapi

import (
	"net/http"
	"testing"
)

func (e *testEnv) lightMap(t *testing.T, token string) LightMap {
	t.Helper()
	res := e.do(t, http.MethodGet, "/v1/map", nil, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("map: status = %d, body = %s", res.status, res.body)
	}
	var lights LightMap
	res.decode(t, &lights)
	return lights
}

func (m LightMap) district(t *testing.T, id int) DistrictLight {
	t.Helper()
	for _, d := range m.Districts {
		if d.DistrictId == id {
			return d
		}
	}
	t.Fatalf("district %d is not on the map", id)
	return DistrictLight{}
}

func (e *testEnv) moveTo(t *testing.T, token string, district int) {
	t.Helper()
	res := e.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{DistrictId: &district}, bearer(token))
	if res.status != http.StatusOK {
		t.Fatalf("move: status = %d, body = %s", res.status, res.body)
	}
}

func TestLightMap(t *testing.T) {
	const barguna, sylhet = 1, 64
	env := newTestEnv(t)
	env.seedLevel(t, 1, true)
	// Ten right answers light a district here, and the next light needs forty.
	if _, err := env.db.Exec(t.Context(), `INSERT INTO app_config (key, value) VALUES ('map', '{"per_million": 1, "least": 10, "step": 4}')`); err != nil {
		t.Fatal(err)
	}
	token := env.signInGuest(t).Tokens.AccessToken

	lights := env.lightMap(t, token)
	if len(lights.Districts) != 64 || lights.MyDistrictId != nil || lights.MyTotal != 0 || lights.Day != nil {
		t.Fatalf("a new map = %d districts, %+v", len(lights.Districts), lights)
	}

	attempt := env.startRound(t, token, 1, 1)
	outcome := env.submit(t, token, attempt.Id, env.sheet(t, attempt, 1, 0))
	total := outcome.Result.Total
	if outcome.Light == nil || outcome.Light.Added != total || !outcome.Light.FirstToday || outcome.Light.DistrictId != nil {
		t.Fatalf("light of the first round = %+v", outcome.Light)
	}

	t.Run("the same questions count once a day", func(t *testing.T) {
		_, err := env.db.Exec(t.Context(), "UPDATE light_days SET question_ids = (SELECT array_agg(id) FROM questions)")
		if err != nil {
			t.Fatal(err)
		}
		if _, again := env.playRound(t, token, 1, 1, 0); again.Light != nil {
			t.Errorf("light = %+v", again.Light)
		}
	})

	t.Run("the whole light comes along to a district", func(t *testing.T) {
		env.moveTo(t, token, barguna)
		lights := env.lightMap(t, token)
		d := lights.district(t, barguna)
		if lights.MyTotal != total || d.Lights != 1 || d.Reached != 1 || d.ReachedAt == nil {
			t.Errorf("map = %+v, barguna = %+v", lights.MyTotal, d)
		}
		if d.Total != nil || d.Players != nil {
			t.Error("a district with one player gives their score away")
		}
	})

	t.Run("a move is shown before it is made", func(t *testing.T) {
		res := env.do(t, http.MethodGet, "/v1/map/move?district_id=64", nil, bearer(token))
		var move LightMove
		res.decode(t, &move)
		if res.status != http.StatusOK || move.MyTotal != total || move.FromId == nil || *move.FromId != barguna {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		if move.FromBefore.Lights != 1 || move.FromAfter.Lights != 0 || move.ToBefore.Lights != 0 || move.ToAfter.Lights != 1 {
			t.Errorf("move = %s", res.body)
		}
		if env.lightMap(t, token).district(t, sylhet).Lights != 0 {
			t.Error("the preview moved the light")
		}
		res = env.do(t, http.MethodGet, "/v1/map/move?district_id=99", nil, bearer(token))
		if res.status != http.StatusNotFound || res.problemCode(t) != "district_not_found" {
			t.Errorf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("light leaves the old district, which stays celebrated and marked", func(t *testing.T) {
		if _, err := env.db.Exec(t.Context(), "UPDATE light_days SET question_ids = question_ids[1:1]"); err != nil {
			t.Fatal(err)
		}
		if _, second := env.playRound(t, token, 1, 2, 0); second.Light == nil || second.Light.FirstToday || *second.Light.DistrictId != barguna {
			t.Fatalf("light = %+v", second.Light)
		}
		env.moveTo(t, token, sylhet)
		lights := env.lightMap(t, token)
		old, now := lights.district(t, barguna), lights.district(t, sylhet)
		if old.Lights != 0 || old.Progress != 0 || old.Reached != 1 || !old.LitToday {
			t.Errorf("barguna = %+v", old)
		}
		if now.Lights != 1 || now.LitToday {
			t.Errorf("sylhet = %+v", now)
		}
	})

	t.Run("the numbers show from five players on", func(t *testing.T) {
		_, err := env.db.Exec(t.Context(), `
			WITH u AS (INSERT INTO users DEFAULT VALUES RETURNING id)
			INSERT INTO profiles (user_id, username, display_name, district_id, light_total)
			SELECT id, 'other', 'Other', 64, 7 FROM u`)
		for _, name := range []string{"one", "two", "three"} {
			if err == nil {
				_, err = env.db.Exec(t.Context(), `
					WITH u AS (INSERT INTO users DEFAULT VALUES RETURNING id)
					INSERT INTO profiles (user_id, username, display_name, district_id, light_total)
					SELECT id, $1::text, $1::text, 64, 7 FROM u`, name)
			}
		}
		if err != nil {
			t.Fatal(err)
		}
		lights := env.lightMap(t, token)
		d := lights.district(t, sylhet)
		if d.Players == nil || *d.Players != 5 || d.Total == nil || *d.Total != int64(lights.MyTotal+28) {
			t.Errorf("sylhet = %+v", d)
		}
	})

	t.Run("a deleted player takes their light along", func(t *testing.T) {
		if res := env.do(t, http.MethodDelete, "/v1/me", nil, bearer(token)); res.status != http.StatusNoContent {
			t.Fatalf("status = %d", res.status)
		}
		if d := env.lightMap(t, env.signInGuest(t).Tokens.AccessToken).district(t, sylhet); d.Total != nil {
			t.Errorf("sylhet = %+v", d)
		}
	})
}
