package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strconv"
	"time"

	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// How many flagged players the page lists.
	flagRows = 200
	// How many players a board of the panel shows.
	boardRows = 50
	// The export of the week reads the board in pages of this size.
	weekExportPage = 500
)

var (
	errNotFlagged    = refusal{http.StatusConflict, "player_not_flagged"}
	errAlreadyHidden = refusal{http.StatusConflict, "player_already_hidden"}
	errNotHidden     = refusal{http.StatusConflict, "player_not_hidden"}
	weekExportCSV    = []string{"rank", "name", "username", "district", "league", "level", "weekly_xp", "flagged", "hidden"}
)

// thisWeek gives the Sunday that opened the running week in Dhaka.
func (s *Server) thisWeek() time.Time {
	return game.WeekStart(game.DhakaDay(s.now()))
}

// weekNumber gives the number of a week in the year. The week of the game opens on a
// Sunday, a day before the week of the calendar, so its Monday decides.
func weekNumber(weekStart time.Time) int {
	_, week := weekStart.AddDate(0, 0, 1).ISOWeek()
	return week
}

func (s *Server) AdminGetFairPlay(w http.ResponseWriter, r *http.Request) {
	now := s.now()
	week := s.thisWeek()
	todayBegan := game.DhakaMidnight(now)
	weekBegan := todayBegan.AddDate(0, 0, -int(game.DhakaDay(now).Weekday()))

	q := store.New(s.db)
	counts, err := q.AdminFairPlayCounts(r.Context(), store.AdminFairPlayCountsParams{
		WeekStart: week, WeekBegan: weekBegan, TodayBegan: todayBegan,
	})
	if err != nil {
		s.internalError(w, r, "count fair play", err)
		return
	}
	rows, err := q.AdminListFlags(r.Context(), store.AdminListFlagsParams{WeekStart: week, MaxRows: flagRows})
	if err != nil {
		s.internalError(w, r, "list flags", err)
		return
	}

	page := FairPlay{
		WeekNumber:       weekNumber(week),
		WeekStart:        openapi_types.Date{Time: week},
		PlayersInLeagues: int(counts.InLeagues),
		Flagged:          int(counts.Flagged),
		FlaggedThisWeek:  int(counts.FlaggedThisWeek),
		FlaggedToday:     int(counts.FlaggedToday),
		Hidden:           int(counts.Hidden),
		Flags:            make([]FlaggedPlayer, 0, len(rows)),
	}
	for _, row := range rows {
		page.Flags = append(page.Flags, FlaggedPlayer{
			PlayerId:   row.ID,
			Name:       row.DisplayName,
			Username:   row.Username,
			Guest:      row.IsGuest,
			DistrictBn: row.DistrictBn,
			Level:      int(row.CurrentLevel),
			Signal:     row.Signal,
			FlaggedAt:  row.FlaggedAt,
			WeeklyXp:   int(row.WeeklyXp),
			Hidden:     row.Hidden,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, page)
}

func (s *Server) AdminClearFlag(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	done := s.changePlayer(w, r, current.member, playerId, "", supportAction{
		what: "clear flag",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			signal, err := q.AdminGetFlagSignal(ctx, player.ID)
			if isNoRows(err) {
				return change{}, errNotFlagged
			}
			if err != nil {
				return change{}, err
			}
			if err := q.AdminDeleteFlag(ctx, player.ID); err != nil {
				return change{}, err
			}
			// The checks count again from now, so the same rounds do not raise the flag again.
			if err := q.AdminSaveFlagClearance(ctx, store.AdminSaveFlagClearanceParams{UserID: player.ID, Now: s.now()}); err != nil {
				return change{}, err
			}
			// A player who was found fair belongs on the boards.
			_, err = q.AdminShowOnBoards(ctx, store.AdminShowOnBoardsParams{WeekStart: s.thisWeek(), UserID: player.ID})
			if err != nil {
				return change{}, err
			}
			return change{action: "fair_play.clear", summary: fmt.Sprintf("Cleared the flag of %s: %s", playerLabel(player), signal)}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

func (s *Server) AdminHideFromBoards(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "hide from boards",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			// Only what the checks noticed is a ground to hide a player.
			if _, err := q.AdminGetFlagSignal(ctx, player.ID); isNoRows(err) {
				return change{}, errNotFlagged
			} else if err != nil {
				return change{}, err
			}
			hidden, err := q.AdminHideFromBoards(ctx, store.AdminHideFromBoardsParams{
				WeekStart: s.thisWeek(), UserID: player.ID, Now: s.now(),
			})
			if err != nil {
				return change{}, err
			}
			if hidden == 0 {
				return change{}, errAlreadyHidden
			}
			return change{action: "fair_play.hide", summary: "Hid " + playerLabel(player) + " from the boards for the week"}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

func (s *Server) AdminShowOnBoards(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	done := s.changePlayer(w, r, current.member, playerId, "", supportAction{
		what: "show on boards",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			shown, err := q.AdminShowOnBoards(ctx, store.AdminShowOnBoardsParams{WeekStart: s.thisWeek(), UserID: player.ID})
			if err != nil {
				return change{}, err
			}
			if shown == 0 {
				return change{}, errNotHidden
			}
			return change{action: "fair_play.show", summary: "Put " + playerLabel(player) + " back on the boards"}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

func (s *Server) AdminGetPlayerBoard(w http.ResponseWriter, r *http.Request, params AdminGetPlayerBoardParams) {
	q := store.New(s.db)
	board := PlayerBoard{Rows: []BoardRow{}}

	if params.Board != nil && *params.Board == BoardAllTime {
		rows, err := q.AdminAllTimeBoard(r.Context(), store.AdminAllTimeBoardParams{WeekStart: s.thisWeek(), MaxRows: boardRows})
		if err != nil {
			s.internalError(w, r, "all-time board", err)
			return
		}
		for i, row := range rows {
			// Both boards give the same columns, so one row type serves them.
			board.Rows = append(board.Rows, toBoardRow(i+1, store.AdminWeeklyBoardRow(row)))
		}
		httpx.WriteJSON(w, http.StatusOK, board)
		return
	}

	rows, err := q.AdminWeeklyBoard(r.Context(), store.AdminWeeklyBoardParams{WeekStart: s.thisWeek(), MaxRows: boardRows})
	if err != nil {
		s.internalError(w, r, "weekly board", err)
		return
	}
	for i, row := range rows {
		board.Rows = append(board.Rows, toBoardRow(i+1, row))
	}
	httpx.WriteJSON(w, http.StatusOK, board)
}

func toBoardRow(rank int, row store.AdminWeeklyBoardRow) BoardRow {
	return BoardRow{
		Rank:       rank,
		PlayerId:   row.ID,
		Name:       row.DisplayName,
		Username:   row.Username,
		Guest:      row.IsGuest,
		DistrictBn: row.DistrictBn,
		Level:      int(row.CurrentLevel),
		Stars:      int(row.StarsTotal),
		LeagueTier: int(row.LeagueTier),
		Score:      int(row.Score),
		Flagged:    row.Flagged,
		Hidden:     row.Hidden,
	}
}

func (s *Server) AdminGetDistrictBoard(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).AdminDistrictBoard(r.Context(), s.thisWeek())
	if err != nil {
		s.internalError(w, r, "district board", err)
		return
	}
	board := DistrictBoard{Rows: make([]DistrictRow, 0, len(rows))}
	for i, row := range rows {
		board.Rows = append(board.Rows, DistrictRow{
			Rank:       i + 1,
			DistrictId: int(row.ID),
			NameBn:     row.NameBn,
			Players:    int(row.Players),
			WeeklyXp:   int(row.WeeklyXp),
			XpTotal:    row.XpTotal,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, board)
}

func (s *Server) AdminExportWeek(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	week := s.thisWeek()
	q := store.New(s.db)
	err := s.record(r.Context(), q, current.member, change{
		action:  "fair_play.export_week",
		summary: fmt.Sprintf("Exported the board of week %d", weekNumber(week)),
	})
	if err != nil {
		s.internalError(w, r, "record week export", err)
		return
	}

	out := startCSV(w, fmt.Sprintf("deshbujhi-week-%s.csv", week.Format(time.DateOnly)))
	_ = out.Write(weekExportCSV)
	params := store.AdminWeeklyBoardParams{WeekStart: week, MaxRows: weekExportPage}
	for {
		rows, err := q.AdminWeeklyBoard(r.Context(), params)
		if err != nil {
			// The header is already sent, so the file just ends early.
			s.logger.Error("export week", "err", err)
			break
		}
		for i, row := range rows {
			_ = out.Write([]string{
				strconv.Itoa(int(params.Skip) + i + 1),
				plainCell(row.DisplayName),
				row.Username,
				row.DistrictBn,
				strconv.Itoa(int(row.LeagueTier)),
				strconv.Itoa(int(row.CurrentLevel)),
				strconv.Itoa(int(row.Score)),
				strconv.FormatBool(row.Flagged),
				strconv.FormatBool(row.Hidden),
			})
		}
		if len(rows) < weekExportPage {
			break
		}
		params.Skip += weekExportPage
	}
	out.Flush()
}
