"use client";

import Link from "next/link";
import { useState } from "react";
import type { ReactNode } from "react";

import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Notice } from "@/components/ui/Notice";
import { useClass, useClassAction } from "@/lib/api/classes";
import { useCan } from "@/lib/api/hooks";
import { averageScore, playedOf, reportReasonName, wrongShare } from "@/lib/classes";
import { bnDay, dhakaDay } from "@/lib/format";
import { errorMessage } from "@/lib/messages";

import { CloseClassDialog, MessageTeacherDialog } from "./ClassDialogs";

/** One line of the panel: what it is on the left, the value on the right. */
function Row({ label, lang, children }: { label: string; lang?: string; children: ReactNode }) {
  return (
    <div className="flex items-baseline justify-between gap-4 text-[13px] leading-[18px]">
      <dt className="shrink-0 text-ink-2">{label}</dt>
      <dd lang={lang} className="min-w-0 truncate text-right font-semibold text-ink">
        {children}
      </dd>
    </div>
  );
}

/** One class: who teaches it, how it played this week, what it gets wrong most, and what support can do. */
export function ClassPanel({ classId }: { classId: string }) {
  const group = useClass(classId);
  const change = useClassAction(classId);
  const canSupport = useCan("player_support");
  // The dialog that is open, if one is.
  const [asking, setAsking] = useState<"message" | "close" | null>(null);

  if (group.isPending) return <PageLoading />;
  if (group.isError) return <PageError error={group.error} onRetry={() => group.refetch()} />;
  const data = group.data;

  function ask(next: "message" | "close") {
    change.reset();
    setAsking(next);
  }

  return (
    <Card className="flex flex-col gap-3.5">
      <div className="flex items-start justify-between gap-3">
        <h2 lang="bn" className="text-base leading-[22px] font-semibold text-ink">
          {data.name}
        </h2>
        <Badge tone="primary">{data.code}</Badge>
      </div>

      <dl className="flex flex-col gap-3.5">
        <Row label="Teacher">
          <Link href={`/users/${data.teacher_id}`} className="hover:text-brand">
            {data.teacher_name} (@{data.teacher_username})
          </Link>
        </Row>
        <Row label="Created" lang="bn">
          {bnDay(dhakaDay(new Date(data.created_at)))}
        </Row>
        <Row label="Played this week">{playedOf(data.played_this_week, data.students)}</Row>
        <Row label="Average score">{averageScore(data.average_score, data.played_this_week)}</Row>
      </dl>

      <h3 className="mt-1 text-[13px] leading-[18px] font-semibold text-ink">Most-missed questions</h3>
      {data.most_missed.map((question) => (
        <div key={question.question_id} className="flex flex-col gap-1">
          <div className="flex items-baseline justify-between gap-2">
            <Link href={`/questions/${question.question_id}`} lang="bn" className="min-w-0 truncate text-[13px] leading-[18px] text-ink hover:text-brand">
              {question.prompt_bn}
            </Link>
            <span className="shrink-0 text-xs leading-[17px] font-semibold text-danger-strong">{wrongShare(question.wrong_percent)}</span>
          </div>
          <span className="h-1.5 rounded-full bg-coral" style={{ width: `${question.wrong_percent}%` }} />
        </div>
      ))}
      {data.most_missed.length === 0 && <p className="text-[13px] leading-[18px] text-ink-3">The class has not got a question wrong yet.</p>}

      {data.reports.length > 0 && (
        <>
          <h3 className="mt-1 text-[13px] leading-[18px] font-semibold text-ink">Reports about the teacher</h3>
          {data.reports.map((report) => (
            <div key={report.id} className="flex flex-col gap-0.5 rounded-control bg-danger-soft px-3 py-2.5 text-[13px] leading-[18px]">
              <span className="font-semibold text-danger-strong">{reportReasonName(report.reason)}</span>
              {report.note && <span className="break-words text-ink">{report.note}</span>}
            </div>
          ))}
        </>
      )}

      {change.isError && asking === null && <Notice tone="danger">{errorMessage(change.error)}</Notice>}
      {canSupport && (
        <div className="flex flex-wrap items-center gap-2">
          <Button variant="secondary" icon="mail" onClick={() => ask("message")}>
            Message teacher
          </Button>
          <Button variant="danger" className="h-[38px]" onClick={() => ask("close")}>
            Close class
          </Button>
          {data.reported && (
            <Button variant="ghost" disabled={change.isPending} onClick={() => change.mutate({ action: "dismiss_reports" })}>
              Dismiss reports
            </Button>
          )}
        </div>
      )}
      <p className="text-xs leading-[17px] text-ink-3">
        Students share only their normal profile. No extra student data is collected.
      </p>

      {asking === "message" && (
        <MessageTeacherDialog
          group={data}
          busy={change.isPending}
          failure={change.error}
          onClose={() => setAsking(null)}
          onSend={(title, body) => change.mutate({ action: "message", title, body }, { onSuccess: () => setAsking(null) })}
        />
      )}
      {asking === "close" && (
        <CloseClassDialog
          group={data}
          busy={change.isPending}
          failure={change.error}
          onClose={() => setAsking(null)}
          onConfirm={(reason) => change.mutate({ action: "close", reason }, { onSuccess: () => setAsking(null) })}
        />
      )}
    </Card>
  );
}
