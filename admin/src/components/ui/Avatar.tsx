import clsx from "clsx";

import { initial } from "@/lib/format";

const tones = {
  gold: "bg-gold-soft text-gold-strong",
  primary: "bg-primary-soft text-brand",
  success: "bg-success-soft text-success-strong",
  info: "bg-info-soft text-info",
  neutral: "bg-surface-muted text-ink-2",
};

export type AvatarTone = keyof typeof tones;

/** A round badge with the first letter of a name. */
export function Avatar({ name, tone = "neutral", size = 32 }: { name: string; tone?: AvatarTone; size?: 28 | 32 }) {
  return (
    <span
      aria-hidden
      className={clsx(
        "inline-flex shrink-0 items-center justify-center rounded-full font-semibold",
        size === 28 ? "size-7 text-xs" : "size-8 text-[13px]",
        tones[tone],
      )}
    >
      {initial(name)}
    </span>
  );
}
