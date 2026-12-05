import clsx from "clsx";
import type { ButtonHTMLAttributes } from "react";

import { Icon } from "./Icon";

type Variant = "primary" | "secondary" | "ghost" | "danger";

type Props = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: Variant;
  icon?: string;
  /** Shows that the action is running and keeps a second click from starting it again. */
  busy?: boolean;
};

const variants: Record<Variant, string> = {
  primary: "bg-primary text-white hover:bg-brand",
  secondary: "border border-line-strong bg-surface text-brand hover:bg-primary-soft",
  ghost: "text-brand hover:bg-primary-soft",
  danger: "bg-danger-strong text-white hover:brightness-95",
};

export function Button({ variant = "primary", icon, busy = false, disabled, className, children, ...rest }: Props) {
  return (
    <button
      type="button"
      {...rest}
      disabled={disabled || busy}
      aria-busy={busy || undefined}
      className={clsx(
        "inline-flex h-10 shrink-0 items-center justify-center gap-2 rounded-control px-4 text-sm font-semibold whitespace-nowrap transition-colors",
        "disabled:cursor-not-allowed disabled:opacity-60",
        variants[variant],
        className,
      )}
    >
      {icon && <Icon name={icon} />}
      {children}
    </button>
  );
}
