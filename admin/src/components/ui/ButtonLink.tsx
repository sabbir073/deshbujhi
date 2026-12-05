import clsx from "clsx";
import Link from "next/link";
import type { ReactNode } from "react";

import { Icon } from "./Icon";

const variants = {
  primary: "bg-primary text-white hover:bg-brand",
  secondary: "border border-line-strong bg-surface text-brand hover:bg-primary-soft",
  ghost: "text-brand hover:bg-primary-soft",
};

type Props = {
  href: string;
  variant?: keyof typeof variants;
  icon?: string;
  /** Saves what the link points to as a file instead of opening it. */
  download?: boolean;
  children: ReactNode;
};

/** A link that looks like a button: to another page, or to a file the API hands out. */
export function ButtonLink({ href, variant = "secondary", icon, download = false, children }: Props) {
  const className = clsx(
    "inline-flex h-10 shrink-0 items-center justify-center gap-2 rounded-control px-4 text-sm font-semibold whitespace-nowrap transition-colors",
    variants[variant],
  );
  const content = (
    <>
      {icon && <Icon name={icon} />}
      {children}
    </>
  );
  // A file comes from the API, which the router of the panel must not try to open as a page.
  if (download) {
    return (
      <a href={href} download className={className}>
        {content}
      </a>
    );
  }
  return (
    <Link href={href} className={className}>
      {content}
    </Link>
  );
}
