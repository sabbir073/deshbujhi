package game

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"slices"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// configMap is the app_config row with the goals of the map of light.
	configMap = "map"
	// smallDistrict is the number of players under which a district shows no exact numbers:
	// one player moving would show their own score.
	smallDistrict = 5
)

// lightGoals says how much light a district needs. The first light asks for a number of right
// answers per million people, and every next one is step times harder.
type lightGoals struct {
	PerMillion int `json:"per_million"`
	Least      int `json:"least"`
	Step       int `json:"step"`
}

var defaultLightGoals = lightGoals{PerMillion: 5000, Least: 5000, Step: 4}

// first is the total that completes the first light of a district with this many people.
func (g lightGoals) first(population int32) int64 {
	return max(int64(g.Least), int64(g.PerMillion)*int64(population)/1_000_000)
}

// LightState is how bright a district is.
type LightState struct {
	// Lights is how many lights are complete.
	Lights int
	// Progress is the part of the next light that is there, from 0 to 1.
	Progress float64
	// Goal is the total that completes the next light.
	Goal int64
	// Total and Players are nil in a district with only a few players.
	Total   *int64
	Players *int
}

func (g lightGoals) state(population int32, total int64, players int) LightState {
	from, goal := int64(0), g.first(population)
	lights := 0
	for total >= goal {
		from, goal = goal, goal*int64(g.Step)
		lights++
	}
	state := LightState{Lights: lights, Goal: goal, Progress: float64(total-from) / float64(goal-from)}
	if players >= smallDistrict {
		state.Total, state.Players = &total, &players
	} else {
		// Whole percents say how far it is without giving the total away.
		state.Progress = float64(int(state.Progress*100)) / 100
	}
	return state
}

// DistrictLight is one district on the map.
type DistrictLight struct {
	DistrictID int16
	LightState
	// Reached is the most lights the district ever had, and ReachedAt when it got the last of them.
	Reached   int
	ReachedAt *time.Time
	// LitToday is true once a player of the district gave light today. It stays until midnight.
	LitToday bool

	population int32
	total      int64
	players    int
}

// MapDay is a national day the map takes part in.
type MapDay struct {
	TitleBn string
	TitleEn string
}

// LightMap is the map of Bangladesh as one player sees it.
type LightMap struct {
	// DistrictID is the player's own district, or nil before they chose one.
	DistrictID *int16
	// MyTotal is all the light the player ever gave.
	MyTotal   int
	Districts []DistrictLight
	// Day is nil on an ordinary day.
	Day *MapDay
}

// LightMove is what a change of district would do to both districts.
type LightMove struct {
	MyTotal int
	// The three From fields are nil for a player without a district.
	FromID              *int16
	FromBefore, FromNow *LightState
	ToBefore, ToNow     LightState
}

// LightGain is the light a finished round or daily challenge gave.
type LightGain struct {
	Added int
	Total int
	// FirstToday is true for the first light of the player's day.
	FirstToday bool
	// DistrictID is nil when the player has no district yet. The light waits for one.
	DistrictID *int16
}

// Map returns the light of all districts.
func (s *Service) Map(ctx context.Context, userID uuid.UUID) (LightMap, error) {
	q := store.New(s.db)
	me, err := playerLight(ctx, q, userID)
	if err != nil {
		return LightMap{}, err
	}
	now := s.now()
	districts, _, err := loadDistrictLight(ctx, q, now)
	if err != nil {
		return LightMap{}, err
	}
	for i := range districts {
		d := &districts[i]
		if d.Lights <= d.Reached {
			continue
		}
		err := q.SaveReachedLights(ctx, store.SaveReachedLightsParams{DistrictID: d.DistrictID, Lights: int32(d.Lights), ReachedAt: now})
		if err != nil {
			return LightMap{}, fmt.Errorf("save reached lights: %w", err)
		}
		d.Reached, d.ReachedAt = d.Lights, &now
	}
	out := LightMap{DistrictID: me.DistrictID, MyTotal: int(me.LightTotal), Districts: districts}
	day, err := q.GetMapDay(ctx, dhakaDay(now))
	switch {
	case errors.Is(err, pgx.ErrNoRows):
	case err != nil:
		return LightMap{}, fmt.Errorf("load map day: %w", err)
	default:
		out.Day = &MapDay{TitleBn: day.TitleBn, TitleEn: day.TitleEn}
	}
	return out, nil
}

