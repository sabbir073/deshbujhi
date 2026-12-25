/* eslint-disable @next/next/no-img-element -- an uploaded picture, served by the API as it is */
"use client";

import clsx from "clsx";
import { useEffect, useId, useState } from "react";

import { useUploadMedia } from "@/lib/api/media";
import type { Media } from "@/lib/api/media";
import { errorMessage } from "@/lib/messages";
import { PictureError } from "@/lib/pictures";

import { Button } from "./Button";

type Props = {
  label: string;
  hint?: string;
  /** Where the saved picture is served, if there is one. */
  url?: string | null;
  disabled?: boolean;
  /** Shows a see-through picture whole, instead of filling the box with it. */
  whole?: boolean;
  onPicked: (media: Media) => void;
  onCleared?: () => void;
};

/** Shows the picture of a special day or of the opening screen, and lets a member replace it. */
export function PictureField({ label, hint, url, disabled, whole, onPicked, onCleared }: Props) {
  const id = useId();
  const upload = useUploadMedia();
  // The picture just picked is shown from the browser's own copy, so there is nothing to wait for.
  const [local, setLocal] = useState<string>();
  const shown = local ?? url ?? undefined;

  useEffect(() => {
    if (local) return () => URL.revokeObjectURL(local);
  }, [local]);

  function pick(file: File | undefined) {
    if (!file) return;
    upload.mutate(file, {
      onSuccess: (media) => {
        setLocal(URL.createObjectURL(file));
        onPicked(media);
      },
    });
  }

  const problem = upload.isError ? (upload.error instanceof PictureError ? upload.error.message : errorMessage(upload.error)) : undefined;

  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <span className="text-[13px] leading-[18px] text-ink-2">{label}</span>
      <div className="flex items-center gap-3">
        <div className="flex h-[84px] w-[132px] shrink-0 items-center justify-center overflow-hidden rounded-control border border-line-strong bg-canvas">
          {shown ? <img src={shown} alt="" className={clsx("h-full w-full", whole ? "object-contain" : "object-cover")} /> : <span className="text-xs text-ink-3">No picture yet</span>}
        </div>
        <div className="flex flex-col items-start gap-1.5">
          <input
            id={id}
            type="file"
            aria-label={label}
            tabIndex={-1}
            accept="image/png,image/jpeg,image/webp"
            className="sr-only"
            disabled={disabled || upload.isPending}
            onChange={(e) => {
              pick(e.target.files?.[0]);
              e.target.value = "";
            }}
          />
          <div className="flex items-center gap-2">
            <Button variant="secondary" icon="upload" busy={upload.isPending} disabled={disabled} onClick={() => document.getElementById(id)?.click()}>
              {shown ? "Replace picture" : "Upload picture"}
            </Button>
            {shown && onCleared && (
              <Button
                variant="ghost"
                disabled={disabled || upload.isPending}
                onClick={() => {
                  setLocal(undefined);
                  onCleared();
                }}
              >
                Remove
              </Button>
            )}
          </div>
          <p className="text-xs text-ink-3">{hint ?? "PNG, JPEG or WebP of any size. It is made smaller for phones before it is sent."}</p>
        </div>
      </div>
      {problem && <p role="alert" className="text-xs text-danger-strong">{problem}</p>}
    </div>
  );
}
