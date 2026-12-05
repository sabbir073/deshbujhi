"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";

import { FilterChip, ToggleChip } from "@/components/questions/FilterChip";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import { Table, Td, Th } from "@/components/ui/Table";
import { useLevels } from "@/lib/api/content";
import { useCan } from "@/lib/api/hooks";
import { useOffices } from "@/lib/api/offices";
import { QUESTIONS_PER_PAGE, useQuestions } from "@/lib/api/questions";
import type { QuestionFilters, QuestionStatus, QuestionType } from "@/lib/api/questions";
import { bn, bnPercent } from "@/lib/format";
import { questionStatusBadges, questionTypeLabels, questionTypes } from "@/lib/questions";
import { useDebounced } from "@/lib/useDebounced";

/** The filters picked with the chips. The search and the page are kept beside them. */
type Chosen = Omit<QuestionFilters, "search" | "page">;

const statuses = Object.keys(questionStatusBadges) as QuestionStatus[];

/** A link that looks like one of the page's buttons. */
function ButtonLink({ href, icon, primary, children }: { href: string; icon: string; primary?: boolean; children: string }) {
  const look = primary
    ? "bg-primary text-white hover:bg-brand"
    : "border border-line-strong bg-surface text-brand hover:bg-primary-soft";
  return (
    <Link
      href={href}
      className={`inline-flex h-10 shrink-0 items-center gap-2 rounded-control px-4 text-sm font-semibold whitespace-nowrap transition-colors ${look}`}
    >
      <Icon name={icon} />
      {children}
    </Link>
  );
}

