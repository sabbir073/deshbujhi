"use client";

import clsx from "clsx";
import { useEffect, useId, useRef, useState } from "react";

import { Icon } from "@/components/ui/Icon";
import { typesLine } from "@/lib/aiDrafts";
import type { QuestionInput } from "@/lib/api/questions";
import { questionTypeLabels, questionTypes } from "@/lib/questions";

type QuestionType = QuestionInput["type"];

type Props = {
  value: QuestionType[];
  onChange: (value: QuestionType[]) => void;
  disabled: boolean;
};

/** A box that opens a list of the question types, of which several can be ticked. */
export function TypesField({ value, onChange, disabled }: Props) {
  const id = useId();
  const field = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);

  // A click anywhere else, or Escape, closes the list.
  useEffect(() => {
    if (!open) return;
    const onPointer = (event: PointerEvent) => {
      if (!field.current?.contains(event.target as Node)) setOpen(false);
    };
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") setOpen(false);
    };
    document.addEventListener("pointerdown", onPointer);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("pointerdown", onPointer);
      document.removeEventListener("keydown", onKey);
    };
  }, [open]);

  // The ticked types stay in the order of the tabs of the question editor.
  const toggle = (type: QuestionType) =>
    onChange(questionTypes.filter((item) => (item === type ? !value.includes(item) : value.includes(item))));

  const chosen = questionTypes.filter((type) => value.includes(type)).map((type) => questionTypeLabels[type]);

  return (
    <div ref={field} className="relative flex min-w-0 flex-col gap-1.5">
      <span id={id} className="text-[13px] leading-[18px] text-ink-2">
        Question types
      </span>
      <button
        type="button"
        aria-labelledby={id}
        aria-haspopup="true"
        aria-expanded={open}
        disabled={disabled}
        onClick={() => setOpen(!open)}
        className={clsx(
          "flex h-[42px] w-full items-center gap-2 rounded-control border pr-3 pl-[13px] text-left text-sm",
          "disabled:cursor-not-allowed",
          open ? "border-primary ring-2 ring-primary-soft" : "border-line-strong",
          disabled ? "bg-canvas text-ink-2" : "bg-surface text-ink",
        )}
      >
        <span className={clsx("min-w-0 flex-1 truncate", chosen.length === 0 && "text-ink-3")}>
          {chosen.length > 0 ? typesLine(chosen) : "Pick at least one type"}
        </span>
        <Icon name="keyboard_arrow_down" className="text-ink-2" />
      </button>

      {open && (
        <div
          role="group"
          aria-labelledby={id}
          className="absolute top-full right-0 left-0 z-10 mt-1 flex flex-col rounded-control border border-line bg-surface p-1.5 shadow-lg"
        >
          {questionTypes.map((type) => (
            <label
              key={type}
              className="flex h-9 cursor-pointer items-center gap-2.5 rounded-lg px-2.5 text-sm text-ink hover:bg-primary-soft"
            >
              <input
                type="checkbox"
                checked={value.includes(type)}
                onChange={() => toggle(type)}
                className="size-4 accent-primary"
              />
              {questionTypeLabels[type]}
            </label>
          ))}
        </div>
      )}
    </div>
  );
}
