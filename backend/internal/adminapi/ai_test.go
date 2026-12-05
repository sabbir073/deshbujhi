package adminapi

import (
	"context"
	"net/http"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/sabbir073/deshbujhi/backend/internal/aidraft"
)

// fakeDrafter stands in for the model. It answers with what the test gave it and
// remembers what it was asked. When hold is set, it waits until the test lets it go.
type fakeDrafter struct {
	mu      sync.Mutex
	answer  []aidraft.Draft
	err     error
	hold    chan struct{}
	started chan struct{}
	asked   []aidraft.Request
}

func (f *fakeDrafter) Draft(ctx context.Context, req aidraft.Request) ([]aidraft.Draft, error) {
	f.mu.Lock()
	f.asked = append(f.asked, req)
	answer, err, hold, started := f.answer, f.err, f.hold, f.started
	f.mu.Unlock()
	if started != nil {
		started <- struct{}{}
	}
	if hold != nil {
		select {
		case <-hold:
		case <-ctx.Done():
			return nil, ctx.Err()
		}
	}
	return answer, err
}

func (f *fakeDrafter) set(change func(f *fakeDrafter)) {
	f.mu.Lock()
	defer f.mu.Unlock()
	change(f)
}

const landText = "অধ্যায় ৪: নামজারি\nনামজারির আবেদন সহকারী কমিশনার (ভূমি)-এর   অফিসে করতে হয়।\nঅনলাইনেও আবেদন করা যায়।"

func modelDrafts() []aidraft.Draft {
	return []aidraft.Draft{
		{
			Type:     "mcq",
			PromptBn: "নামজারির আবেদন কোথায় করতে হয়?",
			Options: []aidraft.Option{
				{TextBn: "জেলা জজ আদালতে"}, {TextBn: "উপজেলা ভূমি অফিসে", Correct: true}, {TextBn: "ইউনিয়ন পরিষদে"}, {TextBn: "থানায়"},
			},
			ExplanationBn: "নামজারির আবেদন সহকারী কমিশনার (ভূমি)-এর অফিসে করতে হয়।",
			SourceRef:     "অধ্যায় ৪",
			SourceQuote:   "নামজারির আবেদন সহকারী কমিশনার (ভূমি)-এর অফিসে করতে হয়।",
			Difficulty:    9,
		},
		{
			Type:          "true_false",
			PromptBn:      "নামজারির আবেদন অনলাইনে করা যায়।",
			Options:       []aidraft.Option{{TextBn: "সত্য", Correct: true}, {TextBn: "মিথ্যা"}},
			ExplanationBn: "অনলাইনেও আবেদন করা যায়।",
			SourceQuote:   "এই বাক্যটি সোর্সে নেই।",
			Difficulty:    1,
		},
		// More options than a multiple choice question may have: this one is left out.
		{
			Type:     "mcq",
			PromptBn: "ভাঙা খসড়া",
			Options:  []aidraft.Option{{TextBn: "ক"}, {TextBn: "খ"}, {TextBn: "গ"}, {TextBn: "ঘ"}, {TextBn: "ঙ"}},
		},
		{Type: "essay", PromptBn: "রচনা লিখুন"},
		{
			Type:          "order",
			PromptBn:      "নামজারির ধাপগুলো সাজান",
			Steps:         []string{"আবেদন", "শুনানি"},
			ExplanationBn: "ধাপগুলো এই ক্রমে হয়।",
			Difficulty:    2,
		},
	}
}

