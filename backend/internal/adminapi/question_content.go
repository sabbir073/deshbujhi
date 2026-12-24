package adminapi

import (
	"encoding/json"
	"strings"
	"unicode/utf8"

	"github.com/google/uuid"
	openapi_types "github.com/oapi-codegen/runtime/types"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	promptMax      = 500
	explanationMax = 1000
	actionMax      = 200
	optionMax      = 200
	stepMax        = 200
	pairMax        = 120
	sourceRefMax   = 200
	sourceQuoteMax = 1000
	areaNoteMax    = 200
	reviewNoteMax  = 500

	mcqOptions         = 4
	scenarioMinOptions = 2
	maxOptions         = 4
	minSteps           = 3
	maxSteps           = 6
	minPairs           = 3
	maxPairs           = 5

	maxQuestionDifficulty = 5
)

// The two options of a true or false question are always these, in this order.
var trueFalseTexts = [2]string{"সত্য", "মিথ্যা"}

// questionContent is the part of a question that depends on its type:
// options to pick from, steps to put in order, or pairs to match.
type questionContent struct {
	kind    store.QuestionType
	options []QuestionOption
	steps   []string
	pairs   []QuestionPair
}

// actionCard is how the "what to do now" line of a question is stored.
type actionCard struct {
	TextBn string `json:"text_bn"`
}

func encodeAction(text string) []byte {
	if text == "" {
		return nil
	}
	encoded, _ := json.Marshal(actionCard{TextBn: text})
	return encoded
}

func decodeAction(stored []byte) string {
	var card actionCard
	if len(stored) == 0 || json.Unmarshal(stored, &card) != nil {
		return ""
	}
	return card.TextBn
}

// itemRow is one stored row of a question: an option, a step or half of a pair.
type itemRow struct {
	text            string
	sortOrder       int16
	isCorrect       bool
	correctPosition *int16
	pairKey         *int16
	pairSide        *store.PairSide
}

// rows lays the content out as the rows the game reads.
func (c questionContent) rows() []itemRow {
	var rows []itemRow
	switch c.kind {
	case store.QuestionTypeOrder:
		for i, step := range c.steps {
			position := int16(i + 1)
			rows = append(rows, itemRow{text: step, sortOrder: position, correctPosition: &position})
		}
	case store.QuestionTypeMatch:
		left, right := store.PairSideLeft, store.PairSideRight
		for i, pair := range c.pairs {
			key := int16(i + 1)
			rows = append(rows, itemRow{text: pair.LeftBn, sortOrder: key, pairKey: &key, pairSide: &left})
		}
		for i, pair := range c.pairs {
			key := int16(i + 1)
			rows = append(rows, itemRow{text: pair.RightBn, sortOrder: int16(len(c.pairs)) + key, pairKey: &key, pairSide: &right})
		}
	default:
		for i, option := range c.options {
			rows = append(rows, itemRow{text: option.TextBn, sortOrder: int16(i + 1), isCorrect: option.Correct})
		}
	}
	return rows
}

// contentOf reads the stored rows of a question back into its content.
// The rows come sorted by sort_order, which is also the order of steps and pairs.
func contentOf(kind store.QuestionType, items []store.QuestionItem) questionContent {
	content := questionContent{kind: kind, options: []QuestionOption{}, steps: []string{}, pairs: []QuestionPair{}}
	switch kind {
	case store.QuestionTypeOrder:
		for _, item := range items {
			content.steps = append(content.steps, item.TextBn)
		}
	case store.QuestionTypeMatch:
		rights := map[int16]string{}
		for _, item := range items {
			if item.PairKey != nil && item.PairSide != nil && *item.PairSide == store.PairSideRight {
				rights[*item.PairKey] = item.TextBn
			}
		}
		for _, item := range items {
			if item.PairKey != nil && item.PairSide != nil && *item.PairSide == store.PairSideLeft {
				content.pairs = append(content.pairs, QuestionPair{LeftBn: item.TextBn, RightBn: rights[*item.PairKey]})
			}
		}
	default:
		for _, item := range items {
			content.options = append(content.options, QuestionOption{TextBn: item.TextBn, Correct: item.IsCorrect})
		}
	}
	return content
}

// questionInput is a question as the editor sends it, trimmed and checked.
type questionInput struct {
	// levelNumber is 0 for a question of a special day, which has an eventKey instead.
	levelNumber int32
	eventKey    *string
	promptBn    string
	promptEn    string
	explanation string
	action      string
	content     questionContent
	difficulty  int16
	sourceID    *uuid.UUID
	sourceRef   string
	sourceQuote string
	officeKey   *string
	subjectKey  *string
	areaNote    string
	checkedOn   *openapi_types.Date
}

