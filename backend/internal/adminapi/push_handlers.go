package adminapi

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"strings"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/push"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// The app_config row of the automatic push switches.
	configPush = "push"
	// How many one-off pushes the page lists.
	pushRows     = 50
	pushTitleMax = 65
	// The most pushes one player gets in a day, automatic and one-off together.
	pushDailyLimit = push.DailyLimit
)

var (
	errPushGone     = refusal{http.StatusNotFound, "push_not_found"}
	errPushSent     = refusal{http.StatusConflict, "push_already_sent"}
	errPushNotReady = refusal{http.StatusConflict, "push_not_ready"}
	errPushNoDevice = refusal{http.StatusConflict, "push_no_device"}
	errInvalidPush  = refusal{http.StatusUnprocessableEntity, "invalid_push"}
)

// PushSender hands a push to the push service, which delivers it to phones.
type PushSender interface {
	// Send delivers one push to the phones behind the tokens. opens names the screen a tap opens.
	Send(ctx context.Context, tokens []string, title, opens string) error
}

// A fresh installation sends every automatic push.
func defaultPushSwitches() PushSwitches {
	return PushSwitches{
		DailyReminder: true, StreakWarning: true, NewLevels: true, Friends: true, Duels: true, Classes: true,
		LeagueResult: true, ReportFixed: true,
	}
}

// loadPushSwitches reads the switches over the defaults, so a missing or broken row never breaks the page.
func loadPushSwitches(ctx context.Context, q *store.Queries) (PushSwitches, error) {
	rows, err := q.ListAppConfig(ctx)
	if err != nil {
		return PushSwitches{}, err
	}
	switches := defaultPushSwitches()
	for _, row := range rows {
		if row.Key != configPush {
			continue
		}
		// A switch that is newer than the saved row is on.
		saved := defaultPushSwitches()
		if json.Unmarshal(row.Value, &saved) == nil {
			switches = saved
		}
	}
	return switches, nil
}

func pushFromRow(row store.AdminListPushesRow) Push {
	push := Push{
		Id:        row.ID,
		TitleBn:   row.TitleBn,
		Audience:  PushAudience(row.Audience),
		Opens:     PushOpens(row.Opens),
		SendAt:    row.SendAt,
		Status:    PushIsScheduled,
		WrittenBy: row.WrittenBy,
	}
	if row.SentAt != nil {
		push.Status = PushIsSent
		if row.Reached != nil {
			push.Reached = ptr(int(*row.Reached))
		}
	}
	return push
}

func (s *Server) AdminGetPush(w http.ResponseWriter, r *http.Request) {
	q := store.New(s.db)
	switches, err := loadPushSwitches(r.Context(), q)
	if err != nil {
		s.internalError(w, r, "load push switches", err)
		return
	}
	rows, err := q.AdminListPushes(r.Context(), store.AdminListPushesParams{MaxRows: pushRows})
	if err != nil {
		s.internalError(w, r, "list pushes", err)
		return
	}
	page := PushPage{Automatic: switches, DailyLimit: pushDailyLimit, Ready: s.opts.Push != nil, Items: make([]Push, 0, len(rows))}
	for _, row := range rows {
		page.Items = append(page.Items, pushFromRow(row))
	}
	httpx.WriteJSON(w, http.StatusOK, page)
}

// switchChanges names the switches that differ, as "daily reminder off, duels on".
func switchChanges(before, after PushSwitches) string {
	pairs := []struct {
		name          string
		before, after bool
	}{
		{"daily reminder", before.DailyReminder, after.DailyReminder},
		{"streak warning", before.StreakWarning, after.StreakWarning},
		{"new levels", before.NewLevels, after.NewLevels},
		{"friends", before.Friends, after.Friends},
		{"duels", before.Duels, after.Duels},
		{"classes", before.Classes, after.Classes},
		{"league result", before.LeagueResult, after.LeagueResult},
		{"report fixed", before.ReportFixed, after.ReportFixed},
	}
	var changed []string
	for _, pair := range pairs {
		switch {
		case pair.before == pair.after:
		case pair.after:
			changed = append(changed, pair.name+" on")
		default:
			changed = append(changed, pair.name+" off")
		}
	}
	return strings.Join(changed, ", ")
}

