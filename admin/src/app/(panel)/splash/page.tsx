/* eslint-disable @next/next/no-img-element -- an uploaded picture, served by the API as it is */
"use client";

import { useState } from "react";

import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { PictureField } from "@/components/ui/PictureField";
import { Switch } from "@/components/ui/Switch";
import { useCan } from "@/lib/api/hooks";
import { useSaveSplash, useSplash } from "@/lib/api/media";
import type { Splash } from "@/lib/api/media";
import { errorMessage } from "@/lib/messages";
import { inkOn } from "@/lib/pictures";

export default function SplashPage() {
  const splash = useSplash();
  return (
    <>
      <PageHeader title="Opening screen" subtitle="What players see while the app starts. It changes without an app update." />
      {splash.isPending && <PageLoading />}
      {splash.isError && <PageError error={splash.error} onRetry={() => splash.refetch()} />}
      {splash.data && <SplashForm saved={splash.data} />}
    </>
  );
}

function SplashForm({ saved }: { saved: Splash }) {
  const canWrite = useCan("messaging");
  const save = useSaveSplash();
  const [form, setForm] = useState<Splash>(saved);
  // The picture just uploaded, shown from where the API serves it.
  const [pickedUrl, setPickedUrl] = useState<string>();
  const picture = form.image_id ? (pickedUrl ?? (form.image_id === saved.image_id ? saved.image_url : undefined)) : undefined;
  const ink = inkOn(form.background);
  const ready = !form.enabled || Boolean(form.image_id);

  function change(part: Partial<Splash>) {
    setForm((current) => ({ ...current, ...part }));
    save.reset();
  }

  return (
    <div className="grid grid-cols-[minmax(0,1fr)_255px] items-start gap-6">
      <Card className="flex flex-col gap-4 p-[21px]">
        <div className="flex items-center gap-2.5 text-sm leading-5 text-ink">
          <Switch label="Show this opening screen" checked={form.enabled} disabled={!canWrite} onChange={(enabled) => change({ enabled })} />
          Show this opening screen instead of the one built into the app
        </div>
        <div className="grid grid-cols-[minmax(0,1fr)_170px] items-start gap-3">
          <PictureField
            label="Picture"
            hint="Shown in the middle of the screen. A tall picture fills more of it; a see-through PNG sits on the colour."
            url={form.image_id === saved.image_id ? saved.image_url : undefined}
            disabled={!canWrite}
            onPicked={(media) => {
              setPickedUrl(media.url);
              change({ image_id: media.id });
            }}
            onCleared={() => change({ image_id: null, enabled: false })}
          />
          <TextField
            label="Colour behind it"
            type="color"
            disabled={!canWrite}
            value={form.background}
            onChange={(e) => change({ background: e.target.value.toLowerCase() })}
          />
        </div>
        <div className="grid grid-cols-2 gap-3">
          <TextField
            label="Line under the picture (Bangla)"
            lang="bn"
            maxLength={60}
            disabled={!canWrite}
            value={form.line_bn}
            onChange={(e) => change({ line_bn: e.target.value })}
            hint="Such as a greeting for the day. It may stay empty."
          />
          <TextField
            label="Line under the picture (English)"
            maxLength={60}
            disabled={!canWrite}
            value={form.line_en}
            onChange={(e) => change({ line_en: e.target.value })}
          />
        </div>
        <Notice tone="gold">
          The very first moment of starting is drawn by Android itself and always shows the app icon. This screen follows right after it. A phone
          fetches a new picture in the background and shows it from its next start on, also without a connection.
        </Notice>
        {save.isError && <Notice tone="danger">{errorMessage(save.error)}</Notice>}
        {save.isSuccess && <Notice tone="success">Saved. Phones show it from their next start.</Notice>}
        {canWrite && (
          <div>
            <Button busy={save.isPending} disabled={!ready} onClick={() => save.mutate(form)}>
              Save opening screen
            </Button>
          </div>
        )}
      </Card>

      <div className="flex flex-col items-center gap-2.5">
        <p className="text-[13px] leading-[18px] text-ink-2">On a phone</p>
        <div
          lang="bn"
          className="relative flex h-[567px] w-[255px] flex-col items-center justify-center gap-4 overflow-hidden rounded-[24px]"
          style={{ backgroundColor: form.background, color: ink }}
        >
          {picture ? (
            <img src={picture} alt="" className="absolute inset-0 h-full w-full object-cover" />
          ) : (
            <span className="text-xs opacity-70">No picture yet</span>
          )}
          {form.line_bn.trim() && (
            <span className="absolute inset-x-4 bottom-10 text-center font-display text-[15px] leading-5 font-bold">{form.line_bn.trim()}</span>
          )}
        </div>
      </div>
    </div>
  );
}
