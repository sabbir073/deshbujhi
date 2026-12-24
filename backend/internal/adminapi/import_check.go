package adminapi

import (
	"fmt"
	"net/http"
	"strconv"
	"strings"

	"github.com/google/uuid"
)

const maxImportRows = 1000

// The option columns hold up to six texts. How many a question uses depends on its type:
// the choices of a multiple choice or a scenario, the steps of a put in order question in
// the right order, or the pairs of a match question, each written as "left = right".
var optionColumns = []string{"option_a", "option_b", "option_c", "option_d", "option_e", "option_f"}

// importColumns are the columns of the template, in its order.
var importColumns = []string{
	"level", "type", "question",
	"option_a", "option_b", "option_c", "option_d", "option_e", "option_f",
	"correct", "explanation", "source", "source_ref", "office", "action", "difficulty",
	"subject", "source_quote",
}

// neededColumns are the columns a file cannot do without. The others may be left out.
var neededColumns = []string{"level", "type", "question", "option_a", "option_b", "correct", "explanation", "source"}

// templateNotes explain the columns in the template itself. Rows that start with # are skipped.
var templateNotes = []string{
	"# Rows that start with # are notes. They are not imported, so you can leave them in.",
	"# type: mcq, true_false, scenario, order, match, gap, odd_one_out or number.",
	"# mcq, gap, odd_one_out and number: fill option_a to option_d, and write the letter of the right one (A to D) in correct.",
	"# gap: a sentence with ____ where the missing words go. odd_one_out: the right option is the one that does not belong. number: four close years or numbers.",
	"# scenario: fill 2 to 4 options, and write the letter of the right one in correct.",
	"# true_false: write true or false in correct, and leave the options empty.",
	"# order: write the steps in the right order in option_a to option_f (3 to 6), and leave correct empty.",
	"# match: write 3 to 5 pairs as \"left = right\" in option_a to option_e, and leave correct empty.",
	"# source: the title of a source in the Sources library, exactly as it is written there. source_ref is the section or page.",
	"# office (optional): the name of an office in the Offices directory. action (optional): what the player can do now.",
	"# difficulty (optional): 1 to 5. Empty means 1.",
	"# subject (optional): the key or name of a subject area or topic, such as liberation_war. source_quote (optional): the passage of the source that proves the answer.",
}

var importTypes = map[string]QuestionType{
	"mcq":             Mcq,
	"multiple_choice": Mcq,
	"true_false":      TrueFalse,
	"true/false":      TrueFalse,
	"truefalse":       TrueFalse,
	"scenario":        Scenario,
	"order":           Order,
	"put_in_order":    Order,
	"match":           Match,
	"match_pairs":     Match,
	"gap":             Gap,
	"fill_the_gap":    Gap,
	"odd_one_out":     OddOneOut,
	"number":          Number,
	"year":            Number,
}

// The letters of the options, as they are written in English and in Bangla.
var optionLetters = map[string]int{
	"a": 0, "b": 1, "c": 2, "d": 3,
	"ক": 0, "খ": 1, "গ": 2, "ঘ": 3,
}

var truthWords = map[string]bool{
	"true": true, "t": true, "yes": true, "1": true, "সত্য": true, "হ্যাঁ": true,
	"false": false, "f": false, "no": false, "0": false, "মিথ্যা": false, "না": false,
}

var banglaDigits = strings.NewReplacer(
	"০", "0", "১", "1", "২", "2", "৩", "3", "৪", "4", "৫", "5", "৬", "6", "৭", "7", "৮", "8", "৯", "9",
)

var errInvalidImportFile = refusal{http.StatusUnprocessableEntity, "invalid_import_file"}

// importLookup is what the check needs to know about the content that exists.
// Names are keyed in lower case.
type importLookup struct {
	levels map[int]bool
	// By title and by link.
	sources map[string]uuid.UUID
	// The key of an office by its key and by both of its names.
	offices map[string]string
	// The key of a subject by its key and by both of its names.
	subjects map[string]string
	// The number of the question that already asks a text, keyed by sameText.
	prompts map[string]int32
}

type importResult struct {
	rowsRead int
	good     []QuestionInput
	problems []ImportProblem
}

// rowProblem is the first thing wrong with a row, and the column to fix it in.
type rowProblem struct {
	column string
	text   string
}

func problemIn(column, format string, args ...any) *rowProblem {
	return &rowProblem{column: column, text: fmt.Sprintf(format, args...)}
}

// importRow is one row of the file, read by the names of the header row.
type importRow struct {
	cells []string
	at    map[string]int
}

func (r importRow) get(column string) string {
	index, ok := r.at[column]
	if !ok || index >= len(r.cells) {
		return ""
	}
	return strings.TrimSpace(r.cells[index])
}

