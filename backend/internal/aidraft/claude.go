package aidraft

import (
	"context"
	"encoding/json"
	"fmt"
	"sort"
	"strings"

	"github.com/anthropics/anthropic-sdk-go/v2"
	"github.com/anthropics/anthropic-sdk-go/v2/option"
)

// DefaultModel is the model that writes the drafts unless another one is configured.
const DefaultModel = "claude-opus-5-5"

// Room for the largest batch of drafts. Bangla text takes several tokens a word.
const maxAnswerTokens = 32000

// The models for which the API can hand a declined request to another model by itself.
var modelsWithFallback = map[string]bool{
	"claude-opus-5-5":   true,
	"claude-opus-5":     true,
	"claude-sonnet-5-5": true,
	"claude-fable-5-2":  true,
	"claude-fable-5-1":  true,
}

// instructions is the fixed part of every request. It tells the model who reads the
// questions and why each rule is there, so it can judge the cases the rules do not name.
const instructions = `You draft quiz questions for দেশ বুঝি (Desh Bujhi), a Bangla quiz game that teaches ordinary people in Bangladesh how their laws and government offices work: which office does what, which helpline to call, what a citizen is entitled to.

A team member gives you the text of one official source. Your drafts go to that team member, who keeps or discards each one, and every kept draft is then checked against the source by a human reviewer before any player sees it. Your job is to hand them drafts that are accurate and quick to check.

What makes a good draft:

- It rests only on what the source text says. Players act on these answers in real life, so a fact you remember from elsewhere, or a detail the text does not state, does not belong in a question. If the text supports fewer questions than were asked for, write fewer.
- source_quote holds the passage that proves the answer, copied from the source text character for character, one or two sentences long. The tool looks the quote up in the text and warns the reviewer when it is not there, so do not shorten, translate or tidy it. source_ref says where the passage stands, such as the section, article or page number, when the text shows one, and is empty otherwise.
- It is written in plain, everyday Bangla that someone with a secondary-school education reads easily. Legal terms are explained or replaced by the words people use.
- It is neutral. No political party, no religious slant, no opinion about whether a law is good.
- It asks about something useful to know, not a trivial detail such as the year an act was numbered, unless the detail matters to a citizen.
- Each question asks something different. Do not ask the same fact twice in other words.

The kinds of question, in the "type" field:

- mcq: a question with exactly 4 options, of which exactly one is correct. The wrong options are plausible and about as long as the right one, and none is a joke or "all of the above".
- true_false: a statement that is clearly true or clearly false by the source. "options" holds exactly two entries, "সত্য" and then "মিথ্যা", with the right one marked correct.
- scenario: a short situation from everyday life ("রহিম সাহেবের ...") followed by what the person should do or where to go, with 2 to 4 options and exactly one correct.
- order: a process whose steps the source gives in order. "steps" holds 3 to 6 steps in the correct order, and the prompt asks the player to arrange them.
- match: "pairs" holds 3 to 5 pairs that belong together, such as a task and its office. No text appears on the same side twice.
- gap: a sentence from or close to the source with "____" where a word or phrase is missing, and exactly 4 options for the gap, one correct.
- odd_one_out: the prompt asks which one does not belong, such as which is not a constitutional body. Exactly 4 options; the correct one is the one that does not belong.
- number: the answer is a year, date or number stated in the source. Exactly 4 options that are close to each other, one correct.

Fields that do not belong to the type stay empty lists: "steps" and "pairs" for mcq, true_false, scenario, gap, odd_one_out and number; "options" and "pairs" for order; "options" and "steps" for match.

The other fields:

- prompt_bn: the question itself, at most 500 characters.
- explanation_bn: one to three sentences on why the answer is right, shown to the player after the round. At most 1000 characters.
- action_bn: what the player can do with this knowledge now, such as which number to call, in at most 200 characters. Only when the source gives it. Otherwise empty.
- difficulty: 1 for what most people already know, up to 5 for what needs careful reading of the source.
- An option or a step is at most 200 characters, a side of a pair at most 120.

Spread the questions evenly over the kinds that were asked for, as far as the source allows.`

// Claude drafts questions with the Claude API.
type Claude struct {
	client anthropic.Client
	model  string
}

var _ Drafter = (*Claude)(nil)

// NewClaude builds the drafter. model may be empty, which means DefaultModel.
func NewClaude(apiKey, model string) *Claude {
	if model == "" {
		model = DefaultModel
	}
	return &Claude{client: anthropic.NewClient(option.WithAPIKey(apiKey)), model: model}
}

