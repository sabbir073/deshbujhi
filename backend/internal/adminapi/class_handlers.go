package adminapi

import (
	"context"
	"fmt"
	"math"
	"net/http"
	"strconv"
	"strings"
	"time"

	"github.com/google/uuid"
	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// How many classes the page lists.
	classRows = 200
	// The export reads the classes in pages of this size.
	classExportPage = 500
	// How many most-missed questions and open reports the panel of a class shows.
	classMissedRows = 3
	classReportRows = 20

	teacherTitleMax   = 80
	teacherMessageMax = 1000
	// The inbox shows this much of a message before it is opened.
	noticeSummaryMax = 160
)

var (
	errClassGone        = refusal{http.StatusNotFound, "class_not_found"}
	errClassNotReported = refusal{http.StatusConflict, "class_not_reported"}
	errInvalidMessage   = refusal{http.StatusUnprocessableEntity, "invalid_message"}
	classExportCSV      = []string{"class", "school", "code", "teacher", "teacher_username", "students", "played_this_week", "assigned_level", "due_on", "reported", "created"}
)

// classListParams gives what every list of classes needs: when the week began and what day it is.
func (s *Server) classListParams() store.AdminListClassesParams {
	now := s.now()
	today := game.DhakaDay(now)
	return store.AdminListClassesParams{
		Since:   game.DhakaMidnight(now).AddDate(0, 0, -int(today.Weekday())),
		Today:   today,
		MaxRows: classRows,
	}
}

func toClassRow(row store.AdminListClassesRow) ClassRow {
	class := ClassRow{
		Id:             row.ID,
		Name:           row.Name,
		School:         row.School,
		TeacherName:    row.TeacherName,
		Students:       int(row.Students),
		PlayedThisWeek: int(row.Played),
		Reported:       row.Reported,
	}
	if row.LevelNumber > 0 {
		class.AssignedLevel = ptr(int(row.LevelNumber))
		class.DueOn = &openapi_types.Date{Time: row.DueOn}
	}
	return class
}

func (s *Server) AdminListClasses(w http.ResponseWriter, r *http.Request) {
	params := s.classListParams()
	q := store.New(s.db)
	counts, err := q.AdminCountClasses(r.Context(), params.Since)
	if err != nil {
		s.internalError(w, r, "count classes", err)
		return
	}
	rows, err := q.AdminListClasses(r.Context(), params)
	if err != nil {
		s.internalError(w, r, "list classes", err)
		return
	}

	list := ClassList{
		Classes:        int(counts.Classes),
		Students:       int(counts.Students),
		ActiveThisWeek: int(counts.Active),
		StudentsPlayed: int(counts.StudentsPlayed),
		Reported:       int(counts.Reported),
		Items:          make([]ClassRow, 0, len(rows)),
	}
	for _, row := range rows {
		list.Items = append(list.Items, toClassRow(row))
	}
	httpx.WriteJSON(w, http.StatusOK, list)
}

