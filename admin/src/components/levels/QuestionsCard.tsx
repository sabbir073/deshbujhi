import Link from "next/link";

import { Card, CardTitle } from "@/components/ui/Card";
import type { Level } from "@/lib/api/content";
import { bn } from "@/lib/format";

/** How far the question bank of the level is, with a way to its questions. */
export function QuestionsCard({ level }: { level: Level }) {
  const share = Math.min(100, (level.approved / level.min_to_publish) * 100);
  const waiting = level.questions - level.approved;

  return (
    <Card className="flex max-w-[520px] flex-col gap-3">
      <CardTitle>Questions</CardTitle>
      <p className="text-sm text-ink">
        {bn(level.approved)} / {bn(level.min_to_publish)} approved
      </p>
      <span aria-hidden className="h-1.5 overflow-hidden rounded-full bg-surface-muted">
        <span className="block h-full rounded-full bg-gold" style={{ width: `${share}%` }} />
      </span>
      <p className="text-[13px] leading-[18px] text-ink-2">
        {waiting > 0
          ? `${bn(waiting)} more are being written or wait for review.`
          : "No questions are being written or wait for review."}
      </p>
      <div className="flex gap-5 text-sm font-semibold text-brand">
        <Link href={`/questions?level=${level.number}`} className="hover:underline">
          Open the questions of this level
        </Link>
        <Link href={`/questions/new?level=${level.number}`} className="hover:underline">
          Write a question
        </Link>
      </div>
    </Card>
  );
}
