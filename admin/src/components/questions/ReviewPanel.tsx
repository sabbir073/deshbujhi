"use client";

import clsx from "clsx";
import Link from "next/link";
import { useState } from "react";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { ConfirmDialog } from "@/components/ui/Dialog";
import { Icon } from "@/components/ui/Icon";
import { Notice } from "@/components/ui/Notice";
import { useReviewQuestion } from "@/lib/api/questions";
import type { Question, ReviewDecision } from "@/lib/api/questions";
import { bn } from "@/lib/format";
import { errorMessage } from "@/lib/messages";
import { optionLetters, placeLabel, questionTypeLabels } from "@/lib/questions";

/** What a reviewer confirms before approving. The second line depends on the type. */
function checklistFor(question: Question): string[] {
  const shape: Record<Question["type"], string> = {
    mcq: "Only one option is correct",
    scenario: "Only one option is correct",
    true_false: "The statement is clearly true or clearly false",
    order: "The steps can only go in this order",
    match: "Each item fits only its own pair",
  };
  return [
    "Answer matches the official source",
    shape[question.type],
    "Plain Bangla, no party or religious slant",
    "Explanation and source filled in",
  ];
}

/** Who wrote what the reviewer sees: "Drafted by AI · edited by Editor S". */
function credit(question: Question): string {
  const writer = question.written_by?.name ?? "a former member";
  if (question.origin === "ai") return question.version > 1 ? `Drafted by AI · edited by ${writer}` : "Drafted by AI";
  if (question.origin === "import") return `Imported by ${writer}`;
  return `Written by ${writer}`;
}

function AnswerKey({ question }: { question: Question }) {
  const row = "rounded-control px-3.5 py-2.5 text-sm leading-5";
  if (question.type === "order") {
    return (
      <ol lang="bn" className="flex flex-col gap-2">
        {question.steps.map((step, index) => (
          <li key={index} className={clsx(row, "flex gap-2.5 bg-canvas text-ink")}>
            <span className="font-semibold text-brand">{bn(index + 1)}</span>
            {step}
          </li>
        ))}
      </ol>
    );
  }
  if (question.type === "match") {
    return (
      <ul lang="bn" className="flex flex-col gap-2">
        {question.pairs.map((pair, index) => (
          <li key={index} className={clsx(row, "flex items-center gap-2.5 bg-canvas text-ink")}>
            <span className="flex-1 font-semibold">{pair.left_bn}</span>
            <Icon name="link" className="shrink-0 text-ink-3" />
            <span className="flex-1">{pair.right_bn}</span>
          </li>
        ))}
      </ul>
    );
  }
  return (
    <ul lang="bn" className="flex flex-col gap-2">
      {question.options.map((option, index) => (
        <li
          key={index}
          className={clsx(row, option.correct ? "bg-success-soft font-semibold text-ink" : "bg-canvas text-ink-2")}
        >
          {optionLetters[index]}. {option.text_bn}
          {option.correct && <span className="sr-only"> (correct)</span>}
        </li>
      ))}
    </ul>
  );
}

type Props = {
  question: Question;
  /** False for members who may read the queue but not decide. */
  canDecide: boolean;
  onDecided: () => void;
};

