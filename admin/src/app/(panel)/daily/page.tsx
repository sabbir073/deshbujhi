"use client";

import clsx from "clsx";
import { useDeferredValue, useState } from "react";

import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Icon } from "@/components/ui/Icon";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useAutoFillDailyPlan, useDailyCandidates, useDailyPlan, useSetDailyPlan } from "@/lib/api/daily";
import type { DailyDay } from "@/lib/api/daily";
import { useCan } from "@/lib/api/hooks";
import { addTitle, correctRate, countLine, dayDate, dayName, dayStatus } from "@/lib/daily";
import { bn } from "@/lib/format";
import { errorMessage } from "@/lib/messages";

/** The questions that can still go into a day, with a search over the approved ones. */
function Candidates({ day, size, canWrite, busy, onAdd }: { day: DailyDay; size: number; canWrite: boolean; busy: boolean; onAdd: (id: string) => void }) {
  const [search, setSearch] = useState("");
  const asked = useDeferredValue(search.trim());
  const open = !day.locked && day.questions.length < size;
  const candidates = useDailyCandidates(day.day, asked, open);

  return (
    <Card className="flex flex-col gap-3 p-[21px]">
      <h2 className="text-base leading-[22px] font-semibold text-ink">{addTitle(day, size)}</h2>
      {open && (
        <>
          <label className="flex h-[42px] items-center gap-2 rounded-control border border-line-strong bg-surface px-[13px] focus-within:border-primary focus-within:ring-2 focus-within:ring-primary-soft">
            <Icon name="search" className="text-ink-3" />
            <input
              lang="bn"
              value={search}
              maxLength={80}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search approved questions"
              aria-label="Search approved questions"
              className="h-full w-full min-w-0 bg-transparent text-sm outline-none placeholder:text-ink-3"
            />
          </label>
          {candidates.data?.items.map((question) => (
            <button
              key={question.id}
              type="button"
              lang="bn"
              disabled={!canWrite || busy}
              onClick={() => onAdd(question.id)}
              className="flex min-h-[38px] items-center justify-between gap-3 rounded-control bg-canvas px-3 py-2 text-left text-sm leading-5 text-ink hover:bg-primary-soft disabled:cursor-not-allowed disabled:opacity-60"
            >
              <span className="min-w-0 break-words">{question.prompt_bn}</span>
              <Icon name="add" className="shrink-0 text-brand" />
            </button>
          ))}
          {candidates.data?.items.length === 0 && (
            <p className="text-[13px] leading-[18px] text-ink-3">
              {asked ? "No approved question matches." : "No approved question is left: the rest are on another day or were asked in the last 60 days."}
            </p>
          )}
          {candidates.isError && <Notice tone="danger">{errorMessage(candidates.error)}</Notice>}
        </>
      )}
      <p className="text-xs leading-[17px] text-ink-3">Mix levels and topics. Questions used in the last 60 days are hidden.</p>
    </Card>
  );
}

export default function DailyPlannerPage() {
  const plan = useDailyPlan();
  const save = useSetDailyPlan();
  const autoFill = useAutoFillDailyPlan();
  const canWrite = useCan("write_questions");
  // The day the member clicked. Until then the first day that still needs questions is open.
  const [picked, setPicked] = useState<string>();

  const data = plan.data;
  const days = data?.days ?? [];
  const size = data?.size ?? 5;
  const today = days[0]?.day ?? "";
  const open = days.find((day) => day.day === picked) ?? days.find((day) => !day.locked && day.questions.length < size) ?? days[0];

  function setQuestions(day: DailyDay, questionIds: string[]) {
    save.mutate({ day: day.day, questionIds });
  }

  return (
    <>
      <PageHeader title="Daily challenge planner" subtitle={`${size} questions a day, the same for everyone, picked from approved questions`}>
        {canWrite && (
          <Button variant="secondary" icon="lightbulb_f" busy={autoFill.isPending} onClick={() => autoFill.mutate()}>
            Auto-fill next 7 days
          </Button>
        )}
      </PageHeader>

      {plan.isPending && <PageLoading />}
      {plan.isError && <PageError error={plan.error} onRetry={() => plan.refetch()} />}
      {autoFill.isError && <Notice tone="danger">{errorMessage(autoFill.error)}</Notice>}
      {autoFill.isSuccess && !save.isPending && <Notice tone="success">The empty places of the next 7 days are filled where enough approved questions were left.</Notice>}
      {save.isError && <Notice tone="danger">{errorMessage(save.error)}</Notice>}
      {data && open && (
        <>
          <div className="grid grid-cols-4 gap-3 xl:grid-cols-7">
            {days.map((day) => {
              const status = dayStatus(day, size);
              const isOpen = day.day === open.day;
              return (
                <button
                  key={day.day}
                  type="button"
                  aria-pressed={isOpen}
                  onClick={() => setPicked(day.day)}
                  className={clsx(
                    "flex min-w-0 flex-col items-start gap-1.5 rounded-card border p-[15px] text-left",
                    isOpen ? "border-primary bg-primary-soft" : "border-line bg-surface hover:bg-canvas",
                  )}
                >
                  <span lang="bn" className="text-[13px] leading-[18px] text-ink-2">
                    {dayName(day.day, today)}
                  </span>
                  <span lang="bn" className="text-[15px] leading-[21px] font-semibold text-ink">
                    {dayDate(day.day)}
                  </span>
                  <span className="text-xs leading-[17px] text-ink-3">{countLine(day.questions.length, size)}</span>
                  <Badge tone={status.tone}>{status.label}</Badge>
                </button>
              );
            })}
          </div>

          <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_420px] items-start gap-4">
            <Table>
              <thead>
                <tr>
                  <Th>
                    <span lang="bn">{dayDate(open.day)}</span> · picked
                  </Th>
                  <Th className="w-[72px]">Level</Th>
                  <Th className="w-[112px]">Correct rate</Th>
                  <Th className="w-[56px]">
                    <span className="sr-only">Actions</span>
                  </Th>
                </tr>
              </thead>
              <tbody>
                {open.questions.map((question) => (
                  <tr key={question.id}>
                    <Td lang="bn" className="text-ink">
                      {question.prompt_bn}
                    </Td>
                    <Td>{bn(question.level)}</Td>
                    <Td>{correctRate(question.correct_percent)}</Td>
                    <Td>
                      {canWrite && !open.locked && (
                        <button
                          type="button"
                          aria-label="Take the question out of the day"
                          disabled={save.isPending}
                          onClick={() =>
                            setQuestions(
                              open,
                              open.questions.filter((kept) => kept.id !== question.id).map((kept) => kept.id),
                            )
                          }
                          className="-m-1.5 flex size-[30px] items-center justify-center text-ink-2 hover:text-danger-strong disabled:opacity-60"
                        >
                          <Icon name="close" />
                        </button>
                      )}
                    </Td>
                  </tr>
                ))}
                {open.questions.length === 0 && (
                  <tr>
                    <Td colSpan={4}>
                      Nothing is picked for this day yet. If it stays that way, the server picks {size} questions on its own when the day comes.
                    </Td>
                  </tr>
                )}
              </tbody>
            </Table>

            <Candidates
              key={open.day}
              day={open}
              size={size}
              canWrite={canWrite}
              busy={save.isPending}
              onAdd={(id) => setQuestions(open, [...open.questions.map((kept) => kept.id), id])}
            />
          </div>
        </>
      )}
    </>
  );
}
