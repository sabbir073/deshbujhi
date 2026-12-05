"use client";

import { useState } from "react";

import { PageError, PageLoading } from "@/components/shell/PageState";
import { Avatar } from "@/components/ui/Avatar";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Card } from "@/components/ui/Card";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { Switch } from "@/components/ui/Switch";
import { useCan } from "@/lib/api/hooks";
import { useCloseReports, usePullQuestion, useReportedQuestion } from "@/lib/api/reports";
import type { ReportClosing, ReportState } from "@/lib/api/reports";
import { bn } from "@/lib/format";
import { errorMessage } from "@/lib/messages";
import { fixOutcome, questionTag, rewardLine, sourceChangeLine } from "@/lib/reports";

/** What the dialog asks before the open reports of a question are closed. */
function closingText(closing: ReportClosing, reports: number, coins: number) {
  if (closing === "dismiss") {
    return {
      title: "Dismiss these reports",
      explains: "Nothing was wrong with the question. Nobody gets coins, and the question goes back into rounds if it was pulled.",
      confirm: "Dismiss",
    };
  }
  return {
    title: "Mark the question fixed",
    explains: `${fixOutcome(reports, coins)} The question goes back into rounds if it was pulled. This cannot be undone.`,
    confirm: "Mark fixed",
  };
}

/** One reported question: what the players wrote, and what a reviewer can do about it. */
export function ReportPanel({ questionId, state }: { questionId: string; state: ReportState }) {
  const question = useReportedQuestion(questionId, state);
  const pull = usePullQuestion(questionId);
  const close = useCloseReports(questionId);
  const canAct = useCan("approve_questions") && state === "open";
  // How the reviewer is about to close the reports, while the dialog asks.
  const [closing, setClosing] = useState<ReportClosing | null>(null);

  if (question.isPending) return <PageLoading />;
  if (question.isError) return <PageError error={question.error} onRetry={() => question.refetch()} />;
  const data = question.data;
  const text = closing && closingText(closing, data.reports, data.reward_coins);

  function ask(next: ReportClosing) {
    close.reset();
    setClosing(next);
  }

  return (
    <Card className="flex flex-col gap-3.5">
      <div className="flex items-start justify-between gap-3">
        <h2 lang="bn" className="text-base leading-[22px] font-semibold text-ink">
          {data.prompt_bn}
        </h2>
        <Badge tone="neutral">{questionTag(data)}</Badge>
      </div>

      {data.comments.map((comment) => (
        <div key={comment.id} className="flex items-center gap-2.5 rounded-control bg-canvas p-3">
          <Avatar name={comment.player_name} size={28} />
          <p lang="bn" className="min-w-0 text-[13px] leading-[18px] break-words text-ink">
            {comment.detail}
          </p>
        </div>
      ))}
      {data.comments.length === 0 && (
        <p className="text-[13px] leading-[18px] text-ink-3">
          {data.reports === 1 ? "The report came without a note." : `None of the ${bn(data.reports)} reports came with a note.`}
        </p>
      )}

      {data.source_change && <Notice tone="danger">{sourceChangeLine(data.source_change)}</Notice>}
      {pull.isError && <Notice tone="danger">{errorMessage(pull.error)}</Notice>}

      <div className="flex flex-wrap items-center gap-2.5">
        {canAct && (
          <label className="flex items-center gap-2.5 text-[13px] leading-[18px] font-medium text-ink">
            <Switch
              label="Pull from rounds until fixed"
              checked={data.pulled}
              disabled={pull.isPending}
              onChange={(pulled) => pull.mutate(pulled)}
            />
            Pull from rounds until fixed
          </label>
        )}
        <span className="flex-1" />
        {canAct && (
          <Button variant="secondary" onClick={() => ask("dismiss")}>
            Dismiss
          </Button>
        )}
        <ButtonLink href={`/questions/${data.question_id}`} variant="primary" icon="edit">
          Edit question
        </ButtonLink>
      </div>

      {canAct && (
        <div className="flex items-center justify-between gap-3">
          <p className="text-xs leading-[17px] text-ink-3">{rewardLine(data.reports, data.reward_coins)}</p>
          <Button variant="ghost" icon="check" onClick={() => ask("fix")}>
            Mark fixed
          </Button>
        </div>
      )}

      {text && closing && (
        <Dialog open onClose={() => setClosing(null)} title={text.title} description={`${questionTag(data)} · ${data.reports === 1 ? "1 report" : `${data.reports} reports`}`}>
          <div className="flex flex-col gap-4">
            <p className="text-sm leading-5 text-ink-2">{text.explains}</p>
            {close.isError && <Notice tone="danger">{errorMessage(close.error)}</Notice>}
            <DialogActions>
              <Button variant="secondary" disabled={close.isPending} onClick={() => setClosing(null)}>
                Cancel
              </Button>
              <Button busy={close.isPending} onClick={() => close.mutate(closing, { onSuccess: () => setClosing(null) })}>
                {text.confirm}
              </Button>
            </DialogActions>
          </div>
        </Dialog>
      )}
    </Card>
  );
}