// checkImport reads the rows of an uploaded file. The first row that is not empty names
// the columns. Every later row is a question: it lands in good when a reviewer could
// look at it as it is, and in problems otherwise. The error says why a file cannot be
// used at all.
func checkImport(rows [][]string, known importLookup) (importResult, error) {
	var result importResult
	header := -1
	for i, row := range rows {
		if !isSkipped(row) {
			header = i
			break
		}
	}
	if header < 0 {
		return result, errInvalidImportFile.because("The file is empty.")
	}
	at := make(map[string]int, len(rows[header]))
	for i, name := range rows[header] {
		if name = columnName(name); name != "" {
			if _, seen := at[name]; !seen {
				at[name] = i
			}
		}
	}
	for _, needed := range neededColumns {
		if _, ok := at[needed]; !ok {
			return result, errInvalidImportFile.because(fmt.Sprintf("The file has no %q column. Start from the template.", needed))
		}
	}

	// The row in which a text was first asked in this file.
	asked := map[string]int{}
	for i := header + 1; i < len(rows); i++ {
		if isSkipped(rows[i]) {
			continue
		}
		result.rowsRead++
		if result.rowsRead > maxImportRows {
			return result, errInvalidImportFile.because("The file has more than 1,000 questions. Split it into smaller files.")
		}
		row, number := importRow{cells: rows[i], at: at}, i+1
		input, problem := readImportRow(row, known)
		if problem == nil {
			text := sameText(input.PromptBn)
			if existing, ok := known.prompts[text]; ok {
				problem = problemIn("question", "Same as an existing question (Q-%d)", existing)
			} else if first, ok := asked[text]; ok {
				problem = problemIn("question", "Same as row %d", first)
			} else {
				asked[text] = number
			}
		}
		if problem != nil {
			result.problems = append(result.problems, ImportProblem{
				Row: number, Question: row.get("question"), Problem: problem.text, Column: problem.column,
			})
			continue
		}
		result.good = append(result.good, input)
	}
	return result, nil
}

// readImportRow turns a row into a question, or says the first thing wrong with it.
func readImportRow(row importRow, known importLookup) (QuestionInput, *rowProblem) {
	input := QuestionInput{Options: []QuestionOption{}, Steps: []string{}, Pairs: []QuestionPair{}, Difficulty: 1}

	input.PromptBn = row.get("question")
	if input.PromptBn == "" {
		return input, problemIn("question", "Question is empty")
	}
	if !within(input.PromptBn, promptMax) {
		return input, problemIn("question", "Question is longer than %d characters", promptMax)
	}

	level, ok := wholeNumber(row.get("level"))
	if !ok {
		return input, problemIn("level", "Level is not a number")
	}
	if !known.levels[level] {
		return input, problemIn("level", "Level %d does not exist", level)
	}
	input.LevelNumber = level

	kind, ok := importTypes[columnName(row.get("type"))]
	if !ok {
		return input, problemIn("type", "Unknown question type %q", row.get("type"))
	}
	input.Type = kind
	if problem := readImportContent(row, &input); problem != nil {
		return input, problem
	}

	input.ExplanationBn = row.get("explanation")
	if input.ExplanationBn == "" {
		return input, problemIn("explanation", "Explanation is empty")
	}
	if !within(input.ExplanationBn, explanationMax) {
		return input, problemIn("explanation", "Explanation is longer than %d characters", explanationMax)
	}

	source := row.get("source")
	if source == "" {
		return input, problemIn("source", "No official source given")
	}
	sourceID, ok := known.sources[strings.ToLower(source)]
	if !ok {
		return input, problemIn("source", "Source is not in the sources library")
	}
	input.SourceId = &sourceID
	if input.SourceRef = row.get("source_ref"); !within(input.SourceRef, sourceRefMax) {
		return input, problemIn("source_ref", "Source reference is longer than %d characters", sourceRefMax)
	}

	if office := row.get("office"); office != "" {
		key, ok := known.offices[strings.ToLower(office)]
		if !ok {
			return input, problemIn("office", "Office is not in the offices directory")
		}
		input.OfficeKey = &key
	}
	if subject := row.get("subject"); subject != "" {
		key, ok := known.subjects[strings.ToLower(subject)]
		if !ok {
			return input, problemIn("subject", "Subject is not one of the subject areas or topics")
		}
		input.SubjectKey = &key
	}
	if input.SourceQuote = row.get("source_quote"); !within(input.SourceQuote, sourceQuoteMax) {
		return input, problemIn("source_quote", "Source quote is longer than %d characters", sourceQuoteMax)
	}
	if input.ActionBn = row.get("action"); !within(input.ActionBn, actionMax) {
		return input, problemIn("action", "Action is longer than %d characters", actionMax)
	}
	if difficulty := row.get("difficulty"); difficulty != "" {
		input.Difficulty, ok = wholeNumber(difficulty)
		if !ok || input.Difficulty < 1 || input.Difficulty > maxQuestionDifficulty {
			return input, problemIn("difficulty", "Difficulty must be 1 to %d", maxQuestionDifficulty)
		}
	}

	// The same checks the editor runs, in case a rule is added there and forgotten here.
	clean, ok := cleanQuestion(input)
	if !ok {
		return input, problemIn("question", "This row cannot be read")
	}
	if missing := missingForReview(clean.explanation, clean.sourceID, clean.content); missing != "" {
		return input, problemIn("question", "%s", missing)
	}
	return input, nil
}

