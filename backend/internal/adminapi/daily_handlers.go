package adminapi

import (
	"context"
	"fmt"
	"math"
	"net/http"
	"strings"
	"time"

	"github.com/google/uuid"
	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// The planner shows today and the six days after it.
	dailyPlanDays = 7
	// A day can be planned this far ahead.
	dailyPlanAheadDays = 60
	// How many questions the planner offers for a day.
	dailyCandidateRows = 20
	// Auto-fill looks at this many candidates to find a mix of levels.
	dailyAutoFillPool = 60
	dailySearchMax    = 80
)

var (
	errDailyLocked      = refusal{http.StatusConflict, "daily_day_locked"}
	errInvalidDailyPlan = refusal{http.StatusUnprocessableEntity, "invalid_daily_plan"}
)

// dailyQuestion is what both lists of questions give about one question.
func dailyQuestion(id uuid.UUID, prompt string, level int32, answered, correct int32) DailyQuestion {
	question := DailyQuestion{Id: id, PromptBn: prompt, Level: int(level)}
	if answered > 0 {
		question.CorrectPercent = ptr(int(math.Round(float64(correct) * 100 / float64(answered))))
	}
	return question
}

// loadDailyDays reads what is set for the days from first to last, with the questions in the order they were picked.
func loadDailyDays(ctx context.Context, q *store.Queries, first, last time.Time) ([]DailyDay, error) {
	rows, err := q.AdminListDailyDays(ctx, store.AdminListDailyDaysParams{FirstDay: first, LastDay: last})
	if err != nil {
		return nil, err
	}
	var ids []uuid.UUID
	for _, row := range rows {
		ids = append(ids, row.QuestionIds...)
	}
	found, err := q.AdminListDailyQuestions(ctx, ids)
	if err != nil {
		return nil, err
	}
	byID := make(map[uuid.UUID]DailyQuestion, len(found))
	for _, question := range found {
		byID[question.ID] = dailyQuestion(question.ID, question.PromptBn, question.LevelNumber, question.TimesAnswered, question.TimesCorrect)
	}

	days := make([]DailyDay, 0, len(rows))
	for _, row := range rows {
		day := DailyDay{Day: openapi_types.Date{Time: row.Day}, Locked: row.Locked, Questions: make([]DailyQuestion, 0, len(row.QuestionIds))}
		for _, id := range row.QuestionIds {
			// A question that was deleted since is simply no longer shown.
			if question, ok := byID[id]; ok {
				day.Questions = append(day.Questions, question)
			}
		}
		days = append(days, day)
	}
	return days, nil
}

func (s *Server) writeDailyWeek(w http.ResponseWriter, r *http.Request) {
	today := game.DhakaDay(s.now())
	days, err := loadDailyDays(r.Context(), store.New(s.db), today, today.AddDate(0, 0, dailyPlanDays-1))
	if err != nil {
		s.internalError(w, r, "load daily plan", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, DailyWeek{Size: game.DailySize, RepeatAfterDays: game.DailyRepeatAfterDays, Days: days})
}

func (s *Server) AdminGetDailyPlan(w http.ResponseWriter, r *http.Request) {
	s.writeDailyWeek(w, r)
}

// planDayIsOpen reports whether a day can be planned: not in the past and not too far ahead.
func (s *Server) planDayIsOpen(day time.Time) bool {
	today := game.DhakaDay(s.now())
	return !day.Before(today) && !day.After(today.AddDate(0, 0, dailyPlanAheadDays))
}

func (s *Server) AdminSetDailyPlan(w http.ResponseWriter, r *http.Request, day PlanDay) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req DailyPlanInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	distinct := make(map[uuid.UUID]bool, len(req.QuestionIds))
	for _, id := range req.QuestionIds {
		distinct[id] = true
	}
	if len(req.QuestionIds) > game.DailySize || len(distinct) != len(req.QuestionIds) || !s.planDayIsOpen(day.Time) {
		httpx.WriteProblem(w, errInvalidDailyPlan.status, errInvalidDailyPlan.code, "")
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		locked, err := q.AdminDailyDayIsLocked(r.Context(), day.Time)
		if err != nil {
			return err
		}
		if locked {
			return errDailyLocked
		}
		fit, err := q.AdminCountDailyEligible(r.Context(), req.QuestionIds)
		if err != nil {
			return err
		}
		if int(fit) != len(req.QuestionIds) {
			return errInvalidDailyPlan
		}
		err = q.AdminSaveDailyPlan(r.Context(), store.AdminSaveDailyPlanParams{
			Day: day.Time, QuestionIds: req.QuestionIds, Now: s.now(), UpdatedBy: &current.member.ID,
		})
		if err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "daily.plan",
			summary:    fmt.Sprintf("Picked %d of %d questions for the daily challenge of %s", len(req.QuestionIds), game.DailySize, day.Format(time.DateOnly)),
			targetType: "daily_plan",
			targetID:   day.Format(time.DateOnly),
		})
	})
	if s.refused(w, r, "set daily plan", err) {
		return
	}

	days, err := loadDailyDays(r.Context(), store.New(s.db), day.Time, day.Time)
	if err != nil || len(days) != 1 {
		s.internalError(w, r, "read saved daily plan", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, days[0])
}

