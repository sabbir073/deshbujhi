package adminapi

import (
	"fmt"
	"net/http"
	"time"

	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// The chart of the overview shows this many days, today included.
	overviewDays = 14
	// The funnel follows players who installed the app in this time.
	funnelSpan = 7 * 24 * time.Hour
	// Pass rates are counted over rounds of this time, so they follow the game as it is now.
	passRateSpan = 30 * 24 * time.Hour
	// The newest changes of the team shown on the overview.
	overviewActivity = 5

	day = 24 * time.Hour
)

func (s *Server) AdminGetCounts(w http.ResponseWriter, r *http.Request) {
	q := store.New(s.db)
	queue, err := q.CountReviewQueue(r.Context())
	if err != nil {
		s.internalError(w, r, "count review queue", err)
		return
	}
	reports, err := q.CountOpenReports(r.Context(), game.DhakaMidnight(s.now()))
	if err != nil {
		s.internalError(w, r, "count reports", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, Counts{ReviewQueue: int(queue), OpenReports: int(reports.Questions)})
}

func (s *Server) AdminGetOverview(w http.ResponseWriter, r *http.Request) {
	ctx := r.Context()
	q := store.New(s.db)
	now := s.now()
	today := game.DhakaDay(now)

	days, err := q.AdminDailyStats(ctx, store.AdminDailyStatsParams{
		FirstDay: today.Add(-(overviewDays - 1) * day),
		LastDay:  today,
	})
	if err != nil {
		s.internalError(w, r, "daily stats", err)
		return
	}
	if len(days) != overviewDays {
		s.internalError(w, r, "daily stats", fmt.Errorf("got %d days, want %d", len(days), overviewDays))
		return
	}
	reports, err := q.CountOpenReports(ctx, game.DhakaMidnight(now))
	if err != nil {
		s.internalError(w, r, "count reports", err)
		return
	}
	funnel, err := q.AdminNewPlayerFunnel(ctx, now.Add(-funnelSpan))
	if err != nil {
		s.internalError(w, r, "new player funnel", err)
		return
	}
	levels, err := q.AdminLevelHealth(ctx, now.Add(-passRateSpan))
	if err != nil {
		s.internalError(w, r, "level health", err)
		return
	}
	activity, err := q.ListAudit(ctx, store.ListAuditParams{RowLimit: overviewActivity})
	if err != nil {
		s.internalError(w, r, "recent activity", err)
		return
	}

	// The same weekday a week earlier is the fair comparison: weekends differ from weekdays.
	current, weekAgo := days[overviewDays-1], days[overviewDays-1-7]
	overview := Overview{
		Day:             openapi_types.Date{Time: today},
		DailyActive:     trend(current.Players, weekAgo.Players),
		RoundsToday:     trend(current.Rounds, weekAgo.Rounds),
		GoalMetPercent:  percent(current.Finishers, current.Players),
		OpenReports:     int(reports.Questions),
		NewReportsToday: int(reports.NewToday),
		PlayersPerDay:   make([]DayCount, 0, len(days)),
		Funnel: Funnel{
			Opened:        int(funnel.Opened),
			FinishedRound: int(funnel.FinishedRound),
			SignedIn:      int(funnel.SignedIn),
			PlayedDayTwo:  int(funnel.PlayedDayTwo),
		},
		Levels:   make([]OverviewLevel, 0, len(levels)),
		Activity: make([]AuditEntry, 0, len(activity)),
	}
	if weekAgo.Players > 0 {
		change := overview.GoalMetPercent - percent(weekAgo.Finishers, weekAgo.Players)
		overview.GoalMetChange = &change
	}
	for _, d := range days {
		overview.PlayersPerDay = append(overview.PlayersPerDay, DayCount{Day: openapi_types.Date{Time: d.Day}, Players: int(d.Players)})
	}
	next := nextLevelToOpen{}
	for _, level := range levels {
		overview.Levels = append(overview.Levels, toOverviewLevel(level, next.is(level.IsPublished)))
	}
	for _, entry := range activity {
		overview.Activity = append(overview.Activity, toAuditEntry(entry))
	}
	httpx.WriteJSON(w, http.StatusOK, overview)
}

func toOverviewLevel(level store.AdminLevelHealthRow, nextToOpen bool) OverviewLevel {
	missing := max(level.MinToPublish-level.Approved, 0)
	out := OverviewLevel{
		Number:  int(level.Number),
		TitleBn: level.TitleBn,
		Players: int(level.Players),
		Status:  levelStatus(level.IsPublished, nextToOpen, missing),
		Missing: int(missing),
	}
	if level.Rounds > 0 {
		rate := percent(level.Passed, level.Rounds)
		out.PassPercent = &rate
	}
	return out
}

// levelStatus tells a live level from the one that opens next and still lacks questions.
// Every other level is a draft: it comes later, or it only waits to be published.
func levelStatus(published, nextToOpen bool, missing int32) LevelStatus {
	switch {
	case published:
		return LevelStatusLive
	case nextToOpen && missing > 0:
		return LevelStatusNeedsQuestions
	default:
		return LevelStatusDraft
	}
}

// nextLevelToOpen finds, in a list of levels in order, the first one that is not live.
type nextLevelToOpen struct{ found bool }

// is reports whether the level it is shown is the next one to open.
func (n *nextLevelToOpen) is(published bool) bool {
	if published || n.found {
		return false
	}
	n.found = true
	return true
}

// trend is a number with its change against an earlier one, in percent.
func trend(value, earlier int32) Trend {
	out := Trend{Value: int(value)}
	if earlier > 0 {
		change := int((int64(value) - int64(earlier)) * 100 / int64(earlier))
		out.ChangePercent = &change
	}
	return out
}

func percent(part, whole int32) int {
	if whole <= 0 {
		return 0
	}
	return int(int64(part) * 100 / int64(whole))
}
