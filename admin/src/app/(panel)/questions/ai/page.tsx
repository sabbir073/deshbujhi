"use client";

import Link from "next/link";
import { useState } from "react";

import { DraftCard } from "@/components/ai/DraftCard";
import { DraftDialog } from "@/components/ai/DraftDialog";
import { SetupCard } from "@/components/ai/SetupCard";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { decisionsLine, runFailure } from "@/lib/aiDrafts";
import { useAiBoard, useSendAiDrafts, useStartAiDrafts, useUpdateAiDraft } from "@/lib/api/aiDrafts";
import type { AiDraftRun } from "@/lib/api/aiDrafts";
import { useLevels, useSources } from "@/lib/api/content";
import { useCan } from "@/lib/api/hooks";
import { ago } from "@/lib/format";
import { errorMessage } from "@/lib/messages";

const emptyBox = "rounded-card border border-dashed border-line-strong bg-surface p-5 text-sm text-ink-2";

/** The small pill beside the title of the drafts: when the last run ended. */
function RunBadge({ run }: { run: AiDraftRun }) {
  if (run.status === "running") return <Badge tone="primary">Drafting…</Badge>;
  if (run.status === "failed" || !run.finished_at) return null;
  const when = ago(run.finished_at);
  return <Badge tone="neutral">Generated {when.charAt(0).toLowerCase() + when.slice(1)}</Badge>;
}

export default function AiDraftPage() {
  const board = useAiBoard();
  const sources = useSources();
  const levels = useLevels();
  const canWrite = useCan("write_questions");
  const start = useStartAiDrafts();
  const update = useUpdateAiDraft();
  const send = useSendAiDrafts();
  // The draft that is open in the edit window.
  const [editing, setEditing] = useState<string | null>(null);
  // How many drafts the last "send" put in the review queue, until something else happens.
  const [sent, setSent] = useState<number | null>(null);

  const loading = board.isPending || sources.isPending || levels.isPending;
  const loadError = board.error ?? sources.error ?? levels.error;

  const run = board.data?.run ?? null;
  const drafts = board.data?.drafts ?? [];
  const running = run?.status === "running" || start.isPending;
  const kept = drafts.filter((draft) => draft.decision === "kept").length;
  const edited = drafts.find((draft) => draft.id === editing);
  // A refused edit shows in the edit window, any other refusal on the page.
  const failure = start.error ?? send.error ?? (edited ? null : update.error);

  function clearNotes() {
    setSent(null);
    start.reset();
    update.reset();
    send.reset();
  }

  return (
    <>
      <PageHeader title="AI draft" subtitle="Draft questions from an official source. A person checks every one." />

      {loading && !loadError && <PageLoading />}
      {loadError && (
        <PageError
          error={loadError}
          onRetry={() => {
            board.refetch();
            sources.refetch();
            levels.refetch();
          }}
        />
      )}
      {board.data && sources.data && levels.data && (
        <>
          {!canWrite && <Notice tone="info">Only owners and editors can draft questions.</Notice>}
          {canWrite && !board.data.available && (
            <Notice tone="info">
              The AI draft tool is switched off on this server. It starts to work once an Anthropic API key is set there.
            </Notice>
          )}
          {failure && <Notice tone="danger">{errorMessage(failure)}</Notice>}
          {sent !== null && (
            <Notice tone="success">
              {sent === 1 ? "1 draft" : `${sent} drafts`} went to the review queue.{" "}
              <Link href="/review" className="font-semibold underline">
                Open the review queue
              </Link>
            </Notice>
          )}

          <div className="grid grid-cols-1 xl:grid-cols-[420px_minmax(0,1fr)] items-start gap-4">
            <SetupCard
              sources={sources.data}
              levels={levels.data.items}
              lastRun={run}
              running={running}
              disabled={!canWrite || !board.data.available}
              onStart={(request) => {
                clearNotes();
                start.mutate(request);
              }}
            />

            <section className="flex min-w-0 flex-col gap-3">
              <div className="flex min-h-[23px] items-center justify-between gap-3">
                <h2 className="text-base leading-[22px] font-semibold text-ink">2. Drafts ({drafts.length})</h2>
                {run && <RunBadge run={run} />}
              </div>

              {run?.status === "failed" && !start.isPending && <Notice tone="danger">{runFailure(run.failure)}</Notice>}
              {running && (
                <p role="status" className={emptyBox}>
                  The model is reading the source and writing drafts. This can take a minute or two. You can leave the page
                  and come back.
                </p>
              )}
              {!running && drafts.length === 0 && (
                <p className={emptyBox}>
                  No drafts yet. Pick a source and a level on the left, then draft some questions. The source needs its text
                  in the Sources library.
                </p>
              )}

              {drafts.map((draft) => (
                <DraftCard
                  key={draft.id}
                  draft={draft}
                  canDecide={canWrite}
                  busy={update.isPending || send.isPending}
                  onDecide={(decision) => {
                    clearNotes();
                    update.mutate({ id: draft.id, update: { decision, question: draft.question } });
                  }}
                  onEdit={() => {
                    clearNotes();
                    setEditing(draft.id);
                  }}
                />
              ))}

              {drafts.length > 0 && (
                <div className="flex items-center justify-between gap-4 pt-1">
                  <p className="text-xs text-ink-3">{decisionsLine(drafts)}</p>
                  {canWrite && (
                    <Button
                      icon="task_alt"
                      busy={send.isPending}
                      disabled={kept === 0 || update.isPending}
                      onClick={() => {
                        clearNotes();
                        send.mutate(undefined, { onSuccess: setSent });
                      }}
                    >
                      Send kept drafts to review
                    </Button>
                  )}
                </div>
              )}
            </section>
          </div>

          {edited && (
            <DraftDialog
              key={edited.id}
              draft={edited}
              busy={update.isPending}
              failure={update.error}
              onClose={() => {
                update.reset();
                setEditing(null);
              }}
              onSave={(change) => update.mutate({ id: edited.id, update: change }, { onSuccess: () => setEditing(null) })}
            />
          )}
        </>
      )}
    </>
  );
}
