"use client";

import clsx from "clsx";
import { useState } from "react";

import { ReportPanel } from "@/components/reports/ReportPanel";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Table, Td, Th } from "@/components/ui/Table";
import { Tabs } from "@/components/ui/Tabs";
import { useReportQueue } from "@/lib/api/reports";
import type { ReportState } from "@/lib/api/reports";
import { bn } from "@/lib/format";
import { queueLine, reportReasons, reportTabs } from "@/lib/reports";

/** What an empty tab says. */
const nothingHere: Record<ReportState, string> = {
  open: "No open reports. When a player reports a question, it shows here.",
  fixed: "No report has led to a fix yet.",
  dismissed: "No report has been dismissed yet.",
};

/** The questions players reported, with what a reviewer can do about each. */
export function ReportedQuestions() {
  const [state, setState] = useState<ReportState>("open");
  // The question the reviewer clicked. Until then the first of the tab is open.
  const [picked, setPicked] = useState<string>();
  const queue = useReportQueue(state);

  const data = queue.data;
  const items = data?.items ?? [];
  const open = items.find((item) => item.question_id === picked) ?? items[0];
  // While another tab loads, the rows on screen still belong to the tab before.
  const showPanel = open !== undefined && !queue.isPlaceholderData;

  return (
    <>
      {data && <p className="text-[13px] text-ink-2">{queueLine(data.open)}</p>}
      <Tabs
        label="Reports by state"
        tabs={reportTabs(data)}
        active={state}
        onChange={(next) => {
          setState(next);
          setPicked(undefined);
        }}
      />

      {queue.isPending && <PageLoading />}
      {queue.isError && <PageError error={queue.error} onRetry={() => queue.refetch()} />}
      {data && (
        <div className="grid grid-cols-1 xl:grid-cols-[520px_minmax(0,1fr)] items-start gap-4">
          <Table>
            <thead>
              <tr>
                <Th>Question</Th>
                <Th className="w-[122px]">Reason</Th>
                <Th className="w-[86px]">Reports</Th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => {
                const reason = reportReasons[item.reason];
                const isOpen = item.question_id === open?.question_id;
                return (
                  <tr
                    key={item.question_id}
                    aria-selected={isOpen}
                    onClick={() => setPicked(item.question_id)}
                    className={clsx("cursor-pointer hover:bg-canvas", isOpen && "bg-canvas")}
                  >
                    <Td lang="bn" className="py-3.5">
                      <button type="button" className="text-left font-semibold text-ink" onClick={() => setPicked(item.question_id)}>
                        {item.prompt_bn}
                      </button>
                      {item.pulled && <span className="mt-0.5 block text-xs leading-[17px] text-ink-3">Pulled from rounds</span>}
                    </Td>
                    <Td className="py-[13px]">
                      <Badge tone={reason.tone}>{reason.label}</Badge>
                    </Td>
                    <Td className="py-3.5">{bn(item.reports)}</Td>
                  </tr>
                );
              })}
              {items.length === 0 && (
                <tr>
                  <Td colSpan={3}>{nothingHere[state]}</Td>
                </tr>
              )}
            </tbody>
          </Table>

          {showPanel && <ReportPanel key={`${open.question_id}-${state}`} questionId={open.question_id} state={state} />}
        </div>
      )}
    </>
  );
}