func (s *Server) AdminGetClass(w http.ResponseWriter, r *http.Request, classId ClassId) {
	params := s.classListParams()
	params.ClassID = &classId
	q := store.New(s.db)
	rows, err := q.AdminListClasses(r.Context(), params)
	if err != nil {
		s.internalError(w, r, "get class", err)
		return
	}
	if len(rows) == 0 {
		httpx.WriteProblem(w, errClassGone.status, errClassGone.code, "")
		return
	}
	row := rows[0]

	average, err := q.AdminClassAverageScore(r.Context(), store.AdminClassAverageScoreParams{ClassID: classId, Since: params.Since})
	if err != nil {
		s.internalError(w, r, "class average score", err)
		return
	}
	missed, err := q.AdminClassMostMissed(r.Context(), store.AdminClassMostMissedParams{ClassID: classId, MaxRows: classMissedRows})
	if err != nil {
		s.internalError(w, r, "class most missed", err)
		return
	}
	reports, err := q.AdminListClassReports(r.Context(), store.AdminListClassReportsParams{ClassID: classId, MaxRows: classReportRows})
	if err != nil {
		s.internalError(w, r, "class reports", err)
		return
	}

	listed := toClassRow(row)
	class := ClassDetail{
		Id:              row.ID,
		Name:            row.Name,
		School:          row.School,
		Code:            row.Code,
		TeacherId:       row.TeacherID,
		TeacherName:     row.TeacherName,
		TeacherUsername: row.TeacherUsername,
		CreatedAt:       row.CreatedAt,
		Students:        listed.Students,
		PlayedThisWeek:  listed.PlayedThisWeek,
		// One decimal is what the panel shows: 7.8 of 10.
		AverageScore:  float32(math.Round(average*10) / 10),
		AssignedLevel: listed.AssignedLevel,
		DueOn:         listed.DueOn,
		Reported:      row.Reported,
		MostMissed:    make([]ClassMissedQuestion, 0, len(missed)),
		Reports:       make([]ClassReport, 0, len(reports)),
	}
	for _, question := range missed {
		class.MostMissed = append(class.MostMissed, ClassMissedQuestion{
			QuestionId:   question.ID,
			PromptBn:     question.PromptBn,
			WrongPercent: int(math.Round(float64(question.Wrong) * 100 / float64(question.Seen))),
		})
	}
	for _, report := range reports {
		class.Reports = append(class.Reports, ClassReport{
			Id: report.ID, Reason: string(report.Reason), Note: report.Note, At: report.CreatedAt,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, class)
}

// classAction is one change support makes to a class.
type classAction struct {
	// what names the action in the server log.
	what string
	// run makes the change and gives the line for the audit log.
	run func(ctx context.Context, q *store.Queries, class store.AdminLockClassRow) (change, error)
}

// changeClass runs an action on a class and writes it to the audit log, both or neither.
// It reports whether the action went through; if not, the refusal is already written.
func (s *Server) changeClass(w http.ResponseWriter, r *http.Request, by store.AdminMember, id uuid.UUID, reason string, action classAction) bool {
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		class, err := q.AdminLockClass(r.Context(), id)
		if isNoRows(err) {
			return errClassGone
		}
		if err != nil {
			return err
		}
		done, err := action.run(r.Context(), q, class)
		if err != nil {
			return err
		}
		done.reason = reason
		done.targetType = "class"
		done.targetID = class.ID.String()
		return s.record(r.Context(), q, by, done)
	})
	return !s.refused(w, r, action.what, err)
}

// classLabel names a class in the audit log: `class "নবম শ্রেণি · খ"`.
func classLabel(class store.AdminLockClassRow) string {
	return fmt.Sprintf("class %q", class.Name)
}

