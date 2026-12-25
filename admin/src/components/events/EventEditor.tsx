"use client";

import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Card } from "@/components/ui/Card";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { PictureField } from "@/components/ui/PictureField";
import { Switch } from "@/components/ui/Switch";
import { useSaveEvent } from "@/lib/api/events";
import type { AdminEvent, EventBadge } from "@/lib/api/events";
import { defaultAccent, formChanged, formIsComplete, questionsNeeded, quizLine, shareCard, themeLook, themes, toForm } from "@/lib/events";
import type { EventForm, EventTheme } from "@/lib/events";
import { errorMessage } from "@/lib/messages";

type Props = {
  event: AdminEvent;
  badges: EventBadge[];
  quizQuestions: number;
  quizMinutes: number;
  /** False for a member who only reads: nothing can be changed. */
  canWrite: boolean;
  /** Tells the page what the form holds, so the preview follows every keystroke. */
  onChange: (form: EventForm) => void;
};

/** The dates, the look and the texts of one event, and the buttons that schedule it. */
export function EventEditor({ event, badges, quizQuestions, quizMinutes, canWrite, onChange }: Props) {
  const save = useSaveEvent(event.key);
  const [form, setForm] = useState<EventForm>(() => toForm(event));
  const look = themeLook(form.theme, form.accent);
  const published = event.status !== "draft";
  const complete = formIsComplete(form);
  const changed = formChanged(form, event);
  const missing = questionsNeeded(event.questions, quizQuestions);

  function change(part: Partial<EventForm>) {
    const next = { ...form, ...part };
    setForm(next);
    onChange(next);
    save.reset();
  }

  function submit(publish: boolean) {
    save.mutate({ ...form, published: publish });
  }

  return (
    <Card className="flex flex-col gap-3.5 p-[21px]">
      <h2 lang="bn" className="text-base leading-[22px] font-semibold text-ink">
        {form.title_bn || event.title_bn}
      </h2>

      <div className="grid grid-cols-3 gap-3">
        <TextField
          label="Starts"
          type="date"
          disabled={!canWrite}
          value={form.starts_on}
          max={form.day}
          onChange={(e) => change({ starts_on: e.target.value })}
          hint="From midnight, Dhaka time"
        />
        <TextField
          label="Ends"
          type="date"
          disabled={!canWrite}
          value={form.day}
          min={form.starts_on}
          onChange={(e) => change({ day: e.target.value })}
          hint="Until midnight of this day"
        />
        <SelectField label="Special quiz" disabled value="quiz" lang="bn" hint={`${event.questions} published questions to draw from`}>
          <option value="quiz">{quizLine(quizQuestions, quizMinutes)}</option>
        </SelectField>
      </div>

      <div className="grid grid-cols-3 gap-3">
        <SelectField label="Limited badge" lang="bn" disabled={!canWrite} value={form.badge_key} onChange={(e) => change({ badge_key: e.target.value })}>
          {badges.map((badge) => (
            <option key={badge.key} value={badge.key}>
              {badge.title_bn}
            </option>
          ))}
        </SelectField>
        <SelectField label="Look" disabled={!canWrite} value={form.theme} onChange={(e) => change({ theme: e.target.value as EventTheme })}>
          {themes.map((theme) => (
            <option key={theme.value} value={theme.value}>
              {theme.pose}
            </option>
          ))}
        </SelectField>
        <SelectField label="Share card" disabled value="themed">
          <option value="themed">{shareCard(look)}</option>
        </SelectField>
      </div>

      <div className="grid grid-cols-[minmax(0,1fr)_170px] items-start gap-3">
        <PictureField
          label={form.theme === "custom" ? "Picture of the day" : "Picture of the day (optional)"}
          hint="Shown at the top of the home screen and the quiz. Any size works."
          url={form.image_id === event.image_id ? event.image_url : undefined}
          disabled={!canWrite}
          onPicked={(media) => change({ image_id: media.id })}
          onCleared={() => change({ image_id: null })}
        />
        <TextField
          label="Colour of the day"
          type="color"
          disabled={!canWrite}
          value={form.accent || defaultAccent}
          onChange={(e) => change({ accent: e.target.value.toLowerCase() })}
          hint="Buttons and the card wear it"
        />
      </div>

      <div className="flex items-center gap-2.5 text-sm leading-5 text-ink">
        <Switch
          label="Switch the home theme while the event runs"
          checked={form.themed_home}
          disabled={!canWrite}
          onChange={(themed_home) => change({ themed_home })}
        />
        Switch the home theme while the event runs
      </div>
      <div className="flex items-center gap-2.5 text-sm leading-5 text-ink">
        <Switch
          label="Mark the districts that play on this day on the map"
          checked={form.map_day}
          disabled={!canWrite}
          onChange={(map_day) => change({ map_day })}
        />
        Mark the districts that play on this day on the map
      </div>

      <h3 className="mt-2 border-t border-line pt-4 text-[13px] leading-[18px] font-semibold text-ink">What players read</h3>
      <div className="grid grid-cols-2 gap-3">
        <TextField label="Name (Bangla)" lang="bn" maxLength={60} disabled={!canWrite} value={form.title_bn} onChange={(e) => change({ title_bn: e.target.value })} />
        <TextField label="Name (English)" maxLength={60} disabled={!canWrite} value={form.title_en} onChange={(e) => change({ title_en: e.target.value })} />
        <TextField
          label="Home greeting (Bangla)"
          lang="bn"
          maxLength={40}
          disabled={!canWrite}
          value={form.greeting_bn}
          onChange={(e) => change({ greeting_bn: e.target.value })}
        />
        <TextField
          label="Home greeting (English)"
          maxLength={40}
          disabled={!canWrite}
          value={form.greeting_en}
          onChange={(e) => change({ greeting_en: e.target.value })}
        />
        <TextAreaField
          label="About the quiz (Bangla)"
          lang="bn"
          rows={2}
          maxLength={200}
          disabled={!canWrite}
          value={form.intro_bn}
          onChange={(e) => change({ intro_bn: e.target.value })}
        />
        <TextAreaField
          label="About the quiz (English)"
          rows={2}
          maxLength={200}
          disabled={!canWrite}
          value={form.intro_en}
          onChange={(e) => change({ intro_en: e.target.value })}
        />
      </div>

      {missing && <Notice tone="gold">{missing}</Notice>}
      <div className="flex items-center gap-2">
        <ButtonLink variant="secondary" icon="add" href={`/questions/new?event=${event.key}`}>
          Write a question
        </ButtonLink>
        <ButtonLink variant="ghost" href={`/questions?event=${event.key}`}>
          Questions of the quiz
        </ButtonLink>
      </div>
      {save.isError && <Notice tone="danger">{errorMessage(save.error)}</Notice>}
      {save.isSuccess && !changed && <Notice tone="success">Saved.</Notice>}
      {canWrite && (
        <div className="flex items-center gap-2">
          {published ? (
            <>
              <Button busy={save.isPending} disabled={!complete || !changed} onClick={() => submit(true)}>
                Save changes
              </Button>
              <Button variant="ghost" disabled={save.isPending} onClick={() => submit(false)}>
                Back to draft
              </Button>
            </>
          ) : (
            <>
              <Button icon="schedule" busy={save.isPending} disabled={!complete} onClick={() => submit(true)}>
                Schedule
              </Button>
              <Button variant="secondary" disabled={save.isPending || !complete || !changed} onClick={() => submit(false)}>
                Save draft
              </Button>
            </>
          )}
        </div>
      )}
    </Card>
  );
}
