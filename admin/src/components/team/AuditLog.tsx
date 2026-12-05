"use client";

import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useAudit } from "@/lib/api/hooks";
import { auditWhen } from "@/lib/format";
import { errorMessage } from "@/lib/messages";

/** Every change made in the panel: when, who, what and why. */
export function AuditLog() {
  const audit = useAudit();
  const entries = audit.data?.pages.flatMap((page) => page.items) ?? [];

  return (
    <section className="flex flex-col gap-3">
      <div className="flex items-center justify-between">
        <h2 className="text-base leading-[22px] font-semibold text-ink">Audit log</h2>
        <a
          href="/admin/v1/audit/export"
          download
          className="inline-flex h-10 items-center gap-2 rounded-control px-4 text-sm font-semibold text-brand hover:bg-primary-soft"
        >
          <Icon name="download" />
          Export log
        </a>
      </div>

      {audit.isError && <Notice tone="danger">{errorMessage(audit.error)}</Notice>}

      <Table>
        <thead>
          <tr>
            <Th className="w-[127px]">When</Th>
            <Th className="w-[122px]">Who</Th>
            <Th>Action</Th>
            <Th className="w-[28%]">Reason</Th>
          </tr>
        </thead>
        <tbody>
          {entries.map((entry) => (
            <tr key={entry.id}>
              <Td className="font-semibold whitespace-nowrap text-ink">{auditWhen(entry.at)}</Td>
              <Td>{entry.member_name}</Td>
              <Td>{entry.summary}</Td>
              <Td>{entry.reason || "—"}</Td>
            </tr>
          ))}
          {audit.isSuccess && entries.length === 0 && (
            <tr>
              <Td colSpan={4}>Nothing has been changed yet.</Td>
            </tr>
          )}
          {audit.isPending && (
            <tr>
              <Td colSpan={4}>Loading…</Td>
            </tr>
          )}
        </tbody>
      </Table>

      {audit.hasNextPage && (
        <Button variant="secondary" className="self-center" busy={audit.isFetchingNextPage} onClick={() => audit.fetchNextPage()}>
          Show older entries
        </Button>
      )}
    </section>
  );
}
