package httpapi

import (
	"context"
	"crypto/rand"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"strconv"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/sharecard"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	shareCodeLength  = 10
	shareCodeLetters = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"

	// The scene of the National Martyrs' Memorial stands for every special day.
	eventScene = 5
)

// shareContent is what a shared page says, in the language of the player who shared it.
type shareContent struct {
	Scene int    `json:"scene"`
	Title string `json:"title"`
	Big   string `json:"big,omitempty"`
	Line  string `json:"line,omitempty"`
	// Stars is nil when what is shared has none.
	Stars *int `json:"stars,omitempty"`
	// Map is the map of light as it was when it was shared.
	Map *sharecard.Map `json:"map,omitempty"`
}

var errNothingToShare = errors.New("nothing to share")

// CreateShare gives the player a link to something they did or found.
func (s *Server) CreateShare(w http.ResponseWriter, r *http.Request) {
	var req CreateShareRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	if !req.Kind.Valid() || req.Language != nil && !req.Language.Valid() || req.Ref != nil && len(*req.Ref) > 64 {
		writeProblem(w, http.StatusUnprocessableEntity, "invalid_share", "")
		return
	}
	userID := identityFrom(r.Context()).UserID
	q := store.New(s.db)

	words := shareWords{english: req.Language != nil && *req.Language == CreateShareRequestLanguageEn}
	ref := ""
	if req.Ref != nil {
		ref = *req.Ref
	}
	content, ref, err := s.shareContent(r.Context(), q, userID, req.Kind, ref, words)
	if errors.Is(err, pgx.ErrNoRows) || errors.Is(err, errNothingToShare) {
		writeProblem(w, http.StatusNotFound, "nothing_to_share", "")
		return
	}
	if err != nil {
		s.internalError(w, r, "write share", err)
		return
	}
	raw, err := json.Marshal(content)
	if err != nil {
		s.internalError(w, r, "write share", err)
		return
	}
	code, err := q.SaveShare(r.Context(), store.SaveShareParams{
		Code:     newShareCode(),
		UserID:   userID,
		Kind:     string(req.Kind),
		Ref:      ref,
		Language: store.AppLanguage(words.language()),
		Content:  raw,
	})
	if err != nil {
		s.internalError(w, r, "save share", err)
		return
	}
	writeJSON(w, http.StatusCreated, Share{Path: "/s/" + code})
}

func newShareCode() string {
	random := make([]byte, shareCodeLength)
	_, _ = rand.Read(random) // Never fails, by the promise of the package.
	for i, b := range random {
		random[i] = shareCodeLetters[int(b)%len(shareCodeLetters)]
	}
	return string(random)
}

