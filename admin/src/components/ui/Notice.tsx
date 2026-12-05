import clsx from "clsx";
import type { ReactNode } from "react";

import { Icon } from "./Icon";

const tones = {
  info: { box: "bg-info-soft text-info", icon: "info" },
  gold: { box: "bg-gold-soft text-gold-strong", icon: "info" },
  danger: { box: "bg-danger-soft text-danger-strong", icon: "error" },
  success: { box: "bg-success-soft text-success-strong", icon: "check_circle_f" },
};

/** A coloured line that tells the reader something, such as an error after saving. */
export function Notice({ tone, children, className }: { tone: keyof typeof tones; children: ReactNode; className?: string }) {
  return (
    <p
      role={tone === "danger" ? "alert" : "status"}
      className={clsx("flex items-start gap-2 rounded-control px-3 py-2.5 text-[13px] leading-[18px]", tones[tone].box, className)}
    >
      <Icon name={tones[tone].icon} className="shrink-0" />
      <span>{children}</span>
    </p>
  );
}
