import clsx from "clsx";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import { answerOf, shortQuote } from "@/lib/aiDrafts";
import type { AiDraft } from "@/lib/api/aiDrafts";
import { questionTypeLabels } from "@/lib/questions";

type Props = {
  draft: AiDraft;
  /** False for a member who may only look. */
  canDecide: boolean;
  busy: boolean;
  onDecide: (decision: AiDraft["decision"]) => void;
  onEdit: () => void;
};

/** One draft of the model: the question, its answer and the passage it quotes. */
export function DraftCard({ draft, canDecide, busy, onDecide, onEdit }: Props) {
  const { question, decision } = draft;
  const quote = question.source_quote.trim();

  return (
    <article
      className={clsx(
        "flex flex-col gap-2 rounded-card border bg-surface p-[17px]",
        decision === "kept" ? "border-success" : "border-line",
        decision === "discarded" && "opacity-60",
      )}
    >
      <div className="flex min-h-10 items-center gap-2">
        <Badge tone="primary">{questionTypeLabels[question.type]}</Badge>
        {decision === "kept" && <Badge tone="success">Kept</Badge>}
        {decision === "discarded" && <Badge tone="neutral">Discarded</Badge>}
        <span className="flex-1" />
        {canDecide && decision === "open" && (
          <>
            <Button variant="ghost" className="h-[38px]" disabled={busy} onClick={() => onDecide("discarded")}>
              Discard
            </Button>
            <Button variant="secondary" icon="edit" disabled={busy} onClick={onEdit}>
              Edit
            </Button>
            <Button icon="check" className="h-[38px]" disabled={busy} onClick={() => onDecide("kept")}>
              Keep
            </Button>
          </>
        )}
        {canDecide && decision !== "open" && (
          <>
            <Button variant="ghost" icon="replay" className="h-[38px]" disabled={busy} onClick={() => onDecide("open")}>
              Undo
            </Button>
            {decision === "kept" && (
              <Button variant="secondary" icon="edit" disabled={busy} onClick={onEdit}>
                Edit
              </Button>
            )}
          </>
        )}
      </div>

      <h3 lang="bn" className="text-[15px] leading-[21px] font-semibold text-ink">
        {question.prompt_bn}
      </h3>
      <p lang="bn" className="text-[13px] leading-[18px] text-success-strong">
        Answer: {answerOf(question) || "—"}
      </p>

      <div className="flex flex-wrap items-center gap-2">
        {quote && (
          <p
            lang="bn"
            title={quote}
            className="inline-flex min-h-[29px] max-w-full items-center gap-1.5 rounded-lg bg-canvas px-2.5 py-1.5 text-xs leading-[17px] text-ink-2"
          >
            <Icon name="menu_book" size={14} className="shrink-0" />
            <span className="truncate">
              {shortQuote(quote)} {question.source_ref}
            </span>
          </p>
        )}
        {!draft.quote_found && (
          <p className="inline-flex min-h-[29px] items-center gap-1.5 rounded-lg bg-gold-soft px-2.5 py-1.5 text-xs leading-[17px] font-semibold text-gold-strong">
            <Icon name="error" size={14} className="shrink-0" />
            {quote ? "This passage is not in the source text. Check it." : "No passage quoted. Check the answer."}
          </p>
        )}
      </div>
    </article>
  );
}
