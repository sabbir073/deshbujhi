package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strings"
	"time"

	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	eventTitleMax    = 60
	eventIntroMax    = 200
	eventGreetingMax = 40
	eventBadgeMax    = 40
	// A key is at most 40 letters, and the year takes five of them.
	eventKeyNameMax = 35
)

var (
	errEventGone     = refusal{http.StatusNotFound, "event_not_found"}
	errEventExists   = refusal{http.StatusConflict, "event_exists"}
	errEventDayTaken = refusal{http.StatusConflict, "event_day_taken"}
	errInvalidEvent  = refusal{http.StatusUnprocessableEntity, "invalid_event"}
)

// short trims a line of text and reports whether it is there and fits.
func short(text string, max int) (string, bool) {
	text = strings.TrimSpace(text)
	return text, text != "" && len([]rune(text)) <= max
}

// cleanEventTexts trims what the form sent and checks it: every text is there and fits,
// the theme is one the app can draw or a custom one with its picture, and the event does
// not end before it starts.
func cleanEventTexts(in EventTexts) (EventTexts, error) {
	out := in
	fits := true
	check := func(target *string, max int) {
		text, ok := short(*target, max)
		*target = text
		fits = fits && ok
	}
	check(&out.TitleBn, eventTitleMax)
	check(&out.TitleEn, eventTitleMax)
	check(&out.IntroBn, eventIntroMax)
	check(&out.IntroEn, eventIntroMax)
	check(&out.GreetingBn, eventGreetingMax)
	check(&out.GreetingEn, eventGreetingMax)

	accent := ""
	if in.Accent != nil {
		accent = strings.ToLower(strings.TrimSpace(*in.Accent))
	}
	out.Accent = &accent
	switch in.Theme {
	case ThemeVictoryDay, ThemeEkushe, ThemeIndependenceDay, ThemeBoishakh:
	case ThemeCustom:
		// A day the app has no drawing for needs a picture of its own.
		fits = fits && in.ImageId != nil
	default:
		fits = false
	}
	fits = fits && (accent == "" || hexColour.MatchString(accent))
	if !fits || in.StartsOn.After(in.Day.Time) {
		return out, errInvalidEvent
	}
	return out, nil
}

// eventScene is how the scene of a day is drawn and how it feels.
type eventScene struct {
	mood        EventMood
	focusX      float64
	focusY      float64
	shadeColor  string
	textOnImage TextOnImage
}

// freshScene is the scene of a new event until the member changes it. Ekushe is a day of mourning.
func freshScene(theme EventTheme) eventScene {
	scene := eventScene{mood: MoodFestive, focusX: 0.5, focusY: 0.5, textOnImage: TextLight}
	if theme == ThemeEkushe {
		scene.mood = MoodCalm
	}
	return scene
}

// savedScene is the scene an event has now.
func savedScene(event store.Event) eventScene {
	return eventScene{
		mood: EventMood(event.Mood), focusX: event.FocusX, focusY: event.FocusY,
		shadeColor: event.ShadeColor, textOnImage: TextOnImage(event.TextOnImage),
	}
}

// with puts what the form sent over the scene and checks it. What the form left out stays.
func (scene eventScene) with(in EventTexts) (eventScene, error) {
	if in.Mood != nil {
		scene.mood = *in.Mood
	}
	if in.FocusX != nil {
		scene.focusX = *in.FocusX
	}
	if in.FocusY != nil {
		scene.focusY = *in.FocusY
	}
	if in.ShadeColor != nil {
		scene.shadeColor = strings.ToLower(strings.TrimSpace(*in.ShadeColor))
	}
	if in.TextOnImage != nil {
		scene.textOnImage = *in.TextOnImage
	}
	fits := (scene.mood == MoodFestive || scene.mood == MoodCalm) &&
		scene.focusX >= 0 && scene.focusX <= 1 && scene.focusY >= 0 && scene.focusY <= 1 &&
		(scene.shadeColor == "" || hexColour.MatchString(scene.shadeColor)) &&
		(scene.textOnImage == TextLight || scene.textOnImage == TextDark)
	if !fits {
		return scene, errInvalidEvent
	}
	return scene, nil
}

