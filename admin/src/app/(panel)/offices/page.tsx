"use client";

import clsx from "clsx";
import { useState } from "react";

import { OfficeForm } from "@/components/offices/OfficeForm";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useCan } from "@/lib/api/hooks";
import { useOffice, useOffices } from "@/lib/api/offices";
import { toBnDigits } from "@/lib/format";
import { errorMessage } from "@/lib/messages";
import { firstLetter, officeTones } from "@/lib/offices";

const letterTones = {
  danger: "bg-danger-soft text-danger-strong",
  primary: "bg-primary-soft text-brand",
  success: "bg-success-soft text-success-strong",
  gold: "bg-gold-soft text-gold-strong",
  info: "bg-info-soft text-info",
  neutral: "bg-surface-muted text-ink-2",
};

/** What the right side shows: the first office until one is picked, an office, or a blank form. */
type Picked = { key: string } | "new" | null;

export default function OfficesPage() {
  const offices = useOffices();
  const canWrite = useCan("write_questions");
  const [picked, setPicked] = useState<Picked>(null);

  const shownKey = picked === "new" ? null : (picked?.key ?? offices.data?.[0]?.key ?? null);
  const office = useOffice(shownKey);

  return (
    <>
      <PageHeader title="Offices directory" subtitle={'Feeds the office cards and the in-app "কে কী করে" directory'}>
        {canWrite && (
          <Button icon="add" onClick={() => setPicked("new")}>
            Add office
          </Button>
        )}
      </PageHeader>

      {offices.isPending && <PageLoading />}
      {offices.isError && <PageError error={offices.error} onRetry={() => offices.refetch()} />}
      {offices.isSuccess && (
        <div className="flex items-start gap-3">
          <Table className="w-[520px] shrink-0">
            <thead>
              <tr>
                <Th>Office</Th>
                <Th className="w-[102px]">Hotline</Th>
                <Th className="w-[116px]">Card</Th>
              </tr>
            </thead>
            <tbody>
              {offices.data.map((row, index) => (
                <tr
                  key={row.key}
                  onClick={() => setPicked({ key: row.key })}
                  className={clsx("cursor-pointer", row.key === shownKey ? "bg-canvas" : "hover:bg-canvas")}
                >
                  <Td className="py-[12.5px]">
                    <div className="flex items-center gap-2.5">
                      <span
                        aria-hidden
                        lang="bn"
                        className={clsx(
                          "inline-flex size-8 shrink-0 items-center justify-center rounded-full text-[13px] font-semibold",
                          letterTones[officeTones[index % officeTones.length] ?? "neutral"],
                        )}
                      >
                        {firstLetter(row.name_bn)}
                      </span>
                      <div className="min-w-0">
                        <button
                          type="button"
                          lang="bn"
                          aria-current={row.key === shownKey || undefined}
                          className="block text-left text-sm leading-5 font-semibold text-ink"
                        >
                          {row.name_bn}
                        </button>
                        <p className="truncate text-xs leading-[17px] text-ink-3">{row.summary_en || row.name_en}</p>
                      </div>
                    </div>
                  </Td>
                  <Td>{row.hotline ? toBnDigits(row.hotline) : "—"}</Td>
                  <Td>{row.live ? <Badge tone="success">Live</Badge> : <Badge tone="neutral">Draft</Badge>}</Td>
                </tr>
              ))}
              {offices.data.length === 0 && (
                <tr>
                  <Td colSpan={3}>No offices yet. Add the first one that questions will point to.</Td>
                </tr>
              )}
            </tbody>
          </Table>

          {picked === "new" && (
            <OfficeForm key="new" office={null} readOnly={!canWrite} onSaved={(key) => setPicked({ key })} />
          )}
          {picked !== "new" && shownKey !== null && (
            <>
              {office.data && (
                <OfficeForm
                  key={office.data.key}
                  office={office.data}
                  readOnly={!canWrite}
                  onSaved={(key) => setPicked({ key })}
                />
              )}
              {!office.data && (
                <Card className="min-w-0 flex-1">
                  {office.isError ? (
                    <Notice tone="danger">{errorMessage(office.error)}</Notice>
                  ) : (
                    <p className="text-sm text-ink-3">Loading…</p>
                  )}
                </Card>
              )}
            </>
          )}
        </div>
      )}
    </>
  );
}
