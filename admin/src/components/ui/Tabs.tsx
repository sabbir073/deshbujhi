"use client";

import clsx from "clsx";

type Props<Key extends string> = {
  tabs: { key: Key; label: string }[];
  active: Key;
  onChange: (key: Key) => void;
  /** What the tabs switch between, for screen readers. */
  label: string;
};

/** A row of tabs in one rounded strip. The page shows the panel of the active one. */
export function Tabs<Key extends string>({ tabs, active, onChange, label }: Props<Key>) {
  return (
    <div role="tablist" aria-label={label} className="flex gap-1 self-start rounded-xl bg-surface-muted p-1">
      {tabs.map((tab) => (
        <button
          key={tab.key}
          type="button"
          role="tab"
          aria-selected={tab.key === active}
          onClick={() => onChange(tab.key)}
          className={clsx(
            "h-8 rounded-lg px-3.5 text-[13px] whitespace-nowrap",
            tab.key === active ? "bg-surface font-semibold text-brand shadow-sm" : "text-ink-2 hover:text-ink",
          )}
        >
          {tab.label}
        </button>
      ))}
    </div>
  );
}