// eventStatus says where an event stands on the given Dhaka day.
func eventStatus(active bool, startsOn, day, today time.Time) EventStatus {
	switch {
	case !active:
		return EventIsDraft
	case today.Before(startsOn):
		return EventIsScheduled
	case today.After(day):
		return EventIsEnded
	default:
		return EventIsLive
	}
}

func (s *Server) toAdminEvent(row store.AdminListEventsRow) AdminEvent {
	mood, textOnImage := EventMood(row.Mood), TextOnImage(row.TextOnImage)
	return AdminEvent{
		Key:           row.Key,
		Theme:         EventTheme(row.Theme),
		TitleBn:       row.TitleBn,
		TitleEn:       row.TitleEn,
		IntroBn:       row.IntroBn,
		IntroEn:       row.IntroEn,
		GreetingBn:    row.GreetingBn,
		GreetingEn:    row.GreetingEn,
		StartsOn:      openapi_types.Date{Time: row.StartsOn},
		Day:           openapi_types.Date{Time: row.Day},
		BadgeKey:      row.BadgeKey,
		BadgeTitleBn:  row.BadgeTitleBn,
		ThemedHome:    row.ThemedHome,
		MapDay:        row.MapDay,
		ImageId:       row.ImageID,
		ImageUrl:      mediaURLOrNil(row.ImageID),
		Accent:        &row.Accent,
		Mood:          &mood,
		FocusX:        &row.FocusX,
		FocusY:        &row.FocusY,
		FrontImageId:  row.FrontImageID,
		FrontImageUrl: mediaURLOrNil(row.FrontImageID),
		ShadeColor:    &row.ShadeColor,
		TextOnImage:   &textOnImage,
		Status:        eventStatus(row.IsActive, row.StartsOn, row.Day, game.DhakaDay(s.now())),
		Questions:     int(row.Questions),
		Players:       int(row.Players),
	}
}

