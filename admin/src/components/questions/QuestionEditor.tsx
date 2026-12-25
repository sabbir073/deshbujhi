"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

import { PageHeader } from "@/components/shell/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardTitle } from "@/components/ui/Card";
import { ConfirmDialog } from "@/components/ui/Dialog";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { Tabs } from "@/components/ui/Tabs";
import { useCan } from "@/lib/api/hooks";
import { useOffices } from "@/lib/api/offices";
import { useLastStepRefusal, useQuestionStep, useSaveQuestion } from "@/lib/api/questions";
import type { Question, QuestionInput } from "@/lib/api/questions";
import { useLeaveGuard } from "@/lib/leaveGuard";
import { errorMessage } from "@/lib/messages";
import { emptyQuestion, placeLabel, questionTypeLabels, questionTypes, switchType } from "@/lib/questions";
import type { KeptAnswers, QuestionPlace } from "@/lib/questions";

import { HistoryCard } from "./HistoryCard";
import { OptionsEditor } from "./OptionsEditor";
import { PairsEditor } from "./PairsEditor";
import { SourceCard } from "./SourceCard";
import { StepsEditor } from "./StepsEditor";

const statusWords: Record<Question["status"], string> = {
  draft: "draft",
  in_review: "in review",
  approved: "approved by a reviewer",
  retired: "retired",
};

/** The part of a question the editor changes. */
function inputOf(question: Question): QuestionInput {
  return {
    type: question.type,
    level_number: question.level_number,
    event_key: question.event_key,
    prompt_bn: question.prompt_bn,
    prompt_en: question.prompt_en,
    explanation_bn: question.explanation_bn,
    action_bn: question.action_bn,
    options: question.options,
    steps: question.steps,
    pairs: question.pairs,
    difficulty: question.difficulty,
    source_id: question.source_id,
    source_ref: question.source_ref,
    source_quote: question.source_quote,
    office_key: question.office_key,
    area_note: question.area_note,
    checked_on: question.checked_on,
  };
}

type Props = {
  /** The question to change, or null to write a new one. */
  question: Question | null;
  /** The level or special day a new question starts in. */
  place?: QuestionPlace;
};

