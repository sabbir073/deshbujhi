package game

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// MaxFriends keeps a friends list a list of people the player knows.
	MaxFriends = 200
	// searchMinLength is the shortest text a search for players accepts.
	searchMinLength = 2
	searchSize      = 20
	friendCodeLen   = 7
)

var (
	ErrCannotAddSelf   = errors.New("a player cannot add themselves")
	ErrFriendLimit     = errors.New("friends list is full")
	ErrNoFriendRequest = errors.New("no friend request from this player")
	ErrSearchTooShort  = errors.New("search text is too short")
)

// Relation says how the player who asks stands to another player.
type Relation string

const (
	RelationNone Relation = "none"
	// RelationRequested: the player asked and waits for the answer.
	RelationRequested Relation = "requested"
	// RelationIncoming: the other player asked and waits for the answer.
	RelationIncoming Relation = "incoming"
	RelationFriends  Relation = "friends"
	RelationSelf     Relation = "self"
	// RelationBlocked: the player has blocked the other.
	RelationBlocked Relation = "blocked"
)

// Friend is a player as the friends list and the search show them.
type Friend struct {
	UserID        uuid.UUID
	Username      string
	DisplayName   string
	Avatar        *string
	Frame         *string
	DistrictBn    *string
	DistrictEn    *string
	Level         int
	StreakCurrent int
	// WeekXP is the XP earned since Sunday, Dhaka time.
	WeekXP int
	// PlayedToday is what the green dot on a friend's picture means.
	PlayedToday bool
	Relation    Relation
}

type FriendList struct {
	// Code is the player's own friend code.
	Code     string
	Requests []Friend
	// Sent are the player's own requests the others have not answered.
	Sent    []Friend
	Friends []Friend
}

// Friends returns the player's friends and the requests that wait for an answer.
func (s *Service) Friends(ctx context.Context, userID uuid.UUID) (FriendList, error) {
	q := store.New(s.db)
	code, err := q.GetFriendCode(ctx, userID)
	if errors.Is(err, pgx.ErrNoRows) {
		return FriendList{}, ErrPlayerNotFound
	}
	if err != nil {
		return FriendList{}, fmt.Errorf("load friend code: %w", err)
	}
	today := dhakaDay(s.now())
	week := weekStart(today)

	requests, err := q.ListFriendRequests(ctx, store.ListFriendRequestsParams{UserID: userID, WeekStart: week})
	if err != nil {
		return FriendList{}, fmt.Errorf("list friend requests: %w", err)
	}
	sent, err := q.ListSentFriendRequests(ctx, store.ListSentFriendRequestsParams{UserID: userID, WeekStart: week})
	if err != nil {
		return FriendList{}, fmt.Errorf("list sent friend requests: %w", err)
	}
	friends, err := q.ListFriends(ctx, store.ListFriendsParams{UserID: userID, WeekStart: week})
	if err != nil {
		return FriendList{}, fmt.Errorf("list friends: %w", err)
	}

	list := FriendList{
		Code: code, Requests: make([]Friend, 0, len(requests)),
		Sent: make([]Friend, 0, len(sent)), Friends: make([]Friend, 0, len(friends)),
	}
	for _, r := range requests {
		list.Requests = append(list.Requests, Friend{
			UserID: r.UserID, Username: r.Username, DisplayName: r.DisplayName, Avatar: r.Avatar, Frame: r.Frame,
			DistrictBn: r.DistrictBn, DistrictEn: r.DistrictEn, Level: int(r.CurrentLevel),
			StreakCurrent: liveStreak(int(r.StreakCurrent), r.LastPlayedDate, today), WeekXP: int(r.WeekXp),
			PlayedToday: playedOn(r.LastPlayedDate, today), Relation: RelationIncoming,
		})
	}
	for _, r := range sent {
		list.Sent = append(list.Sent, Friend{
			UserID: r.UserID, Username: r.Username, DisplayName: r.DisplayName, Avatar: r.Avatar, Frame: r.Frame,
			DistrictBn: r.DistrictBn, DistrictEn: r.DistrictEn, Level: int(r.CurrentLevel),
			StreakCurrent: liveStreak(int(r.StreakCurrent), r.LastPlayedDate, today), WeekXP: int(r.WeekXp),
			PlayedToday: playedOn(r.LastPlayedDate, today), Relation: RelationRequested,
		})
	}
	for _, f := range friends {
		list.Friends = append(list.Friends, Friend{
			UserID: f.UserID, Username: f.Username, DisplayName: f.DisplayName, Avatar: f.Avatar, Frame: f.Frame,
			DistrictBn: f.DistrictBn, DistrictEn: f.DistrictEn, Level: int(f.CurrentLevel),
			StreakCurrent: liveStreak(int(f.StreakCurrent), f.LastPlayedDate, today), WeekXP: int(f.WeekXp),
			PlayedToday: playedOn(f.LastPlayedDate, today), Relation: RelationFriends,
		})
	}
	return list, nil
}

