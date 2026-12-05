"use client";

import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { Card, CardTitle } from "@/components/ui/Card";
import { SelectField, TextField } from "@/components/ui/Field";
import { DEFAULT_AI_DRAFTS, MAX_AI_DRAFTS } from "@/lib/aiDrafts";
import type { AiDraftRequest, AiDraftRun } from "@/lib/api/aiDrafts";
import type { LevelRow, Source } from "@/lib/api/content";
import { bn } from "@/lib/format";

import { TypesField } from "./TypesField";

type Props = {
  sources: Source[];
  levels: LevelRow[];
  /** The member's last run. Its settings fill the form again. */
  lastRun: AiDraftRun | null;
  /** True while the model writes, so a second run cannot start. */
  running: boolean;
  disabled: boolean;
  onStart: (request: AiDraftRequest) => void;
};

/** What the drafts are made from: the source, the part of it, the level, the types and how many. */
export function SetupCard({ sources, levels, lastRun, running, disabled, onStart }: Props) {
  const [request, setRequest] = useState<AiDraftRequest>(() => ({
    source_id: sources.find((source) => source.id === lastRun?.source_id)?.id ?? sources[0]?.id ?? "",
    section: lastRun?.section ?? "",
    level_number: levels.find((level) => level.number === lastRun?.level_number)?.number ?? levels[0]?.number ?? 1,
    types: lastRun?.types ?? ["mcq"],
    count: lastRun?.count ?? DEFAULT_AI_DRAFTS,
  }));

  const countFits = Number.isInteger(request.count) && request.count >= 1 && request.count <= MAX_AI_DRAFTS;
  const complete = request.source_id !== "" && levels.length > 0 && request.types.length > 0 && countFits;
  const locked = disabled || running;

  let action = "Draft questions";
  if (running) action = "Drafting…";
  else if (countFits) action = request.count === 1 ? "Draft 1 question" : `Draft ${request.count} questions`;

  return (
    <Card className="flex flex-col gap-3.5">
      <CardTitle>1. Source and settings</CardTitle>
      <SelectField
        label="Source"
        lang="bn"
        disabled={locked}
        value={request.source_id}
        onChange={(event) => setRequest({ ...request, source_id: event.target.value })}
      >
        {sources.length === 0 && <option value="">No source in the library yet</option>}
        {sources.map((source) => (
          <option key={source.id} value={source.id}>
            {source.title_bn}
          </option>
        ))}
      </SelectField>
      <TextField
        label="Pages or section"
        lang="bn"
        maxLength={200}
        placeholder="Whole source"
        disabled={locked}
        value={request.section}
        onChange={(event) => setRequest({ ...request, section: event.target.value })}
      />
      <SelectField
        label="Level"
        lang="bn"
        disabled={locked}
        value={request.level_number}
        onChange={(event) => setRequest({ ...request, level_number: Number(event.target.value) })}
      >
        {levels.map((level) => (
          <option key={level.id} value={level.number}>
            {bn(level.number)} · {level.title_bn}
          </option>
        ))}
      </SelectField>
      <TypesField value={request.types} disabled={locked} onChange={(types) => setRequest({ ...request, types })} />
      <TextField
        label="How many"
        type="number"
        min={1}
        max={MAX_AI_DRAFTS}
        disabled={locked}
        hint={countFits ? undefined : `Between 1 and ${MAX_AI_DRAFTS}.`}
        value={Number.isNaN(request.count) ? "" : request.count}
        onChange={(event) => setRequest({ ...request, count: event.target.valueAsNumber })}
      />

      <Button
        icon="lightbulb_f"
        className="h-[38px] w-full"
        busy={running}
        disabled={disabled || !complete}
        onClick={() => onStart({ ...request, section: request.section.trim() })}
      >
        {action}
      </Button>
      <p className="text-xs leading-[17px] text-ink-3">
        Drafts quote the source passage they came from. Nothing reaches players until a reviewer approves it.
      </p>
    </Card>
  );
}
