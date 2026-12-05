import { Card, CardTitle } from "@/components/ui/Card";
import type { Question } from "@/lib/api/questions";
import { bnDayOfMoment } from "@/lib/format";
import { historyLine } from "@/lib/questions";

/** What happened to a question, newest first. */
export function HistoryCard({ question }: { question: Question }) {
  return (
    <Card className="flex flex-col gap-3">
      <CardTitle>History</CardTitle>
      <ol className="flex flex-col gap-2.5">
        {question.history.map((step, index) => (
          <li key={index} className="flex flex-col gap-0.5 text-[13px] leading-[18px]">
            <div className="flex items-baseline justify-between gap-3">
              <span className="text-ink-2">{historyLine(step, question.origin)}</span>
              <span lang="bn" className="shrink-0 font-semibold text-ink">
                {bnDayOfMoment(step.at)}
              </span>
            </div>
            {step.note && (
              <span lang="bn" className="text-xs text-ink-3">
                “{step.note}”
              </span>
            )}
          </li>
        ))}
      </ol>
    </Card>
  );
}
