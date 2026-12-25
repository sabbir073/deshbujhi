"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { PictureField } from "@/components/ui/PictureField";
import { useCreateEvent } from "@/lib/api/events";
import type { AdminEvent, NewEvent } from "@/lib/api/events";
import { formProblem, themeLook, themes } from "@/lib/events";
import type { EventTheme } from "@/lib/events";
import { moodAfter } from "@/lib/scene";
import type { EventMood } from "@/lib/scene";
import { errorMessage } from "@/lib/messages";

const empty: NewEvent = {
  theme: "custom",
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
  image_id: null,
  accent: "",
  mood: "festive",
};

/** Adds an event as a draft. It gets a limited badge of its own, named here. */
export function NewEventDialog({ onClose, onCreated }: { onClose: () => void; onCreated: (event: AdminEvent) => void }) {
  const create = useCreateEvent();
  const [form, setForm] = useState<NewEvent>(empty);
  const badgeNamed = form.badge_title_bn.trim() !== "" && form.badge_title_en.trim() !== "";
  const problem = formProblem(form) ?? (badgeNamed ? undefined : "Name the limited badge in both languages.");
  const ready = problem === undefined;
  const changed = JSON.stringify(form) !== JSON.stringify(empty);

  function change(part: Partial<NewEvent>) {
    setForm((current) => ({ ...current, ...part }));
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    if (ready) create.mutate(form, { onSuccess: onCreated });
  }

  return (
    <Dialog open wide changed={changed} onClose={onClose} title="New event" description="It is saved as a draft. Players see it once it is scheduled and has its questions.">
      <form onSubmit={submit} className="flex flex-col gap-4">
        <div className="grid grid-cols-3 gap-3">
          <SelectField
            label="Kind of day"
            value={form.theme}
            onChange={(e) => {
              const theme = e.target.value as EventTheme;
              change({ theme, mood: moodAfter(form.mood ?? "festive", form.theme, theme) });
            }}
          >
            {themes.map((theme) => (
              <option key={theme.value} value={theme.value}>
                {theme.name}
              </option>
            ))}
          </SelectField>
          <TextField label="Starts" type="date" value={form.starts_on} max={form.day || undefined} onChange={(e) => change({ starts_on: e.target.value })} />
          <TextField label="Ends" type="date" value={form.day} min={form.starts_on || undefined} onChange={(e) => change({ day: e.target.value })} />
        </div>
        <div className="grid grid-cols-[minmax(0,1fr)_170px] items-start gap-3">
          <PictureField
            label={form.theme === "custom" ? "Picture of the day" : "Picture of the day (optional)"}
            hint="Shown at the top of the home screen and the quiz. Any size works."
            onPicked={(media) => change({ image_id: media.id })}
            onCleared={() => change({ image_id: null })}
          />
          <TextField
            label="Colour of the day"
            type="color"
            value={themeLook(form.theme, form.accent).accent}
            onChange={(e) => change({ accent: e.target.value.toLowerCase() })}
            hint="Buttons and the card wear it"
          />
        </div>
        <SelectField
          label="Mood"
          value={form.mood}
          onChange={(e) => change({ mood: e.target.value as EventMood })}
          hint="Calm has no confetti, sound or cheering. How the texts stand on the picture is set after the event is added."
        >
          <option value="festive">Festive: a day to celebrate</option>
          <option value="calm">Calm: a day of mourning or respect</option>
        </SelectField>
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
        {changed && problem && <p className="text-[13px] leading-[18px] text-ink-2">{problem}</p>}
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
