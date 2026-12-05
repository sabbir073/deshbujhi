package adminapi

import (
	"net/http"
	"testing"
)

// mcqInput is a finished multiple choice question for level 1. Its second option is correct.
func mcqInput(sourceID *Source) QuestionInput {
	input := QuestionInput{
		Type:          Mcq,
		LevelNumber:   1,
		PromptBn:      " রাস্তার বাতি নষ্ট হলে কে ঠিক করে? ",
		ExplanationBn: "রাস্তার বাতি স্থানীয় সরকারের কাজ।",
		ActionBn:      "পৌরসভার হটলাইনে অভিযোগ করুন",
		Options: []QuestionOption{
			{TextBn: "জেলা প্রশাসকের কার্যালয়"},
			{TextBn: "সিটি কর্পোরেশন বা পৌরসভা", Correct: true},
			{TextBn: "বিদ্যুৎ মন্ত্রণালয়"},
			{TextBn: "স্থানীয় থানা"},
		},
		Steps:      []string{},
		Pairs:      []QuestionPair{},
		Difficulty: 3,
		AreaNote:   "City / pourashava / union differ",
	}
	if sourceID != nil {
		input.SourceId = &sourceID.Id
	}
	return input
}

func TestQuestions(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "second", "reviewer")
	env.addMember(t, "support", "support")
	editor := env.signIn(t, "editor")
	reviewer := env.signIn(t, "reviewer")

	level := LevelInput{TitleBn: "জরুরি সেবা", TitleEn: "Emergency", Difficulty: 1, Topic: Emergency}
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", level), http.StatusCreated, "")
	lawLevel := LevelInput{TitleBn: "অধিকার", TitleEn: "Rights", Difficulty: 3, Topic: Rights}
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels", lawLevel), http.StatusCreated, "")

	var source Source
	editor.do(t, http.MethodPost, "/admin/v1/sources",
		SourceInput{TitleBn: "স্থানীয় সরকার আইন", Url: "https://lgd.gov.bd/act", Kind: Act}).decode(t, &source)

	var question Question
	path := func() string { return "/admin/v1/questions/" + question.Id.String() }

	t.Run("an editor writes a draft without a source", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, "/admin/v1/questions", mcqInput(nil))
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &question)
		if question.Number != 1 || question.Status != QuestionStatusDraft || question.Version != 1 ||
			question.PromptBn != "রাস্তার বাতি নষ্ট হলে কে ঠিক করে?" || len(question.Options) != 4 || !question.Options[1].Correct ||
			question.ActionBn != "পৌরসভার হটলাইনে অভিযোগ করুন" || question.WrittenBy == nil || question.WrittenBy.Name != "editor" ||
			len(question.History) != 1 || question.History[0].Action != "created" {
			t.Fatalf("question = %+v", question)
		}
	})

	t.Run("a question needs a text, a real level and at most one correct option", func(t *testing.T) {
		bad := mcqInput(nil)
		bad.PromptBn = " "
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/questions", bad), http.StatusUnprocessableEntity, "invalid_question")
		bad = mcqInput(nil)
		bad.LevelNumber = 99
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/questions", bad), http.StatusUnprocessableEntity, "invalid_question")
		bad = mcqInput(nil)
		bad.Options[0].Correct = true
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/questions", bad), http.StatusUnprocessableEntity, "invalid_question")
	})

	t.Run("support and reviewers may not write", func(t *testing.T) {
		support := env.signIn(t, "support")
		expect(t, support.do(t, http.MethodPost, "/admin/v1/questions", mcqInput(nil)), http.StatusForbidden, "not_allowed")
		expect(t, reviewer.do(t, http.MethodPut, path(), mcqInput(nil)), http.StatusForbidden, "not_allowed")
	})

	t.Run("an unfinished draft cannot go to review", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, path()+"/submit", nil)
		expect(t, res, http.StatusUnprocessableEntity, "question_incomplete")
		var problem struct{ Detail string }
		res.decode(t, &problem)
		if problem.Detail != "Pick the official source." {
			t.Fatalf("detail = %q", problem.Detail)
		}
	})

	t.Run("saving makes a new version and keeps the option rows", func(t *testing.T) {
		before := env.count(t, `SELECT count(*) FROM question_items WHERE question_id = $1`, question.Id)
		input := mcqInput(&source)
		input.Options[3].TextBn = "ইউনিয়ন পরিষদ"
		res := editor.do(t, http.MethodPut, path(), input)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		after := env.count(t, `SELECT count(*) FROM question_items WHERE question_id = $1`, question.Id)
		if question.Version != 2 || question.SourceTitle != "স্থানীয় সরকার আইন" || question.Options[3].TextBn != "ইউনিয়ন পরিষদ" || before != 4 || after != 4 {
			t.Fatalf("question = %+v, rows %d then %d", question, before, after)
		}
	})

	t.Run("the finished draft goes to the queue", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, path()+"/submit", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.Status != QuestionStatusInReview {
			t.Fatalf("status = %s", question.Status)
		}
		expect(t, editor.do(t, http.MethodPost, path()+"/submit", nil), http.StatusConflict, "not_a_draft")

		var queue ReviewQueue
		reviewer.do(t, http.MethodGet, "/admin/v1/review-queue", nil).decode(t, &queue)
		if queue.Waiting != 1 || len(queue.Items) != 1 || queue.Items[0].Id != question.Id || queue.OldestAt == nil {
			t.Fatalf("queue = %+v", queue)
		}
	})

	t.Run("a reviewer takes it and sends it back with a note", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodPost, path()+"/assign", nil), http.StatusForbidden, "not_allowed")
		res := reviewer.do(t, http.MethodPost, path()+"/assign", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.AssignedTo == nil || question.AssignedTo.Name != "reviewer" {
			t.Fatalf("assigned = %+v", question.AssignedTo)
		}

		expect(t, reviewer.do(t, http.MethodPost, path()+"/review", ReviewDecision{Decision: SendBack}), http.StatusUnprocessableEntity, "note_required")
		res = reviewer.do(t, http.MethodPost, path()+"/review", ReviewDecision{Decision: SendBack, Note: "গ্রামে ইউনিয়ন পরিষদ, ব্যাখ্যায় লিখুন"})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.Status != QuestionStatusDraft || question.ReviewNote == "" || question.AssignedTo != nil || question.History[0].Action != "sent_back" {
			t.Fatalf("question = %+v", question)
		}
		expect(t, reviewer.do(t, http.MethodPost, path()+"/review", ReviewDecision{Decision: Approve}), http.StatusConflict, "not_in_review")
	})

	t.Run("a reviewer approves it and it counts for the level", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodPost, path()+"/submit", nil), http.StatusOK, "")
		res := reviewer.do(t, http.MethodPost, path()+"/review", ReviewDecision{Decision: Approve})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.Status != QuestionStatusApproved || question.ReviewNote != "" || question.CheckedOn == nil || question.History[0].Action != "approved" {
			t.Fatalf("question = %+v", question)
		}
		var list QuestionList
		reviewer.do(t, http.MethodGet, "/admin/v1/questions?status=approved&level=1&search=Q-1", nil).decode(t, &list)
		if list.Total != 1 || list.Approved != 1 || list.Matching != 1 || len(list.Items) != 1 || list.Items[0].CorrectPercent != nil ||
			list.Items[0].SourceTitle != "স্থানীয় সরকার আইন" {
			t.Fatalf("list = %+v", list)
		}
		reviewer.do(t, http.MethodGet, "/admin/v1/questions?search=বাতি&area_note=true", nil).decode(t, &list)
		if list.Matching != 1 {
			t.Fatalf("search by words found %d", list.Matching)
		}
		reviewer.do(t, http.MethodGet, "/admin/v1/questions?type=order", nil).decode(t, &list)
		if list.Matching != 0 || len(list.Items) != 0 || list.Total != 1 {
			t.Fatalf("filter by type = %+v", list)
		}
	})

	t.Run("editing an approved question takes it out of the rounds", func(t *testing.T) {
		res := editor.do(t, http.MethodPut, path(), mcqInput(&source))
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.Status != QuestionStatusDraft || question.Version != 3 {
			t.Fatalf("question = %+v", question)
		}
	})

	t.Run("nobody approves their own version", func(t *testing.T) {
		env.addMember(t, "owner", "owner")
		owner := env.signIn(t, "owner")
		expect(t, owner.do(t, http.MethodPut, path(), mcqInput(&source)), http.StatusOK, "")
		expect(t, owner.do(t, http.MethodPost, path()+"/submit", nil), http.StatusOK, "")
		expect(t, owner.do(t, http.MethodPost, path()+"/review", ReviewDecision{Decision: Approve}), http.StatusForbidden, "own_question")
		expect(t, reviewer.do(t, http.MethodPost, path()+"/review", ReviewDecision{Decision: Reject, Note: "একই প্রশ্ন আগে আছে"}), http.StatusOK, "")
	})

	t.Run("a retired question can only be restored", func(t *testing.T) {
		expect(t, editor.do(t, http.MethodPut, path(), mcqInput(&source)), http.StatusConflict, "question_retired")
		expect(t, editor.do(t, http.MethodPost, path()+"/retire", nil), http.StatusConflict, "question_retired")
		var list QuestionList
		editor.do(t, http.MethodGet, "/admin/v1/questions", nil).decode(t, &list)
		if list.Matching != 0 || list.Total != 0 {
			t.Fatalf("a retired question shows in the list: %+v", list)
		}
		editor.do(t, http.MethodGet, "/admin/v1/questions?status=retired", nil).decode(t, &list)
		if list.Matching != 1 {
			t.Fatalf("retired filter found %d", list.Matching)
		}
		res := editor.do(t, http.MethodPost, path()+"/restore", nil)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &question)
		if question.Status != QuestionStatusDraft {
			t.Fatalf("status = %s", question.Status)
		}
		expect(t, editor.do(t, http.MethodPost, path()+"/restore", nil), http.StatusConflict, "not_retired")
	})

	t.Run("a question of a law level needs two reviewers", func(t *testing.T) {
		input := mcqInput(&source)
		input.LevelNumber = 2
		var law Question
		editor.do(t, http.MethodPost, "/admin/v1/questions", input).decode(t, &law)
		lawPath := "/admin/v1/questions/" + law.Id.String()
		expect(t, editor.do(t, http.MethodPost, lawPath+"/submit", nil), http.StatusOK, "")

		res := reviewer.do(t, http.MethodPost, lawPath+"/review", ReviewDecision{Decision: Approve})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &law)
		if !law.NeedsTwoApprovals || law.Status != QuestionStatusInReview || law.FirstApproval == nil || law.History[0].Action != "first_approval" {
			t.Fatalf("after the first approval: %+v", law)
		}
		expect(t, reviewer.do(t, http.MethodPost, lawPath+"/review", ReviewDecision{Decision: Approve}), http.StatusConflict, "already_approved_by_you")

		second := env.signIn(t, "second")
		res = second.do(t, http.MethodPost, lawPath+"/review", ReviewDecision{Decision: Approve})
		expect(t, res, http.StatusOK, "")
		res.decode(t, &law)
		if law.Status != QuestionStatusApproved {
			t.Fatalf("status = %s", law.Status)
		}
	})

	t.Run("each type keeps its own shape", func(t *testing.T) {
		order := mcqInput(&source)
		order.Type = Order
		order.Options = []QuestionOption{{TextBn: "ignored", Correct: true}}
		order.Steps = []string{"আবেদন", "ফি পরিশোধ", "যাচাই", "সনদ সংগ্রহ"}
		var saved Question
		res := editor.do(t, http.MethodPost, "/admin/v1/questions", order)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &saved)
		if len(saved.Options) != 0 || len(saved.Steps) != 4 || saved.Steps[2] != "যাচাই" {
			t.Fatalf("order = %+v", saved)
		}

		match := mcqInput(&source)
		match.Type = Match
		match.Pairs = []QuestionPair{{LeftBn: "পাসপোর্ট", RightBn: "পাসপোর্ট অধিদপ্তর"}, {LeftBn: "এনআইডি", RightBn: "নির্বাচন কমিশন"}}
		res = editor.do(t, http.MethodPost, "/admin/v1/questions", match)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &saved)
		if len(saved.Pairs) != 2 || saved.Pairs[1].RightBn != "নির্বাচন কমিশন" {
			t.Fatalf("match = %+v", saved)
		}
		res = editor.do(t, http.MethodPost, "/admin/v1/questions/"+saved.Id.String()+"/submit", nil)
		expect(t, res, http.StatusUnprocessableEntity, "question_incomplete")

		truth := mcqInput(&source)
		truth.Type = TrueFalse
		truth.Options = []QuestionOption{{TextBn: "yes"}, {TextBn: "no", Correct: true}}
		res = editor.do(t, http.MethodPost, "/admin/v1/questions", truth)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &saved)
		if saved.Options[0].TextBn != "সত্য" || saved.Options[1].TextBn != "মিথ্যা" || !saved.Options[1].Correct {
			t.Fatalf("true or false = %+v", saved.Options)
		}
		truth.Options = truth.Options[:1]
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/questions", truth), http.StatusUnprocessableEntity, "invalid_question")
	})

	t.Run("every step is in the audit log", func(t *testing.T) {
		summaries := env.auditSummaries(t)
		want := "Approved question Q-2 of level 2"
		for _, summary := range summaries {
			if summary == want {
				return
			}
		}
		t.Fatalf("no %q in %v", want, summaries)
	})
}