/** One editor for the five types of question. The tabs pick the type. */
export function QuestionEditor({ question, place = { level_number: 1 } }: Props) {
  const router = useRouter();
  const saved = question ? inputOf(question) : null;
  const [input, setInput] = useState<QuestionInput>(saved ?? emptyQuestion(place));

  // The answers typed for another type, so a look at its tab does not lose them.
  const [kept, setKept] = useState<KeptAnswers>({});
  const [retiring, setRetiring] = useState(false);

  const canWrite = useCan("write_questions");
  const offices = useOffices();
  const save = useSaveQuestion(question?.id ?? null);
  const step = useQuestionStep();

  const status = question?.status ?? "draft";
  const disabled = !canWrite || status === "retired";
  const dirty = saved === null || JSON.stringify(input) !== JSON.stringify(saved);
  useLeaveGuard(!disabled && JSON.stringify(input) !== JSON.stringify(saved ?? emptyQuestion(place)));
  const busy = save.isPending || step.isPending;
  const failure = useLastStepRefusal(question) ?? save.error ?? step.error;

  /** Saves what is typed, if anything changed, and gives the saved question. */
  async function saveIfNeeded(): Promise<Question> {
    if (question && !dirty) return question;
    return save.mutateAsync(input);
  }

  // The mutations keep a failure for the notice below, so nothing is thrown on from here.
  async function saveOnly() {
    try {
      const result = await saveIfNeeded();
      if (!question) router.replace(`/questions/${result.id}`);
    } catch {}
  }

  async function sendToReview() {
    try {
      const result = await saveIfNeeded();
      // A new question shows under its own address even when the review refuses it.
      if (!question) router.replace(`/questions/${result.id}`);
      await step.mutateAsync({ id: result.id, step: "submit", version: result.version });
    } catch {}
  }

  const hasOptions = input.type === "mcq" || input.type === "scenario" || input.type === "true_false";
  const subtitle = question
    ? `${placeLabel(input)} · version ${question.version} · ${statusWords[status]}`
    : `${placeLabel(input)} · draft`;

  return (
    <>
      <PageHeader title={question ? `Edit question · Q-${question.number}` : "New question"} subtitle={subtitle}>
        {question && canWrite && status !== "retired" && (
          <Button
            variant="ghost"
            className="text-danger-strong"
            disabled={busy}
            onClick={() => setRetiring(true)}
          >
            Retire
          </Button>
        )}
        {question && canWrite && status === "retired" && (
          <Button icon="restart_alt" busy={step.isPending} onClick={() => step.mutate({ id: question.id, step: "restore" })}>
            Restore as a draft
          </Button>
        )}
        {!disabled && status !== "in_review" && (
          <>
            <Button variant="secondary" icon={question ? "check" : undefined} disabled={busy || !dirty} onClick={saveOnly}>
              {status === "draft" ? "Save draft" : "Save"}
            </Button>
            <Button icon="task_alt" busy={busy} onClick={sendToReview}>
              Send to review
            </Button>
          </>
        )}
        {!disabled && status === "in_review" && (
          <Button icon="check" busy={busy} disabled={!dirty} onClick={saveOnly}>
            Save
          </Button>
        )}
      </PageHeader>

      <Tabs
        label="Type of question"
        active={input.type}
        onChange={(type) => {
          if (disabled) return;
          const next = switchType(input, type, kept);
          setInput(next.input);
          setKept(next.kept);
        }}
        tabs={questionTypes.map((type) => ({ key: type, label: questionTypeLabels[type] }))}
      />

      {failure && <Notice tone="danger">{errorMessage(failure)}</Notice>}
      {question?.needs_recheck && (
        <Notice tone="danger">
          The source of this question changed. Check the answer against it and send the question to review again.
        </Notice>
      )}
      {question && status === "draft" && question.review_note && (
        <Notice tone="gold">
          A reviewer sent this back: <span lang="bn">{question.review_note}</span>
        </Notice>
      )}
      {question && status === "approved" && !disabled && (
        <Notice tone="info">
          This question is in the game. Saving a change takes it out of the rounds until a reviewer approves the new
          version.
        </Notice>
      )}

      <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1.95fr)_minmax(0,1fr)] items-start gap-5">
        <Card className="flex flex-col gap-4">
          {input.type === "order" && (
            <div className="flex items-center justify-between">
              <CardTitle>Put in order</CardTitle>
              <Badge tone="primary">Steps are shuffled for players</Badge>
            </div>
          )}
          {input.type === "match" && (
            <div className="flex items-center justify-between">
              <CardTitle>Match pairs</CardTitle>
              <Badge tone="primary">{input.pairs.length} pairs</Badge>
            </div>
          )}

          <TextField
            label="Question (Bangla)"
            lang="bn"
            required
            maxLength={500}
            disabled={disabled}
            value={input.prompt_bn}
            onChange={(event) => setInput({ ...input, prompt_bn: event.target.value })}
          />
          <TextField
            label="Question (English, optional)"
            maxLength={500}
            disabled={disabled}
            value={input.prompt_en}
            onChange={(event) => setInput({ ...input, prompt_en: event.target.value })}
          />

          {hasOptions && (
            <OptionsEditor
              type={input.type}
              options={input.options}
              disabled={disabled}
              onChange={(options) => setInput({ ...input, options })}
            />
          )}
          {input.type === "order" && (
            <StepsEditor steps={input.steps} disabled={disabled} onChange={(steps) => setInput({ ...input, steps })} />
          )}
          {input.type === "match" && (
            <PairsEditor pairs={input.pairs} disabled={disabled} onChange={(pairs) => setInput({ ...input, pairs })} />
          )}

          <TextAreaField
            label="কেন? (explanation)"
            lang="bn"
            rows={2}
            maxLength={1000}
            disabled={disabled}
            value={input.explanation_bn}
            onChange={(event) => setInput({ ...input, explanation_bn: event.target.value })}
          />
          <div className="grid grid-cols-[minmax(0,2fr)_minmax(0,1fr)] gap-3">
            <TextField
              label="এখন কী করবেন (action card)"
              lang="bn"
              maxLength={200}
              disabled={disabled}
              value={input.action_bn}
              onChange={(event) => setInput({ ...input, action_bn: event.target.value })}
            />
            <SelectField
              label="Office card"
              lang="bn"
              disabled={disabled}
              value={input.office_key ?? ""}
              onChange={(event) => setInput({ ...input, office_key: event.target.value || null })}
            >
              <option value="">None</option>
              {offices.data?.map((office) => (
                <option key={office.key} value={office.key}>
                  {office.name_bn}
                </option>
              ))}
            </SelectField>
          </div>
        </Card>

        <div className="flex flex-col gap-5">
          <SourceCard value={input} onChange={setInput} disabled={disabled} />
          {question && <HistoryCard question={question} />}
        </div>
      </div>

      {question && retiring && (
        <ConfirmDialog
          title="Retire this question?"
          confirm="Retire"
          busy={step.isPending}
          onClose={() => setRetiring(false)}
          onConfirm={() => step.mutate({ id: question.id, step: "retire" }, { onSettled: () => setRetiring(false) })}
        >
          {status === "approved" ? "Players stop getting it at once. " : ""}It can be restored later as a draft, and then needs a review again.
          {dirty && " The changes you typed are not saved and will be lost."}
        </ConfirmDialog>
      )}
    </>
  );
}