func playedOn(last *time.Time, today time.Time) bool {
	return last != nil && sameDay(*last, today)
}

func sameDay(a, b time.Time) bool {
	ay, am, ad := a.Date()
	by, bm, bd := b.Date()
	return ay == by && am == bm && ad == bd
}

// liveStreak is the streak a friend still holds today: one that was not kept
// up yesterday is over, whatever the stored number says.
func liveStreak(stored int, last *time.Time, today time.Time) int {
	if last == nil {
		return 0
	}
	if sameDay(*last, today) || sameDay(*last, today.AddDate(0, 0, -1)) {
		return stored
	}
	return 0
}

// AddFriend asks another player to be a friend. Exactly one of target and
// code names them. A code is handed over by its owner, so it makes the two
// friends at once; so does asking a player who has already asked.
func (s *Service) AddFriend(ctx context.Context, userID uuid.UUID, target *uuid.UUID, code string) (Relation, error) {
	relation := RelationNone
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		byCode := target == nil
		var other uuid.UUID
		if byCode {
			found, err := q.GetPlayerByFriendCode(ctx, NormalizeFriendCode(code))
			if errors.Is(err, pgx.ErrNoRows) {
				return ErrPlayerHidden
			}
			if err != nil {
				return fmt.Errorf("find player by code: %w", err)
			}
			other = found
		} else {
			other = *target
		}
		if other == userID {
			return ErrCannotAddSelf
		}
		if err := q.LockPlayerPair(ctx, store.LockPlayerPairParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("lock player pair: %w", err)
		}
		if _, err := playerCard(ctx, q, other); err != nil {
			return err
		}
		me, err := playerCard(ctx, q, userID)
		if err != nil {
			return err
		}
		blocks, err := q.GetBlocks(ctx, store.GetBlocksParams{UserID: userID, OtherID: other})
		if err != nil {
			return fmt.Errorf("load blocks: %w", err)
		}
		if blocks.ByMe || blocks.ByThem {
			return ErrPlayerHidden
		}

		now := s.now()
		pair := store.GetFriendshipParams{One: userID, Other: other}
		existing, err := q.GetFriendship(ctx, pair)
		if errors.Is(err, pgx.ErrNoRows) {
			var acceptedAt *time.Time
			relation = RelationRequested
			kind := noticeFriendRequest
			if byCode {
				if err := requireRoom(ctx, q, userID, other); err != nil {
					return err
				}
				acceptedAt = &now
				relation = RelationFriends
				kind = noticeFriendAccepted
			}
			_, err := q.InsertFriendship(ctx, store.InsertFriendshipParams{
				RequesterID: userID, AddresseeID: other, RequestedAt: now, AcceptedAt: acceptedAt,
			})
			if err != nil {
				return fmt.Errorf("save friend request: %w", err)
			}
			return notify(ctx, q, now, friendNotice(kind, userID, me.DisplayName, other))
		}
		if err != nil {
			return fmt.Errorf("load friendship: %w", err)
		}

		switch {
		case existing.AcceptedAt != nil:
			relation = RelationFriends
		case existing.RequesterID == userID && !byCode:
			relation = RelationRequested
		default:
			if err := requireRoom(ctx, q, userID, other); err != nil {
				return err
			}
			if _, err := q.AcceptFriendship(ctx, store.AcceptFriendshipParams{One: userID, Other: other, AcceptedAt: &now}); err != nil {
				return fmt.Errorf("accept friend request: %w", err)
			}
			relation = RelationFriends
			return notify(ctx, q, now, friendNotice(noticeFriendAccepted, userID, me.DisplayName, other))
		}
		return nil
	})
	return relation, err
}

// NormalizeFriendCode turns a code as a person types it ("db-aysh-7q2") into the stored form.
func NormalizeFriendCode(code string) string {
	code = strings.ToUpper(strings.TrimSpace(code))
	code = strings.TrimPrefix(code, "DB")
	code = strings.NewReplacer("-", "", " ", "").Replace(code)
	if len(code) != friendCodeLen {
		return ""
	}
	return code
}

