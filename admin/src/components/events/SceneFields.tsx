/* eslint-disable @next/next/no-img-element -- an uploaded picture, served by the API as it is */
"use client";

import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { SelectField, TextField } from "@/components/ui/Field";
import { focusAt, samplePicture, shadeOf, shadeProblem, suggestText } from "@/lib/scene";
import type { Sample, Scene, TextOnImage } from "@/lib/scene";

type Props = {
  scene: Scene;
  /** The colour of the day, which the automatic shade is mixed from. */
  accent: string;
  /** Where the picture of the day is served. */
  picture: string;
  disabled: boolean;
  onChange: (part: Partial<Scene>) => void;
};

/** How the picture of the day is cropped, and how the texts stand on it. */
export function SceneFields({ scene, accent, picture, disabled, onChange }: Props) {
  // A small copy of the picture on screen, to see how bright it is.
  const [sample, setSample] = useState<Sample>();
  const suggested = sample && suggestText(sample, scene.focus_x, scene.focus_y);
  const problem = shadeProblem(scene.shade_color, scene.text_on_image);

  return (
    <div className="grid grid-cols-2 items-start gap-4">
      <fieldset className="flex min-w-0 flex-col gap-2" disabled={disabled}>
        <legend className="mb-1.5 text-[13px] leading-[18px] text-ink-2">The part that must stay visible</legend>
        <div className="flex justify-center rounded-control border border-line-strong bg-canvas p-1.5">
          <div
            className={disabled ? "relative" : "relative cursor-crosshair"}
            onClick={(event) => {
              if (disabled) return;
              const box = event.currentTarget.getBoundingClientRect();
              onChange({ focus_x: focusAt(event.clientX - box.left, box.width), focus_y: focusAt(event.clientY - box.top, box.height) });
            }}
          >
            <img
              src={picture}
              alt="The whole picture of the day"
              draggable={false}
              className="block max-h-[200px] max-w-full"
              onLoad={(event) => setSample(samplePicture(event.currentTarget))}
            />
            <span
              aria-hidden
              className="pointer-events-none absolute size-5 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white bg-primary/50 shadow-[0_0_0_2px_rgba(20,16,58,0.7)]"
              style={{ left: `${scene.focus_x * 100}%`, top: `${scene.focus_y * 100}%` }}
            />
          </div>
        </div>
        <FocusSlider label="Left to right" value={scene.focus_x} onChange={(focus_x) => onChange({ focus_x })} />
        <FocusSlider label="Top to bottom" value={scene.focus_y} onChange={(focus_y) => onChange({ focus_y })} />
        <p className="text-xs text-ink-3">
          Phones cut the edges off to fit the screen. Click the face or the flag that must not be cut, or move the sliders.
        </p>
      </fieldset>

      <div className="flex min-w-0 flex-col gap-3">
        <SelectField
          label="Texts on the picture"
          disabled={disabled}
          value={scene.text_on_image}
          onChange={(e) => onChange({ text_on_image: e.target.value as TextOnImage })}
          hint="Light texts suit a dark picture, dark texts a bright one."
        >
          <option value="light">Light</option>
          <option value="dark">Dark</option>
        </SelectField>
        {suggested && suggested !== scene.text_on_image && (
          <div className="flex flex-col items-start gap-1.5">
            <p role="status" className="text-xs text-gold-strong">
              {suggested === "dark" ? "The top of this picture is bright, so dark texts read better." : "The top of this picture is dark, so light texts read better."}
            </p>
            {!disabled && (
              <Button variant="secondary" onClick={() => onChange({ text_on_image: suggested })}>
                Use {suggested} texts
              </Button>
            )}
          </div>
        )}
        <TextField
          label="Shade behind the texts"
          type="color"
          disabled={disabled}
          value={shadeOf(accent, scene.shade_color, scene.text_on_image)}
          onChange={(e) => onChange({ shade_color: e.target.value.toLowerCase() })}
          hint={
            scene.shade_color
              ? "Your own colour. It lies over the top of the picture so the texts can be read."
              : "Automatic: made from the colour of the day. Pick a colour to use your own."
          }
        />
        {scene.shade_color && !disabled && (
          <Button variant="ghost" className="self-start" onClick={() => onChange({ shade_color: "" })}>
            Back to automatic
          </Button>
        )}
        {problem && (
          <p role="status" className="text-xs text-gold-strong">
            {problem}
          </p>
        )}
      </div>
    </div>
  );
}

/** Moves the focus along one side of the picture. The arrow keys work on it. */
function FocusSlider({ label, value, onChange }: { label: string; value: number; onChange: (value: number) => void }) {
  const percent = Math.round(value * 100);
  return (
    <label className="flex items-center gap-2.5 text-xs text-ink-2">
      <span className="w-[84px] shrink-0">{label}</span>
      <input
        type="range"
        min={0}
        max={100}
        value={percent}
        aria-valuetext={`${percent}%`}
        onChange={(event) => onChange(Number(event.target.value) / 100)}
        className="min-w-0 flex-1 accent-primary disabled:cursor-not-allowed"
      />
      <span className="w-9 text-right tabular-nums">{percent}%</span>
    </label>
  );
}