/** One question of the queue with everything a reviewer needs to decide on it. */
export function ReviewPanel({ question, canDecide, onDecided }: Props) {
  const checklist = checklistFor(question);
  const [ticked, setTicked] = useState<boolean[]>(checklist.map(() => false));
  const [note, setNote] = useState("");
  const review = useReviewQuestion();
  const [rejecting, setRejecting] = useState(false);

  const decide = (decision: ReviewDecision) =>
    review.mutate({ id: question.id, decision, note: note.trim() }, { onSuccess: onDecided });
  const allTicked = ticked.every(Boolean);

  return (
    <Card className="flex min-w-0 flex-col gap-4">
      <div className="flex flex-wrap items-center gap-2">
        <Badge tone="primary">{questionTypeLabels[question.type]}</Badge>
        <Badge tone="neutral">{placeLabel(question)}</Badge>
        {question.area_note && <Badge tone="gold">{question.area_note}</Badge>}
        {question.needs_two_approvals && (
          <Badge tone="info">{question.first_approval ? "Second approval" : "Needs two approvals"}</Badge>
        )}
        <span className="ml-auto text-xs text-ink-3">{credit(question)}</span>
      </div>

      <h2 lang="bn" className="font-display text-[22px] leading-[30px] font-semibold text-ink">
        {question.prompt_bn}
      </h2>
      <AnswerKey question={question} />

      <div lang="bn" className="rounded-control bg-gold-soft px-3.5 py-3 text-sm leading-5">
        <p className="text-xs font-semibold text-gold-strong">কেন?</p>
        <p className="text-ink">{question.explanation_bn}</p>
        {question.action_bn && <p className="mt-1.5 text-ink-2">এখন কী করবেন: {question.action_bn}</p>}
      </div>

      <div className="flex flex-col gap-1 text-[13px] leading-[18px] text-ink-2">
        <p>
          Source:{" "}
          {question.source_url ? (
            <a href={question.source_url} target="_blank" rel="noreferrer" lang="bn" className="font-semibold text-brand hover:underline">
              {question.source_title}
            </a>
          ) : (
            <span lang="bn" className="font-semibold text-ink">
              {question.source_title}
            </span>
          )}
          {question.source_ref && <span lang="bn"> · {question.source_ref}</span>}
        </p>
        {question.source_quote && (
          <p lang="bn" className="text-ink-3">
            “{question.source_quote}”
          </p>
        )}
      </div>

      {canDecide && (
        <>
          <fieldset className="flex flex-col gap-2">
            <legend className="mb-2 text-[13px] text-ink-2">Reviewer checklist</legend>
            {checklist.map((line, index) => (
              <label key={line} className="flex cursor-pointer items-center gap-2.5 text-[13px] text-ink">
                <input
                  type="checkbox"
                  checked={ticked[index] ?? false}
                  onChange={(event) => setTicked(ticked.map((value, at) => (at === index ? event.target.checked : value)))}
                  className="peer sr-only"
                />
                <span className="inline-flex size-[18px] items-center justify-center rounded-full border border-line-strong text-white peer-checked:border-success peer-checked:bg-success peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary">
                  <Icon name="check" size={14} />
                </span>
                {line}
              </label>
            ))}
          </fieldset>

          {review.isError && <Notice tone="danger">{errorMessage(review.error)}</Notice>}

          <div className="flex flex-wrap items-center justify-end gap-3">
            <input
              lang="bn"
              aria-label="Note to the editor"
              placeholder='Note to the editor (needed for "Send back")'
              value={note}
              maxLength={500}
              onChange={(event) => setNote(event.target.value)}
              className="h-10 min-w-[260px] flex-1 rounded-control border border-line-strong bg-surface px-[13px] text-sm outline-none placeholder:text-ink-3 focus:border-primary focus:ring-2 focus:ring-primary-soft"
            />
            <Button variant="secondary" icon="replay" disabled={review.isPending || !note.trim()} onClick={() => decide("send_back")}>
              Send back
            </Button>
            <Button variant="danger" disabled={review.isPending} onClick={() => setRejecting(true)}>
              Reject
            </Button>
            <Button icon="check" disabled={review.isPending || !allTicked} onClick={() => decide("approve")}>
              Approve
            </Button>
          </div>
        </>
      )}
      {rejecting && (
        <ConfirmDialog
          title="Reject this question?"
          confirm="Reject"
          busy={review.isPending}
          onClose={() => setRejecting(false)}
          onConfirm={() => review.mutate({ id: question.id, decision: "reject", note: note.trim() }, { onSuccess: onDecided, onSettled: () => setRejecting(false) })}
        >
          It is retired and leaves the queue. To have it corrected, write a note and send it back instead.
        </ConfirmDialog>
      )}

      <Link href={`/questions/${question.id}`} className="self-start text-[13px] font-semibold text-brand hover:underline">
        Open in the editor
      </Link>
    </Card>
  );
}