func (s *Server) AdminListEvents(w http.ResponseWriter, r *http.Request) {
	q := store.New(s.db)
	rows, err := q.AdminListEvents(r.Context(), nil)
	if err != nil {
		s.internalError(w, r, "list events", err)
		return
	}
	badges, err := q.AdminListEventBadges(r.Context())
	if err != nil {
		s.internalError(w, r, "list event badges", err)
		return
	}

	list := EventAdminList{
		Items:         make([]AdminEvent, 0, len(rows)),
		Badges:        make([]EventBadge, 0, len(badges)),
		QuizQuestions: game.EventSize,
		QuizMinutes:   int(game.EventTimeLimit / time.Minute),
	}
	for _, row := range rows {
		list.Items = append(list.Items, s.toAdminEvent(row))
	}
	for _, badge := range badges {
		list.Badges = append(list.Badges, EventBadge{Key: badge.Key, TitleBn: badge.TitleBn})
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

// writeEvent answers with an event as it is saved now.
func (s *Server) writeEvent(w http.ResponseWriter, r *http.Request, status int, key string) {
	rows, err := store.New(s.db).AdminListEvents(r.Context(), &key)
	if err != nil || len(rows) == 0 {
		s.internalError(w, r, "read saved event", err)
		return
	}
	httpx.WriteJSON(w, status, s.toAdminEvent(rows[0]))
}

// dayIsFree makes sure no other event ends on the same day: the app shows one event at a time.
func dayIsFree(ctx context.Context, q *store.Queries, day time.Time, exceptKey string) error {
	_, err := q.AdminEventOnDay(ctx, store.AdminEventOnDayParams{Day: day, ExceptKey: exceptKey})
	if isNoRows(err) {
		return nil
	}
	if err != nil {
		return err
	}
	return errEventDayTaken
}

// eventKey names a new event. A day drawn into the app is its theme and year, so there is
// one a year. Any other day is named after its English title: "Teachers Day" in 2027
// becomes teachers_day_2027.
func eventKey(texts EventTexts) string {
	name := string(texts.Theme)
	if texts.Theme == ThemeCustom {
		name = strings.Trim(notKeyLetters.ReplaceAllString(strings.ToLower(texts.TitleEn), "_"), "_")
		if runes := []rune(name); len(runes) > eventKeyNameMax {
			name = strings.Trim(string(runes[:eventKeyNameMax]), "_")
		}
		if name == "" {
			name = "day"
		}
	}
	return fmt.Sprintf("%s_%d", name, texts.Day.Year())
}

// pictureIsKnown makes sure the picture an event points at was really uploaded.
func pictureIsKnown(ctx context.Context, q *store.Queries, id *openapi_types.UUID) error {
	if id == nil {
		return nil
	}
	known, err := q.MediaExists(ctx, *id)
	if err != nil {
		return err
	}
	if !known {
		return errInvalidEvent
	}
	return nil
}

func (s *Server) AdminCreateEvent(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req NewEvent
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	texts, err := cleanEventTexts(EventTexts{
		Theme: req.Theme, TitleBn: req.TitleBn, TitleEn: req.TitleEn, IntroBn: req.IntroBn, IntroEn: req.IntroEn,
		GreetingBn: req.GreetingBn, GreetingEn: req.GreetingEn, StartsOn: req.StartsOn, Day: req.Day,
		ImageId: req.ImageId, Accent: req.Accent, Mood: req.Mood, FocusX: req.FocusX, FocusY: req.FocusY,
		FrontImageId: req.FrontImageId, ShadeColor: req.ShadeColor, TextOnImage: req.TextOnImage,
	})
	badgeBn, okBn := short(req.BadgeTitleBn, eventBadgeMax)
	badgeEn, okEn := short(req.BadgeTitleEn, eventBadgeMax)
	if err == nil && (!okBn || !okEn) {
		err = errInvalidEvent
	}
	scene, sceneErr := freshScene(texts.Theme).with(texts)
	if err == nil {
		err = sceneErr
	}
	if s.refused(w, r, "read event", err) {
		return
	}

	// One event of a kind a year: victory_day_2027. Its badge carries the same key.
	key := eventKey(texts)
	err = s.inTx(r.Context(), func(q *store.Queries) error {
		if _, err := q.AdminLockEvent(r.Context(), key); err == nil {
			return errEventExists
		} else if !isNoRows(err) {
			return err
		}
		if err := dayIsFree(r.Context(), q, texts.Day.Time, key); err != nil {
			return err
		}
		if err := pictureIsKnown(r.Context(), q, texts.ImageId); err != nil {
			return err
		}
		if err := pictureIsKnown(r.Context(), q, texts.FrontImageId); err != nil {
			return err
		}
		err := q.AdminInsertEventBadge(r.Context(), store.AdminInsertEventBadgeParams{
			Key:           key,
			TitleBn:       badgeBn,
			TitleEn:       badgeEn,
			DescriptionBn: fmt.Sprintf("%s-এ %sটির মধ্যে %sটি বা বেশি ঠিক উত্তর দিলে এই ব্যাজ মেলে।", texts.TitleBn, bnNumber(game.EventSize), bnNumber(game.EventBadgeScore)),
			DescriptionEn: fmt.Sprintf("Earned with %d or more right answers out of %d in %s.", game.EventBadgeScore, game.EventSize, texts.TitleEn),
			Icon:          string(texts.Theme),
		})
		if err != nil {
			return err
		}
		err = q.AdminInsertEvent(r.Context(), store.AdminInsertEventParams{
			Key:          key,
			Theme:        string(texts.Theme),
			TitleBn:      texts.TitleBn,
			TitleEn:      texts.TitleEn,
			IntroBn:      texts.IntroBn,
			IntroEn:      texts.IntroEn,
			GreetingBn:   texts.GreetingBn,
			GreetingEn:   texts.GreetingEn,
			Day:          texts.Day.Time,
			StartsOn:     texts.StartsOn.Time,
			BadgeKey:     key,
			ImageID:      texts.ImageId,
			Accent:       *texts.Accent,
			Mood:         string(scene.mood),
			FocusX:       scene.focusX,
			FocusY:       scene.focusY,
			FrontImageID: texts.FrontImageId,
			ShadeColor:   scene.shadeColor,
			TextOnImage:  string(scene.textOnImage),
		})
		if err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action: "event.create", summary: fmt.Sprintf("Added the event %q as a draft", texts.TitleEn), targetType: "event", targetID: key,
		})
	})
	if s.refused(w, r, "create event", err) {
		return
	}
	s.writeEvent(w, r, http.StatusCreated, key)
}

