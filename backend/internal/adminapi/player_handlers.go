package adminapi

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"strconv"
	"strings"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	playerPageDefault = 25
	playerPageMax     = 100
	// The export reads the players in pages of this size.
	playerExportPage = 500
	// How many finished rounds the page of a player shows.
	playerRecentRounds = 10
	// How long a player whose photo was removed cannot upload another.
	// How many reported players the queue lists.
	reportedPlayerRows = 200
	photoBlock         = 30 * 24 * time.Hour
)

var (
	errPlayerGone          = refusal{http.StatusNotFound, "player_not_found"}
	errAlreadySuspended    = refusal{http.StatusConflict, "player_already_suspended"}
	errNotSuspended        = refusal{http.StatusConflict, "player_not_suspended"}
	errNoPlayerReports     = refusal{http.StatusConflict, "player_not_reported"}
	errNoPhoto             = refusal{http.StatusConflict, "player_has_no_photo"}
	errShieldsFull         = refusal{http.StatusConflict, "shields_full"}
	likeWildcards          = strings.NewReplacer(`\`, `\\`, `%`, `\%`, `_`, `\_`)
	playerExportCSVColumns = []string{"name", "username", "district", "level", "streak", "weekly_xp", "account", "last_active", "status"}
)

// playerQuery is what the list and the export of the players ask for.
type playerQuery struct {
	search *PlayerSearch
	filter *PlayerFilterParam
	sort   *PlayerSortParam
}

// playerListParams turns the query of a request into the filter of the database query.
// An unknown filter or sort falls back to everyone, by last activity.
func (s *Server) playerListParams(query playerQuery) store.AdminListPlayersParams {
	params := store.AdminListPlayersParams{
		WeekStart: game.WeekStart(game.DhakaDay(s.now())),
		Filter:    string(PlayerFilterEveryone),
		Sort:      string(PlayerSortLastActive),
		MaxRows:   playerPageDefault,
	}
	if query.search != nil {
		if search := strings.TrimSpace(*query.search); search != "" {
			// The search is plain text: % and _ stand for themselves.
			params.SearchPattern = ptr("%" + likeWildcards.Replace(search) + "%")
		}
	}
	if query.filter != nil && query.filter.Valid() {
		params.Filter = string(*query.filter)
	}
	if query.sort != nil && query.sort.Valid() {
		params.Sort = string(*query.sort)
	}
	return params
}

func (s *Server) AdminListPlayers(w http.ResponseWriter, r *http.Request, params AdminListPlayersParams) {
	filter := s.playerListParams(playerQuery{params.Search, params.Filter, params.Sort})
	if params.Limit != nil {
		filter.MaxRows = int32(min(max(*params.Limit, 1), playerPageMax))
	}
	if params.Offset != nil {
		filter.Skip = int32(max(*params.Offset, 0))
	}

	q := store.New(s.db)
	counts, err := q.AdminCountPlayers(r.Context())
	if err != nil {
		s.internalError(w, r, "count players", err)
		return
	}
	rows, err := q.AdminListPlayers(r.Context(), filter)
	if err != nil {
		s.internalError(w, r, "list players", err)
		return
	}

	list := PlayerList{Players: int(counts.Players), WithGoogle: int(counts.WithGoogle), Items: make([]PlayerRow, 0, len(rows))}
	for _, row := range rows {
		list.Total = int(row.Matching)
		list.Items = append(list.Items, toPlayerRow(row))
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func toPlayerRow(row store.AdminListPlayersRow) PlayerRow {
	return PlayerRow{
		Id:           row.ID,
		Name:         row.DisplayName,
		Username:     row.Username,
		DistrictBn:   row.DistrictBn,
		Level:        int(row.CurrentLevel),
		Streak:       int(row.StreakCurrent),
		WeeklyXp:     int(row.WeeklyXp),
		Account:      accountOf(row.IsGuest),
		LastActiveAt: row.LastActiveAt,
		Suspended:    row.Suspended,
		Flagged:      row.Flagged,
		Teacher:      row.Teacher,
	}
}

func accountOf(isGuest bool) PlayerAccount {
	if isGuest {
		return PlayerAccountGuest
	}
	return PlayerAccountGoogle
}

func (s *Server) AdminExportPlayers(w http.ResponseWriter, r *http.Request, params AdminExportPlayersParams) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	filter := s.playerListParams(playerQuery{params.Search, params.Filter, params.Sort})
	filter.MaxRows = playerExportPage

	q := store.New(s.db)
	err := s.record(r.Context(), q, current.member, change{
		action:  "player.export_list",
		summary: fmt.Sprintf("Exported the list of players (%s)", filter.Filter),
	})
	if err != nil {
		s.internalError(w, r, "record player export", err)
		return
	}

	out := startCSV(w, "deshbujhi-players.csv")
	_ = out.Write(playerExportCSVColumns)
	for {
		rows, err := q.AdminListPlayers(r.Context(), filter)
		if err != nil {
			// The header is already sent, so the file just ends early.
			s.logger.Error("export players", "err", err)
			break
		}
		for _, row := range rows {
			_ = out.Write([]string{
				plainCell(row.DisplayName),
				row.Username,
				row.DistrictBn,
				strconv.Itoa(int(row.CurrentLevel)),
				strconv.Itoa(int(row.StreakCurrent)),
				strconv.Itoa(int(row.WeeklyXp)),
				string(accountOf(row.IsGuest)),
				row.LastActiveAt.UTC().Format(time.RFC3339),
				playerStatusWord(row),
			})
		}
		if len(rows) < playerExportPage {
			break
		}
		filter.Skip += playerExportPage
	}
	out.Flush()
}

// plainCell keeps a spreadsheet from reading a text a player typed as a formula.
func plainCell(text string) string {
	if strings.ContainsAny(text[:min(len(text), 1)], "=+-@	") {
		return "'" + text
	}
	return text
}

// playerStatusWord names the state of a player in the exported file.
func playerStatusWord(row store.AdminListPlayersRow) string {
	switch {
	case row.Suspended:
		return "suspended"
	case row.Flagged:
		return "flagged"
	case row.Teacher:
		return "teacher"
	default:
		return "active"
	}
}

func (s *Server) AdminGetPlayer(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	s.writePlayer(w, r, playerId)
}

// writePlayer answers with a player as they stand now. Only a member who helps players
// sees the e-mail address.
func (s *Server) writePlayer(w http.ResponseWriter, r *http.Request, id uuid.UUID) {
	ctx := r.Context()
	q := store.New(s.db)
	row, err := q.AdminGetPlayer(ctx, store.AdminGetPlayerParams{ID: id, WeekStart: game.WeekStart(game.DhakaDay(s.now()))})
	if isNoRows(err) {
		s.refused(w, r, "get player", errPlayerGone)
		return
	}
	if err != nil {
		s.internalError(w, r, "get player", err)
		return
	}
	rounds, err := q.AdminListPlayerRounds(ctx, store.AdminListPlayerRoundsParams{UserID: id, MaxRows: playerRecentRounds})
	if err != nil {
		s.internalError(w, r, "list player rounds", err)
		return
	}

	player := Player{
		Id:              row.ID,
		Name:            row.DisplayName,
		Username:        row.Username,
		Avatar:          row.Avatar,
		JoinedAt:        row.CreatedAt,
		Account:         accountOf(row.IsGuest),
		Suspended:       row.Suspended,
		FlagSignal:      row.FlagSignal,
		Teacher:         row.Teacher,
		LastActiveAt:    row.LastActiveAt,
		Level:           int(row.CurrentLevel),
		Stars:           int(row.StarsTotal),
		Streak:          int(row.StreakCurrent),
		StreakBest:      int(row.StreakBest),
		Shields:         int(row.Shields),
		WeeklyXp:        int(row.WeeklyXp),
		LeagueTier:      int(row.LeagueTier),
		Coins:           int(row.Coins),
		Badges:          int(row.Badges),
		DistrictBn:      row.DistrictBn,
		AreaType:        row.AreaType,
		Language:        row.Language,
		ClassName:       row.ClassName,
		ReportsSent:     int(row.ReportsSent),
		ReportsAccepted: int(row.ReportsAccepted),
		RecentRounds:    make([]PlayerRound, 0, len(rounds)),
	}
	if may(r, PlayerSupport) {
		player.Email = row.Email
	}
	for _, round := range rounds {
		player.RecentRounds = append(player.RecentRounds, PlayerRound{
			Kind:        PlayerRoundKind(round.Kind),
			LevelNumber: int(round.LevelNumber),
			RoundNumber: int(round.RoundNumber),
			Correct:     int(round.Correct),
			Total:       int(round.Total),
			Stars:       int(round.Stars),
			Seconds:     int(round.FinishedAt.Sub(round.StartedAt).Seconds()),
			FinishedAt:  round.FinishedAt,
		})
	}

	device, err := q.AdminGetPlayerDevice(ctx, id)
	switch {
	case err == nil:
		player.Device = &PlayerDevice{OsVersion: device.OsVersion, Model: device.Model, AppVersion: int(device.AppVersion)}
	case !isNoRows(err):
		s.internalError(w, r, "get player device", err)
		return
	}
	httpx.WriteJSON(w, http.StatusOK, player)
}

// supportAction is one change a member makes to a player on their behalf.
type supportAction struct {
	// what names the action in the server log.
	what string
	// run makes the change and gives the line for the audit log.
	run func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error)
}

// supportPlayer runs a support action on a player. Every such action needs the player
// support permission and a reason, and is written to the audit log with the change itself.
// It reports whether the action went through; if not, the refusal is already written.
func (s *Server) supportPlayer(w http.ResponseWriter, r *http.Request, id uuid.UUID, action supportAction) bool {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return false
	}
	var req ReasonRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return false
	}
	reason, ok := cleanReason(w, req.Reason)
	if !ok {
		return false
	}

	return s.changePlayer(w, r, current.member, id, reason, action)
}

// changePlayer runs an action on a player and writes it to the audit log, both or neither.
// It reports whether the action went through; if not, the refusal is already written.
func (s *Server) changePlayer(w http.ResponseWriter, r *http.Request, by store.AdminMember, id uuid.UUID, reason string, action supportAction) bool {
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		player, err := q.AdminLockPlayer(r.Context(), id)
		if isNoRows(err) {
			return errPlayerGone
		}
		if err != nil {
			return err
		}
		done, err := action.run(r.Context(), q, player)
		if err != nil {
			return err
		}
		done.reason = reason
		done.targetType = "user"
		done.targetID = player.ID.String()
		return s.record(r.Context(), q, by, done)
	})
	return !s.refused(w, r, action.what, err)
}

// playerLabel names a player in the audit log: "Ayesha Siddika (@ayesha_ctg)".
func playerLabel(player store.AdminLockPlayerRow) string {
	return fmt.Sprintf("%s (@%s)", player.DisplayName, player.Username)
}

func (s *Server) AdminSuspendPlayer(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "suspend player",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			if player.Status == store.UserStatusBanned {
				return change{}, errAlreadySuspended
			}
			err := q.AdminSetPlayerStatus(ctx, store.AdminSetPlayerStatusParams{ID: player.ID, Status: store.UserStatusBanned})
			if err != nil {
				return change{}, err
			}
			// Without their tokens the app of the player is signed out at its next request for a new one.
			if err := q.RevokeUserTokens(ctx, player.ID); err != nil {
				return change{}, err
			}
			return change{action: "player.suspend", summary: "Suspended " + playerLabel(player)}, nil
		},
	})
	if done {
		s.writePlayer(w, r, playerId)
	}
}

func (s *Server) AdminLiftPlayerSuspension(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "lift player suspension",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			if player.Status != store.UserStatusBanned {
				return change{}, errNotSuspended
			}
			err := q.AdminSetPlayerStatus(ctx, store.AdminSetPlayerStatusParams{ID: player.ID, Status: store.UserStatusActive})
			if err != nil {
				return change{}, err
			}
			return change{action: "player.unsuspend", summary: "Lifted the suspension of " + playerLabel(player)}, nil
		},
	})
	if done {
		s.writePlayer(w, r, playerId)
	}
}

func (s *Server) AdminListReportedPlayers(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).AdminListReportedPlayers(r.Context(), reportedPlayerRows)
	if err != nil {
		s.internalError(w, r, "list reported players", err)
		return
	}
	out := make([]ReportedPlayer, 0, len(rows))
	for _, row := range rows {
		out = append(out, ReportedPlayer{
			PlayerId:       row.UserID,
			Name:           row.DisplayName,
			Username:       row.Username,
			Avatar:         row.Avatar,
			Suspended:      row.Suspended,
			Reports:        int(row.Reports),
			Reasons:        row.Reasons,
			Note:           row.Note,
			LastReportedAt: row.LastReportedAt,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, out)
}

func (s *Server) AdminSettlePlayerReports(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "settle player reports",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			settled, err := q.AdminSettlePlayerReports(ctx, store.AdminSettlePlayerReportsParams{PlayerID: player.ID, Now: s.now()})
			if err != nil {
				return change{}, err
			}
			if settled == 0 {
				return change{}, errNoPlayerReports
			}
			return change{action: "player.settle_reports", summary: fmt.Sprintf("Closed %d reports about %s", settled, playerLabel(player))}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

func (s *Server) AdminRemovePlayerPhoto(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "remove player photo",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			removed, err := q.RemovePlayerPhoto(ctx, store.RemovePlayerPhotoParams{UserID: player.ID, BlockedUntil: ptr(s.now().Add(photoBlock))})
			if err != nil {
				return change{}, err
			}
			if removed == 0 {
				return change{}, errNoPhoto
			}
			if err := q.DeleteUnusedPhotos(ctx, store.DeleteUnusedPhotosParams{UserID: player.ID}); err != nil {
				return change{}, err
			}
			return change{action: "player.remove_photo", summary: "Removed the photo of " + playerLabel(player)}, nil
		},
	})
	if done {
		s.writePlayer(w, r, playerId)
	}
}

func (s *Server) AdminGivePlayerShield(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "give player shield",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			if int(player.Shields) >= game.MaxShields {
				return change{}, errShieldsFull
			}
			if err := q.AdminGivePlayerShield(ctx, store.AdminGivePlayerShieldParams{UserID: player.ID, Now: s.now()}); err != nil {
				return change{}, err
			}
			return change{action: "player.give_shield", summary: "Gave a streak shield to " + playerLabel(player)}, nil
		},
	})
	if done {
		s.writePlayer(w, r, playerId)
	}
}

func (s *Server) AdminResetPlayerProgress(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "reset player progress",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			if err := s.resetProgress(ctx, q, player.ID); err != nil {
				return change{}, err
			}
			return change{action: "player.reset_progress", summary: "Reset the progress of " + playerLabel(player)}, nil
		},
	})
	if done {
		s.writePlayer(w, r, playerId)
	}
}

// resetProgress puts a player back at the start of level 1. What they bought and who they
// know stays: coins, shop items, friends and the class.
func (s *Server) resetProgress(ctx context.Context, q *store.Queries, userID uuid.UUID) error {
	now := s.now()
	steps := []func() error{
		func() error { return q.AdminDeletePlayerSets(ctx, userID) },
		func() error { return q.AdminDeletePlayerLevelProgress(ctx, userID) },
		func() error { return q.AdminDeletePlayerRoundBests(ctx, userID) },
		func() error { return q.AdminDeletePlayerSeenQuestions(ctx, userID) },
		func() error { return q.AdminDeletePlayerMistakes(ctx, userID) },
		func() error { return q.AdminDeletePlayerOffices(ctx, userID) },
		func() error { return q.AdminDeletePlayerBadges(ctx, userID) },
		func() error {
			return q.AdminDeletePlayerWeeklyXp(ctx, store.AdminDeletePlayerWeeklyXpParams{
				UserID: userID, WeekStart: game.WeekStart(game.DhakaDay(now)),
			})
		},
		func() error {
			return q.AdminResetPlayerProfile(ctx, store.AdminResetPlayerProfileParams{UserID: userID, Now: now})
		},
	}
	for _, step := range steps {
		if err := step(); err != nil {
			return err
		}
	}
	return nil
}

func (s *Server) AdminDeletePlayer(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "delete player",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			deleted := change{action: "player.delete", summary: "Deleted the account of " + playerLabel(player)}
			// A guest has nothing to come back to, so the account goes at once.
			if player.IsGuest {
				return deleted, q.DeleteUser(ctx, player.ID)
			}
			// Like a deletion in the app: the account is closed now and removed after the week of grace.
			if err := q.AdminSetPlayerDeleted(ctx, store.AdminSetPlayerDeletedParams{ID: player.ID, DeletedAt: ptr(s.now())}); err != nil {
				return change{}, err
			}
			return deleted, q.RevokeUserTokens(ctx, player.ID)
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

// playerData is the file a player gets when they ask what the game holds about them.
type playerData struct {
	ExportedAt time.Time       `json:"exported_at"`
	PlayerID   uuid.UUID       `json:"player_id"`
	Account    PlayerAccount   `json:"account"`
	Profile    json.RawMessage `json:"profile"`
	Records    json.RawMessage `json:"records"`
}

func (s *Server) AdminExportPlayerData(w http.ResponseWriter, r *http.Request, playerId PlayerId) {
	var data playerData
	done := s.supportPlayer(w, r, playerId, supportAction{
		what: "export player data",
		run: func(ctx context.Context, q *store.Queries, player store.AdminLockPlayerRow) (change, error) {
			profile, err := q.AdminExportPlayerProfile(ctx, player.ID)
			if err != nil {
				return change{}, err
			}
			records, err := q.AdminExportPlayerRows(ctx, player.ID)
			if err != nil {
				return change{}, err
			}
			data = playerData{
				ExportedAt: s.now().UTC(), PlayerID: player.ID, Account: accountOf(player.IsGuest), Profile: profile, Records: records,
			}
			return change{action: "player.export_data", summary: "Exported the data of " + playerLabel(player)}, nil
		},
	})
	if !done {
		return
	}
	w.Header().Set("Content-Disposition", fmt.Sprintf("attachment; filename=%q", "deshbujhi-player-"+playerId.String()+".json"))
	httpx.WriteJSON(w, http.StatusOK, data)
}
