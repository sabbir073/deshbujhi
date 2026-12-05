"use client";

import clsx from "clsx";
import Link from "next/link";
import { useRef, useState } from "react";
import type { DragEvent } from "react";

import { StatCard } from "@/components/overview/StatCard";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Icon } from "@/components/ui/Icon";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useCan } from "@/lib/api/hooks";
import { importFiles, useCancelImport, useCommitImport, useOpenImport, useUploadImport } from "@/lib/api/imports";
import type { QuestionImport } from "@/lib/api/imports";
import { ago, bn } from "@/lib/format";
import { errorMessage } from "@/lib/messages";

/** The spreadsheet kinds the API reads. */
const FILE_KINDS = ".csv,.xlsx";

function questions(count: number): string {
  return count === 1 ? "1 question" : `${count} questions`;
}

/** The bar that names the uploaded file, or asks for one. A file can also be dropped on it. */
function FileBar({ uploaded, busy, onFile }: { uploaded: QuestionImport | null; busy: boolean; onFile: (file: File) => void }) {
  const picker = useRef<HTMLInputElement>(null);
  const [over, setOver] = useState(false);

  function drop(event: DragEvent) {
    event.preventDefault();
    setOver(false);
    const file = event.dataTransfer.files[0];
    if (file && !busy) onFile(file);
  }

  return (
    <div
      onDragOver={(event) => {
        event.preventDefault();
        setOver(true);
      }}
      onDragLeave={() => setOver(false)}
      onDrop={drop}
      className={clsx(
        "flex h-[72px] items-center gap-3 rounded-card border bg-surface px-4",
        over ? "border-primary ring-2 ring-primary-soft" : "border-line",
      )}
    >
      <Icon name="collections_bookmark_f" size={24} className="text-brand" />
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm leading-5 font-semibold text-ink">{uploaded ? uploaded.file_name : "No file yet"}</p>
        <p className="text-xs leading-[17px] text-ink-3">
          {uploaded
            ? `${uploaded.rows_read} rows · uploaded ${ago(uploaded.uploaded_at).toLowerCase()}`
            : "Choose a CSV or XLSX file made from the template, or drop it here"}
        </p>
      </div>
      <input
        ref={picker}
        type="file"
        accept={FILE_KINDS}
        className="hidden"
        aria-label="Spreadsheet of questions"
        onChange={(event) => {
          const file = event.target.files?.[0];
          if (file) onFile(file);
          // The same file can be picked again after it was fixed.
          event.target.value = "";
        }}
      />
      <Button variant={uploaded ? "ghost" : "primary"} busy={busy} onClick={() => picker.current?.click()}>
        {uploaded ? "Replace file" : "Choose file"}
      </Button>
    </div>
  );
}

export default function BulkImportPage() {
  const open = useOpenImport();
  const canWrite = useCan("write_questions");
  const upload = useUploadImport();
  const commit = useCommitImport();
  const cancel = useCancelImport();
  // How many questions the last import sent to review, until the next file arrives.
  const [imported, setImported] = useState<number | null>(null);

  const uploaded = open.data ?? null;
  const failure = upload.error ?? commit.error ?? cancel.error;

  function send(file: File) {
    setImported(null);
    commit.reset();
    cancel.reset();
    upload.mutate(file);
  }

  return (
    <>
      <PageHeader title="Bulk import" subtitle="Upload a spreadsheet (CSV or XLSX) using the template">
        <ButtonLink href={importFiles.template} icon="download" download>
          Download template
        </ButtonLink>
      </PageHeader>

      {open.isPending && <PageLoading />}
      {open.isError && <PageError error={open.error} onRetry={() => open.refetch()} />}
      {open.isSuccess && !canWrite && <Notice tone="info">Only owners and editors can import questions.</Notice>}
      {open.isSuccess && canWrite && (
        <>
          <FileBar uploaded={uploaded} busy={upload.isPending} onFile={send} />

          {failure && <Notice tone="danger">{errorMessage(failure)}</Notice>}
          {imported !== null && (
            <Notice tone="success">
              {questions(imported)} went to the review queue as drafts.{" "}
              <Link href="/review" className="font-semibold underline">
                Open the review queue
              </Link>
            </Notice>
          )}

          {uploaded && (
            <>
              <div className="grid grid-cols-3 items-start gap-4">
                <StatCard title="Rows read" value={bn(uploaded.rows_read)} icon="quiz" fitContent />
                <StatCard
                  title="Ready to import"
                  value={bn(uploaded.ready)}
                  icon="check_circle_f"
                  badge={{ text: "Will go to review", tone: "success" }}
                />
                <StatCard
                  title="With errors"
                  value={bn(uploaded.with_errors)}
                  icon="error"
                  iconTone="danger"
                  badge={
                    uploaded.with_errors > 0
                      ? { text: "Fix and re-upload", tone: "danger" }
                      : { text: "Nothing to fix", tone: "success" }
                  }
                />
              </div>

              {uploaded.problems.length > 0 && (
                <section className="flex flex-col gap-5">
                  <div className="flex items-center justify-between">
                    <h2 className="text-base leading-[22px] font-semibold text-ink">Error report</h2>
                    <ButtonLink href={importFiles.problems(uploaded.id)} variant="ghost" icon="download" download>
                      Download error report
                    </ButtonLink>
                  </div>
                  <Table>
                    <thead>
                      <tr>
                        <Th className="w-[88px]">Row</Th>
                        <Th>Question</Th>
                        <Th className="w-[40%]">Problem</Th>
                        <Th className="w-[136px]">Column</Th>
                      </tr>
                    </thead>
                    <tbody>
                      {uploaded.problems.map((problem) => (
                        <tr key={problem.row} className="bg-danger-soft/40">
                          <Td>{bn(problem.row)}</Td>
                          <Td lang="bn" className="text-ink">
                            {problem.question || "—"}
                          </Td>
                          <Td>{problem.problem}</Td>
                          <Td>{problem.column}</Td>
                        </tr>
                      ))}
                    </tbody>
                  </Table>
                </section>
              )}

              <div className="flex items-center justify-between gap-4">
                <p className="text-xs text-ink-3">
                  Imported questions are saved as drafts and go to the review queue. Nothing is published directly.
                </p>
                <div className="flex shrink-0 items-center gap-2">
                  <Button
                    variant="secondary"
                    busy={cancel.isPending}
                    disabled={commit.isPending}
                    onClick={() => cancel.mutate(uploaded.id)}
                  >
                    Cancel
                  </Button>
                  <Button
                    icon="check"
                    busy={commit.isPending}
                    disabled={uploaded.ready === 0 || cancel.isPending}
                    onClick={() => commit.mutate(uploaded.id, { onSuccess: setImported })}
                  >
                    Import {questions(uploaded.ready)}
                  </Button>
                </div>
              </div>
            </>
          )}
        </>
      )}
    </>
  );
}
