package adminapi

import (
	"context"
	"encoding/csv"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"path"
	"strconv"
	"strings"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/sheet"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const importNameMax = 120

var (
	errImportGone      = refusal{http.StatusNotFound, "import_not_found"}
	errNothingToImport = refusal{http.StatusUnprocessableEntity, "nothing_to_import"}
	errImportStale     = refusal{http.StatusConflict, "import_stale"}
)

// The byte order mark makes spreadsheet programs read the Bangla text of a CSV as UTF-8.
var byteOrderMark = []byte{0xEF, 0xBB, 0xBF}

func (s *Server) AdminUploadQuestionImport(w http.ResponseWriter, r *http.Request) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	name, data, err := uploadedFile(r)
	var tooLarge *http.MaxBytesError
	if errors.As(err, &tooLarge) {
		httpx.WriteProblem(w, http.StatusRequestEntityTooLarge, "body_too_large", "")
		return
	}
	if err != nil {
		s.refused(w, r, "upload import", errInvalidImportFile.because("No file arrived. Choose the file again."))
		return
	}
	rows, err := sheet.Read(name, data)
	if err != nil {
		s.refused(w, r, "upload import", errInvalidImportFile.because(unreadableFile(err)))
		return
	}

	ctx := r.Context()
	known, err := loadImportLookup(ctx, store.New(s.db))
	if err != nil {
		s.internalError(w, r, "load import lookup", err)
		return
	}
	result, err := checkImport(rows, known)
	if err == nil && result.rowsRead == 0 {
		err = errInvalidImportFile.because("The file has no questions under its column names.")
	}
	if s.refused(w, r, "upload import", err) {
		return
	}
	goodRows, problems, err := packImport(result)
	if err != nil {
		s.internalError(w, r, "pack import", err)
		return
	}

	var saved store.QuestionImport
	err = s.inTx(ctx, func(q *store.Queries) error {
		if err := q.AdminDeleteOpenQuestionImports(ctx, current.member.ID); err != nil {
			return err
		}
		saved, err = q.AdminInsertQuestionImport(ctx, store.AdminInsertQuestionImportParams{
			MemberID: current.member.ID,
			FileName: name,
			RowCount: int32(result.rowsRead),
			GoodRows: goodRows,
			Problems: problems,
			Now:      s.now(),
		})
		return err
	})
	if err != nil {
		s.internalError(w, r, "save import", err)
		return
	}
	s.writeImport(w, r, http.StatusCreated, saved)
}

func (s *Server) AdminGetOpenQuestionImport(w http.ResponseWriter, r *http.Request) {
	current := sessionFrom(r.Context())
	saved, err := store.New(s.db).AdminGetOpenQuestionImport(r.Context(), current.member.ID)
	if isNoRows(err) {
		w.WriteHeader(http.StatusNoContent)
		return
	}
	if err != nil {
		s.internalError(w, r, "load open import", err)
		return
	}
	s.writeImport(w, r, http.StatusOK, saved)
}

func (s *Server) AdminGetImportTemplate(w http.ResponseWriter, _ *http.Request) {
	out := startCSV(w, "deshbujhi-questions-template.csv")
	_ = out.Write(importColumns)
	for _, note := range templateNotes {
		_ = out.Write([]string{note})
	}
	out.Flush()
}

