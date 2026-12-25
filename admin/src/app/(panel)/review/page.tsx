"use client";

import clsx from "clsx";
import { useState } from "react";

import { ReviewPanel } from "@/components/questions/ReviewPanel";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Notice } from "@/components/ui/Notice";
import { useCan, useSession } from "@/lib/api/hooks";
import { useQuestion, useQuestionStep, useReviewQueue } from "@/lib/api/questions";
import type { ReviewItem } from "@/lib/api/questions";
import { bn, longAge, shortAge } from "@/lib/format";
import { errorMessage } from "@/lib/messages";
import { placeLabel, questionOriginLabels } from "@/lib/questions";

/** "Level 21 · AI draft · 1 h", and who has taken the question. */
function itemLine(item: ReviewItem, myId: string | undefined): string {
  const parts = [placeLabel(item), questionOriginLabels[item.origin], shortAge(item.submitted_at)];
  if (item.first_approved) parts.push("2nd approval");
  if (item.assigned_to) parts.push(item.assigned_to.id === myId ? "yours" : item.assigned_to.name);
  return parts.join(" · ");
}

export default function ReviewPage() {
  const queue = useReviewQueue();
  const session = useSession();
  const canDecide = useCan("approve_questions");
  const step = useQuestionStep();
  const [picked, setPicked] = useState<string | null>(null);

  // Without a pick, or once the picked question has left the queue, the first one is shown.
  const items = queue.data?.items ?? [];
  const selected = items.find((item) => item.id === picked) ?? items[0] ?? null;
  const question = useQuestion(selected?.id ?? null);
  const myId = session.data?.member.id;

  if (queue.isPending) return <PageLoading />;
  if (queue.isError) return <PageError error={queue.error} onRetry={() => queue.refetch()} />;
  const { waiting, oldest_at: oldestAt } = queue.data;

  return (
    <>
      <PageHeader
        title="Review queue"
        subtitle={oldestAt ? `${bn(waiting)} waiting · oldest ${longAge(oldestAt)}` : "Nothing is waiting"}
      >
        {canDecide && selected && selected.assigned_to?.id !== myId && (
          <Button variant="secondary" busy={step.isPending} onClick={() => step.mutate({ id: selected.id, step: "assign" })}>
            Assign to me
          </Button>
        )}
      </PageHeader>

      {step.isError && <Notice tone="danger">{errorMessage(step.error)}</Notice>}

      {selected === null ? (
        <Card className="text-sm text-ink-2">Every question has been checked. New ones show here when an editor sends them.</Card>
      ) : (
        <div className="grid grid-cols-1 xl:grid-cols-[380px_minmax(0,1fr)] items-start gap-5">
          <ul className="flex max-h-[250px] xl:max-h-[calc(100vh-190px)] flex-col gap-2.5 overflow-y-auto pr-1">
            {items.map((item) => (
              <li key={item.id}>
                <button
                  type="button"
                  aria-current={item.id === selected.id}
                  onClick={() => setPicked(item.id)}
                  className={clsx(
                    "flex w-full flex-col gap-1 rounded-card border px-3.5 py-3 text-left",
                    item.id === selected.id ? "border-primary bg-primary-soft" : "border-line bg-surface hover:bg-canvas",
                  )}
                >
                  <span lang="bn" className="line-clamp-1 text-[15px] leading-[22px] font-semibold text-ink">
                    {item.prompt_bn}
                  </span>
                  <span className="text-xs text-ink-3">{itemLine(item, myId)}</span>
                </button>
              </li>
            ))}
          </ul>

          {question.isPending && <PageLoading />}
          {question.isError && <PageError error={question.error} onRetry={() => question.refetch()} />}
          {question.data && (
            <ReviewPanel
              key={`${question.data.id}:${question.data.version}:${question.data.first_approval?.id ?? ""}`}
              question={question.data}
              canDecide={canDecide}
              onDecided={() => setPicked(null)}
            />
          )}
        </div>
      )}
    </>
  );
}