// cleanQuestion trims a question and checks that it can be saved as a draft.
// A draft may be unfinished, but it must have a question text and may not hold more
// than its type allows.
func cleanQuestion(req QuestionInput) (questionInput, bool) {
	input := questionInput{
		levelNumber: int32(req.LevelNumber),
		promptBn:    strings.TrimSpace(req.PromptBn),
		promptEn:    strings.TrimSpace(req.PromptEn),
		explanation: strings.TrimSpace(req.ExplanationBn),
		action:      strings.TrimSpace(req.ActionBn),
		difficulty:  int16(req.Difficulty),
		sourceID:    req.SourceId,
		sourceRef:   strings.TrimSpace(req.SourceRef),
		sourceQuote: strings.TrimSpace(req.SourceQuote),
		areaNote:    strings.TrimSpace(req.AreaNote),
		checkedOn:   req.CheckedOn,
	}
	if req.OfficeKey != nil && strings.TrimSpace(*req.OfficeKey) != "" {
		key := strings.TrimSpace(*req.OfficeKey)
		input.officeKey = &key
	}

	if req.SubjectKey != nil && strings.TrimSpace(*req.SubjectKey) != "" {
		key := strings.TrimSpace(*req.SubjectKey)
		input.subjectKey = &key
	}

	if req.EventKey != nil && strings.TrimSpace(*req.EventKey) != "" {
		key := strings.TrimSpace(*req.EventKey)
		input.eventKey = &key
	}

	kind := store.QuestionType(req.Type)
	if !req.Type.Valid() {
		return input, false
	}
	content, ok := cleanContent(kind, req)
	if !ok {
		return input, false
	}
	input.content = content

	// A question belongs to a level or to a special day, never to both.
	fits := (req.LevelNumber >= 1) != (input.eventKey != nil) && req.LevelNumber >= 0 &&
		req.Difficulty >= 1 && req.Difficulty <= maxQuestionDifficulty &&
		input.promptBn != "" && within(input.promptBn, promptMax) &&
		within(input.promptEn, promptMax) &&
		within(input.explanation, explanationMax) &&
		within(input.action, actionMax) &&
		within(input.sourceRef, sourceRefMax) &&
		within(input.sourceQuote, sourceQuoteMax) &&
		within(input.areaNote, areaNoteMax)
	return input, fits
}

// cleanContent keeps the part of the request that belongs to the type and drops the rest.
func cleanContent(kind store.QuestionType, req QuestionInput) (questionContent, bool) {
	content := questionContent{kind: kind, options: []QuestionOption{}, steps: []string{}, pairs: []QuestionPair{}}
	switch kind {
	case store.QuestionTypeOrder:
		if len(req.Steps) > maxSteps {
			return content, false
		}
		for _, step := range req.Steps {
			step = strings.TrimSpace(step)
			if !within(step, stepMax) {
				return content, false
			}
			content.steps = append(content.steps, step)
		}
	case store.QuestionTypeMatch:
		if len(req.Pairs) > maxPairs {
			return content, false
		}
		for _, pair := range req.Pairs {
			pair = QuestionPair{LeftBn: strings.TrimSpace(pair.LeftBn), RightBn: strings.TrimSpace(pair.RightBn)}
			if !within(pair.LeftBn, pairMax) || !within(pair.RightBn, pairMax) {
				return content, false
			}
			content.pairs = append(content.pairs, pair)
		}
	default:
		if len(req.Options) > maxOptions || (kind == store.QuestionTypeTrueFalse && len(req.Options) != len(trueFalseTexts)) {
			return content, false
		}
		correct := 0
		for i, option := range req.Options {
			option.TextBn = strings.TrimSpace(option.TextBn)
			if kind == store.QuestionTypeTrueFalse {
				option.TextBn = trueFalseTexts[i]
			}
			if !within(option.TextBn, optionMax) {
				return content, false
			}
			if option.Correct {
				correct++
			}
			content.options = append(content.options, option)
		}
		if correct > 1 {
			return content, false
		}
	}
	return content, true
}

// missingForReview says in one sentence what a question still needs before a reviewer
// can look at it. It is empty when the question is finished.
func missingForReview(explanation string, sourceID *uuid.UUID, content questionContent) string {
	if explanation == "" {
		return "Write the explanation."
	}
	if sourceID == nil {
		return "Pick the official source."
	}
	switch content.kind {
	case store.QuestionTypeOrder:
		if len(content.steps) < minSteps || hasEmpty(content.steps) {
			return "A put in order question needs at least 3 steps, and none may be empty."
		}
		if hasDouble(content.steps) {
			return "Two steps are the same."
		}
	case store.QuestionTypeMatch:
		lefts, rights := make([]string, 0, len(content.pairs)), make([]string, 0, len(content.pairs))
		for _, pair := range content.pairs {
			lefts, rights = append(lefts, pair.LeftBn), append(rights, pair.RightBn)
		}
		if len(content.pairs) < minPairs || hasEmpty(lefts) || hasEmpty(rights) {
			return "A match question needs at least 3 pairs, and both sides of each filled in."
		}
		if hasDouble(lefts) || hasDouble(rights) {
			return "Two pairs share the same text."
		}
	default:
		texts := make([]string, 0, len(content.options))
		correct := 0
		for _, option := range content.options {
			texts = append(texts, option.TextBn)
			if option.Correct {
				correct++
			}
		}
		if hasFourOptions(content.kind) && len(texts) != mcqOptions {
			return "This type of question needs 4 options."
		}
		if len(texts) < scenarioMinOptions {
			return "Add at least 2 options."
		}
		if hasEmpty(texts) {
			return "Fill in every option."
		}
		if hasDouble(texts) {
			return "Two options are the same."
		}
		if correct != 1 {
			return "Mark the correct option."
		}
	}
	return ""
}

func within(text string, maxLength int) bool { return utf8.RuneCountInString(text) <= maxLength }

func hasEmpty(texts []string) bool {
	for _, text := range texts {
		if text == "" {
			return true
		}
	}
	return false
}

func hasDouble(texts []string) bool {
	seen := make(map[string]bool, len(texts))
	for _, text := range texts {
		if seen[text] {
			return true
		}
		seen[text] = true
	}
	return false
}

// hasFourOptions says whether a type always shows four options: a multiple choice, a gap
// in a sentence, the odd one out, and a year or number.
func hasFourOptions(kind store.QuestionType) bool {
	switch kind {
	case store.QuestionTypeMcq, store.QuestionTypeGap, store.QuestionTypeOddOneOut, store.QuestionTypeNumber:
		return true
	}
	return false
}