function QuestionsList() {
  // A link from a level opens the list narrowed to that level.
  const fromLink = Number(useSearchParams().get("level"));
  const [filters, setFilters] = useState<Chosen>({
    level: Number.isInteger(fromLink) && fromLink > 0 ? fromLink : null,
    type: null,
    status: null,
    office: null,
    areaNote: false,
  });
  const [typed, setTyped] = useState("");
  const [page, setPage] = useState(0);
  const search = useDebounced(typed.trim());

  // A page number only makes sense for the search and filters it was reached with.
  const narrow = (change: Partial<Chosen>) => {
    setFilters((current) => ({ ...current, ...change }));
    setPage(0);
  };
  const questions = useQuestions({ ...filters, search, page });

  const levels = useLevels();
  const offices = useOffices();
  const canWrite = useCan("write_questions");

  const data = questions.data;
  const first = page * QUESTIONS_PER_PAGE;
  const office = offices.data?.find((item) => item.key === filters.office);

  return (
    <>
      <PageHeader title="Questions" subtitle={data ? `${bn(data.total)} total · ${bn(data.approved)} approved` : undefined}>
        {canWrite && (
          <>
            <ButtonLink href="/questions/ai" icon="lightbulb_f">
              AI draft
            </ButtonLink>
            <ButtonLink href="/questions/import" icon="download">
              Bulk import
            </ButtonLink>
            <ButtonLink href="/questions/new" icon="add" primary>
              New question
            </ButtonLink>
          </>
        )}
      </PageHeader>

      <div className="flex flex-wrap items-center gap-2.5">
        <label className="flex h-[42px] w-[300px] items-center gap-2.5 rounded-control border border-line-strong bg-surface px-3.5 focus-within:border-primary focus-within:ring-2 focus-within:ring-primary-soft">
          <Icon name="search" className="text-ink-3" />
          <input
            type="search"
            aria-label="Search question text"
            placeholder="Search question text"
            value={typed}
            onChange={(event) => {
              setTyped(event.target.value);
              setPage(0);
            }}
            className="h-full w-full min-w-0 bg-transparent text-sm outline-none placeholder:text-ink-3"
          />
        </label>
        <FilterChip
          label="Level"
          value={filters.level === null ? "" : String(filters.level)}
          shown={filters.level === null ? "" : bn(filters.level)}
          onChange={(value) => narrow({ level: value ? Number(value) : null })}
        >
          {levels.data?.items.map((level) => (
            <option key={level.id} value={level.number}>
              {bn(level.number)} · {level.title_bn}
            </option>
          ))}
        </FilterChip>
        <FilterChip
          label="Type"
          value={filters.type ?? ""}
          shown={filters.type ? questionTypeLabels[filters.type] : ""}
          onChange={(value) => narrow({ type: (value || null) as QuestionType | null })}
        >
          {questionTypes.map((type) => (
            <option key={type} value={type}>
              {questionTypeLabels[type]}
            </option>
          ))}
        </FilterChip>
        <FilterChip
          label="Status"
          value={filters.status ?? ""}
          shown={filters.status ? questionStatusBadges[filters.status].label : ""}
          onChange={(value) => narrow({ status: (value || null) as QuestionStatus | null })}
        >
          {statuses.map((status) => (
            <option key={status} value={status}>
              {questionStatusBadges[status].label}
            </option>
          ))}
        </FilterChip>
        <FilterChip
          label="Office"
          value={filters.office ?? ""}
          shown={office?.name_bn ?? ""}
          onChange={(value) => narrow({ office: value || null })}
        >
          {offices.data?.map((item) => (
            <option key={item.key} value={item.key}>
              {item.name_bn}
            </option>
          ))}
        </FilterChip>
        <ToggleChip label="Area note" on={filters.areaNote} onChange={(areaNote) => narrow({ areaNote })} />
      </div>

      {questions.isPending && <PageLoading />}
      {questions.isError && <PageError error={questions.error} onRetry={() => questions.refetch()} />}
      {data && (
        <>
          <Table>
            <thead>
              <tr>
                <Th>Question</Th>
                <Th className="w-[72px]">Level</Th>
                <Th className="w-[132px]">Type</Th>
                <Th className="w-[112px]">Correct rate</Th>
                <Th className="w-[200px]">Source</Th>
                <Th className="w-[126px]">Status</Th>
              </tr>
            </thead>
            <tbody>
              {data.items.map((question) => (
                <tr key={question.id} className="hover:bg-canvas">
                  <Td>
                    <Link
                      href={`/questions/${question.id}`}
                      lang="bn"
                      className="line-clamp-1 font-semibold text-ink hover:text-brand"
                    >
                      {question.prompt_bn}
                    </Link>
                  </Td>
                  <Td>{bn(question.level_number)}</Td>
                  <Td>{questionTypeLabels[question.type]}</Td>
                  <Td>{question.correct_percent === null ? "—" : bnPercent(question.correct_percent)}</Td>
                  <Td>
                    <span lang="bn" className="line-clamp-1">
                      {question.source_title || (question.origin === "ai" ? "AI draft" : "—")}
                    </span>
                  </Td>
                  <Td className="py-[11px]">
                    {question.needs_recheck ? (
                      <Badge tone="danger">Recheck</Badge>
                    ) : (
                      <Badge tone={questionStatusBadges[question.status].tone}>
                        {questionStatusBadges[question.status].label}
                      </Badge>
                    )}
                  </Td>
                </tr>
              ))}
              {data.items.length === 0 && (
                <tr>
                  <Td colSpan={6}>No questions fit. Change the search or the filters.</Td>
                </tr>
              )}
            </tbody>
          </Table>

          {data.matching > QUESTIONS_PER_PAGE && (
            <div className="flex items-center justify-end gap-3 text-[13px] text-ink-2">
              <span>
                {bn(first + 1)}–{bn(first + data.items.length)} of {bn(data.matching)}
              </span>
              <Button
                variant="secondary"
                disabled={page === 0}
                onClick={() => setPage(page - 1)}
              >
                Previous
              </Button>
              <Button
                variant="secondary"
                disabled={first + data.items.length >= data.matching}
                onClick={() => setPage(page + 1)}
              >
                Next
              </Button>
            </div>
          )}
        </>
      )}
    </>
  );
}

export default function QuestionsPage() {
  // The list reads the address, which Next asks to be done inside a Suspense boundary.
  return (
    <Suspense fallback={<PageLoading />}>
      <QuestionsList />
    </Suspense>
  );
}
