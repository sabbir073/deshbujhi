package httpapi

import (
	"bytes"
	"context"
	_ "embed"
	"encoding/json"
	"errors"
	"html/template"
	"net/http"
	"regexp"
	"strconv"
	"strings"

	"github.com/go-chi/chi/v5"
	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/sharecard"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

//go:embed share_page.html
var sharePageSource string

var sharePage = template.Must(template.New("share").Parse(sharePageSource))

const playStoreURL = "https://play.google.com/store/apps/details?id=com.smartlab.deshbujhi"

// Codes are short and plain. Anything else is not looked up.
var linkCodePattern = regexp.MustCompile(`^[A-Za-z0-9]{1,16}$`)

// sharedLink is everything the page and the pictures behind one link need.
type sharedLink struct {
	words shareWords
	card  sharecard.Card
	// photo is loaded only when a picture is drawn.
	photo *uuid.UUID
	// code is shown on the page of an invitation, for a phone where the link did not open the app.
	code string
	how  string
}

// mountSharePages adds the pages people see when they open a shared link without the app, and the
// pictures chats show next to such a link. They live on the website, outside /v1, need no
// sign-in, and Caddy passes these paths on to the API.
func (s *Server) mountSharePages(r chi.Router) {
	for kind, load := range map[string]func(context.Context, *store.Queries, string) (sharedLink, error){
		"s": loadShare,
		"d": loadDuelInvite,
		"c": loadClassInvite,
		"f": loadFriendInvite,
	} {
		r.Get("/"+kind+"/{code}", s.sharedPage(kind, load))
		r.Get("/"+kind+"/{code}/", s.sharedPage(kind, load))
		r.Get("/"+kind+"/{code}/wide.jpg", s.sharedPicture(load, sharecard.Wide))
		r.Get("/"+kind+"/{code}/square.jpg", s.sharedPicture(load, sharecard.Square))
	}
}

type linkLoader func(context.Context, *store.Queries, string) (sharedLink, error)

// find loads what a link shows. A code nobody has gives pgx.ErrNoRows.
func (s *Server) find(r *http.Request, load linkLoader) (sharedLink, error) {
	code := chi.URLParam(r, "code")
	if !linkCodePattern.MatchString(code) {
		return sharedLink{}, pgx.ErrNoRows
	}
	return load(r.Context(), store.New(s.db), code)
}

type sharePageData struct {
	Lang, Title, Description, Heading string
	Address, Picture, PictureAlt      string
	Code, How                         string
	Play                              string
	Get, Home, Name, Privacy, Terms   string
	Independent                       string
}

func (s *Server) sharedPage(kind string, load linkLoader) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		link, err := s.find(r, load)
		status := http.StatusOK
		missing := errors.Is(err, pgx.ErrNoRows)
		if err != nil && !missing {
			s.internalError(w, r, "load shared link", err)
			return
		}
		if missing {
			status = http.StatusNotFound
		}

		words := link.words
		data := sharePageData{
			Lang:        words.language(),
			Play:        playStoreURL,
			Get:         words.pick("Google Play থেকে অ্যাপ নিন", "Get the app on Google Play"),
			Home:        words.pick("/", "/en/"),
			Name:        words.pick("দেশ বুঝি", "Desh Bujhi"),
			Privacy:     words.pick("গোপনীয়তা নীতি", "Privacy policy"),
			Terms:       words.pick("ব্যবহারের শর্ত", "Terms of use"),
			Independent: words.pick("স্বাধীন শিক্ষামূলক অ্যাপ · সরকারি নয়", "Independent learning app · not a government app"),
		}
		data.Description = words.pick("খেলতে খেলতে বাংলাদেশের আইন ও সরকারি অফিস চিনুন।", "Learn about the laws and public offices of Bangladesh as you play.")
		if missing {
			data.Title = "দেশ বুঝি"
			data.Heading = "এই লিংকটি আর কাজ করছে না"
			data.How = data.Description
		} else {
			card := link.card
			address := siteOrigin(r) + "/" + kind + "/" + chi.URLParam(r, "code")
			data.Heading = heading(card.Title, card.Big)
			if link.code != "" {
				data.Heading = card.Title
			}
			data.Title = data.Heading
			if card.Name != "" {
				data.Title = card.Name + ": " + data.Heading
			}
			if card.Line != "" {
				data.Description = card.Line
			}
			data.Address = address
			// A new name or score gives the picture a new address, so chats do not show the old one.
			data.Picture = address + "/wide.jpg?v=" + cardKey(card, link.photo, sharecard.Wide)[:8]
			data.PictureAlt = data.Title
			data.Code = link.code
			data.How = link.how
		}

		var page bytes.Buffer
		if err := sharePage.Execute(&page, data); err != nil {
			s.internalError(w, r, "write shared page", err)
			return
		}
		h := w.Header()
		h.Set("Content-Type", "text/html; charset=utf-8")
		h.Set("Content-Security-Policy", "default-src 'none'; img-src 'self'; style-src 'self'; font-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'")
		// Chats may show the preview, but search engines have no business with a player's score.
		h.Set("X-Robots-Tag", "noindex")
		w.WriteHeader(status)
		_, _ = w.Write(page.Bytes())
	}
}

// heading puts the two lines of a card on one. A dot parts them unless the first ends a sentence.
func heading(title, big string) string {
	switch {
	case title == "" || big == "":
		return title + big
	case strings.ContainsAny(title[len(title)-1:], "!?.:"), strings.HasSuffix(title, "।"):
		return title + " " + big
	default:
		return title + " · " + big
	}
}

