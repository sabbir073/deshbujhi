package adminapi

import (
	"fmt"
	"net/http"
	"regexp"
	"strings"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	officeNameMax      = 80
	officeSummaryMax   = 120
	officeReachMax     = 80
	officeHotlineMax   = 40
	officeWhenTitleMax = 40
	officeSourceMax    = 200
	officeLineMax      = 200
	officeLinesMax     = 8
	officeKeyMax       = 40
)

var (
	errOfficeGone    = refusal{http.StatusNotFound, "office_not_found"}
	errOfficeExists  = refusal{http.StatusConflict, "office_exists"}
	errInvalidOffice = refusal{http.StatusUnprocessableEntity, "invalid_office"}
)

// Everything in an English name that cannot be part of a key.
var notKeyLetters = regexp.MustCompile(`[^a-z0-9]+`)

func (s *Server) AdminListOffices(w http.ResponseWriter, r *http.Request) {
	rows, err := store.New(s.db).AdminListOffices(r.Context())
	if err != nil {
		s.internalError(w, r, "list offices", err)
		return
	}
	list := OfficeList{Items: make([]OfficeRow, 0, len(rows))}
	for _, row := range rows {
		list.Items = append(list.Items, OfficeRow{
			Key:         row.Key,
			NameBn:      row.NameBn,
			NameEn:      row.NameEn,
			SummaryEn:   row.SummaryEn,
			Hotline:     row.Hotline,
			LevelNumber: int(row.LevelNumber),
			Live:        row.IsActive,
			UnlockedBy:  int(row.UnlockedBy),
		})
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func (s *Server) AdminGetOffice(w http.ResponseWriter, r *http.Request, officeKey OfficeKey) {
	s.writeOffice(w, r, http.StatusOK, officeKey)
}

func (s *Server) AdminCreateOffice(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req OfficeInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	office, ok := cleanOffice(req)
	office.Key = officeKeyFrom(office.NameEn)
	if !ok || office.Key == "" {
		s.refused(w, r, "create office", errInvalidOffice)
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		added, err := q.AdminInsertOffice(r.Context(), office)
		if err != nil {
			return err
		}
		if added == 0 {
			return errOfficeExists
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "office.create",
			summary:    fmt.Sprintf("Added the office %q", office.NameEn),
			targetType: "office",
			targetID:   office.Key,
		})
	})
	if s.refused(w, r, "create office", err) {
		return
	}
	s.writeOffice(w, r, http.StatusCreated, office.Key)
}

func (s *Server) AdminUpdateOffice(w http.ResponseWriter, r *http.Request, officeKey OfficeKey) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	var req OfficeInput
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	office, ok := cleanOffice(req)
	if !ok {
		s.refused(w, r, "update office", errInvalidOffice)
		return
	}
	office.Key = officeKey

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		changed, err := q.AdminUpdateOffice(r.Context(), store.AdminUpdateOfficeParams(office))
		if err := oneRow(changed, err, errOfficeGone); err != nil {
			return err
		}
		return s.record(r.Context(), q, current.member, change{
			action:     "office.update",
			summary:    fmt.Sprintf("Edited the office %q", office.NameEn),
			targetType: "office",
			targetID:   office.Key,
		})
	})
	if s.refused(w, r, "update office", err) {
		return
	}
	s.writeOffice(w, r, http.StatusOK, officeKey)
}

func (s *Server) writeOffice(w http.ResponseWriter, r *http.Request, status int, key string) {
	row, err := store.New(s.db).AdminGetOffice(r.Context(), key)
	if isNoRows(err) {
		s.refused(w, r, "load office", errOfficeGone)
		return
	}
	if err != nil {
		s.internalError(w, r, "load office", err)
		return
	}
	o := row.Office
	httpx.WriteJSON(w, status, Office{
		Key:            o.Key,
		UnlockedBy:     int(row.UnlockedBy),
		NameBn:         o.NameBn,
		NameEn:         o.NameEn,
		SummaryBn:      o.SummaryBn,
		SummaryEn:      o.SummaryEn,
		Hotline:        o.Hotline,
		Area:           officeArea(o.ServesCity, o.ServesUnion),
		ReachBn:        o.ReachBn,
		ReachEn:        o.ReachEn,
		LevelNumber:    int(o.LevelNumber),
		Rarity:         OfficeRarity(o.Rarity),
		DoesBn:         o.DoesBn,
		DoesEn:         o.DoesEn,
		DoesNotBn:      o.DoesNotBn,
		DoesNotEn:      o.DoesNotEn,
		ConfusedWithBn: o.ConfusedWithBn,
		ConfusedWithEn: o.ConfusedWithEn,
		WhenTitleBn:    o.WhenTitleBn,
		WhenTitleEn:    o.WhenTitleEn,
		WhenBn:         o.WhenBn,
		WhenEn:         o.WhenEn,
		SourceTitleBn:  o.SourceTitleBn,
		SourceTitleEn:  o.SourceTitleEn,
		SourceUrl:      o.SourceUrl,
		Live:           o.IsActive,
	})
}