func (c *Claude) Draft(ctx context.Context, req Request) ([]Draft, error) {
	// The source comes first and is marked for the cache: a member often drafts from the
	// same source several times in a row, and only the short request after it changes.
	source := anthropic.NewBetaTextBlock(
		fmt.Sprintf("<source title=%q>\n%s\n</source>", req.SourceTitle, req.SourceText),
	)
	source.OfText.CacheControl = anthropic.NewBetaCacheControlEphemeralParam()

	params := anthropic.BetaMessageNewParams{
		Model:     c.model,
		MaxTokens: maxAnswerTokens,
		System:    []anthropic.BetaTextBlockParam{{Text: instructions}},
		Messages: []anthropic.BetaMessageParam{
			anthropic.NewBetaUserMessage(source, anthropic.NewBetaTextBlock(task(req))),
		},
		OutputConfig: anthropic.BetaOutputConfigParam{
			// Questions about the law repay careful work more than they cost.
			Effort: anthropic.BetaOutputConfigEffortHigh,
			Format: anthropic.BetaJSONOutputFormatParam{Schema: answerSchema},
		},
	}
	if modelsWithFallback[c.model] {
		// A request the model declines by mistake is answered by another model in the same call.
		params.Betas = []anthropic.AnthropicBeta{anthropic.AnthropicBetaServerSideFallback2026_07_01}
		params.Fallbacks = anthropic.BetaFallbacksParamOfDefault()
	}

	// Streamed, because a long answer takes longer than a plain request may wait.
	stream := c.client.Beta.Messages.NewStreaming(ctx, params)
	var message anthropic.BetaMessage
	for stream.Next() {
		if err := message.Accumulate(stream.Current()); err != nil {
			return nil, fmt.Errorf("aidraft: read the answer: %w", err)
		}
	}
	if err := stream.Err(); err != nil {
		return nil, fmt.Errorf("aidraft: ask the model: %w", err)
	}

	switch message.StopReason {
	case anthropic.BetaStopReasonRefusal:
		return nil, ErrRefused
	case anthropic.BetaStopReasonMaxTokens:
		return nil, ErrCutOff
	}
	var text strings.Builder
	for _, block := range message.Content {
		if written, ok := block.AsAny().(anthropic.BetaTextBlock); ok {
			text.WriteString(written.Text)
		}
	}
	var answer struct {
		Questions []Draft `json:"questions"`
	}
	if err := json.Unmarshal([]byte(text.String()), &answer); err != nil {
		return nil, ErrUnreadable
	}
	return answer.Questions, nil
}

// task is the part of the request that changes from run to run.
func task(req Request) string {
	var b strings.Builder
	fmt.Fprintf(&b, "Draft %d questions from the source above.\n", req.Count)
	fmt.Fprintf(&b, "Kinds of question to write: %s.\n", strings.Join(req.Types, ", "))
	if req.LevelTitle != "" {
		fmt.Fprintf(&b, "They are for the level of the game called %q, so stay with what fits that topic.\n", req.LevelTitle)
	}
	if req.Section != "" {
		fmt.Fprintf(&b, "Use only this part of the source: %s\n", req.Section)
	}
	return b.String()
}

// answerSchema is the shape the model must answer in. Lengths and counts are checked
// afterwards in code, as the schema language of the API does not carry them.
var answerSchema = object(map[string]any{
	"questions": list(object(map[string]any{
		"type":           map[string]any{"type": "string", "enum": []string{"mcq", "true_false", "scenario", "order", "match", "gap", "odd_one_out", "number"}},
		"prompt_bn":      textField,
		"options":        list(object(map[string]any{"text_bn": textField, "correct": map[string]any{"type": "boolean"}})),
		"steps":          list(textField),
		"pairs":          list(object(map[string]any{"left_bn": textField, "right_bn": textField})),
		"explanation_bn": textField,
		"action_bn":      textField,
		"source_ref":     textField,
		"source_quote":   textField,
		"difficulty":     map[string]any{"type": "integer"},
	})),
})

var textField = map[string]any{"type": "string"}

func list(items map[string]any) map[string]any {
	return map[string]any{"type": "array", "items": items}
}

// object describes an object in which every listed field must be present and no other may be.
func object(fields map[string]any) map[string]any {
	names := make([]string, 0, len(fields))
	for name := range fields {
		names = append(names, name)
	}
	// Sorted, so that every request carries the same bytes and the cache can match them.
	sort.Strings(names)
	return map[string]any{"type": "object", "properties": fields, "required": names, "additionalProperties": false}
}
