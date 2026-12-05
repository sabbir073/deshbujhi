import clsx from "clsx";
import type { ReactNode } from "react";

export type Tone = "success" | "gold" | "danger" | "info" | "primary" | "neutral";

const tones: Record<Tone, string> = {
  success: "bg-success-soft text-success-strong",
  gold: "bg-gold-soft text-gold-strong",
  danger: "bg-danger-soft text-danger-strong",
  info: "bg-info-soft text-info",
  primary: "bg-primary-soft text-brand",
  neutral: "bg-surface-muted text-ink-2",
};

/** A small pill, such as "Live" or "+৮% vs last week". */
export function Badge({ tone, className, children }: { tone: Tone; className?: string; children: ReactNode }) {
  return (
    <span
      className={clsx(
        "inline-flex h-[23px] items-center rounded-full px-2.5 text-xs font-semibold whitespace-nowrap",
        tones[tone],
        className,
      )}
    >
      {children}
    </span>
  );
}
