"use client";

import { useState } from "react";

import { OptionsEditor } from "@/components/questions/OptionsEditor";
import { PairsEditor } from "@/components/questions/PairsEditor";
import { StepsEditor } from "@/components/questions/StepsEditor";
import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import type { AiDraft, AiDraftUpdate } from "@/lib/api/aiDrafts";
import { errorMessage } from "@/lib/messages";
import { MAX_QUESTION_DIFFICULTY, questionTypeLabels } from "@/lib/questions";

const difficulties = Array.from({ length: MAX_QUESTION_DIFFICULTY }, (_, index) => index + 1);

type Props = {
  draft: AiDraft;
  busy: boolean;
  /** Why the last save was refused, if it was. */
  failure: unknown;
  onSave: (update: AiDraftUpdate) => void;
  onClose: () => void;
};

/** Changes a draft before it is kept. The type, the level and the source stay as they are. */
export function DraftDialog({ draft, busy, failure, onSave, onClose }: Props) {
  const [question, setQuestion] = useState(draft.question);
  const hasOptions = question.type === "mcq" || question.type === "scenario" || question.type === "true_false";

  return (
    <Dialog open wide onClose={onClose} title="Edit draft" description={questionTypeLabels[question.type]}>
      <div className="flex flex-col gap-4">
        <TextField
          label="Question (Bangla)"
          lang="bn"
          required
          maxLength={500}
          value={question.prompt_bn}
          onChange={(event) => setQuestion({ ...question, prompt_bn: event.target.value })}
        />
        {hasOptions && (
          <OptionsEditor
            type={question.type}
            options={question.options}
            disabled={false}
            onChange={(options) => setQuestion({ ...question, options })}
          />
        )}
        {question.type === "order" && (
          <StepsEditor steps={question.steps} disabled={false} onChange={(steps) => setQuestion({ ...question, steps })} />
        )}
        {question.type === "match" && (
          <PairsEditor pairs={question.pairs} disabled={false} onChange={(pairs) => setQuestion({ ...question, pairs })} />
        )}
        <TextAreaField
          label="কেন? (explanation)"
          lang="bn"
          rows={2}
          maxLength={1000}
          value={question.explanation_bn}
          onChange={(event) => setQuestion({ ...question, explanation_bn: event.target.value })}
        />
        <TextField
          label="এখন কী করবেন (action card)"
          lang="bn"
          maxLength={200}
          value={question.action_bn}
          onChange={(event) => setQuestion({ ...question, action_bn: event.target.value })}
        />
        <div className="grid grid-cols-[minmax(0,2fr)_minmax(0,1fr)] gap-3">
          <TextField
            label="Section or page"
            lang="bn"
            maxLength={120}
            value={question.source_ref}
            onChange={(event) => setQuestion({ ...question, source_ref: event.target.value })}
          />
          <SelectField
            label="Difficulty"
            value={question.difficulty}
            onChange={(event) => setQuestion({ ...question, difficulty: Number(event.target.value) })}
          >
            {difficulties.map((step) => (
              <option key={step} value={step}>
                {step} of {MAX_QUESTION_DIFFICULTY}
              </option>
            ))}
          </SelectField>
        </div>
        <TextAreaField
          label="Passage the answer rests on"
          lang="bn"
          rows={2}
          maxLength={1000}
          value={question.source_quote}
          onChange={(event) => setQuestion({ ...question, source_quote: event.target.value })}
        />
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
      </div>
      <DialogActions>
        <Button variant="secondary" disabled={busy} onClick={() => onSave({ decision: draft.decision, question })}>
          Save
        </Button>
        <Button icon="check" busy={busy} onClick={() => onSave({ decision: "kept", question })}>
          Save and keep
        </Button>
      </DialogActions>
    </Dialog>
  );
}