func (s *Server) AdminCloseClass(w http.ResponseWriter, r *http.Request, classId ClassId) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	var req ReasonRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	reason, ok := cleanReason(w, req.Reason)
	if !ok {
		return
	}

	done := s.changeClass(w, r, current.member, classId, reason, classAction{
		what: "close class",
		run: func(ctx context.Context, q *store.Queries, class store.AdminLockClassRow) (change, error) {
			if err := q.AdminDeleteClass(ctx, class.ID); err != nil {
				return change{}, err
			}
			// With the class gone, the reports about its teacher have been acted on.
			if _, err := q.AdminResolveTeacherReports(ctx, store.AdminResolveTeacherReportsParams{TeacherID: class.TeacherID, Now: s.now()}); err != nil {
				return change{}, err
			}
			body := fmt.Sprintf("আপনার ক্লাস “%s” আমাদের টিম বন্ধ করে দিয়েছে। শিক্ষার্থীদের অগ্রগতি আগের মতোই আছে। কোনো প্রশ্ন থাকলে সহায়তা টিমকে লিখুন।", class.Name)
			err := q.AdminInsertPersonalNotice(ctx, store.AdminInsertPersonalNoticeParams{
				UserID:    &class.TeacherID,
				TitleBn:   "আপনার ক্লাস বন্ধ করা হয়েছে",
				SummaryBn: summaryOf(body),
				BodyBn:    body,
				Now:       s.now(),
			})
			if err != nil {
				return change{}, err
			}
			return change{action: "class.close", summary: "Closed " + classLabel(class)}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

func (s *Server) AdminMessageTeacher(w http.ResponseWriter, r *http.Request, classId ClassId) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	var req TeacherMessage
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}
	title, body := strings.TrimSpace(req.TitleBn), strings.TrimSpace(req.BodyBn)
	if title == "" || body == "" || len([]rune(title)) > teacherTitleMax || len([]rune(body)) > teacherMessageMax {
		httpx.WriteProblem(w, errInvalidMessage.status, errInvalidMessage.code, "")
		return
	}

	done := s.changeClass(w, r, current.member, classId, "", classAction{
		what: "message teacher",
		run: func(ctx context.Context, q *store.Queries, class store.AdminLockClassRow) (change, error) {
			err := q.AdminInsertPersonalNotice(ctx, store.AdminInsertPersonalNoticeParams{
				UserID: &class.TeacherID, TitleBn: title, SummaryBn: summaryOf(body), BodyBn: body, Now: s.now(),
			})
			if err != nil {
				return change{}, err
			}
			return change{action: "class.message_teacher", summary: fmt.Sprintf("Messaged the teacher of %s: %q", classLabel(class), title)}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

// summaryOf gives the start of a message, as the inbox shows it before the message is opened.
func summaryOf(body string) string {
	runes := []rune(body)
	if len(runes) <= noticeSummaryMax {
		return body
	}
	return string(runes[:noticeSummaryMax-1]) + "…"
}

func (s *Server) AdminDismissClassReports(w http.ResponseWriter, r *http.Request, classId ClassId) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	done := s.changeClass(w, r, current.member, classId, "", classAction{
		what: "dismiss class reports",
		run: func(ctx context.Context, q *store.Queries, class store.AdminLockClassRow) (change, error) {
			closed, err := q.AdminResolveTeacherReports(ctx, store.AdminResolveTeacherReportsParams{TeacherID: class.TeacherID, Now: s.now()})
			if err != nil {
				return change{}, err
			}
			if closed == 0 {
				return change{}, errClassNotReported
			}
			return change{action: "class.dismiss_reports", summary: fmt.Sprintf("Dismissed %s about %s", reportCount(int(closed)), classLabel(class))}, nil
		},
	})
	if done {
		w.WriteHeader(http.StatusNoContent)
	}
}

func (s *Server) AdminExportClasses(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, PlayerSupport)
	if !ok {
		return
	}
	q := store.New(s.db)
	err := s.record(r.Context(), q, current.member, change{action: "class.export_list", summary: "Exported the list of classes"})
	if err != nil {
		s.internalError(w, r, "record class export", err)
		return
	}

	out := startCSV(w, "deshbujhi-classes.csv")
	_ = out.Write(classExportCSV)
	params := s.classListParams()
	params.MaxRows = classExportPage
	for {
		rows, err := q.AdminListClasses(r.Context(), params)
		if err != nil {
			// The header is already sent, so the file just ends early.
			s.logger.Error("export classes", "err", err)
			break
		}
		for _, row := range rows {
			level, due := "", ""
			if row.LevelNumber > 0 {
				level = strconv.Itoa(int(row.LevelNumber))
				due = row.DueOn.Format(time.DateOnly)
			}
			_ = out.Write([]string{
				plainCell(row.Name),
				plainCell(row.School),
				row.Code,
				plainCell(row.TeacherName),
				row.TeacherUsername,
				strconv.Itoa(int(row.Students)),
				strconv.Itoa(int(row.Played)),
				level,
				due,
				strconv.FormatBool(row.Reported),
				row.CreatedAt.UTC().Format(time.RFC3339),
			})
		}
		if len(rows) < classExportPage {
			break
		}
		params.Skip += classExportPage
	}
	out.Flush()
}
