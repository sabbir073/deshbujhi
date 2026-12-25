"use client";

import { useState } from "react";

import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import { bn } from "@/lib/format";
import { MAX_STEPS, MIN_STEPS, moved } from "@/lib/questions";

type Props = {
  steps: string[];
  onChange: (steps: string[]) => void;
  disabled: boolean;
};

/** The steps of a "put in order" question, written in the right order. */
export function StepsEditor({ steps, onChange, disabled }: Props) {
  // The row that is being dragged by its handle.
  const [dragged, setDragged] = useState<number | null>(null);

  const move = (from: number, to: number) => {
    onChange(moved(steps, from, to));
    setDragged((current) => (current === from ? to : current));
  };

  return (
    <div className="flex flex-col gap-2.5">
      {steps.map((step, index) => (
        <div
          key={index}
          onDragOver={(event) => {
            if (dragged === null) return;
            event.preventDefault();
            if (dragged !== index) move(dragged, index);
          }}
          onDrop={() => setDragged(null)}
          className="flex h-[46px] items-center gap-2.5 rounded-control border border-line-strong bg-surface pr-2 pl-2.5 focus-within:ring-2 focus-within:ring-primary-soft"
        >
          <button
            type="button"
            draggable={!disabled}
            disabled={disabled}
            aria-label={`Move step ${index + 1}. Use the up and down arrow keys.`}
            onDragStart={() => setDragged(index)}
            onDragEnd={() => setDragged(null)}
            onKeyDown={(event) => {
              if (event.key === "ArrowUp") move(index, index - 1);
              if (event.key === "ArrowDown") move(index, index + 1);
            }}
            className="inline-flex size-7 shrink-0 cursor-grab items-center justify-center rounded-lg text-ink-3 hover:bg-surface-muted disabled:cursor-not-allowed"
          >
            <Icon name="drag_indicator" />
          </button>
          <span className="inline-flex size-[22px] shrink-0 items-center justify-center rounded-full bg-primary-soft text-xs font-semibold text-brand">
            {bn(index + 1)}
          </span>
          <input
            lang="bn"
            aria-label={`Step ${index + 1}`}
            value={step}
            maxLength={200}
            disabled={disabled}
            onChange={(event) => onChange(steps.map((text, at) => (at === index ? event.target.value : text)))}
            className="h-full w-full min-w-0 bg-transparent text-sm font-semibold text-ink outline-none disabled:cursor-not-allowed"
          />
          {!disabled && steps.length > MIN_STEPS && (
            <button
              type="button"
              aria-label={`Remove step ${index + 1}`}
              onClick={() => onChange(steps.filter((_, at) => at !== index))}
              className="inline-flex size-7 shrink-0 items-center justify-center rounded-lg text-ink-3 hover:bg-surface-muted"
            >
              <Icon name="close" />
            </button>
          )}
        </div>
      ))}
      {!disabled && steps.length < MAX_STEPS && (
        <Button variant="ghost" icon="add" className="self-start" onClick={() => onChange([...steps, ""])}>
          Add step
        </Button>
      )}
    </div>
  );
}
