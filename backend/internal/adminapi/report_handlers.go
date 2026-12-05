package adminapi

import (
	"context"
	"fmt"
	"net/http"
	"strings"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/push"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// How many questions one tab of the reports queue shows.
	reportQueueRows = 200
	// How many notes of players the panel of a reported question shows.
	reportCommentRows = 50
)

var (
	errReportedQuestionGone = refusal{http.StatusNotFound, "question_not_found"}
	errNoOpenReports        = refusal{http.StatusConflict, "no_open_reports"}
)

// reportStatus gives the status in the database for a tab of the queue.
// No tab or an unknown one is the open tab.
func reportStatus(state *ReportStateParam) store.ReportStatus {
	if state != nil {
		switch *state {
		case ReportsFixed:
			return store.ReportStatusResolved
		case ReportsDismissed:
			return store.ReportStatusDismissed
		}
	}
	return store.ReportStatusOpen
}

// reportReward reads what a player gets when a report of theirs leads to a fix.
func reportReward(ctx context.Context, q *store.Queries) (int, error) {
	settings, err := loadSettings(ctx, q)
	if err != nil {
		return 0, err
	}
	return settings.Game.ReportRewardCoins, nil
}

func (s *Server) AdminListReports(w http.ResponseWriter, r *http.Request, params AdminListReportsParams) {
	q := store.New(s.db)
	counts, err := q.AdminCountReportedQuestions(r.Context())
	if err != nil {
		s.internalError(w, r, "count reported questions", err)
		return
	}
	reward, err := reportReward(r.Context(), q)
	if err != nil {
		s.internalError(w, r, "read report reward", err)
		return
	}
	rows, err := q.AdminListReportedQuestions(r.Context(), store.AdminListReportedQuestionsParams{
		Status:  reportStatus(params.State),
		MaxRows: reportQueueRows,
	})
	if err != nil {
		s.internalError(w, r, "list reported questions", err)
		return
	}

	queue := ReportQueue{
		Open:        int(counts.Open),
		Fixed:       int(counts.Fixed),
		Dismissed:   int(counts.Dismissed),
		RewardCoins: reward,
		Items:       make([]ReportedQuestionRow, 0, len(rows)),
	}
	for _, row := range rows {
		queue.Items = append(queue.Items, ReportedQuestionRow{
			QuestionId: row.ID,
			PromptBn:   row.PromptBn,
			Reason:     ReportReason(row.Reason),
			Reports:    int(row.Reports),
			Pulled:     row.Pulled,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, queue)
}

func (s *Server) AdminGetReportedQuestion(w http.ResponseWriter, r *http.Request, reportedQuestionId ReportedQuestionId, params AdminGetReportedQuestionParams) {
	s.writeReportedQuestion(w, r, reportedQuestionId, reportStatus(params.State))
}

// writeReportedQuestion answers with a reported question and the notes of one tab.
func (s *Server) writeReportedQuestion(w http.ResponseWriter, r *http.Request, id uuid.UUID, status store.ReportStatus) {
	q := store.New(s.db)
	row, err := q.AdminGetReportedQuestion(r.Context(), store.AdminGetReportedQuestionParams{ID: id, Status: status})
	if isNoRows(err) {
		httpx.WriteProblem(w, errReportedQuestionGone.status, errReportedQuestionGone.code, "")
		return
	}
	if err != nil {
		s.internalError(w, r, "get reported question", err)
		return
	}
	reward, err := reportReward(r.Context(), q)
	if err != nil {
		s.internalError(w, r, "read report reward", err)
		return
	}
	comments, err := q.AdminListReportComments(r.Context(), store.AdminListReportCommentsParams{
		QuestionID: id, Status: status, MaxRows: reportCommentRows,
	})
	if err != nil {
		s.internalError(w, r, "list report comments", err)
		return
	}

	question := ReportedQuestion{
		QuestionId:  row.ID,
		Number:      int(row.Number),
		PromptBn:    row.PromptBn,
		LevelNumber: int(row.LevelNumber),
		Reports:     int(row.Reports),
		Pulled:      row.Pulled,
		RewardCoins: reward,
		Comments:    make([]ReportComment, 0, len(comments)),
	}
	if row.NeedsRecheck && row.SourceTitle != "" {
		question.SourceChange = &ReportSourceChange{
			TitleBn:   row.SourceTitle,
			ChangedAt: row.SourceChangedAt,
			Flagged:   int(row.SourceFlagged),
		}
	}
	for _, comment := range comments {
		question.Comments = append(question.Comments, ReportComment{
			Id:         comment.ID,
			PlayerName: comment.PlayerName,
			Reason:     ReportReason(comment.Reason),
			Detail:     comment.Detail,
			At:         comment.CreatedAt,
		})
	}
	httpx.WriteJSON(w, http.StatusOK, question)
}

// questionLabel names a question in the audit log: "Q-1182".
func questionLabel(number int32) string {
	return fmt.Sprintf("Q-%d", number)
}

func (s *Server) AdminPullReportedQuestion(w http.ResponseWriter, r *http.Request, reportedQuestionId ReportedQuestionId) {
	current, ok := allow(w, r, ApproveQuestions)
	if !ok {
		return
	}
	var req PullRequest
	if !httpx.DecodeJSON(w, r, &req) {
		return
	}

	err := s.inTx(r.Context(), func(q *store.Queries) error {
		question, err := q.AdminLockReportedQuestion(r.Context(), reportedQuestionId)
		if isNoRows(err) {
			return errReportedQuestionGone
		}
		if err != nil {
			return err
		}
		if question.Pulled == req.Pulled {
			return nil
		}
		err = q.AdminSetQuestionPulled(r.Context(), store.AdminSetQuestionPulledParams{ID: question.ID, Pulled: req.Pulled})
		if err != nil {
			return err
		}
		done := change{action: "report.pull", summary: "Pulled " + questionLabel(question.Number) + " from rounds until it is fixed"}
		if !req.Pulled {
			done = change{action: "report.unpull", summary: "Put " + questionLabel(question.Number) + " back into rounds"}
		}
		done.targetType = "question"
		done.targetID = question.ID.String()
		return s.record(r.Context(), q, current.member, done)
	})
	if s.refused(w, r, "pull reported question", err) {
		return
	}
	s.writeReportedQuestion(w, r, reportedQuestionId, store.ReportStatusOpen)
}

func (s *Server) AdminDismissReports(w http.ResponseWriter, r *http.Request, reportedQuestionId ReportedQuestionId) {
	s.closeReports(w, r, reportedQuestionId, false)
}

func (s *Server) AdminFixReports(w http.ResponseWriter, r *http.Request, reportedQuestionId ReportedQuestionId) {
	s.closeReports(w, r, reportedQuestionId, true)
}

// closeReports closes the open reports of a question. When they led to a fix, the players
// who sent them are paid and thanked. Either way the question goes back into rounds.
func (s *Server) closeReports(w http.ResponseWriter, r *http.Request, id uuid.UUID, fixed bool) {
	current, ok := allow(w, r, ApproveQuestions)
	if !ok {
		return
	}

	var closed ReportsClosed
	err := s.inTx(r.Context(), func(q *store.Queries) error {
		ctx := r.Context()
		question, err := q.AdminLockReportedQuestion(ctx, id)
		if isNoRows(err) {
			return errReportedQuestionGone
		}
		if err != nil {
			return err
		}

		status := store.ReportStatusDismissed
		if fixed {
			status = store.ReportStatusResolved
		}
		reporters, err := q.AdminCloseQuestionReports(ctx, store.AdminCloseQuestionReportsParams{
			QuestionID: id, Status: status, Now: s.now(),
		})
		if err != nil {
			return err
		}
		if len(reporters) == 0 {
			return errNoOpenReports
		}
		closed.Reports = len(reporters)

		if question.Pulled {
			if err := q.AdminSetQuestionPulled(ctx, store.AdminSetQuestionPulledParams{ID: id, Pulled: false}); err != nil {
				return err
			}
		}

		label := questionLabel(question.Number)
		done := change{
			action:     "report.dismiss",
			summary:    fmt.Sprintf("Dismissed %s on %s", reportCount(len(reporters)), label),
			targetType: "question",
			targetID:   id.String(),
		}
		if fixed {
			if closed.CoinsEach, err = reportReward(ctx, q); err != nil {
				return err
			}
			if err := s.thankReporters(ctx, q, id, reporters, closed.CoinsEach); err != nil {
				return err
			}
			done.action = "report.fix"
			done.summary = fmt.Sprintf("Marked %s fixed: %s, %d coins each", label, reportCount(len(reporters)), closed.CoinsEach)
		}
		return s.record(ctx, q, current.member, done)
	})
	if s.refused(w, r, "close reports", err) {
		return
	}
	httpx.WriteJSON(w, http.StatusOK, closed)
}

// reportCount says how many reports there are: "1 report", "12 reports".
func reportCount(n int) string {
	if n == 1 {
		return "1 report"
	}
	return fmt.Sprintf("%d reports", n)
}

// thankReporters pays the players whose report led to a fix and leaves each a notice in the app.
func (s *Server) thankReporters(ctx context.Context, q *store.Queries, questionID uuid.UUID, reporters []uuid.UUID, coins int) error {
	if coins > 0 {
		if err := q.AdminPayReporters(ctx, store.AdminPayReportersParams{Coins: int32(coins), UserIds: reporters}); err != nil {
			return err
		}
		err := q.AdminInsertReportRewards(ctx, store.AdminInsertReportRewardsParams{
			Coins: int32(coins), QuestionID: questionID, UserIds: reporters,
		})
		if err != nil {
			return err
		}
	}

	if err := push.EnqueueForPlayers(ctx, q, push.KindReportFixed, reporters, "ধন্যবাদ! আপনার রিপোর্ট কাজে লেগেছে", push.OpensHome); err != nil {
		return err
	}

	notice := store.AdminThankReportersParams{
		TitleBn:   "ধন্যবাদ! আপনার রিপোর্ট কাজে লেগেছে",
		TitleEn:   "Thank you! Your report helped",
		SummaryBn: "আপনি যে প্রশ্নের ভুল জানিয়েছিলেন, সেটি ঠিক করা হয়েছে।",
		SummaryEn: "The question you reported has been fixed.",
		BodyBn:    "আপনি একটি প্রশ্নে ভুল জানিয়েছিলেন। আমরা যাচাই করে প্রশ্নটি ঠিক করেছি। ভুল চোখে পড়লে এভাবেই জানাবেন।",
		BodyEn:    "You told us about a mistake in a question. We checked it and fixed the question. Please keep telling us when you spot one.",
		Now:       s.now(),
		UserIds:   reporters,
	}
	if coins > 0 {
		notice.SummaryBn += " +" + bnNumber(coins) + " কয়েন পেলেন।"
		notice.SummaryEn += fmt.Sprintf(" You got +%d coins.", coins)
		notice.BodyBn += " ধন্যবাদ হিসেবে আপনার অ্যাকাউন্টে " + bnNumber(coins) + " কয়েন যোগ হয়েছে।"
		notice.BodyEn += fmt.Sprintf(" As a thank you, %d coins were added to your account.", coins)
	}
	return q.AdminThankReporters(ctx, notice)
}

// bnNumber writes a whole number with Bangla digits: 20 becomes "২০".
func bnNumber(n int) string {
	digits := []rune("০১২৩৪৫৬৭৮৯")
	var out strings.Builder
	for _, c := range fmt.Sprint(n) {
		if c < '0' || c > '9' {
			out.WriteRune(c)
			continue
		}
		out.WriteRune(digits[c-'0'])
	}
	return out.String()
}