func (s *Server) AdminSetAutomaticPushes(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req PushSwitches
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		before, err := loadPushSwitches(r.Context(), q)
		if err != nil {
			return err
		}
		changed := switchChanges(before, req)
		if changed == "" {
			return nil
		}
		raw, err := json.Marshal(req)
		if err != nil {
			return err
		}
		err = q.UpsertAppConfig(r.Context(), store.UpsertAppConfigParams{Key: configPush, Value: raw, UpdatedAt: s.now(), UpdatedBy: &current.member.ID})
		if err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "push.automatic",
			summary:    "Automatic pushes: " + changed,
			targetType: "settings",
		})
	})
	if s.refused(w, r, "save push switches", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, req)
}

func validPushAudience(audience PushAudience) bool {
	switch audience {
	case PushToAll, PushToStreak7, PushToIdleToday, PushToTeachers:
		return true
	}
	return false
}

// pushText is a one-off push as the composer sends it, checked and ready to save.
type pushText struct {
	title, audience, opens string
	sendAt                 time.Time
}

// readPush checks what the composer sent. A send time that is missing or already past becomes now.
func (s *Server) readPush(req PushInput) (pushText, error) {
	text := pushText{title: strings.TrimSpace(req.TitleBn), audience: string(req.Audience), opens: string(req.Opens), sendAt: s.now()}
	if text.title == "" || len([]rune(text.title)) > pushTitleMax || !validPushAudience(req.Audience) {
		return text, errInvalidPush
	}
	switch req.Opens {
	case PushOpensNextRound, PushOpensDaily, PushOpensEvent, PushOpensHome:
	default:
		return text, errInvalidPush
	}
	if req.SendAt != nil && req.SendAt.After(text.sendAt) {
		text.sendAt = *req.SendAt
	}
	return text, nil
}

func (s *Server) AdminGetPushReach(w http.ResponseWriter, r *http.Request, params AdminGetPushReachParams) {
	if !validPushAudience(params.Audience) {
		httpx.WriteProblem(w, http.StatusUnprocessableEntity, errInvalidPush.code, "audience")
		return
	}
	players, err := store.New(s.db).AdminCountPushReach(r.Context(), store.AdminCountPushReachParams{
		Audience: string(params.Audience),
		Today:    game.DhakaDay(s.now()),
	})
	if err != nil {
		s.internalError(w, r, "count push reach", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, PushReach{Players: int(players)})
}

func (s *Server) AdminSendTestPush(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req PushInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	text, err := s.readPush(req)
	if err == nil && s.opts.Push == nil {
		err = errPushNotReady
	}
	if s.refused(w, r, "read test push", err) {
		return
	}
	tokens, err := store.New(s.db).AdminListPushTokensOfEmail(r.Context(), current.member.Email)
	if err == nil && len(tokens) == 0 {
		err = errPushNoDevice
	}
	if s.refused(w, r, "find phones for a test push", err) {
		return
	}
	if err := s.opts.Push.Send(r.Context(), tokens, text.title, text.opens); err != nil {
		s.internalError(w, r, "send test push", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) AdminSchedulePush(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	var req PushInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	var saved Push
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		text, err := s.readPush(req)
		if err != nil {
			return err
		}
		id, err := q.AdminInsertPush(r.Context(), store.AdminInsertPushParams{
			TitleBn:   text.title,
			Audience:  text.audience,
			Opens:     text.opens,
			SendAt:    text.sendAt,
			WrittenBy: &current.member.ID,
		})
		if err != nil {
			return err
		}
		rows, err := q.AdminListPushes(r.Context(), store.AdminListPushesParams{PushID: &id, MaxRows: 1})
		if err != nil {
			return err
		}
		if len(rows) != 1 {
			return errPushGone
		}
		saved = pushFromRow(rows[0])
		return s.record(r.Context(), q, current.member, change{
			action:     "push.schedule",
			summary:    fmt.Sprintf("Scheduled the push \"%s\" for %s", text.title, text.audience),
			targetType: "push",
			targetID:   id.String(),
		})
	})
	if s.refused(w, r, "schedule push", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusCreated, saved)
}

func (s *Server) AdminCancelPush(w http.ResponseWriter, r *http.Request, pushID uuid.UUID) {
	current, ok := allow(w, r, Messaging)
	if !ok {
		return
	}
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		push, err := q.AdminLockPush(r.Context(), pushID)
		switch {
		case isNoRows(err):
			return errPushGone
		case err != nil:
			return err
		case push.SentAt != nil:
			return errPushSent
		}
		if err := q.AdminDeletePush(r.Context(), pushID); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "push.cancel",
			summary:    fmt.Sprintf("Cancelled the push \"%s\"", push.TitleBn),
			targetType: "push",
			targetID:   pushID.String(),
		})
	})
	if s.refused(w, r, "cancel push", err) {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