func officeArea(city, union bool) OfficeArea {
	switch {
	case city && !union:
		return City
	case union && !city:
		return Union
	default:
		return Everywhere
	}
}

// officeKeyFrom makes the key of a new office from its English name:
// "Election Commission" becomes "election_commission".
func officeKeyFrom(nameEn string) string {
	key := strings.Trim(notKeyLetters.ReplaceAllString(strings.ToLower(nameEn), "_"), "_")
	if len(key) > officeKeyMax {
		key = strings.Trim(key[:officeKeyMax], "_")
	}
	return key
}

// cleanOffice trims an office and checks it. The key is left for the caller to set.
func cleanOffice(req OfficeInput) (store.AdminInsertOfficeParams, bool) {
	office := store.AdminInsertOfficeParams{
		LevelNumber:    int32(req.LevelNumber),
		NameBn:         strings.TrimSpace(req.NameBn),
		NameEn:         strings.TrimSpace(req.NameEn),
		SummaryBn:      strings.TrimSpace(req.SummaryBn),
		SummaryEn:      strings.TrimSpace(req.SummaryEn),
		ReachBn:        strings.TrimSpace(req.ReachBn),
		ReachEn:        strings.TrimSpace(req.ReachEn),
		ServesCity:     req.Area != Union,
		ServesUnion:    req.Area != City,
		Rarity:         store.OfficeRarity(req.Rarity),
		DoesBn:         cleanLines(req.DoesBn),
		DoesEn:         cleanLines(req.DoesEn),
		DoesNotBn:      cleanLines(req.DoesNotBn),
		DoesNotEn:      cleanLines(req.DoesNotEn),
		ConfusedWithBn: cleanLines(req.ConfusedWithBn),
		ConfusedWithEn: cleanLines(req.ConfusedWithEn),
		WhenTitleBn:    strings.TrimSpace(req.WhenTitleBn),
		WhenTitleEn:    strings.TrimSpace(req.WhenTitleEn),
		WhenBn:         cleanLines(req.WhenBn),
		WhenEn:         cleanLines(req.WhenEn),
		SourceTitleBn:  strings.TrimSpace(req.SourceTitleBn),
		SourceTitleEn:  strings.TrimSpace(req.SourceTitleEn),
		SourceUrl:      strings.TrimSpace(req.SourceUrl),
		Hotline:        strings.TrimSpace(req.Hotline),
		IsActive:       req.Live,
	}

	ok := req.Area.Valid() && req.Rarity.Valid() && office.LevelNumber >= 1 &&
		office.NameBn != "" && within(office.NameBn, officeNameMax) &&
		office.NameEn != "" && within(office.NameEn, officeNameMax) &&
		within(office.SummaryBn, officeSummaryMax) && within(office.SummaryEn, officeSummaryMax) &&
		within(office.ReachBn, officeReachMax) && within(office.ReachEn, officeReachMax) &&
		within(office.WhenTitleBn, officeWhenTitleMax) && within(office.WhenTitleEn, officeWhenTitleMax) &&
		within(office.SourceTitleBn, officeSourceMax) && within(office.SourceTitleEn, officeSourceMax) &&
		within(office.Hotline, officeHotlineMax) &&
		(office.SourceUrl == "" || validLink(office.SourceUrl))
	for _, lines := range [][]string{
		office.DoesBn, office.DoesEn, office.DoesNotBn, office.DoesNotEn,
		office.ConfusedWithBn, office.ConfusedWithEn, office.WhenBn, office.WhenEn,
	} {
		ok = ok && linesFit(lines)
	}
	return office, ok
}

// cleanLines trims the lines of a card and drops the empty ones.
func cleanLines(lines []string) []string {
	kept := make([]string, 0, len(lines))
	for _, line := range lines {
		if line = strings.TrimSpace(line); line != "" {
			kept = append(kept, line)
		}
	}
	return kept
}

func linesFit(lines []string) bool {
	if len(lines) > officeLinesMax {
		return false
	}
	for _, line := range lines {
		if !within(line, officeLineMax) {
			return false
		}
	}
	return true
}
