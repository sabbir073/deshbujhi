package httpapi

import (
	"net/http"
	"testing"
)

func TestProfile(t *testing.T) {
	env := newTestEnv(t)
	first := env.signInGuest(t)
	second := env.signInGuest(t)
	firstAuth := bearer(first.Tokens.AccessToken)

	t.Run("a new guest has no avatar and an unfinished profile", func(t *testing.T) {
		me := env.me(t, first.Tokens.AccessToken)
		if me.Avatar != nil || me.ProfileComplete || me.PlayedToday {
			t.Fatalf("fresh profile = %+v", me)
		}
	})

	t.Run("setup form saves every field and marks the profile complete", func(t *testing.T) {
		area := UnionParishad
		res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{
			DisplayName:   ptr("  আয়েশা সিদ্দিকা  "),
			Username:      ptr("@Ayesha_BD"),
			Avatar:        ptr("ayesha"),
			DistrictId:    ptr(1),
			AreaType:      &area,
			CompleteSetup: ptr(true),
		}, firstAuth)
		if res.status != http.StatusOK {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
		var me Me
		res.decode(t, &me)
		if me.DisplayName != "আয়েশা সিদ্দিকা" || me.Username != "ayesha_bd" || !me.ProfileComplete {
			t.Fatalf("saved profile = %+v", me)
		}
		if me.Avatar == nil || *me.Avatar != "ayesha" || me.DistrictId == nil || *me.DistrictId != 1 {
			t.Fatalf("avatar or district not saved: %+v", me)
		}
		if me.AreaType == nil || *me.AreaType != UnionParishad {
			t.Fatalf("area type not saved: %+v", me.AreaType)
		}
	})

	t.Run("a later change leaves the other fields alone", func(t *testing.T) {
		res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Avatar: ptr("rafi")}, firstAuth)
		var me Me
		res.decode(t, &me)
		if res.status != http.StatusOK || me.Username != "ayesha_bd" || *me.Avatar != "rafi" || !me.ProfileComplete {
			t.Fatalf("status = %d, profile = %+v", res.status, me)
		}
	})

	t.Run("a username in use is refused for others and free for its owner", func(t *testing.T) {
		secondAuth := bearer(second.Tokens.AccessToken)

		var availability UsernameAvailability
		env.do(t, http.MethodGet, "/v1/usernames/Ayesha_BD", nil, secondAuth).decode(t, &availability)
		if availability.Available || availability.Username != "ayesha_bd" {
			t.Fatalf("availability for another player = %+v", availability)
		}
		env.do(t, http.MethodGet, "/v1/usernames/ayesha_bd", nil, firstAuth).decode(t, &availability)
		if !availability.Available {
			t.Fatal("the owner's own username reads as taken")
		}

		res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Username: ptr("ayesha_bd")}, secondAuth)
		if res.status != http.StatusConflict || res.problemCode(t) != "username_taken" {
			t.Fatalf("status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("bad values are refused with a code for each field", func(t *testing.T) {
		badArea := AreaType("village")
		cases := map[string]UpdateProfileRequest{
			"invalid_display_name": {DisplayName: ptr("   ")},
			"invalid_username":     {Username: ptr("no")},
			"invalid_avatar":       {Avatar: ptr("../etc")},
			"invalid_district":     {DistrictId: ptr(9999)},
			"invalid_area_type":    {AreaType: &badArea},
		}
		for code, body := range cases {
			res := env.do(t, http.MethodPatch, "/v1/me", body, firstAuth)
			if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != code {
				t.Errorf("want %s: status = %d, body = %s", code, res.status, res.body)
			}
		}
		res := env.do(t, http.MethodGet, "/v1/usernames/a%20b", nil, firstAuth)
		if res.status != http.StatusUnprocessableEntity {
			t.Errorf("malformed username check: status = %d", res.status)
		}
	})

	t.Run("districts list all 64 and need a sign-in", func(t *testing.T) {
		var districts []District
		env.do(t, http.MethodGet, "/v1/districts", nil, firstAuth).decode(t, &districts)
		if len(districts) != 64 || districts[0].NameBn == "" {
			t.Fatalf("got %d districts", len(districts))
		}
		if res := env.do(t, http.MethodGet, "/v1/districts", nil, nil); res.status != http.StatusUnauthorized {
			t.Fatalf("without a token: status = %d", res.status)
		}
	})

	t.Run("playing a round sets played_today", func(t *testing.T) {
		env.seedLevel(t, 1, true)
		env.playRound(t, first.Tokens.AccessToken, 1, 1, 0)
		if me := env.me(t, first.Tokens.AccessToken); !me.PlayedToday {
			t.Fatal("played_today is false after a finished round")
		}
	})
}

func ptr[T any](v T) *T { return &v }
