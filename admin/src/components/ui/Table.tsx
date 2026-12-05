import clsx from "clsx";
import type { HTMLAttributes, TdHTMLAttributes, ThHTMLAttributes } from "react";

/** A table inside a rounded border, with a tinted header row. */
export function Table({ className, ...rest }: HTMLAttributes<HTMLTableElement>) {
  return (
    <div className={clsx("overflow-hidden rounded-card border border-line bg-surface", className)}>
      <table {...rest} className="w-full border-collapse text-left" />
    </div>
  );
}

export function Th({ className, ...rest }: ThHTMLAttributes<HTMLTableCellElement>) {
  return (
    <th
      scope="col"
      {...rest}
      className={clsx("bg-canvas px-4 py-2.5 text-xs leading-[17px] font-semibold text-ink-2", className)}
    />
  );
}

export function Td({ className, ...rest }: TdHTMLAttributes<HTMLTableCellElement>) {
  return <td {...rest} className={clsx("border-t border-line px-4 py-3 text-sm leading-5 text-ink-2", className)} />;
}
