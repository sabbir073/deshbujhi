package httpapi

import (
	"bytes"
	"errors"
	"image"
	"image/color"
	"image/jpeg"
	_ "image/png" // Phones may send a PNG as well.
	"io"
	"net/http"
	"regexp"
	"strconv"
	"strings"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	openapi_types "github.com/oapi-codegen/runtime/types"
	"golang.org/x/image/draw"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// photoPrefix stands before the id of an uploaded photo in the avatar of a player.
	photoPrefix = "photo/"
	photoPath   = "/v1/photos/"

	photoSide         = 512
	photoQuality      = 85
	photoMinSide      = 64
	photoMaxSide      = 4096
	photoUploadsADay  = 10
	photoCacheControl = "public, max-age=86400"
)

var errBadPhoto = errors.New("not a photo that can be used")

var photoAvatarPattern = regexp.MustCompile(`^photo/[0-9a-f-]{36}$`)

// UploadMyPhoto stores a photo and answers with the avatar value that shows it.
// The profile changes only when the player saves it with that value.
func (s *Server) UploadMyPhoto(w http.ResponseWriter, r *http.Request) {
	userID := identityFrom(r.Context()).UserID
	raw, err := io.ReadAll(r.Body)
	var tooLarge *http.MaxBytesError
	if errors.As(err, &tooLarge) {
		writeProblem(w, http.StatusRequestEntityTooLarge, "photo_too_large", "")
		return
	}
	if err != nil {
		writeProblem(w, http.StatusBadRequest, "invalid_photo", "")
		return
	}

	// The upload is counted before the picture is opened, so opening pictures cannot be repeated without end.
	q := store.New(s.db)
	now := s.game.Now()
	uploads, err := q.CountPhotoUpload(r.Context(), store.CountPhotoUploadParams{Today: game.DhakaDay(now), UserID: userID})
	if err != nil {
		s.internalError(w, r, "count photo upload", err)
		return
	}
	if uploads.PhotoBlockedUntil != nil && now.Before(*uploads.PhotoBlockedUntil) {
		writeProblem(w, http.StatusForbidden, "photo_blocked", "")
		return
	}
	if uploads.PhotoUploads > photoUploadsADay {
		writeProblem(w, http.StatusTooManyRequests, "too_many_photos", "")
		return
	}

	photo, err := profilePhoto(raw)
	if err != nil {
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_photo", "")
		return
	}
	var id uuid.UUID
	err = pgx.BeginFunc(r.Context(), s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		var err error
		if id, err = q.InsertPhoto(r.Context(), store.InsertPhotoParams{UserID: userID, Bytes: photo}); err != nil {
			return err
		}
		return q.DeleteUnusedPhotos(r.Context(), store.DeleteUnusedPhotosParams{UserID: userID, Keep: &id})
	})
	if err != nil {
		s.internalError(w, r, "save photo", err)
		return
	}
	writeJSON(w, http.StatusCreated, UploadedPhoto{Avatar: photoPrefix + id.String()})
}

// GetPhoto answers without a sign-in, because the page of a shared link shows the photo as well.
// The id is random, so a photo cannot be found by guessing.
func (s *Server) GetPhoto(w http.ResponseWriter, r *http.Request, photoId openapi_types.UUID) {
	photo, err := store.New(s.db).GetPhoto(r.Context(), photoId)
	if errors.Is(err, pgx.ErrNoRows) {
		writeProblem(w, http.StatusNotFound, "not_found", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "load photo", err)
		return
	}
	// A day only, so a photo that was removed also leaves the phones that kept it.
	w.Header().Set("Cache-Control", photoCacheControl)
	w.Header().Set("Content-Type", "image/jpeg")
	w.Header().Set("Content-Length", strconv.Itoa(len(photo)))
	w.WriteHeader(http.StatusOK)
	_, _ = w.Write(photo)
}

// photoID reads the id out of an avatar value, or nil when the player shows a drawn picture.
func photoID(avatar string) *uuid.UUID {
	if !photoAvatarPattern.MatchString(avatar) {
		return nil
	}
	id, err := uuid.Parse(strings.TrimPrefix(avatar, photoPrefix))
	if err != nil {
		return nil
	}
	return &id
}

// profilePhoto draws the middle square of a picture again as a small JPEG. What else the file
// held, such as where the photo was taken, is left behind.
func profilePhoto(raw []byte) ([]byte, error) {
	size, _, err := image.DecodeConfig(bytes.NewReader(raw))
	if err != nil {
		return nil, err
	}
	// The size is checked before the pixels are read: a small file can hold a giant picture.
	if min(size.Width, size.Height) < photoMinSide || max(size.Width, size.Height) > photoMaxSide {
		return nil, errBadPhoto
	}
	source, _, err := image.Decode(bytes.NewReader(raw))
	if err != nil {
		return nil, err
	}

	bounds := source.Bounds()
	side := min(bounds.Dx(), bounds.Dy())
	left := bounds.Min.X + (bounds.Dx()-side)/2
	top := bounds.Min.Y + (bounds.Dy()-side)/2
	square := image.Rect(left, top, left+side, top+side)

	out := image.NewRGBA(image.Rect(0, 0, min(side, photoSide), min(side, photoSide)))
	draw.Draw(out, out.Bounds(), image.NewUniform(color.White), image.Point{}, draw.Src)
	draw.CatmullRom.Scale(out, out.Bounds(), source, square, draw.Over, nil)

	var small bytes.Buffer
	if err := jpeg.Encode(&small, out, &jpeg.Options{Quality: photoQuality}); err != nil {
		return nil, err
	}
	return small.Bytes(), nil
}
