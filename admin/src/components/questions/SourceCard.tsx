import type { ReactNode } from "react";

import { Card, CardTitle } from "@/components/ui/Card";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { useLevels, useSources } from "@/lib/api/content";
import { useEvents } from "@/lib/api/events";
import type { QuestionInput } from "@/lib/api/questions";
import { bn } from "@/lib/format";
import { MAX_QUESTION_DIFFICULTY, placeFromValue, placeLabel, placeValue } from "@/lib/questions";

type Props = {
  value: QuestionInput;
  onChange: (value: QuestionInput) => void;
  disabled: boolean;
};

const difficulties = Array.from({ length: MAX_QUESTION_DIFFICULTY }, (_, index) => index + 1);

const small =
  "h-8 rounded-lg border border-line-strong bg-surface px-2 text-right text-[13px] font-semibold text-ink outline-none " +
  "focus:border-primary focus:ring-2 focus:ring-primary-soft disabled:cursor-not-allowed disabled:bg-canvas";

/** One setting on a line: its name on the left, a small control on the right. */
function Row({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="flex min-h-8 items-center justify-between gap-3 text-[13px] text-ink-2">
      {label}
      {children}
    </label>
  );
}

/** Where the answer of a question comes from, and the settings that place it in the game. */
export function SourceCard({ value, onChange, disabled }: Props) {
  const sources = useSources();
  const levels = useLevels();
  const events = useEvents();
  const source = sources.data?.find((item) => item.id === value.source_id);

  return (
    <Card className="flex flex-col gap-3.5">
      <CardTitle>Source and settings</CardTitle>
      <SelectField
        label="Official source"
        lang="bn"
        disabled={disabled}
        value={value.source_id ?? ""}
        onChange={(event) => onChange({ ...value, source_id: event.target.value || null })}
      >
        <option value="">Pick a source</option>
        {sources.data?.map((item) => (
          <option key={item.id} value={item.id}>
            {item.title_bn}
          </option>
        ))}
      </SelectField>

      <div className="flex min-w-0 flex-col gap-1.5">
        <span className="text-[13px] leading-[18px] text-ink-2">Link</span>
        <div className="flex h-[42px] items-center rounded-control border border-line-strong bg-canvas px-[13px] text-sm">
          {source?.url ? (
            <a href={source.url} target="_blank" rel="noreferrer" className="truncate text-brand hover:underline">
              {source.url}
            </a>
          ) : (
            <span className="text-ink-3">{source ? "This source is not online" : "Comes with the source"}</span>
          )}
        </div>
      </div>

      <TextField
        label="Section or page"
        lang="bn"
        maxLength={200}
        disabled={disabled}
        placeholder="ধারা ১২"
        value={value.source_ref}
        onChange={(event) => onChange({ ...value, source_ref: event.target.value })}
      />
      <TextAreaField
        label="Passage the answer rests on"
        lang="bn"
        rows={2}
        maxLength={1000}
        disabled={disabled}
        value={value.source_quote}
        onChange={(event) => onChange({ ...value, source_quote: event.target.value })}
      />

      <Row label="Level">
        <select
          disabled={disabled}
          value={placeValue(value)}
          onChange={(event) => onChange({ ...value, ...placeFromValue(event.target.value) })}
          className={`${small} max-w-[190px]`}
        >
          {levels.data?.items.map((level) => (
            <option key={level.id} value={placeValue({ level_number: level.number })}>
              {bn(level.number)} · {level.title_bn}
            </option>
          ))}
          {events.data && events.data.items.length > 0 && (
            <optgroup label="Special days">
              {events.data.items.map((event) => (
                <option key={event.key} value={placeValue({ level_number: 0, event_key: event.key })}>
                  {event.title_bn}
                </option>
              ))}
            </optgroup>
          )}
          {(!levels.data || (value.event_key && !events.data)) && <option value={placeValue(value)}>{placeLabel(value)}</option>}
        </select>
      </Row>
      <Row label="Difficulty">
        <select
          disabled={disabled}
          value={value.difficulty}
          onChange={(event) => onChange({ ...value, difficulty: Number(event.target.value) })}
          className={small}
        >
          {difficulties.map((step) => (
            <option key={step} value={step}>
              {step} of {MAX_QUESTION_DIFFICULTY}
            </option>
          ))}
        </select>
      </Row>
      <Row label="Area note">
        <input
          maxLength={200}
          disabled={disabled}
          placeholder="Only if the answer differs by place"
          value={value.area_note}
          onChange={(event) => onChange({ ...value, area_note: event.target.value })}
          className={`${small} w-[190px] placeholder:font-normal placeholder:text-ink-3`}
        />
      </Row>
      <Row label="Checked on">
        <input
          type="date"
          disabled={disabled}
          value={value.checked_on ?? ""}
          onChange={(event) => onChange({ ...value, checked_on: event.target.value || null })}
          className={small}
        />
      </Row>
    </Card>
  );
}