func TestOfficesList(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	editor := env.signIn(t, "editor")
	env.exec(t, `INSERT INTO offices (key, level_number, name_bn, name_en, summary_bn, summary_en, reach_bn, reach_en,
                     when_title_bn, when_title_en, source_title_bn, source_title_en, hotline, is_active)
                 VALUES ('ec', 3, 'নির্বাচন কমিশন', 'Election Commission', 'এনআইডি', 'NID', 'জাতীয়', 'National',
                         'কখন যাবেন', 'When to go', 'ইসি', 'EC', '105', false)`)
	var list OfficeList
	editor.do(t, http.MethodGet, "/admin/v1/offices", nil).decode(t, &list)
	if len(list.Items) != 1 || list.Items[0].Hotline != "105" || list.Items[0].Live || list.Items[0].UnlockedBy != 0 {
		t.Fatalf("offices = %+v", list)
	}
}

func TestOfficeEditor(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "support", "support")
	editor := env.signIn(t, "editor")

	input := OfficeInput{
		NameBn: " সিটি কর্পোরেশন ", NameEn: "City Corporation", SummaryBn: "স্থানীয় সরকার", SummaryEn: "Local government",
		Area: City, ReachBn: "শুধু সিটি এলাকায়", ReachEn: "City areas only", LevelNumber: 4, Rarity: Common,
		DoesBn: []string{" রাস্তা ও বাতি ", "", "বর্জ্য"}, DoesEn: []string{"Roads and lights"},
		DoesNotBn: []string{"বিদ্যুৎ বিল"}, DoesNotEn: []string{}, ConfusedWithBn: []string{"পৌরসভা"}, ConfusedWithEn: []string{},
		WhenTitleBn: "কখন যাবেন", WhenTitleEn: "When to go", WhenBn: []string{}, WhenEn: []string{},
		SourceTitleBn: "স্থানীয় সরকার (সিটি কর্পোরেশন) আইন, ২০০৯", SourceTitleEn: "Local Government (City Corporation) Act, 2009",
	}
	var office Office

	t.Run("an editor adds a draft office", func(t *testing.T) {
		res := editor.do(t, http.MethodPost, "/admin/v1/offices/new", input)
		expect(t, res, http.StatusCreated, "")
		res.decode(t, &office)
		if office.Key != "city_corporation" || office.NameBn != "সিটি কর্পোরেশন" || len(office.DoesBn) != 2 || office.DoesBn[0] != "রাস্তা ও বাতি" ||
			office.Area != City || office.Live || office.ConfusedWithBn[0] != "পৌরসভা" {
			t.Fatalf("office = %+v", office)
		}
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/offices/new", input), http.StatusConflict, "office_exists")
	})

	t.Run("names are needed and a link must be https", func(t *testing.T) {
		bad := input
		bad.NameEn = "।।"
		expect(t, editor.do(t, http.MethodPost, "/admin/v1/offices/new", bad), http.StatusUnprocessableEntity, "invalid_office")
		bad = input
		bad.SourceUrl = "http://example.com"
		expect(t, editor.do(t, http.MethodPut, "/admin/v1/offices/city_corporation", bad), http.StatusUnprocessableEntity, "invalid_office")
	})

	t.Run("it goes live with a hotline", func(t *testing.T) {
		changed := input
		changed.Live = true
		changed.Hotline = "16106"
		changed.Area = Everywhere
		res := editor.do(t, http.MethodPut, "/admin/v1/offices/city_corporation", changed)
		expect(t, res, http.StatusOK, "")
		res.decode(t, &office)
		if !office.Live || office.Hotline != "16106" || office.Area != Everywhere {
			t.Fatalf("office = %+v", office)
		}
		expect(t, editor.do(t, http.MethodPut, "/admin/v1/offices/nowhere", changed), http.StatusNotFound, "office_not_found")
	})

	t.Run("support may read but not write", func(t *testing.T) {
		support := env.signIn(t, "support")
		expect(t, support.do(t, http.MethodGet, "/admin/v1/offices/city_corporation", nil), http.StatusOK, "")
		expect(t, support.do(t, http.MethodPut, "/admin/v1/offices/city_corporation", input), http.StatusForbidden, "not_allowed")
	})
}

