"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { useCreateEvent } from "@/lib/api/events";
import type { AdminEvent, NewEvent } from "@/lib/api/events";
import { formIsComplete, themes } from "@/lib/events";
import type { EventTheme } from "@/lib/events";
import { errorMessage } from "@/lib/messages";

const empty: NewEvent = {
  theme: "victory_day",
  title_bn: "",
  title_en: "",
  intro_bn: "",
  intro_en: "",
  greeting_bn: "",
  greeting_en: "",
  starts_on: "",
  day: "",
  badge_title_bn: "",
  badge_title_en: "",
};

/** Adds an event as a draft. It gets a limited badge of its own, named here. */
export function NewEventDialog({ onClose, onCreated }: { onClose: () => void; onCreated: (event: AdminEvent) => void }) {
  const create = useCreateEvent();
  const [form, setForm] = useState<NewEvent>(empty);
  const ready = formIsComplete(form) && form.badge_title_bn.trim() !== "" && form.badge_title_en.trim() !== "";

  function change(part: Partial<NewEvent>) {
    setForm((current) => ({ ...current, ...part }));
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    if (ready) create.mutate(form, { onSuccess: onCreated });
  }

  return (
    <Dialog open wide onClose={onClose} title="New event" description="It is saved as a draft. Players see it once it is scheduled and has its questions.">
      <form onSubmit={submit} className="flex flex-col gap-4">
        <div className="grid grid-cols-3 gap-3">
          <SelectField label="Look" value={form.theme} onChange={(e) => change({ theme: e.target.value as EventTheme })}>
            {themes.map((theme) => (
              <option key={theme.value} value={theme.value}>
                {theme.name}
              </option>
            ))}
          </SelectField>
          <TextField label="Starts" type="date" value={form.starts_on} max={form.day || undefined} onChange={(e) => change({ starts_on: e.target.value })} />
          <TextField label="Ends" type="date" value={form.day} min={form.starts_on || undefined} onChange={(e) => change({ day: e.target.value })} />
        </div>
        <div className="grid grid-cols-2 gap-3">
          <TextField label="Name (Bangla)" lang="bn" maxLength={60} value={form.title_bn} onChange={(e) => change({ title_bn: e.target.value })} />
          <TextField label="Name (English)" maxLength={60} value={form.title_en} onChange={(e) => change({ title_en: e.target.value })} />
          <TextField label="Home greeting (Bangla)" lang="bn" maxLength={40} value={form.greeting_bn} onChange={(e) => change({ greeting_bn: e.target.value })} />
          <TextField label="Home greeting (English)" maxLength={40} value={form.greeting_en} onChange={(e) => change({ greeting_en: e.target.value })} />
          <TextAreaField label="About the quiz (Bangla)" lang="bn" rows={2} maxLength={200} value={form.intro_bn} onChange={(e) => change({ intro_bn: e.target.value })} />
          <TextAreaField label="About the quiz (English)" rows={2} maxLength={200} value={form.intro_en} onChange={(e) => change({ intro_en: e.target.value })} />
          <TextField
            label="Limited badge (Bangla)"
            lang="bn"
            maxLength={40}
            value={form.badge_title_bn}
            onChange={(e) => change({ badge_title_bn: e.target.value })}
            hint="Such as বিজয় দিবস ২০২৭"
          />
          <TextField label="Limited badge (English)" maxLength={40} value={form.badge_title_en} onChange={(e) => change({ badge_title_en: e.target.value })} />
        </div>
        {create.isError && <Notice tone="danger">{errorMessage(create.error)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={create.isPending} onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" busy={create.isPending} disabled={!ready}>
            Add event
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
