package adminapi

import (
	"bytes"
	"image"
	"image/color"
	"image/png"
	"net/http"
	"testing"

	"github.com/google/uuid"
)

// tinyPicture is a real PNG of a few pixels.
func tinyPicture(t *testing.T) []byte {
	t.Helper()
	picture := image.NewRGBA(image.Rect(0, 0, 4, 4))
	picture.Set(1, 1, color.RGBA{R: 0x43, G: 0x26, B: 0xe8, A: 0xff})
	var out bytes.Buffer
	if err := png.Encode(&out, picture); err != nil {
		t.Fatal(err)
	}
	return out.Bytes()
}

func TestPicturesCustomDaysAndSplash(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	editor := env.signIn(t, "editor")
	support := env.signIn(t, "support")

	t.Run("only a real picture is taken, and only from a member who may", func(t *testing.T) {
		expect(t, editor.upload(t, "/admin/v1/media", "day.png", []byte("<svg></svg>")), http.StatusUnprocessableEntity, "invalid_media")
		expect(t, editor.upload(t, "/admin/v1/media", "day.png", make([]byte, mediaMaxBytes+1)), http.StatusUnprocessableEntity, "invalid_media")
		expect(t, support.upload(t, "/admin/v1/media", "day.png", tinyPicture(t)), http.StatusForbidden, "not_allowed")
	})

	var picture Media
	res := editor.upload(t, "/admin/v1/media", "day.png", tinyPicture(t))
	expect(t, res, http.StatusCreated, "")
	res.decode(t, &picture)
	if picture.Url != "/v1/media/"+picture.Id.String() {
		t.Fatalf("picture = %+v", picture)
	}

	t.Run("any day can be an event once it has its picture", func(t *testing.T) {
		accent := "#1F7A4D"
		day := NewEvent{
			Theme: ThemeCustom, TitleBn: "শিক্ষক দিবস কুইজ", TitleEn: "Teachers' Day quiz", IntroBn: "১০টি প্রশ্ন।", IntroEn: "Ten questions.",
			GreetingBn: "শুভ শিক্ষক দিবস!", GreetingEn: "Happy Teachers' Day!",
			StartsOn: dayOf(t, "2027-10-03"), Day: dayOf(t, "2027-10-05"),
			BadgeTitleBn: "শিক্ষক দিবস ২০২৭", BadgeTitleEn: "Teachers' Day 2027", Accent: &accent,
		}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/events", day), http.StatusUnprocessableEntity, "invalid_event")

		day.ImageId = &picture.Id
		var made AdminEvent
		res := editor.do(t, http.MethodPost, "/admin/v1/events", day)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &made)
		if made.Key != "teachers_day_quiz_2027" || made.Theme != ThemeCustom || made.ImageUrl == nil || *made.ImageUrl != picture.Url ||
			made.Accent == nil || *made.Accent != "#1f7a4d" {
			t.Errorf("custom day = %+v", made)
		}
	})

	t.Run("a day keeps how its scene looks and feels", func(t *testing.T) {
		const page = "/admin/v1/events/teachers_day_quiz_2027"
		find := func(key string) AdminEvent {
			t.Helper()
			var all EventAdminList
			res := support.do(t, http.MethodGet, "/admin/v1/events", nil)
			expect(t, res, http.StatusOK, "")
			res.decode(t, &all)
			for _, event := range all.Items {
				if event.Key == key {
					return event
				}
			}
			t.Fatalf("event %s is not in the list", key)
			return AdminEvent{}
		}
		same := func(event AdminEvent, mood EventMood, x, y float64, shade string, text TextOnImage) bool {
			return *event.Mood == mood && *event.FocusX == x && *event.FocusY == y && *event.ShadeColor == shade && *event.TextOnImage == text
		}
		event := find("teachers_day_quiz_2027")
		if !same(event, MoodFestive, 0.5, 0.5, "", TextLight) || event.FrontImageId != nil || event.FrontImageUrl != nil {
			t.Errorf("scene of a new day = %+v", event)
		}
		if *find("ekushe_2027").Mood != MoodCalm || *find("victory_day_2026").Mood != MoodFestive {
			t.Error("the seeded Ekushe is not calm, or Victory Day is")
		}

		input := EventInput{
			Theme: event.Theme, TitleBn: event.TitleBn, TitleEn: event.TitleEn, IntroBn: event.IntroBn, IntroEn: event.IntroEn,
			GreetingBn: event.GreetingBn, GreetingEn: event.GreetingEn, StartsOn: event.StartsOn, Day: event.Day,
			ImageId: event.ImageId, Accent: event.Accent, BadgeKey: event.BadgeKey, ThemedHome: true,
		}
		// What an older panel sends, without the fields of the scene.
		plain := input
		mood, x, y, shade, text := MoodCalm, 0.0, 1.0, "#0B3D2C", TextDark
		input.Mood, input.FocusX, input.FocusY, input.ShadeColor, input.TextOnImage = &mood, &x, &y, &shade, &text
		input.FrontImageId = &picture.Id
		var saved AdminEvent
		res := editor.do(t, http.MethodPut, page, input)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &saved)
		if !same(saved, MoodCalm, 0, 1, "#0b3d2c", TextDark) || saved.FrontImageUrl == nil || *saved.FrontImageUrl != picture.Url {
			t.Errorf("saved scene = %+v", saved)
		}

		oddMood, oddText, oddColour := EventMood("loud"), TextOnImage("red"), "green"
		below, above := -0.01, 1.01
		unknown := uuid.New()
		for name, spoil := range map[string]func(*EventInput){
			"mood":          func(in *EventInput) { in.Mood = &oddMood },
			"focus_x":       func(in *EventInput) { in.FocusX = &below },
			"focus_y":       func(in *EventInput) { in.FocusY = &above },
			"shade_color":   func(in *EventInput) { in.ShadeColor = &oddColour },
			"text_on_image": func(in *EventInput) { in.TextOnImage = &oddText },
			"front picture": func(in *EventInput) { in.FrontImageId = &unknown },
		} {
			odd := input
			spoil(&odd)
			t.Log(name)
			expect(t, editor.do(t, http.MethodPut, page, odd), http.StatusUnprocessableEntity, "invalid_event")
		}

		res = editor.do(t, http.MethodPut, page, plain)
		expect(t, res, http.StatusOK, "")
		var kept AdminEvent
		res.decode(t, &kept)
		if !same(kept, MoodCalm, 0, 1, "#0b3d2c", TextDark) || kept.FrontImageId != nil {
			t.Errorf("scene after an older panel saved = %+v", kept)
		}
	})

	t.Run("a new Ekushe is calm unless the member says otherwise", func(t *testing.T) {
		day := NewEvent{
			Theme: ThemeEkushe, TitleBn: "একুশে কুইজ", TitleEn: "Ekushey quiz", IntroBn: "১০টি প্রশ্ন।", IntroEn: "Ten questions.",
			GreetingBn: "অমর একুশে", GreetingEn: "Immortal Ekushey",
			StartsOn: dayOf(t, "2028-02-15"), Day: dayOf(t, "2028-02-21"),
			BadgeTitleBn: "একুশে ২০২৮", BadgeTitleEn: "Ekushey 2028",
		}
		odd := EventMood("loud")
		day.Mood = &odd
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/events", day), http.StatusUnprocessableEntity, "invalid_event")
		day.Mood = nil
		var made AdminEvent
		res := editor.do(t, http.MethodPost, "/admin/v1/events", day)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &made)
		if *made.Mood != MoodCalm {
			t.Errorf("mood = %s", *made.Mood)
		}
	})

	t.Run("the opening screen needs its picture before it is turned on", func(t *testing.T) {
		var splash Splash
		res := support.do(t, http.MethodGet, "/admin/v1/splash", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &splash)
		if splash.Enabled || splash.ImageId != nil {
			t.Fatalf("fresh splash = %+v", splash)
		}

		splash.Enabled = true
		expect(t, editor.do(t, http.MethodPut, "/admin/v1/splash", splash), http.StatusUnprocessableEntity, "invalid_splash")
		splash.ImageId = &picture.Id
		splash.LineBn = "  শুভ নববর্ষ  "
		expect(t, support.do(t, http.MethodPut, "/admin/v1/splash", splash), http.StatusForbidden, "not_allowed")
		res = editor.do(t, http.MethodPut, "/admin/v1/splash", splash)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &splash)
		if !splash.Enabled || splash.LineBn != "শুভ নববর্ষ" || splash.ImageUrl == nil || *splash.ImageUrl != picture.Url {
			t.Errorf("saved splash = %+v", splash)
		}
	})
}