// requireRoom fails when either player already has as many friends as the list holds.
func requireRoom(ctx context.Context, q *store.Queries, players ...uuid.UUID) error {
	for _, id := range players {
		count, err := q.CountFriends(ctx, id)
		if err != nil {
			return fmt.Errorf("count friends: %w", err)
		}
		if count >= MaxFriends {
			return ErrFriendLimit
		}
	}
	return nil
}

// AcceptFriend answers yes to the request another player sent.
func (s *Service) AcceptFriend(ctx context.Context, userID, other uuid.UUID) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if err := q.LockPlayerPair(ctx, store.LockPlayerPairParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("lock player pair: %w", err)
		}
		existing, err := q.GetFriendship(ctx, store.GetFriendshipParams{One: userID, Other: other})
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrNoFriendRequest
		}
		if err != nil {
			return fmt.Errorf("load friendship: %w", err)
		}
		if existing.AcceptedAt != nil {
			return nil
		}
		if existing.RequesterID == userID {
			return ErrNoFriendRequest
		}
		if err := requireRoom(ctx, q, userID, other); err != nil {
			return err
		}
		now := s.now()
		if _, err := q.AcceptFriendship(ctx, store.AcceptFriendshipParams{One: userID, Other: other, AcceptedAt: &now}); err != nil {
			return fmt.Errorf("accept friend request: %w", err)
		}
		me, err := playerCard(ctx, q, userID)
		if err != nil {
			return err
		}
		return notify(ctx, q, now, friendNotice(noticeFriendAccepted, userID, me.DisplayName, other))
	})
}

// RemoveFriend ends a friendship, turns a request down or takes one back.
// Nothing tells the other player, and a request taken back leaves their notifications.
func (s *Service) RemoveFriend(ctx context.Context, userID, other uuid.UUID) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if err := q.LockPlayerPair(ctx, store.LockPlayerPairParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("lock player pair: %w", err)
		}
		existing, err := q.GetFriendship(ctx, store.GetFriendshipParams{One: userID, Other: other})
		if errors.Is(err, pgx.ErrNoRows) {
			return nil
		}
		if err != nil {
			return fmt.Errorf("load friendship: %w", err)
		}
		if err := q.DeleteFriendship(ctx, store.DeleteFriendshipParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("remove friend: %w", err)
		}
		if existing.AcceptedAt == nil && existing.RequesterID == userID {
			return withdrawNotice(ctx, q, noticeFriendRequest, userID, userID.String(), other)
		}
		return nil
	})
}

// SearchPlayers finds players by the start of their username or a part of their name.
func (s *Service) SearchPlayers(ctx context.Context, userID uuid.UUID, text string) ([]Friend, error) {
	text = strings.TrimPrefix(strings.TrimSpace(text), "@")
	if len([]rune(text)) < searchMinLength {
		return nil, ErrSearchTooShort
	}
	q := store.New(s.db)
	username := strings.ToLower(text)
	rows, err := q.SearchPlayers(ctx, store.SearchPlayersParams{
		UserID:         userID,
		UsernamePrefix: escapeLike(username) + "%",
		NamePattern:    "%" + escapeLike(text) + "%",
		ExactUsername:  username,
		MaxCount:       searchSize,
	})
	if err != nil {
		return nil, fmt.Errorf("search players: %w", err)
	}
	found := make([]Friend, 0, len(rows))
	for _, r := range rows {
		relation, err := relationTo(ctx, q, userID, r.UserID)
		if err != nil {
			return nil, err
		}
		found = append(found, Friend{
			UserID: r.UserID, Username: r.Username, DisplayName: r.DisplayName, Avatar: r.Avatar, Frame: r.Frame,
			DistrictBn: r.DistrictBn, DistrictEn: r.DistrictEn, Level: int(r.CurrentLevel), Relation: relation,
		})
	}
	return found, nil
}