// shareContent looks up what the player really did. It also returns the ref the link is saved
// under, which is not always the one the phone sent.
func (s *Server) shareContent(ctx context.Context, q *store.Queries, userID uuid.UUID, kind CreateShareRequestKind, ref string, words shareWords) (shareContent, string, error) {
	profile, err := q.GetSharedProfile(ctx, userID)
	if err != nil {
		return shareContent{}, "", err
	}
	// What has no level of its own shows the landmark of the level the player has reached.
	content := shareContent{Scene: int(profile.CurrentLevel)}

	switch kind {
	case CreateShareRequestKindRound:
		id, err := uuid.Parse(ref)
		if err != nil {
			return content, "", errNothingToShare
		}
		round, err := q.GetSharedRound(ctx, store.GetSharedRoundParams{ID: id, UserID: userID})
		if err != nil {
			return content, "", err
		}
		content.Scene = int(round.LevelNumber)
		content.Title = words.round(int(round.LevelNumber), int(round.RoundNo), round.Passed != nil && *round.Passed)
		content.Big = words.score(round.CorrectCount, round.Questions)
		content.Line = words.challenge()
		if round.Stars != nil {
			stars := int(*round.Stars)
			content.Stars = &stars
		}
		return content, id.String(), nil

	case CreateShareRequestKindDaily:
		day, err := time.Parse(time.DateOnly, ref)
		if err != nil {
			day = game.DhakaDay(s.game.Now())
		}
		daily, err := q.GetSharedDaily(ctx, store.GetSharedDailyParams{UserID: userID, Day: day})
		if err != nil {
			return content, "", err
		}
		content.Title = words.pick("আজকের চ্যালেঞ্জ খেললাম!", "I played today's challenge!")
		content.Big = words.score(daily.CorrectCount, daily.Questions)
		content.Line = words.challenge()
		return content, day.Format(time.DateOnly), nil

	case CreateShareRequestKindEvent:
		event, err := q.GetSharedEvent(ctx, store.GetSharedEventParams{UserID: userID, Key: ref})
		if err != nil {
			return content, "", err
		}
		content.Scene = eventScene
		content.Title = words.pick(event.TitleBn, event.TitleEn)
		content.Line = words.pick(event.IntroBn, event.IntroEn)
		if event.BestCount != nil {
			content.Big = words.score(event.BestCount, event.Questions)
			content.Line = words.challenge()
		}
		return content, ref, nil

	case CreateShareRequestKindLevel:
		number, err := strconv.ParseInt(ref, 10, 32)
		if err != nil {
			return content, "", errNothingToShare
		}
		level, err := q.GetSharedLevel(ctx, store.GetSharedLevelParams{UserID: userID, Number: int32(number)})
		if err != nil {
			return content, "", err
		}
		content.Scene = int(level.LevelNumber)
		content.Title = words.pick(
			fmt.Sprintf("লেভেল %s পাস: %s", words.number(int64(level.LevelNumber)), level.TitleBn),
			fmt.Sprintf("Level %d passed: %s", level.LevelNumber, level.TitleEn),
		)
		content.Line = words.challenge()
		// The comments are written in Bangla only.
		if level.CommentText != nil {
			content.Line = *level.CommentText
		}
		return content, strconv.FormatInt(number, 10), nil

	case CreateShareRequestKindBadge:
		badge, err := q.GetSharedBadge(ctx, store.GetSharedBadgeParams{UserID: userID, Key: ref})
		if err != nil {
			return content, "", err
		}
		content.Title = words.pick("ব্যাজ পেয়েছি: "+badge.TitleBn, "Badge earned: "+badge.TitleEn)
		content.Line = words.pick(badge.DescriptionBn, badge.DescriptionEn)
		return content, ref, nil

	case CreateShareRequestKindOffice:
		office, err := q.GetSharedOffice(ctx, ref)
		if err != nil {
			return content, "", err
		}
		content.Scene = int(office.LevelNumber)
		content.Title = words.pick(office.NameBn, office.NameEn)
		content.Line = words.pick(office.SummaryBn, office.SummaryEn)
		return content, ref, nil

	case CreateShareRequestKindDuel:
		duel, err := q.GetSharedDuel(ctx, store.GetSharedDuelParams{UserID: userID, Code: ref})
		if err != nil {
			return content, "", err
		}
		// The rival did not share this, so they are not named.
		switch {
		case duel.WinnerID == nil:
			content.Title = words.pick("ডুয়েল ড্র হয়েছে!", "The duel ended in a draw!")
		case *duel.WinnerID == userID:
			content.Title = words.pick("ডুয়েলে জিতেছি!", "I won a duel!")
		default:
			content.Title = words.pick("ডুয়েল খেললাম!", "I played a duel!")
		}
		content.Big = words.digits(fmt.Sprintf("%d–%d", duel.MyCount, duel.RivalCount))
		content.Line = words.challenge()
		return content, ref, nil

	case CreateShareRequestKindStreak:
		if profile.StreakCurrent < 1 {
			return content, "", errNothingToShare
		}
		days := words.number(int64(profile.StreakCurrent))
		content.Title = words.pick("টানা খেলছি!", "My streak goes on!")
		content.Big = words.pick(days+" দিন", days+" days")
		content.Line = words.pick("প্রতিদিন একটু করে দেশকে জানছি।", "Learning about the country a little every day.")
		return content, strconv.Itoa(int(profile.StreakCurrent)), nil

	case CreateShareRequestKindMap:
		lights, err := s.game.Map(ctx, userID)
		if err != nil {
			return content, "", err
		}
		picture := sharecard.Map{Percent: make(map[int]int, len(lights.Districts))}
		for _, d := range lights.Districts {
			percent := int(d.Progress * 100)
			if d.Lights > 0 {
				percent = 100
			}
			picture.Percent[int(d.DistrictID)] = percent
		}
		content.Title = words.pick("দেশ আলোয় ভরে উঠছে", "The country is filling with light")
		content.Line = words.pick("প্রতিটি সঠিক উত্তরে জেলা আলোকিত হয়।", "Every right answer lights up a district.")
		if lights.DistrictID != nil {
			picture.Mine = int(*lights.DistrictID)
			district, err := q.GetSharedDistrict(ctx, *lights.DistrictID)
			if err != nil {
				return content, "", err
			}
			total := words.grouped(int64(lights.MyTotal))
			content.Big = words.pick(district.NameBn+": আমার আলো "+total, "My light for "+district.NameEn+": "+total)
		}
		content.Map = &picture
		return content, "", nil

	default: // The profile.
		content.Title = words.pick("দেশ বুঝি খেলছি!", "I play Desh Bujhi!")
		content.Big = words.pick("লেভেল ", "Level ") + words.number(int64(profile.CurrentLevel))
		content.Line = words.pick(
			fmt.Sprintf("%s XP · টানা %s দিন", words.number(profile.XpTotal), words.number(int64(profile.StreakCurrent))),
			fmt.Sprintf("%d XP · %d-day streak", profile.XpTotal, profile.StreakCurrent),
		)
		return content, "", nil
	}
}
