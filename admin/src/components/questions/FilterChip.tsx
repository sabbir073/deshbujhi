import clsx from "clsx";
import type { ReactNode } from "react";

type Props = {
  /** What the chip narrows, such as "Level". */
  label: string;
  /** The chosen value, or "" for all. */
  value: string;
  onChange: (value: string) => void;
  /** The choices as <option> elements. "All" is added in front. */
  children: ReactNode;
  /** The words of the chosen value, shown on the chip. */
  shown: string;
};

/** A pill that narrows a list. It opens the choices of a select when pressed. */
export function FilterChip({ label, value, onChange, children, shown }: Props) {
  return (
    <label
      className={clsx(
        "relative inline-flex h-7 items-center rounded-full px-3 text-xs font-semibold whitespace-nowrap",
        "focus-within:outline-2 focus-within:outline-offset-2 focus-within:outline-primary",
        value ? "bg-primary-soft text-brand" : "bg-surface-muted text-ink-2",
      )}
    >
      {label}: {value ? shown : "All"}
      <select
        aria-label={label}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="absolute inset-0 cursor-pointer opacity-0"
      >
        <option value="">All</option>
        {children}
      </select>
    </label>
  );
}

/** A pill that is on or off, such as "Area note". */
export function ToggleChip({ label, on, onChange }: { label: string; on: boolean; onChange: (on: boolean) => void }) {
  return (
    <button
      type="button"
      aria-pressed={on}
      onClick={() => onChange(!on)}
      className={clsx(
        "inline-flex h-7 items-center rounded-full px-3 text-xs font-semibold whitespace-nowrap",
        on ? "bg-primary-soft text-brand" : "bg-surface-muted text-ink-2",
      )}
    >
      {label}
    </button>
  );
}