// A special day has its own questions. They are written, reviewed and listed like the
// questions of a level, and wait for two approvals as the history of the state deserves.
func TestSpecialDayQuestions(t *testing.T) {
	env := newTestEnv(t, Options{})
	env.addMember(t, "editor", "editor")
	env.addMember(t, "reviewer", "reviewer")
	env.addMember(t, "second", "reviewer")
	editor := env.signIn(t, "editor")
	reviewer := env.signIn(t, "reviewer")
	second := env.signIn(t, "second")
	expect(t, editor.do(t, http.MethodPost, "/admin/v1/levels",
		LevelInput{TitleBn: "জরুরি সেবা", TitleEn: "Emergency", Difficulty: 1, Topic: Emergency}), http.StatusCreated, "")
	var source Source
	editor.do(t, http.MethodPost, "/admin/v1/sources",
		SourceInput{TitleBn: "মুক্তিযুদ্ধের ইতিহাস", Url: "https://molwa.gov.bd/history", Kind: Act}).decode(t, &source)
	const questions = "/admin/v1/questions"
	ofDay := func(key string) QuestionInput {
		input := mcqInput(&source)
		input.LevelNumber, input.EventKey = 0, &key
		return input
	}

	both := ofDay("victory_day_2026")
	both.LevelNumber = 1
	expect(t, editor.do(t, http.MethodPost, questions, both), http.StatusUnprocessableEntity, "invalid_question")
	neither := mcqInput(&source)
	neither.LevelNumber = 0
	expect(t, editor.do(t, http.MethodPost, questions, neither), http.StatusUnprocessableEntity, "invalid_question")
	expect(t, editor.do(t, http.MethodPost, questions, ofDay("no_such_day")), http.StatusUnprocessableEntity, "invalid_question")

	var question Question
	res := editor.do(t, http.MethodPost, questions, ofDay("victory_day_2026"))
	expect(t, res, http.StatusCreated, "")
	res.decode(t, &question)
	if question.LevelNumber != 0 || question.EventKey == nil || *question.EventKey != "victory_day_2026" || !question.NeedsTwoApprovals {
		t.Fatalf("question = %+v", question)
	}
	expect(t, editor.do(t, http.MethodPost, questions, mcqInput(&source)), http.StatusCreated, "")

	var list QuestionList
	editor.do(t, http.MethodGet, questions+"?event=victory_day_2026", nil).decode(t, &list)
	if list.Matching != 1 || list.Items[0].Id != question.Id || list.Items[0].LevelNumber != 0 || list.Items[0].EventKey == nil {
		t.Errorf("questions of the day = %+v", list)
	}
	editor.do(t, http.MethodGet, questions, nil).decode(t, &list)
	if list.Matching != 2 {
		t.Errorf("%d questions in all, want 2", list.Matching)
	}

	path := questions + "/" + question.Id.String()
	expect(t, editor.do(t, http.MethodPost, path+"/submit", nil), http.StatusOK, "")
	var queue ReviewQueue
	reviewer.do(t, http.MethodGet, "/admin/v1/review-queue", nil).decode(t, &queue)
	if len(queue.Items) != 1 || queue.Items[0].EventKey == nil || *queue.Items[0].EventKey != "victory_day_2026" {
		t.Errorf("queue = %+v", queue.Items)
	}
	expect(t, reviewer.do(t, http.MethodPost, path+"/review", ReviewDecision{Decision: Approve}), http.StatusOK, "")
	res = second.do(t, http.MethodPost, path+"/review", ReviewDecision{Decision: Approve})
	expect(t, res, http.StatusOK, "")
	res.decode(t, &question)
	if question.Status != QuestionStatusApproved {
		t.Errorf("status = %s", question.Status)
	}
	// The quiz of the day can ask it now.
	if n := env.count(t, `SELECT count(*) FROM questions WHERE event_key = 'victory_day_2026' AND status = 'published'`); n != 1 {
		t.Errorf("%d published questions of the day, want 1", n)
	}
	if log := supportLog(t, env); log[0] != "Approved question Q-1 of special day victory_day_2026" {
		t.Errorf("audit log = %q", log)
	}
}