func TestAiDrafts(t *testing.T) {
	drafter := &fakeDrafter{answer: modelDrafts()}
	env := newTestEnv(t, Options{Drafter: drafter})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "other", "editor")
	env.addMember(t, "reviewer", "reviewer")
	editor := env.signIn(t, "editor")
	reviewer := env.signIn(t, "reviewer")

	level := LevelInput{TitleBn: "ভূমি ও সম্পত্তি", TitleEn: "Land", Difficulty: 2, Topic: State}
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", level), http.StatusCreated, "")
	var source, empty Source
	editor.do(t, http.MethodPost, "/admin/v1/sources",
		SourceInput{TitleBn: "ভূমি ব্যবস্থাপনা ম্যানুয়াল", Kind: Act, BodyText: new(landText)}).decode(t, &source)
	editor.do(t, http.MethodPost, "/admin/v1/sources", SourceInput{TitleBn: "খালি সোর্স", Kind: Act}).decode(t, &empty)

	request := AiDraftRequest{
		SourceId: source.Id, Section: " অধ্যায় ৪: নামজারি ", LevelNumber: 1, Types: []QuestionType{Mcq, TrueFalse, Mcq, Order}, Count: 3,
	}
	board := func(t *testing.T, b *browser) AiDraftBoard {
		t.Helper()
		var shown AiDraftBoard
		res := b.do(t, http.MethodGet, "/admin/v1/ai-drafts", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &shown)
		return shown
	}

	t.Run("requests that cannot run are refused", func(t *testing.T) {
		if shown := board(t, editor); !shown.Available || shown.Run != nil || len(shown.Drafts) != 0 {
			t.Errorf("empty board = %+v", shown)
		}
		expect(t, reviewer.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusForbidden, "not_allowed")

		bad := request
		bad.Count = 21
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", bad), http.StatusUnprocessableEntity, "invalid_ai_request")
		bad = request
		bad.Types = []QuestionType{}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", bad), http.StatusUnprocessableEntity, "invalid_ai_request")
		bad = request
		bad.LevelNumber = 9
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", bad), http.StatusUnprocessableEntity, "invalid_ai_request")
		bad = request
		bad.SourceId = empty.Id
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", bad), http.StatusUnprocessableEntity, "source_has_no_text")
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/send", nil), http.StatusUnprocessableEntity, "nothing_kept")
		if len(drafter.asked) != 0 {
			t.Errorf("the model was asked %d times", len(drafter.asked))
		}
	})

	t.Run("a run shows as running until the model answered", func(t *testing.T) {
		hold, started := make(chan struct{}), make(chan struct{}, 1)
		drafter.set(func(f *fakeDrafter) { f.hold, f.started = hold, started })

		var shown AiDraftBoard
		res := editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request)
		expect(t, res, http.StatusAccepted, "")
		res.decode(t, &shown)
		if shown.Run == nil || shown.Run.Status != AiDraftRunStatusRunning || shown.Run.Count != 3 || len(shown.Run.Types) != 3 ||
			shown.Run.Section != "অধ্যায় ৪: নামজারি" || shown.Run.SourceId != source.Id || shown.Run.LevelNumber != 1 {
			t.Fatalf("started board = %+v", shown.Run)
		}
		<-started
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusConflict, "ai_draft_running")

		close(hold)
		env.server.Wait()
		drafter.set(func(f *fakeDrafter) { f.hold, f.started = nil, nil })

		asked := drafter.asked[0]
		if asked.SourceText != landText || asked.SourceTitle != "ভূমি ব্যবস্থাপনা ম্যানুয়াল" || asked.LevelTitle != "ভূমি ও সম্পত্তি" ||
			asked.Section != "অধ্যায় ৪: নামজারি" || asked.Count != 3 || strings.Join(asked.Types, ",") != "mcq,true_false,order" {
			t.Errorf("the model was asked %+v", asked)
		}
	})

	var drafts []AiDraft
	t.Run("the usable drafts wait for a decision", func(t *testing.T) {
		shown := board(t, editor)
		drafts = shown.Drafts
		if shown.Run.Status != AiDraftRunStatusDone || shown.Run.FinishedAt == nil || len(drafts) != 3 {
			t.Fatalf("board after the run = %+v with %d drafts", shown.Run, len(drafts))
		}
		first, second := drafts[0], drafts[1]
		if first.Decision != Open || !first.QuoteFound || first.Question.Difficulty != 5 || first.Question.LevelNumber != 1 ||
			first.Question.SourceId == nil || *first.Question.SourceId != source.Id || !first.Question.Options[1].Correct ||
			first.Question.SourceRef != "অধ্যায় ৪" {
			t.Errorf("first draft = %+v", first)
		}
		if second.QuoteFound || second.Question.Type != TrueFalse {
			t.Errorf("second draft = %+v", second)
		}
		if other := board(t, env.signIn(t, "other")); other.Run != nil || len(other.Drafts) != 0 {
			t.Errorf("another member sees %+v", other)
		}
	})

	path := func(draft AiDraft) string { return "/admin/v1/ai-drafts/" + draft.Id.String() }
	t.Run("drafts are kept, changed and discarded", func(t *testing.T) {
		other := env.signIn(t, "other")
		keep := AiDraftUpdate{Decision: Kept, Question: drafts[0].Question}
		expect(t, other.do(t, http.MethodPut, path(drafts[0]), keep), http.StatusNotFound, "draft_not_found")
		expect(t, reviewer.do(t, http.MethodPut, path(drafts[0]), keep), http.StatusForbidden, "not_allowed")

		// An edit cannot move the draft to another level or source.
		keep.Question.PromptBn = "নামজারির আবেদন কোন অফিসে করতে হয়?"
		keep.Question.LevelNumber = 9
		keep.Question.SourceId = &empty.Id
		var kept AiDraft
		res := editor.do(t, http.MethodPut, path(drafts[0]), keep)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &kept)
		if kept.Decision != Kept || kept.Question.PromptBn != keep.Question.PromptBn || kept.Question.LevelNumber != 1 ||
			*kept.Question.SourceId != source.Id || !kept.QuoteFound {
			t.Errorf("kept draft = %+v", kept)
		}

		// A corrected quote is looked up in the source again.
		fixed := AiDraftUpdate{Decision: Kept, Question: drafts[1].Question}
		fixed.Question.SourceQuote = "অনলাইনেও আবেদন করা যায়।"
		res = editor.do(t, http.MethodPut, path(drafts[1]), fixed)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &kept)
		if !kept.QuoteFound {
			t.Errorf("the corrected quote was not found: %+v", kept)
		}

		broken := AiDraftUpdate{Decision: Kept, Question: drafts[0].Question}
		broken.Question.PromptBn = " "
		expect(t, editor.do(t, http.MethodPut, path(drafts[0]), broken), http.StatusUnprocessableEntity, "invalid_question")
	})

	t.Run("an unfinished draft cannot go to review", func(t *testing.T) {
		// The put in order draft has two steps, and a question needs three.
		expect(t, editor.do(t, http.MethodPut, path(drafts[2]), AiDraftUpdate{Decision: Kept, Question: drafts[2].Question}), http.StatusOK, "")
		res := editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/send", nil)
		expect(t, res, http.StatusUnprocessableEntity, "draft_incomplete")
		var problem Problem
		res.decode(t, &problem)
		if problem.Detail == nil || !strings.Contains(*problem.Detail, "নামজারির ধাপগুলো সাজান") {
			t.Errorf("problem = %+v", problem)
		}
		expect(t, editor.do(t, http.MethodPut, path(drafts[2]), AiDraftUpdate{Decision: Discarded, Question: drafts[2].Question}), http.StatusOK, "")
	})

	t.Run("kept drafts become questions in the review queue", func(t *testing.T) {
		var sent AiDraftsSent
		res := editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/send", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &sent)
		if sent.Sent != 2 {
			t.Fatalf("sent %d drafts, want 2", sent.Sent)
		}

		var queue ReviewQueue
		reviewer.do(t, http.MethodGet, "/admin/v1/review-queue", nil).decode(t, &queue)
		if len(queue.Items) != 2 {
			t.Fatalf("review queue = %+v", queue)
		}
		var question Question
		reviewer.do(t, http.MethodGet, "/admin/v1/questions/"+queue.Items[0].Id.String(), nil).decode(t, &question)
		if question.Origin != QuestionOriginAi || question.Status != QuestionStatusInReview || question.SourceQuote == "" ||
			question.WrittenBy == nil || question.WrittenBy.Name != "editor" {
			t.Errorf("question from a draft = %+v", question)
		}
		if summaries := env.auditSummaries(t); !strings.Contains(strings.Join(summaries, "\n"), "Sent 2 AI drafts to review") {
			t.Errorf("audit log = %q", summaries)
		}
		// The discarded draft stays on the board until the next run.
		if shown := board(t, editor); len(shown.Drafts) != 1 || shown.Drafts[0].Decision != Discarded {
			t.Errorf("board after sending = %+v", shown.Drafts)
		}
	})

	t.Run("a new run keeps the kept drafts and clears the rest", func(t *testing.T) {
		drafter.set(func(f *fakeDrafter) { f.answer = modelDrafts()[:1] })
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusAccepted, "")
		env.server.Wait()
		shown := board(t, editor)
		if len(shown.Drafts) != 1 || shown.Drafts[0].Decision != Open {
			t.Fatalf("board after the second run = %+v", shown.Drafts)
		}
		expect(t, editor.do(t, http.MethodPut, path(shown.Drafts[0]), AiDraftUpdate{Decision: Kept, Question: shown.Drafts[0].Question}), http.StatusOK, "")

		drafter.set(func(f *fakeDrafter) { f.answer, f.err = nil, aidraft.ErrRefused })
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusAccepted, "")
		env.server.Wait()
		shown = board(t, editor)
		if shown.Run.Status != AiDraftRunStatusFailed || shown.Run.Failure != "refused" || len(shown.Drafts) != 1 || shown.Drafts[0].Decision != Kept {
			t.Errorf("board after a refused run = %+v with %+v", shown.Run, shown.Drafts)
		}

		drafter.set(func(f *fakeDrafter) { f.answer, f.err = modelDrafts()[3:4], nil })
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusAccepted, "")
		env.server.Wait()
		if shown = board(t, editor); shown.Run.Status != AiDraftRunStatusFailed || shown.Run.Failure != "nothing_usable" {
			t.Errorf("board after an unusable answer = %+v", shown.Run)
		}
	})

	t.Run("a run that never came back is given up", func(t *testing.T) {
		hold, started := make(chan struct{}), make(chan struct{}, 1)
		drafter.set(func(f *fakeDrafter) { f.answer, f.err, f.hold, f.started = modelDrafts()[:1], nil, hold, started })
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusAccepted, "")
		<-started

		env.clock.Advance(aiRunGivenUp + time.Second)
		if shown := board(t, editor); shown.Run.Status != AiDraftRunStatusFailed || shown.Run.Failure != "timed_out" {
			t.Errorf("stale run = %+v", shown.Run)
		}
		// The member can start again, and the late answer of the old run is dropped.
		drafter.set(func(f *fakeDrafter) { f.started = nil })
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusAccepted, "")
		close(hold)
		env.server.Wait()
		shown := board(t, editor)
		open := 0
		for _, draft := range shown.Drafts {
			if draft.Decision == Open {
				open++
			}
		}
		if shown.Run.Status != AiDraftRunStatusDone || open != 1 {
			t.Errorf("board after the restart = %+v with %d open drafts", shown.Run, open)
		}
	})
}

func TestAiDraftsWithoutAModel(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	editor := env.signIn(t, "editor")

	var shown AiDraftBoard
	editor.do(t, http.MethodGet, "/admin/v1/ai-drafts", nil).decode(t, &shown)
	if shown.Available {
		t.Error("the tool shows as available without a model")
	}
	request := AiDraftRequest{Types: []QuestionType{Mcq}, Count: 5, LevelNumber: 1}
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/ai-drafts/run", request), http.StatusServiceUnavailable, "ai_unavailable")
}

func TestQuoteStands(t *testing.T) {
	if !quoteStands(landText, "সহকারী কমিশনার (ভূমি)-এর অফিসে\n করতে হয়।") {
		t.Error("a quote with other spacing was not found")
	}
	if quoteStands(landText, "জেলা প্রশাসকের অফিসে") || quoteStands(landText, "  ") {
		t.Error("a quote that is not in the text was found")
	}
}