func (s *Server) AdminCancelQuestionImport(w http.ResponseWriter, r *http.Request, importId ImportId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	err := store.New(s.db).AdminDeleteOpenQuestionImport(r.Context(), store.AdminDeleteOpenQuestionImportParams{
		ID: importId, MemberID: current.member.ID,
	})
	if err != nil {
		s.internalError(w, r, "cancel import", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) AdminCommitQuestionImport(w http.ResponseWriter, r *http.Request, importId ImportId) {
	current, ok := allow(w, r, WriteQuestions)
	if !ok {
		return
	}
	ctx := r.Context()
	imported := 0
	err := s.inTx(ctx, func(q *store.Queries) error {
		saved, err := q.AdminLockOpenQuestionImport(ctx, store.AdminLockOpenQuestionImportParams{
			ID: importId, MemberID: current.member.ID,
		})
		if isNoRows(err) {
			return errImportGone
		}
		if err != nil {
			return err
		}
		var rows []QuestionInput
		if err := json.Unmarshal(saved.GoodRows, &rows); err != nil {
			return err
		}
		if len(rows) == 0 {
			return errNothingToImport
		}
		for _, row := range rows {
			if err := s.importQuestion(ctx, q, current.member, row); err != nil {
				return err
			}
		}
		imported = len(rows)
		if err := q.AdminFinishQuestionImport(ctx, store.AdminFinishQuestionImportParams{ID: saved.ID, Now: s.now()}); err != nil {
			return err
		}
		return s.record(ctx, q, current.member, change{
			action:     "question.import",
			summary:    fmt.Sprintf("Imported %d questions from %s", imported, saved.FileName),
			targetType: "import",
			targetID:   saved.ID.String(),
		})
	})
	if s.refused(w, r, "commit import", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, ImportDone{Imported: imported})
}

// importQuestion saves one good row as a question and sends it to the review queue.
func (s *Server) importQuestion(ctx context.Context, q *store.Queries, by store.AdminMember, row QuestionInput) error {
	input, ok := cleanQuestion(row)
	if !ok {
		return errImportStale
	}
	question, err := s.addQuestion(ctx, q, by, input, store.QuestionOriginImport)
	// The level, source and office were there at the upload. One of them is gone now.
	var gone explainedRefusal
	if errors.As(err, &gone) {
		return errImportStale
	}
	if err != nil {
		return err
	}
	if err := s.addHistory(ctx, q, by, question, "created", ""); err != nil {
		return err
	}
	if err := q.AdminSendQuestionToReview(ctx, store.AdminSendQuestionToReviewParams{ID: question.ID, Now: s.now()}); err != nil {
		return err
	}
	return s.addHistory(ctx, q, by, question, "sent_to_review", "")
}

func (s *Server) AdminExportImportProblems(w http.ResponseWriter, r *http.Request, importId ImportId) {
	current := sessionFrom(r.Context())
	saved, err := store.New(s.db).AdminGetQuestionImport(r.Context(), store.AdminGetQuestionImportParams{
		ID: importId, MemberID: current.member.ID,
	})
	if isNoRows(err) {
		s.refused(w, r, "export import problems", errImportGone)
		return
	}
	if err != nil {
		s.internalError(w, r, "export import problems", err)
		return
	}
	var problems []ImportProblem
	if err := json.Unmarshal(saved.Problems, &problems); err != nil {
		s.internalError(w, r, "read import problems", err)
		return
	}
	out := startCSV(w, "deshbujhi-import-errors.csv")
	_ = out.Write([]string{"row", "question", "problem", "column"})
	for _, problem := range problems {
		_ = out.Write([]string{strconv.Itoa(problem.Row), problem.Question, problem.Problem, problem.Column})
	}
	out.Flush()
}

func (s *Server) writeImport(w http.ResponseWriter, r *http.Request, status int, saved store.QuestionImport) {
	problems := []ImportProblem{}
	if err := json.Unmarshal(saved.Problems, &problems); err != nil {
		s.internalError(w, r, "read import problems", err)
		return
	}
	httpx.WriteJSON(w, status, QuestionImport{
		Id:         saved.ID,
		FileName:   saved.FileName,
		RowsRead:   int(saved.RowCount),
		Ready:      int(saved.RowCount) - len(problems),
		WithErrors: len(problems),
		Problems:   problems,
		UploadedAt: saved.CreatedAt,
	})
}

// uploadedFile reads the file of the form and its name without any folder.
func uploadedFile(r *http.Request) (string, []byte, error) {
	file, header, err := r.FormFile("file")
	if err != nil {
		return "", nil, err
	}
	defer file.Close()
	data, err := io.ReadAll(file)
	if err != nil {
		return "", nil, err
	}
	name := path.Base(strings.ReplaceAll(header.Filename, `\`, "/"))
	if runes := []rune(name); len(runes) > importNameMax {
		// The end of the name is kept, as it says what kind of file it is.
		name = string(runes[len(runes)-importNameMax:])
	}
	return name, data, nil
}

// unreadableFile says in words why the spreadsheet could not be read.
func unreadableFile(err error) string {
	switch {
	case errors.Is(err, sheet.ErrUnknownFormat):
		return "The file must be a CSV or an XLSX spreadsheet."
	case errors.Is(err, sheet.ErrNotUTF8):
		return `The CSV file garbles Bangla text. Save it as "CSV UTF-8", or upload the XLSX file.`
	case errors.Is(err, sheet.ErrTooLarge):
		return "The file is too large. Split it into smaller files."
	}
	return "The file cannot be read. Save it again as XLSX or CSV and upload it once more."
}

func packImport(result importResult) (goodRows, problems []byte, err error) {
	good, bad := result.good, result.problems
	if good == nil {
		good = []QuestionInput{}
	}
	if bad == nil {
		bad = []ImportProblem{}
	}
	if goodRows, err = json.Marshal(good); err != nil {
		return nil, nil, err
	}
	problems, err = json.Marshal(bad)
	return goodRows, problems, err
}

// loadImportLookup reads the levels, sources, offices and questions a file is checked against.
func loadImportLookup(ctx context.Context, q *store.Queries) (importLookup, error) {
	known := importLookup{
		levels:  map[int]bool{},
		sources: map[string]uuid.UUID{},
		offices: map[string]string{},
		prompts: map[string]int32{},
	}
	levels, err := q.AdminListLevelNumbers(ctx)
	if err != nil {
		return known, err
	}
	for _, number := range levels {
		known.levels[int(number)] = true
	}
	sources, err := q.AdminListSourceNames(ctx)
	if err != nil {
		return known, err
	}
	for _, source := range sources {
		known.sources[strings.ToLower(strings.TrimSpace(source.TitleBn))] = source.ID
		if source.Url != "" {
			known.sources[strings.ToLower(source.Url)] = source.ID
		}
	}
	offices, err := q.AdminListOfficeNames(ctx)
	if err != nil {
		return known, err
	}
	for _, office := range offices {
		for _, name := range []string{office.Key, office.NameBn, office.NameEn} {
			known.offices[strings.ToLower(strings.TrimSpace(name))] = office.Key
		}
	}
	prompts, err := q.AdminListQuestionPrompts(ctx)
	if err != nil {
		return known, err
	}
	for _, prompt := range prompts {
		known.prompts[sameText(prompt.PromptBn)] = prompt.Number
	}
	return known, nil
}

// startCSV begins a CSV file that the browser saves under the given name.
func startCSV(w http.ResponseWriter, fileName string) *csv.Writer {
	w.Header().Set("Content-Type", "text/csv; charset=utf-8")
	w.Header().Set("Content-Disposition", fmt.Sprintf("attachment; filename=%q", fileName))
	_, _ = w.Write(byteOrderMark)
	return csv.NewWriter(w)
}
