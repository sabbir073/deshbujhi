package adminapi

import (
	"bytes"
	"image"
	"image/color"
	"image/png"
	"net/http"
	"testing"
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
