// Package aidraft asks an AI model to draft quiz questions from the text of an official
// source. A draft is only a suggestion: a team member keeps or discards it, and a kept
// draft still goes through the review queue like every other question.
package aidraft

import (
	"context"
	"errors"
)

var (
	// ErrRefused means the model declined to write the questions.
	ErrRefused = errors.New("aidraft: the model declined the request")
	// ErrCutOff means the answer was longer than the model may write in one go.
	ErrCutOff = errors.New("aidraft: the answer was cut off")
	// ErrUnreadable means the model answered with something that is not the agreed shape.
	ErrUnreadable = errors.New("aidraft: the answer cannot be read")
)

// Request says what to draft and from which text.
type Request struct {
	SourceTitle string
	// SourceText is the whole text of the source, as pasted into the sources library.
	SourceText string
	// Section narrows the drafts to a part of the source, such as "অধ্যায় ৪: নামজারি".
	// Empty means the whole text.
	Section    string
	LevelTitle string
	// Types holds the wanted kinds of question: mcq, true_false, scenario, order, match, gap, odd_one_out, number.
	Types []string
	Count int
}

// Draft is one question as the model wrote it. Nothing in it has been checked yet.
type Draft struct {
	Type          string   `json:"type"`
	PromptBn      string   `json:"prompt_bn"`
	Options       []Option `json:"options"`
	Steps         []string `json:"steps"`
	Pairs         []Pair   `json:"pairs"`
	ExplanationBn string   `json:"explanation_bn"`
	ActionBn      string   `json:"action_bn"`
	// SourceRef is where in the source the answer stands, such as a section or a page.
	SourceRef string `json:"source_ref"`
	// SourceQuote is the passage of the source that proves the answer, word for word.
	SourceQuote string `json:"source_quote"`
	Difficulty  int    `json:"difficulty"`
}

type Option struct {
	TextBn  string `json:"text_bn"`
	Correct bool   `json:"correct"`
}

type Pair struct {
	LeftBn  string `json:"left_bn"`
	RightBn string `json:"right_bn"`
}

// Drafter writes question drafts. The real one calls the Claude API; tests use their own.
type Drafter interface {
	Draft(ctx context.Context, req Request) ([]Draft, error)
}
