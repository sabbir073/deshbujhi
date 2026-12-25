package httpapi

import (
	"bytes"
	"image"
	"image/color"
	"image/jpeg"
	"net/http"
	"strings"
	"testing"

	"github.com/google/uuid"
)

func photoFile(t *testing.T, width, height int) string {
	t.Helper()
	picture := image.NewRGBA(image.Rect(0, 0, width, height))
	for x := range width {
		for y := range height {
			picture.Set(x, y, color.RGBA{R: uint8(x), G: uint8(y), B: 0x80, A: 0xff})
		}
	}
	var out bytes.Buffer
	if err := jpeg.Encode(&out, picture, nil); err != nil {
		t.Fatal(err)
	}
	return out.String()
}

func (e *testEnv) uploadPhoto(t *testing.T, token string) string {
	t.Helper()
	res := e.do(t, http.MethodPost, "/v1/me/photo", photoFile(t, 900, 600), bearer(token))
	if res.status != http.StatusCreated {
		t.Fatalf("upload: status = %d, body = %s", res.status, res.body)
	}
	var photo UploadedPhoto
	res.decode(t, &photo)
	return photo.Avatar
}

func TestProfilePhoto(t *testing.T) {
	env := newTestEnv(t)
	owner := env.signInGuest(t).Tokens.AccessToken
	other := env.signInGuest(t).Tokens.AccessToken
	photoPath := func(avatar string) string { return "/v1/photos/" + strings.TrimPrefix(avatar, photoPrefix) }

	first := env.uploadPhoto(t, owner)

	t.Run("the photo is a small square and open to everyone", func(t *testing.T) {
		res := env.do(t, http.MethodGet, photoPath(first), nil, nil)
		size, format, err := image.DecodeConfig(bytes.NewReader(res.body))
		if res.status != http.StatusOK || err != nil || format != "jpeg" || size.Width != photoSide || size.Height != photoSide {
			t.Fatalf("status = %d, format = %q, size = %+v, err = %v", res.status, format, size, err)
		}
	})

	t.Run("only the owner can wear it", func(t *testing.T) {
		res := env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Avatar: &first}, bearer(other))
		if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "invalid_avatar" {
			t.Errorf("other player: status = %d, body = %s", res.status, res.body)
		}
		res = env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Avatar: &first}, bearer(owner))
		if me := env.me(t, owner); res.status != http.StatusOK || me.Avatar == nil || *me.Avatar != first {
			t.Fatalf("owner: status = %d, body = %s", res.status, res.body)
		}
	})

	t.Run("the worn photo stays until another takes its place", func(t *testing.T) {
		second := env.uploadPhoto(t, owner)
		if res := env.do(t, http.MethodGet, photoPath(first), nil, nil); res.status != http.StatusOK {
			t.Errorf("worn photo is gone before the new one is saved: %d", res.status)
		}
		env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Avatar: &second}, bearer(owner))
		if res := env.do(t, http.MethodGet, photoPath(first), nil, nil); res.status != http.StatusNotFound {
			t.Errorf("old photo: status = %d", res.status)
		}
		env.do(t, http.MethodPatch, "/v1/me", UpdateProfileRequest{Avatar: ptr("mitu")}, bearer(owner))
		if res := env.do(t, http.MethodGet, photoPath(second), nil, nil); res.status != http.StatusNotFound {
			t.Errorf("photo after going back to a drawn picture: status = %d", res.status)
		}
	})

	t.Run("anything that is no photo is refused", func(t *testing.T) {
		for name, body := range map[string]string{"text": "<svg></svg>", "tiny": photoFile(t, 20, 20)} {
			res := env.do(t, http.MethodPost, "/v1/me/photo", body, bearer(other))
			if res.status != http.StatusUnprocessableEntity || res.problemCode(t) != "invalid_photo" {
				t.Errorf("%s: status = %d, body = %s", name, res.status, res.body)
			}
		}
		if res := env.do(t, http.MethodPost, "/v1/me/photo", photoFile(t, 90, 90), nil); res.status != http.StatusUnauthorized {
			t.Errorf("without a sign-in: status = %d", res.status)
		}
		if res := env.do(t, http.MethodGet, "/v1/photos/"+uuid.NewString(), nil, nil); res.status != http.StatusNotFound {
			t.Errorf("unknown photo: status = %d", res.status)
		}
	})

	t.Run("the uploads of a day are limited", func(t *testing.T) {
		// Two uploads were refused above, and they count as well.
		for range photoUploadsADay - 2 {
			env.uploadPhoto(t, other)
		}
		res := env.do(t, http.MethodPost, "/v1/me/photo", photoFile(t, 90, 90), bearer(other))
		if res.status != http.StatusTooManyRequests {
			t.Errorf("one more upload: status = %d", res.status)
		}
	})
}
