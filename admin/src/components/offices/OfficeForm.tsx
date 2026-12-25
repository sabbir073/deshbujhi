"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Card, CardTitle } from "@/components/ui/Card";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { Switch } from "@/components/ui/Switch";
import { useSaveOffice } from "@/lib/api/offices";
import type { Office, OfficeInput } from "@/lib/api/offices";
import { useLeaveGuard } from "@/lib/leaveGuard";
import { errorMessage } from "@/lib/messages";
import { numberText, wholeNumber } from "@/lib/settings";
import { areaLabels, emptyOffice, linesToText, officeChanged, officeLimits, officeProblem, rarityLabels, textToLines } from "@/lib/offices";

type Props = {
  /** The office to change, or null to add a new one. */
  office: Office | null;
  readOnly: boolean;
  /** True right after a new office was added, when the form starts again under its key. */
  justAdded?: boolean;
  /** Called with the key of the office once it is saved. */
  onSaved: (key: string) => void;
};

/** The fields of a card that hold a list of short lines. */
type LinesField = {
  [Name in keyof OfficeInput]: OfficeInput[Name] extends string[] ? Name : never;
}[keyof OfficeInput];

/** Everything an office card says, for one office. */
export function OfficeForm({ office, readOnly, justAdded = false, onSaved }: Props) {
  const [input, setInput] = useState<OfficeInput>(office ?? emptyOffice);
  const [saved, setSaved] = useState(justAdded);
  const save = useSaveOffice(office?.key ?? null);
  const changed = officeChanged(input, office);
  const problem = officeProblem(input);
  useLeaveGuard(!readOnly && changed);

  function set<Name extends keyof OfficeInput>(name: Name, value: OfficeInput[Name]) {
    setInput((current) => ({ ...current, [name]: value }));
    setSaved(false);
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate(input, {
      onSuccess: (stored) => {
        setInput(stored);
        setSaved(true);
        onSaved(stored.key);
      },
    });
  }

  /** A box of lines, one fact on each line. */
  function lines(name: LinesField, label: string, bangla: boolean) {
    return (
      <TextAreaField
        label={label}
        lang={bangla ? "bn" : undefined}
        rows={Math.max(1, input[name].length)}
        value={linesToText(input[name])}
        onChange={(event) => set(name, textToLines(event.target.value))}
        disabled={readOnly}
      />
    );
  }

  return (
    <Card className="min-w-0 flex-1">
      <form onSubmit={submit} className="flex flex-col gap-3.5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <CardTitle className="truncate">
            <span lang="bn">{input.name_bn || "New office"}</span>
          </CardTitle>
          {office && <Badge tone="primary">Unlocked by {office.unlocked_by.toLocaleString("en")} players</Badge>}
        </div>

        <div className="grid grid-cols-3 gap-2">
          <TextField
            label="Name (Bangla)"
            lang="bn"
            required
            maxLength={officeLimits.name}
            value={input.name_bn}
            onChange={(event) => set("name_bn", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="Hotline"
            placeholder="—"
            maxLength={officeLimits.hotline}
            value={input.hotline}
            onChange={(event) => set("hotline", event.target.value)}
            disabled={readOnly}
          />
          <SelectField
            label="Area type"
            value={input.area}
            onChange={(event) => set("area", event.target.value as OfficeInput["area"])}
            disabled={readOnly}
          >
            {Object.entries(areaLabels).map(([area, label]) => (
              <option key={area} value={area}>
                {label}
              </option>
            ))}
          </SelectField>
        </div>

        {lines("does_bn", "কী করে", true)}
        {lines("does_not_bn", "কী করে না", true)}
        {lines("confused_with_bn", "প্রায়ই যার সঙ্গে গুলিয়ে ফেলে", true)}
        <TextField
          label="Governing law"
          lang="bn"
          maxLength={officeLimits.source}
          value={input.source_title_bn}
          onChange={(event) => set("source_title_bn", event.target.value)}
          disabled={readOnly}
        />
        <p className="text-xs text-ink-3">One fact on each line, up to {officeLimits.lines} lines in a box.</p>

        <h3 className="mt-1 border-t border-line pt-4 text-sm font-semibold text-ink">In the directory</h3>
        <div className="grid grid-cols-2 gap-2">
          <TextField
            label="What people go there for"
            lang="bn"
            maxLength={officeLimits.summary}
            value={input.summary_bn}
            onChange={(event) => set("summary_bn", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="Where it works or how to reach it"
            lang="bn"
            maxLength={officeLimits.reach}
            value={input.reach_bn}
            onChange={(event) => set("reach_bn", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="Heading of the last list"
            lang="bn"
            maxLength={officeLimits.whenTitle}
            value={input.when_title_bn}
            onChange={(event) => set("when_title_bn", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="Link to the law or website"
            type="url"
            placeholder="https://"
            value={input.source_url}
            onChange={(event) => set("source_url", event.target.value)}
            disabled={readOnly}
          />
        </div>
        {lines("when_bn", input.when_title_bn || "কখন যাবেন", true)}

        <h3 className="mt-1 border-t border-line pt-4 text-sm font-semibold text-ink">English</h3>
        <div className="grid grid-cols-2 gap-2">
          <TextField
            label="Name (English)"
            required
            maxLength={officeLimits.name}
            value={input.name_en}
            onChange={(event) => set("name_en", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="What people go there for"
            maxLength={officeLimits.summary}
            value={input.summary_en}
            onChange={(event) => set("summary_en", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="Where it works or how to reach it"
            maxLength={officeLimits.reach}
            value={input.reach_en}
            onChange={(event) => set("reach_en", event.target.value)}
            disabled={readOnly}
          />
          <TextField
            label="Governing law"
            maxLength={officeLimits.source}
            value={input.source_title_en}
            onChange={(event) => set("source_title_en", event.target.value)}
            disabled={readOnly}
          />
        </div>
        {lines("does_en", "What it does", false)}
        {lines("does_not_en", "What it does not do", false)}
        {lines("confused_with_en", "Often confused with", false)}
        <TextField
          label="Heading of the last list"
          maxLength={officeLimits.whenTitle}
          value={input.when_title_en}
          onChange={(event) => set("when_title_en", event.target.value)}
          disabled={readOnly}
        />
        {lines("when_en", input.when_title_en || "When to go", false)}

        <h3 className="mt-1 border-t border-line pt-4 text-sm font-semibold text-ink">The card</h3>
        <div className="grid grid-cols-3 items-end gap-2">
          <TextField
            label="Won at level"
            type="number"
            min={1}
            required
            value={numberText(input.level_number)}
            onChange={(event) => set("level_number", wholeNumber(event.target.value))}
            disabled={readOnly}
          />
          <SelectField
            label="Rarity"
            value={input.rarity}
            onChange={(event) => set("rarity", event.target.value as OfficeInput["rarity"])}
            disabled={readOnly}
          >
            {Object.entries(rarityLabels).map(([rarity, label]) => (
              <option key={rarity} value={rarity}>
                {label}
              </option>
            ))}
          </SelectField>
          <label className="flex h-[42px] items-center gap-2.5 text-sm text-ink">
            <Switch
              checked={input.live}
              onChange={(live) => set("live", live)}
              label="Players can see this office"
              disabled={readOnly}
            />
            {input.live ? "Live for players" : "Draft, hidden from players"}
          </label>
        </div>

        {changed && problem && <p className="text-[13px] leading-[18px] text-ink-2">{problem}</p>}
        {save.isError && <Notice tone="danger">{errorMessage(save.error)}</Notice>}
        {saved && <Notice tone="success">Saved. Players see the change the next time the app loads its offices.</Notice>}

        <div className="flex flex-wrap items-center gap-3">
          <p className="mr-auto text-xs text-ink-3">Unlocks when a player passes level {input.level_number || 1}.</p>
          {office && (
            <ButtonLink variant="ghost" href={`/questions?office=${encodeURIComponent(office.key)}`}>
              Its questions
            </ButtonLink>
          )}
          {!readOnly && (
            <Button type="submit" icon="check" busy={save.isPending} disabled={!changed || problem !== undefined}>
              Save
            </Button>
          )}
        </div>
      </form>
    </Card>
  );
}
