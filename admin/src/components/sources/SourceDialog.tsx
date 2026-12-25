"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { SelectField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { useDeleteSource, useMarkSourceChanged, useMarkSourceChecked, useSaveSource, useSource } from "@/lib/api/content";
import type { Source, SourceInput } from "@/lib/api/content";
import { sourceKindLabels, sourceKinds } from "@/lib/content";
import { bn, bnDay } from "@/lib/format";
import { errorMessage } from "@/lib/messages";

type Props = {
  /** The source to change, or null to add a new one. */
  source: Source | null;
  readOnly: boolean;
  onClose: () => void;
};

const emptyInput: SourceInput = { title_bn: "", url: "", kind: "act", body_text: "" };

/** Adds a source, or shows one with everything that can be done to it. */
export function SourceDialog({ source, readOnly, onClose }: Props) {
  // The list leaves the long text out, so an existing source is read in full first.
  const full = useSource(source?.id ?? null);
  if (source && !full.data) {
    return (
      <Dialog open onClose={onClose} title={source.title_bn}>
        {full.isError ? <Notice tone="danger">{errorMessage(full.error)}</Notice> : <p className="text-sm text-ink-3">Loading…</p>}
      </Dialog>
    );
  }
  return <SourceForm source={full.data ?? null} readOnly={readOnly} onClose={onClose} />;
}

function SourceForm({ source, readOnly, onClose }: Props) {
  const [input, setInput] = useState<SourceInput>(
    source ? { title_bn: source.title_bn, url: source.url, kind: source.kind, body_text: source.body_text } : emptyInput,
  );
  const [pullQuestions, setPullQuestions] = useState(false);
  const [confirmingDelete, setConfirmingDelete] = useState(false);

  const save = useSaveSource();
  const markChecked = useMarkSourceChecked();
  const markChanged = useMarkSourceChanged();
  const remove = useDeleteSource();
  const [confirmingChange, setConfirmingChange] = useState(false);
  const before = source ? { title_bn: source.title_bn, url: source.url, kind: source.kind, body_text: source.body_text } : emptyInput;
  const changed = !readOnly && JSON.stringify(input) !== JSON.stringify(before);
  const busy = save.isPending || markChecked.isPending || markChanged.isPending || remove.isPending;
  const failure = save.error ?? markChecked.error ?? markChanged.error ?? remove.error;
  const done = { onSuccess: onClose };

  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate({ id: source?.id ?? null, input }, done);
  }

  return (
    <Dialog
      open
      changed={changed}
      onClose={onClose}
      title={source ? "Source" : "Add source"}
      description={
        source
          ? `Last checked ${bnDay(source.last_checked_on)} · cited by ${bn(source.questions)} questions`
          : "An official law, gazette or website that questions cite."
      }
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <TextField
          label="Title (Bangla)"
          lang="bn"
          required
          maxLength={200}
          disabled={readOnly}
          autoFocus={!source}
          value={input.title_bn}
          onChange={(event) => setInput({ ...input, title_bn: event.target.value })}
        />
        <div className="grid grid-cols-[minmax(0,1fr)_140px] gap-3">
          <TextField
            label="Link"
            type="url"
            placeholder="https://"
            disabled={readOnly}
            value={input.url}
            onChange={(event) => setInput({ ...input, url: event.target.value })}
          />
          <SelectField
            label="Type"
            disabled={readOnly}
            value={input.kind}
            onChange={(event) => setInput({ ...input, kind: event.target.value as SourceInput["kind"] })}
          >
            {sourceKinds.map((kind) => (
              <option key={kind} value={kind}>
                {sourceKindLabels[kind]}
              </option>
            ))}
          </SelectField>
        </div>
        <label className="flex flex-col gap-1.5">
          <span className="text-[13px] leading-[18px] text-ink-2">Text of the source</span>
          <textarea
            lang="bn"
            rows={5}
            disabled={readOnly}
            value={input.body_text ?? ""}
            onChange={(event) => setInput({ ...input, body_text: event.target.value })}
            className="w-full rounded-control border border-line-strong bg-surface px-[13px] py-2.5 text-sm text-ink outline-none focus:border-primary focus:ring-2 focus:ring-primary-soft disabled:bg-canvas"
          />
          <span className="text-xs text-ink-3">Paste the law or page here. The AI draft tool quotes from it.</span>
        </label>

        {failure && <Notice tone="danger">{errorMessage(failure)}</Notice>}

        {source && !readOnly && (
          <div className="flex flex-col gap-3 rounded-control border border-line p-3">
            <p className="text-[13px] font-semibold text-ink">Checking the source</p>
            <div className="flex flex-wrap items-center gap-2">
              <Button variant="secondary" icon="check" disabled={busy || changed} onClick={() => markChecked.mutate(source.id, done)}>
                I checked it today, nothing changed
              </Button>
            </div>
            <div className="flex flex-col gap-2 border-t border-line pt-3">
              <label className="flex items-start gap-2 text-[13px] text-ink-2">
                <input
                  type="checkbox"
                  className="mt-0.5 size-4 accent-primary"
                  checked={pullQuestions}
                  onChange={(event) => setPullQuestions(event.target.checked)}
                />
                <span>Also pull its published questions from rounds until a reviewer approves them again</span>
              </label>
              <Button
                variant={confirmingChange ? "danger" : "secondary"}
                className={confirmingChange ? "self-start" : "self-start text-danger-strong"}
                disabled={busy || changed}
                onClick={() => (confirmingChange ? markChanged.mutate({ sourceId: source.id, pullQuestions }, done) : setConfirmingChange(true))}
              >
                {confirmingChange ? `Yes, flag ${bn(source.questions)} questions` : "The source has changed, flag its questions"}
              </Button>
            </div>
            {changed && <p className="text-xs text-ink-2">Save what you typed first. These two close the window.</p>}
          </div>
        )}

        <DialogActions>
          {source && !readOnly && source.questions === 0 && (
            <Button
              variant={confirmingDelete ? "danger" : "secondary"}
              icon="delete"
              className={confirmingDelete ? "mr-auto" : "mr-auto text-danger-strong"}
              disabled={busy}
              onClick={() => (confirmingDelete ? remove.mutate(source.id, done) : setConfirmingDelete(true))}
            >
              {confirmingDelete ? "Yes, remove it" : "Remove"}
            </Button>
          )}
          <Button variant="secondary" onClick={onClose}>
            {readOnly ? "Close" : "Cancel"}
          </Button>
          {!readOnly && (
            <Button type="submit" icon="check" busy={save.isPending} disabled={busy}>
              {source ? "Save" : "Add source"}
            </Button>
          )}
        </DialogActions>
      </form>
    </Dialog>
  );
}
