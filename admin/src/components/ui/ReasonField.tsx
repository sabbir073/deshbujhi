import { useId } from "react";

/** Shortest reason the API accepts. */
export const MIN_REASON = 3;

export function reasonIsGiven(reason: string): boolean {
  return reason.trim().length >= MIN_REASON;
}

type Props = { value: string; onChange: (value: string) => void };

/** Why a change is made. Every change in the panel is written to the audit log with its reason. */
export function ReasonField({ value, onChange }: Props) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-[13px] leading-[18px] text-ink-2">
        Reason
      </label>
      <textarea
        id={id}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        rows={2}
        maxLength={300}
        placeholder="Why is this change needed?"
        className="w-full resize-none rounded-control border border-line-strong bg-surface px-[13px] py-2.5 text-sm text-ink outline-none placeholder:text-ink-3 focus:border-primary focus:ring-2 focus:ring-primary-soft"
      />
      <p className="text-xs text-ink-3">Saved in the audit log with your name.</p>
    </div>
  );
}
