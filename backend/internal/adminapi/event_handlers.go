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
// the theme is one the app can draw, and the event does not end before it starts.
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

	switch in.Theme {
	case ThemeVictoryDay, ThemeEkushe, ThemeIndependenceDay, ThemeBoishakh:
	default:
		fits = false
	}
	if !fits || in.StartsOn.After(in.Day.Time) {
		return out, errInvalidEvent
	}
	return out, nil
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
	return AdminEvent{
		Key:          row.Key,
		Theme:        EventTheme(row.Theme),
		TitleBn:      row.TitleBn,
		TitleEn:      row.TitleEn,
		IntroBn:      row.IntroBn,
		IntroEn:      row.IntroEn,
		GreetingBn:   row.GreetingBn,
		GreetingEn:   row.GreetingEn,
		StartsOn:     openapi_types.Date{Time: row.StartsOn},
		Day:          openapi_types.Date{Time: row.Day},
		BadgeKey:     row.BadgeKey,
		BadgeTitleBn: row.BadgeTitleBn,
		ThemedHome:   row.ThemedHome,
		Status:       eventStatus(row.IsActive, row.StartsOn, row.Day, game.DhakaDay(s.now())),
		Questions:    int(row.Questions),
		Players:      int(row.Players),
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
	})
	badgeBn, okBn := short(req.BadgeTitleBn, eventBadgeMax)
	badgeEn, okEn := short(req.BadgeTitleEn, eventBadgeMax)
	if err == nil && (!okBn || !okEn) {
		err = errInvalidEvent
	}
	if s.refused(w, r, "read event", err) {
		return
	}

	// One event of a kind a year: victory_day_2027. Its badge carries the same key.
	key := fmt.Sprintf("%s_%d", texts.Theme, texts.Day.Year())
	err = s.inTx(r.Context(), func(q *store.Queries) error {
		if _, err := q.AdminLockEvent(r.Context(), key); err == nil {
			return errEventExists
		} else if !isNoRows(err) {
			return err
		}
		if err := dayIsFree(r.Context(), q, texts.Day.Time, key); err != nil {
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
			Key:        key,
			Theme:      string(texts.Theme),
			TitleBn:    texts.TitleBn,
			TitleEn:    texts.TitleEn,
			IntroBn:    texts.IntroBn,
			IntroEn:    texts.IntroEn,
			GreetingBn: texts.GreetingBn,
			GreetingEn: texts.GreetingEn,
			Day:        texts.Day.Time,
			StartsOn:   texts.StartsOn.Time,
			BadgeKey:   key,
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
		if limited, err := q.AdminIsLimitedBadge(r.Context(), req.BadgeKey); err != nil {
			return err
		} else if !limited {
			return errInvalidEvent
		}
		if err := dayIsFree(r.Context(), q, texts.Day.Time, eventKey); err != nil {
			return err
		}
		err = q.AdminUpdateEvent(r.Context(), store.AdminUpdateEventParams{
			Key:        eventKey,
			Theme:      string(texts.Theme),
			TitleBn:    texts.TitleBn,
			TitleEn:    texts.TitleEn,
			IntroBn:    texts.IntroBn,
			IntroEn:    texts.IntroEn,
			GreetingBn: texts.GreetingBn,
			GreetingEn: texts.GreetingEn,
			Day:        texts.Day.Time,
			StartsOn:   texts.StartsOn.Time,
			BadgeKey:   req.BadgeKey,
			IsActive:   req.Published,
			ThemedHome: req.ThemedHome,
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
