import clsx from "clsx";
import type { HTMLAttributes, TdHTMLAttributes, ThHTMLAttributes } from "react";

type TableProps = HTMLAttributes<HTMLTableElement> & {
  /** For a table of many columns: it keeps its width and scrolls sideways on a narrow screen. */
  wide?: boolean;
};

/** A table inside a rounded border, with a tinted header row. */
export function Table({ className, wide = false, ...rest }: TableProps) {
  return (
    <div className={clsx("overflow-x-auto rounded-card border border-line bg-surface", className)}>
      <table {...rest} className={clsx("w-full border-collapse text-left", wide && "min-w-[920px]")} />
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
