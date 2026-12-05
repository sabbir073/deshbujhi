"use client";

import { useState } from "react";

import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { SourceDialog } from "@/components/sources/SourceDialog";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useSources } from "@/lib/api/content";
import type { Source } from "@/lib/api/content";
import { useCan } from "@/lib/api/hooks";
import { linkHost, sourceKindLabels, sourceKindLetters, sourceStatusBadges } from "@/lib/content";
import { bn, bnDay } from "@/lib/format";

/** What the dialog shows: nothing, a blank form, or one source. */
type Opened = { source: Source | null } | null;

function StatusBadge({ source }: { source: Source }) {
  const badge = sourceStatusBadges[source.status];
  const label =
    source.status === "changed" && source.to_recheck > 0
      ? `${badge.label} · ${source.to_recheck} questions to recheck`
      : badge.label;
  return <Badge tone={badge.tone}>{label}</Badge>;
}

export default function SourcesPage() {
  const sources = useSources();
  const canWrite = useCan("write_questions");
  const [opened, setOpened] = useState<Opened>(null);

  return (
    <>
      <PageHeader title="Sources library" subtitle="Official laws, gazettes and websites that questions cite">
        {canWrite && (
          <Button icon="add" onClick={() => setOpened({ source: null })}>
            Add source
          </Button>
        )}
      </PageHeader>

      {sources.isPending && <PageLoading />}
      {sources.isError && <PageError error={sources.error} onRetry={() => sources.refetch()} />}
      {sources.isSuccess && (
        <Table>
          <thead>
            <tr>
              <Th>Source</Th>
              <Th className="w-[122px]">Type</Th>
              <Th className="w-[112px]">Questions</Th>
              <Th className="w-[142px]">Last checked</Th>
              <Th className="w-[230px]">Status</Th>
            </tr>
          </thead>
          <tbody>
            {sources.data.map((source) => (
              <tr key={source.id} className="hover:bg-canvas">
                <Td className="py-[12.5px]">
                  <div className="flex items-center gap-2.5">
                    <span
                      aria-hidden
                      className={`inline-flex size-8 shrink-0 items-center justify-center rounded-full text-[13px] font-semibold ${
                        source.kind === "website" ? "bg-info-soft text-info" : "bg-primary-soft text-brand"
                      }`}
                    >
                      {sourceKindLetters[source.kind]}
                    </span>
                    <div className="min-w-0">
                      <button
                        type="button"
                        lang="bn"
                        onClick={() => setOpened({ source })}
                        className="block text-left text-sm leading-5 font-semibold text-ink hover:text-brand"
                      >
                        {source.title_bn}
                      </button>
                      <p className="truncate text-xs leading-[17px] text-ink-3">{linkHost(source.url) || "Not online"}</p>
                    </div>
                  </div>
                </Td>
                <Td>{sourceKindLabels[source.kind]}</Td>
                <Td>{bn(source.questions)}</Td>
                <Td>{bnDay(source.last_checked_on)}</Td>
                <Td>
                  <StatusBadge source={source} />
                </Td>
              </tr>
            ))}
            {sources.data.length === 0 && (
              <tr>
                <Td colSpan={5}>No sources yet. Add the first law or website that questions will cite.</Td>
              </tr>
            )}
          </tbody>
        </Table>
      )}

      <Notice tone="gold" className="px-4 py-3">
        When a source changes, every question that cites it is flagged for a recheck and can be pulled from rounds until
        it is fixed.
      </Notice>

      {opened && (
        <SourceDialog
          key={opened.source?.id ?? "new"}
          source={opened.source}
          readOnly={!canWrite}
          onClose={() => setOpened(null)}
        />
      )}
    </>
  );
}
