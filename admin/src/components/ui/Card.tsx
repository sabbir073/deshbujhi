import clsx from "clsx";
import type { HTMLAttributes, ReactNode } from "react";

/** The white rounded panel most of a page sits in. */
export function Card({ className, ...rest }: HTMLAttributes<HTMLDivElement>) {
  return <section {...rest} className={clsx("rounded-card border border-line bg-surface p-5", className)} />;
}

export function CardTitle({ children, className }: { children: ReactNode; className?: string }) {
  return <h2 className={clsx("text-base leading-[22px] font-semibold text-ink", className)}>{children}</h2>;
}