// PreviewMove shows what happens when the player's light moves to another district.
func (s *Service) PreviewMove(ctx context.Context, userID uuid.UUID, to int) (LightMove, error) {
	q := store.New(s.db)
	me, err := playerLight(ctx, q, userID)
	if err != nil {
		return LightMove{}, err
	}
	districts, goals, err := loadDistrictLight(ctx, q, s.now())
	if err != nil {
		return LightMove{}, err
	}
	find := func(id int) *DistrictLight {
		i := slices.IndexFunc(districts, func(d DistrictLight) bool { return int(d.DistrictID) == id })
		if i < 0 {
			return nil
		}
		return &districts[i]
	}
	target := find(to)
	if target == nil {
		return LightMove{}, ErrDistrictNotFound
	}
	mine, players := int64(me.LightTotal), 0
	if mine > 0 {
		players = 1
	}
	move := LightMove{MyTotal: int(mine), ToBefore: target.LightState, ToNow: target.LightState}
	if me.DistrictID != nil && int(*me.DistrictID) == to {
		move.FromID = me.DistrictID
		return move, nil
	}
	move.ToNow = goals.state(target.population, target.total+mine, target.players+players)
	if me.DistrictID != nil {
		if old := find(int(*me.DistrictID)); old != nil {
			after := goals.state(old.population, old.total-mine, old.players-players)
			move.FromID, move.FromBefore, move.FromNow = me.DistrictID, &old.LightState, &after
		}
	}
	return move, nil
}

func playerLight(ctx context.Context, q *store.Queries, userID uuid.UUID) (store.GetPlayerLightRow, error) {
	me, err := q.GetPlayerLight(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return me, ErrPlayerNotFound
	}
	if err != nil {
		return me, fmt.Errorf("load player light: %w", err)
	}
	return me, nil
}

func loadDistrictLight(ctx context.Context, q *store.Queries, now time.Time) ([]DistrictLight, lightGoals, error) {
	goals, err := loadLightGoals(ctx, q)
	if err != nil {
		return nil, goals, err
	}
	rows, err := q.ListDistrictLight(ctx, dhakaDay(now))
	if err != nil {
		return nil, goals, fmt.Errorf("list district light: %w", err)
	}
	out := make([]DistrictLight, 0, len(rows))
	for _, row := range rows {
		out = append(out, DistrictLight{
			DistrictID: row.ID,
			LightState: goals.state(row.Population, row.Total, int(row.Players)),
			Reached:    int(row.Reached),
			ReachedAt:  row.ReachedAt,
			LitToday:   row.LitToday,
			population: row.Population,
			total:      row.Total,
			players:    int(row.Players),
		})
	}
	return out, goals, nil
}

// loadLightGoals reads the goals the team set. A missing or broken row never breaks the map.
func loadLightGoals(ctx context.Context, q *store.Queries) (lightGoals, error) {
	raw, err := q.GetAppConfig(ctx, configMap)
	if errors.Is(err, pgx.ErrNoRows) {
		return defaultLightGoals, nil
	}
	if err != nil {
		return defaultLightGoals, fmt.Errorf("load map settings: %w", err)
	}
	var goals lightGoals
	if json.Unmarshal(raw, &goals) != nil || goals.PerMillion < 1 || goals.Least < 1 || goals.Step < 2 {
		return defaultLightGoals, nil
	}
	return goals, nil
}

// addLight counts right answers for the map, each question once a day. It returns nil when
// they brought nothing new. The caller holds the profile lock.
func addLight(ctx context.Context, q *store.Queries, userID uuid.UUID, day time.Time, correct []uuid.UUID) (*LightGain, error) {
	last, err := q.GetLightDay(ctx, userID)
	if err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return nil, fmt.Errorf("load light day: %w", err)
	}
	first := !last.Day.Equal(day)
	counted := last.QuestionIds
	if first {
		counted = []uuid.UUID{}
	}
	before := len(counted)
	for _, id := range correct {
		if !slices.Contains(counted, id) {
			counted = append(counted, id)
		}
	}
	added := len(counted) - before
	if added == 0 {
		return nil, nil
	}
	if err := q.SaveLightDay(ctx, store.SaveLightDayParams{UserID: userID, Day: day, QuestionIds: counted}); err != nil {
		return nil, fmt.Errorf("save light day: %w", err)
	}
	row, err := q.AddLight(ctx, store.AddLightParams{UserID: userID, Added: int32(added)})
	if err != nil {
		return nil, fmt.Errorf("add light: %w", err)
	}
	if row.DistrictID != nil {
		if err := q.MarkDistrictLit(ctx, store.MarkDistrictLitParams{Day: day, DistrictID: *row.DistrictID}); err != nil {
			return nil, fmt.Errorf("mark district lit: %w", err)
		}
	}
	return &LightGain{Added: added, Total: int(row.LightTotal), FirstToday: first, DistrictID: row.DistrictID}, nil
}