// escapeLike makes the text a person typed match itself in a LIKE pattern.
func escapeLike(text string) string {
	return strings.NewReplacer(`\`, `\\`, `%`, `\%`, `_`, `\_`).Replace(text)
}

// relationTo says how a player stands to another one they are allowed to see.
func relationTo(ctx context.Context, q *store.Queries, userID, other uuid.UUID) (Relation, error) {
	if userID == other {
		return RelationSelf, nil
	}
	existing, err := q.GetFriendship(ctx, store.GetFriendshipParams{One: userID, Other: other})
	switch {
	case errors.Is(err, pgx.ErrNoRows):
		return RelationNone, nil
	case err != nil:
		return "", fmt.Errorf("load friendship: %w", err)
	case existing.AcceptedAt != nil:
		return RelationFriends, nil
	case existing.RequesterID == userID:
		return RelationRequested, nil
	default:
		return RelationIncoming, nil
	}
}

// BlockPlayer hides the two players from each other. It ends their friendship and their open
// duel, and takes away what they told each other.
func (s *Service) BlockPlayer(ctx context.Context, userID, other uuid.UUID) error {
	if userID == other {
		return ErrCannotAddSelf
	}
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		if err := q.LockPlayerPair(ctx, store.LockPlayerPairParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("lock player pair: %w", err)
		}
		if _, err := playerCard(ctx, q, other); err != nil {
			return err
		}
		if err := q.InsertBlock(ctx, store.InsertBlockParams{UserID: userID, BlockedID: other}); err != nil {
			return fmt.Errorf("block player: %w", err)
		}
		if err := q.DeleteFriendship(ctx, store.DeleteFriendshipParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("end friendship: %w", err)
		}
		if err := q.EndOpenDuelOfPair(ctx, store.EndOpenDuelOfPairParams{One: userID, Other: other, At: s.now()}); err != nil {
			return fmt.Errorf("end duel: %w", err)
		}
		if err := q.DeleteNotificationsBetween(ctx, store.DeleteNotificationsBetweenParams{One: userID, Other: other}); err != nil {
			return fmt.Errorf("delete notifications: %w", err)
		}
		return nil
	})
}

func (s *Service) UnblockPlayer(ctx context.Context, userID, other uuid.UUID) error {
	if err := store.New(s.db).DeleteBlock(ctx, store.DeleteBlockParams{UserID: userID, BlockedID: other}); err != nil {
		return fmt.Errorf("unblock player: %w", err)
	}
	return nil
}

// PlayerReportReasons are the reasons a player can be reported for.
var PlayerReportReasons = []string{"name", "photo", "cheating", "harassment", "other"}

const maxReportNote = 500

// ReportPlayer sends a player to the reviewers. It does not block them.
func (s *Service) ReportPlayer(ctx context.Context, userID, other uuid.UUID, reason, note string) error {
	note = strings.TrimSpace(note)
	if userID == other || len([]rune(note)) > maxReportNote || !contains(PlayerReportReasons, reason) {
		return ErrInvalidReport
	}
	q := store.New(s.db)
	if _, err := playerCard(ctx, q, other); err != nil {
		return err
	}
	err := q.InsertPlayerReport(ctx, store.InsertPlayerReportParams{
		ReporterID: userID, ReportedID: other, Reason: store.PlayerReportReason(reason), Note: note,
	})
	if err != nil {
		return fmt.Errorf("save player report: %w", err)
	}
	return nil
}

func contains(list []string, value string) bool {
	for _, item := range list {
		if item == value {
			return true
		}
	}
	return false
}

// FriendsLeaderboard ranks the player among their friends by the XP of this week.
func (s *Service) FriendsLeaderboard(ctx context.Context, userID uuid.UUID) (Leaderboard, error) {
	q := store.New(s.db)
	week := weekStart(dhakaDay(s.now()))
	rows, err := q.ListFriendLeaders(ctx, store.ListFriendLeadersParams{UserID: userID, WeekStart: week})
	if err != nil {
		return Leaderboard{}, fmt.Errorf("list friend leaders: %w", err)
	}
	ends := weekEnd(week)
	board := Leaderboard{Entries: make([]Leader, 0, len(rows)), WeekEndsAt: &ends}
	for i, row := range rows {
		leader := Leader{
			Rank: i + 1, UserID: row.UserID, DisplayName: row.DisplayName, Avatar: row.Avatar,
			DistrictBn: row.DistrictBn, DistrictEn: row.DistrictEn, XP: int64(row.Xp),
		}
		if row.UserID == userID {
			mine := leader
			board.Me = &mine
			if i > 0 && rows[i-1].Xp > row.Xp {
				board.XPToNextRank = int(rows[i-1].Xp-row.Xp) + 1
			}
		}
		board.Entries = append(board.Entries, leader)
	}
	if board.Me == nil {
		return Leaderboard{}, ErrPlayerNotFound
	}
	return board, nil
}
