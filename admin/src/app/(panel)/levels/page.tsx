"use client";

import clsx from "clsx";
import Link from "next/link";
import { useState } from "react";

import { LevelStatusBadge } from "@/components/levels/LevelStatusBadge";
import { NewLevelDialog } from "@/components/levels/NewLevelDialog";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useLevels } from "@/lib/api/content";
import type { LevelRow } from "@/lib/api/content";
import { useCan } from "@/lib/api/hooks";
import { bn, bnPercent } from "@/lib/format";

/** "১৬২ / ২০০ approved", with a bar for the level that is being filled. */
function QuestionCount({ level }: { level: LevelRow }) {
  const filling = level.status === "needs_questions";
  return (
    <div className="flex w-[92px] flex-col gap-1 whitespace-nowrap">
      <span className={clsx(filling && "text-xs")}>
        {bn(level.approved)} / {bn(level.min_to_publish)} approved
      </span>
      {filling && (
        <span aria-hidden className="h-1 w-[92px] overflow-hidden rounded-full bg-surface-muted">
          <span
            className="block h-full rounded-full bg-gold"
            style={{ width: `${Math.min(100, (level.approved / level.min_to_publish) * 100)}%` }}
          />
        </span>
      )}
    </div>
  );
}

export default function LevelsPage() {
  const levels = useLevels();
  const canWrite = useCan("write_questions");
  const [adding, setAdding] = useState(false);

  if (levels.isPending) return <PageLoading />;
  if (levels.isError) return <PageError error={levels.error} onRetry={() => levels.refetch()} />;
  const { items, live, in_progress: inProgress, min_comments: minComments } = levels.data;
  const minQuestions = items[0]?.min_to_publish ?? 200;

  return (
    <>
      <PageHeader
        title="Levels"
        subtitle={`${bn(live)} live · ${bn(inProgress)} in progress · players never see the total`}
      >
        {canWrite && (
          <Button icon="add" onClick={() => setAdding(true)}>
            New level
          </Button>
        )}
      </PageHeader>

      <Table>
        <thead>
          <tr>
            <Th className="w-[52px]">#</Th>
            <Th>Level</Th>
            <Th className="w-[162px]">Questions</Th>
            <Th className="w-[112px]">Comments</Th>
            <Th className="w-[102px]">Pass rate</Th>
            <Th className="w-[122px]">Players on it</Th>
            <Th className="w-[146px]">Status</Th>
          </tr>
        </thead>
        <tbody>
          {items.map((level) => (
            <tr key={level.id} className={clsx("hover:bg-canvas", level.status === "needs_questions" && "bg-canvas")}>
              <Td className="font-semibold text-ink">{bn(level.number)}</Td>
              <Td>
                <Link href={`/levels/${level.id}`} lang="bn" className="font-semibold text-ink hover:text-brand">
                  {level.title_bn}
                </Link>
              </Td>
              <Td>
                <QuestionCount level={level} />
              </Td>
              <Td>{bn(level.comments)}</Td>
              <Td>{level.pass_percent === null ? "—" : bnPercent(level.pass_percent)}</Td>
              <Td>{level.status === "live" ? bn(level.players) : "—"}</Td>
              <Td className="py-[11px]">
                <LevelStatusBadge status={level.status} missing={level.missing} />
              </Td>
            </tr>
          ))}
          {items.length === 0 && (
            <tr>
              <Td colSpan={7}>No levels yet. Add the first one.</Td>
            </tr>
          )}
        </tbody>
      </Table>

      <Notice tone="info" className="px-4 py-3">
        A level can be published only when it has {minQuestions} approved questions and at least {minComments} comments.
        Every player gets a push when it opens, unless that push is switched off.
      </Notice>

      {adding && <NewLevelDialog nextNumber={(items[items.length - 1]?.number ?? 0) + 1} onClose={() => setAdding(false)} />}
    </>
  );
}