func (s *Server) AdminUpdateEvent(w http.ResponseWriter, r *http.Request, eventKey EventKey) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req EventInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	texts, err := cleanEventTexts(EventTexts{
		Theme: req.Theme, TitleBn: req.TitleBn, TitleEn: req.TitleEn, IntroBn: req.IntroBn, IntroEn: req.IntroEn,
		GreetingBn: req.GreetingBn, GreetingEn: req.GreetingEn, StartsOn: req.StartsOn, Day: req.Day,
		ImageId: req.ImageId, Accent: req.Accent, Mood: req.Mood, FocusX: req.FocusX, FocusY: req.FocusY,
		FrontImageId: req.FrontImageId, ShadeColor: req.ShadeColor, TextOnImage: req.TextOnImage,
	})
	if s.refused(w, r, "read event", err) {
		return
	}

	err = s.inTx(r.Context(), func(q *store.Queries) error {
		before, err := q.AdminLockEvent(r.Context(), eventKey)
		if isNoRows(err) {
			return errEventGone
		}
		if err != nil {
			return err
		}
		scene, err := savedScene(before).with(texts)
		if err != nil {
			return err
		}
		if limited, err := q.AdminIsLimitedBadge(r.Context(), req.BadgeKey); err != nil {
			return err
		} else if !limited {
			return errInvalidEvent
		}
		if err := dayIsFree(r.Context(), q, texts.Day.Time, eventKey); err != nil {
			return err
		}
		if err := pictureIsKnown(r.Context(), q, texts.ImageId); err != nil {
			return err
		}
		if err := pictureIsKnown(r.Context(), q, texts.FrontImageId); err != nil {
			return err
		}
		err = q.AdminUpdateEvent(r.Context(), store.AdminUpdateEventParams{
			Key:          eventKey,
			Theme:        string(texts.Theme),
			TitleBn:      texts.TitleBn,
			TitleEn:      texts.TitleEn,
			IntroBn:      texts.IntroBn,
			IntroEn:      texts.IntroEn,
			GreetingBn:   texts.GreetingBn,
			GreetingEn:   texts.GreetingEn,
			Day:          texts.Day.Time,
			StartsOn:     texts.StartsOn.Time,
			BadgeKey:     req.BadgeKey,
			IsActive:     req.Published,
			ThemedHome:   req.ThemedHome,
			MapDay:       req.MapDay,
			ImageID:      texts.ImageId,
			Accent:       *texts.Accent,
			Mood:         string(scene.mood),
			FocusX:       scene.focusX,
			FocusY:       scene.focusY,
			FrontImageID: texts.FrontImageId,
			ShadeColor:   scene.shadeColor,
			TextOnImage:  string(scene.textOnImage),
		})
		if err != nil {
			return err
		}

		done := change{action: "event.update", summary: fmt.Sprintf("Changed the event %q", texts.TitleEn)}
		if req.Published && !before.IsActive {
			done = change{action: "event.schedule", summary: fmt.Sprintf("Scheduled the event %q for %s to %s",
				texts.TitleEn, texts.StartsOn.Format(time.DateOnly), texts.Day.Format(time.DateOnly))}
		} else if !req.Published && before.IsActive {
			done = change{action: "event.unschedule", summary: fmt.Sprintf("Put the event %q back to draft", texts.TitleEn)}
		}
		done.targetType = "event"
		done.targetID = eventKey
		return s.record(r.Context(), q, current.member, done)
	})
	if s.refused(w, r, "update event", err) {
		return
	}
	s.writeEvent(w, r, http.StatusOK, eventKey)
}