func (s *Server) sharedPicture(load linkLoader, format sharecard.Format) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		link, err := s.find(r, load)
		if errors.Is(err, pgx.ErrNoRows) {
			writeProblem(w, http.StatusNotFound, "not_found", "")
			return
		}
		if err != nil {
			s.internalError(w, r, "load shared link", err)
			return
		}
		picture, err := s.cards.get(r.Context(), cardKey(link.card, link.photo, format), func() ([]byte, error) {
			if link.photo != nil {
				photo, err := store.New(s.db).GetPhoto(r.Context(), *link.photo)
				if err != nil && !errors.Is(err, pgx.ErrNoRows) {
					return nil, err
				}
				link.card.Photo = photo
			}
			return sharecard.Draw(link.card, format)
		})
		if err != nil {
			s.internalError(w, r, "draw share card", err)
			return
		}
		h := w.Header()
		h.Set("Cache-Control", "public, max-age=3600")
		h.Set("Content-Type", "image/jpeg")
		h.Set("Content-Length", strconv.Itoa(len(picture)))
		h.Set("X-Robots-Tag", "noindex")
		w.WriteHeader(http.StatusOK)
		_, _ = w.Write(picture)
	}
}

// siteOrigin is the address the visitor used. Only a development machine has no HTTPS.
func siteOrigin(r *http.Request) string {
	if strings.HasPrefix(r.Host, "localhost") || strings.HasPrefix(r.Host, "127.0.0.1") {
		return "http://" + r.Host
	}
	return "https://" + r.Host
}

func loadShare(ctx context.Context, q *store.Queries, code string) (sharedLink, error) {
	row, err := q.GetShare(ctx, code)
	if err != nil {
		return sharedLink{}, err
	}
	var content shareContent
	if err := json.Unmarshal(row.Content, &content); err != nil {
		return sharedLink{}, err
	}
	link := playerLink(row.DisplayName, row.Avatar, row.Username, row.Language)
	link.card.Scene = content.Scene
	link.card.Title = content.Title
	link.card.Big = content.Big
	link.card.Line = content.Line
	link.card.Map = content.Map
	if content.Stars != nil {
		link.card.Stars = *content.Stars
	}
	return link, nil
}

func loadDuelInvite(ctx context.Context, q *store.Queries, code string) (sharedLink, error) {
	code = strings.ToUpper(code)
	row, err := q.GetDuelInvite(ctx, code)
	if err != nil {
		return sharedLink{}, err
	}
	link := playerLink(row.DisplayName, row.Avatar, code, row.Language)
	link.card.Scene = int(row.CurrentLevel)
	link.card.Title = link.words.pick("ডুয়েলে ডাকছি!", "I challenge you to a duel!")
	link.card.Line = link.words.pick("একই প্রশ্ন, দুজনের লড়াই। দেখি কে বেশি জানে।", "The same questions for both of us. Who knows more?")
	link.invite(code, "অ্যাপ খুলে ডুয়েল-এ গিয়ে এই কোডটি লিখুন।", "Open the app, go to Duel and enter this code.")
	return link, nil
}

func loadClassInvite(ctx context.Context, q *store.Queries, code string) (sharedLink, error) {
	code = strings.ToUpper(code)
	row, err := q.GetClassInvite(ctx, code)
	if err != nil {
		return sharedLink{}, err
	}
	// Neither the teacher nor the school is shown: the page is open to everyone who has the link.
	link := sharedLink{words: shareWords{english: row.Language == "en"}, card: sharecard.Card{Scene: 1, Stars: -1}}
	link.card.Name = row.Name
	link.card.Title = link.words.pick("আমাদের ক্লাসে যোগ দিন", "Join our class")
	link.card.Line = link.words.pick("সবাই মিলে খেলে দেশকে জানি।", "Learn about the country together.")
	link.invite(code, "অ্যাপ খুলে ক্লাসরুম-এ গিয়ে এই কোডটি লিখুন।", "Open the app, go to Classroom and enter this code.")
	return link, nil
}

func loadFriendInvite(ctx context.Context, q *store.Queries, code string) (sharedLink, error) {
	code = strings.ToUpper(code)
	row, err := q.GetFriendInvite(ctx, code)
	if err != nil {
		return sharedLink{}, err
	}
	link := playerLink(row.DisplayName, row.Avatar, code, row.Language)
	link.card.Scene = int(row.CurrentLevel)
	link.card.Title = link.words.pick("বন্ধু হয়ে একসাথে খেলি!", "Let us be friends and play!")
	link.card.Line = link.words.pick("কুইজ খেলে দেশকে জানি, ডুয়েলে লড়ি।", "Learn about the country and meet in duels.")
	link.invite(code, "অ্যাপ খুলে বন্ধু যোগ করুন-এ এই কোডটি লিখুন।", "Open the app and enter this code under Add friend.")
	return link, nil
}

func (l *sharedLink) invite(code, how, howEnglish string) {
	l.code = code
	l.card.Big = code
	l.how = l.words.pick(how, howEnglish)
}

func playerLink(name string, avatar *string, seed, language string) sharedLink {
	link := sharedLink{
		words: shareWords{english: language == "en"},
		card:  sharecard.Card{Name: name, Stars: -1, Avatar: sharecard.DefaultAvatar(seed)},
	}
	if avatar != nil {
		link.photo = photoID(*avatar)
		if link.photo == nil {
			link.card.Avatar = *avatar
		}
	}
	return link
}