func (s *Server) AdminListDailyCandidates(w http.ResponseWriter, r *http.Request, day PlanDay, params AdminListDailyCandidatesParams) {
	search := ""
	if params.Search != nil {
		search = strings.TrimSpace(*params.Search)
	}
	if len([]rune(search)) > dailySearchMax || !s.planDayIsOpen(day.Time) {
		httpx.WriteProblem(w, errInvalidDailyPlan.status, errInvalidDailyPlan.code, "")
		return
	}

	q := store.New(s.db)
	days, err := loadDailyDays(r.Context(), q, day.Time, day.Time)
	if err != nil || len(days) != 1 {
		s.internalError(w, r, "load daily day", err)
		return
	}
	taken := make([]uuid.UUID, 0, len(days[0].Questions))
	for _, question := range days[0].Questions {
		taken = append(taken, question.Id)
	}
	rows, err := q.AdminListDailyCandidates(r.Context(), store.AdminListDailyCandidatesParams{
		Day: day.Time, Search: search, Taken: taken, RepeatAfterDays: game.DailyRepeatAfterDays, MaxRows: dailyCandidateRows,
	})
	if err != nil {
		s.internalError(w, r, "list daily candidates", err)
		return
	}
	list := DailyCandidates{Items: make([]DailyQuestion, 0, len(rows))}
	for _, row := range rows {
		list.Items = append(list.Items, dailyQuestion(row.ID, row.PromptBn, row.LevelNumber, row.TimesAnswered, row.TimesCorrect))
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

// fillDailyDay tops a day up to a full challenge. Questions from levels the day does not
// have yet go in first, so one day mixes the levels. It reports whether anything was added.
func (s *Server) fillDailyDay(ctx context.Context, q *store.Queries, by store.AdminMember, day DailyDay) (bool, error) {
	ids := make([]uuid.UUID, 0, game.DailySize)
	levels := map[int]bool{}
	for _, question := range day.Questions {
		ids = append(ids, question.Id)
		levels[question.Level] = true
	}
	pool, err := q.AdminListDailyCandidates(ctx, store.AdminListDailyCandidatesParams{
		Day: day.Day.Time, Taken: ids, RepeatAfterDays: game.DailyRepeatAfterDays, MaxRows: dailyAutoFillPool,
	})
	if err != nil {
		return false, err
	}

	before := len(ids)
	var sameLevel []uuid.UUID
	for _, candidate := range pool {
		if len(ids) == game.DailySize {
			break
		}
		if levels[int(candidate.LevelNumber)] {
			sameLevel = append(sameLevel, candidate.ID)
			continue
		}
		levels[int(candidate.LevelNumber)] = true
		ids = append(ids, candidate.ID)
	}
	for _, id := range sameLevel {
		if len(ids) == game.DailySize {
			break
		}
		ids = append(ids, id)
	}
	if len(ids) == before {
		return false, nil
	}
	return true, q.AdminSaveDailyPlan(ctx, store.AdminSaveDailyPlanParams{Day: day.Day.Time, QuestionIds: ids, Now: s.now(), UpdatedBy: &by.ID})
}

func (s *Server) AdminAutoFillDailyPlan(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	today := game.DhakaDay(s.now())
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		days, err := loadDailyDays(r.Context(), q, today, today.AddDate(0, 0, dailyPlanDays-1))
		if err != nil {
			return err
		}
		filled := 0
		// One day after the other, so a question picked for Monday is no longer offered to Tuesday.
		for _, day := range days {
			if day.Locked || len(day.Questions) >= game.DailySize {
				continue
			}
			added, err := s.fillDailyDay(r.Context(), q, current.member, day)
			if err != nil {
				return err
			}
			if added {
				filled++
			}
		}
		if filled == 0 {
			return nil
		}
		return s.record(r.Context(), q, current.member, change{
			action: "daily.auto_fill", summary: fmt.Sprintf("Auto-filled the daily challenge of %d days", filled), targetType: "daily_plan",
		})
	})
	if s.refused(w, r, "auto-fill daily plan", err) {
		return
	}
	s.writeDailyWeek(w, r)
}