// readImportContent reads the option columns and the correct column as the type needs them.
func readImportContent(row importRow, input *QuestionInput) *rowProblem {
	texts := make([]string, 0, len(optionColumns))
	for _, column := range optionColumns {
		texts = append(texts, row.get(column))
	}
	for len(texts) > 0 && texts[len(texts)-1] == "" {
		texts = texts[:len(texts)-1]
	}
	correct := row.get("correct")

	if input.Type == TrueFalse {
		answer, ok := truthWords[strings.ToLower(correct)]
		if !ok {
			return problemIn("correct", "Correct answer must be true or false")
		}
		input.Options = []QuestionOption{
			{TextBn: trueFalseTexts[0], Correct: answer},
			{TextBn: trueFalseTexts[1], Correct: !answer},
		}
		return nil
	}

	for i, text := range texts {
		if text == "" {
			return problemIn(optionColumns[i], "This column is empty, but a later one is filled")
		}
	}
	switch input.Type {
	case Order:
		if len(texts) < minSteps {
			return problemIn(optionColumns[len(texts)], "Only %d steps; put in order needs at least %d", len(texts), minSteps)
		}
		if problem := checkTexts(texts, stepMax, "step"); problem != nil {
			return problem
		}
		input.Steps = texts

	case Match:
		if len(texts) < minPairs {
			return problemIn(optionColumns[len(texts)], "Only %d pairs; match needs at least %d", len(texts), minPairs)
		}
		if len(texts) > maxPairs {
			return problemIn(optionColumns[maxPairs], "Match takes up to %d pairs", maxPairs)
		}
		lefts, rights := make([]string, 0, len(texts)), make([]string, 0, len(texts))
		for i, text := range texts {
			left, right, found := strings.Cut(text, "=")
			left, right = strings.TrimSpace(left), strings.TrimSpace(right)
			if !found || left == "" || right == "" {
				return problemIn(optionColumns[i], `Write the pair as "left = right"`)
			}
			lefts, rights = append(lefts, left), append(rights, right)
			input.Pairs = append(input.Pairs, QuestionPair{LeftBn: left, RightBn: right})
		}
		for _, side := range [][]string{lefts, rights} {
			if problem := checkTexts(side, pairMax, "pair"); problem != nil {
				return problem
			}
		}

	default:
		name, fewest := "multiple choice", mcqOptions
		if input.Type == Scenario {
			name, fewest = "a scenario", scenarioMinOptions
		}
		if len(texts) < fewest {
			return problemIn(optionColumns[len(texts)], "Only %d options; %s needs %d", len(texts), name, fewest)
		}
		if len(texts) > maxOptions {
			return problemIn(optionColumns[maxOptions], "Too many options; %s takes %d", name, maxOptions)
		}
		if problem := checkTexts(texts, optionMax, "option"); problem != nil {
			return problem
		}
		if correct == "" {
			return problemIn("correct", "Correct answer is missing")
		}
		picked, ok := optionLetters[strings.ToLower(correct)]
		if !ok || picked >= len(texts) {
			return problemIn("correct", "Correct answer %q is not one of the options", correct)
		}
		for i, text := range texts {
			input.Options = append(input.Options, QuestionOption{TextBn: text, Correct: i == picked})
		}
	}
	return nil
}

// checkTexts finds a text that is too long or written twice.
func checkTexts(texts []string, maxLength int, what string) *rowProblem {
	seen := make(map[string]bool, len(texts))
	for i, text := range texts {
		if !within(text, maxLength) {
			return problemIn(optionColumns[i], "This %s is longer than %d characters", what, maxLength)
		}
		if seen[text] {
			return problemIn(optionColumns[i], "Same text as another %s", what)
		}
		seen[text] = true
	}
	return nil
}

// isSkipped tells whether a row is empty or a note, which starts with #.
func isSkipped(row []string) bool {
	for _, cell := range row {
		if cell = strings.TrimSpace(cell); cell != "" {
			return strings.HasPrefix(cell, "#")
		}
	}
	return true
}

// columnName makes "Option A" and "option-a" the same as "option_a".
func columnName(name string) string {
	name = strings.ToLower(strings.TrimSpace(name))
	return strings.NewReplacer(" ", "_", "-", "_").Replace(name)
}

// wholeNumber reads a number in English or Bangla digits. A spreadsheet may write 21 as 21.0.
func wholeNumber(text string) (int, bool) {
	text = strings.TrimSuffix(banglaDigits.Replace(text), ".0")
	number, err := strconv.Atoi(text)
	return number, err == nil
}

// sameText is what two question texts share when they ask the same thing:
// the words in lower case, without the spacing and the closing mark.
func sameText(prompt string) string {
	words := strings.Join(strings.Fields(strings.ToLower(prompt)), " ")
	return strings.TrimRight(words, " ?।!.")
}
