import clsx from "clsx";

import { Badge } from "@/components/ui/Badge";
import type { Tone } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { Icon } from "@/components/ui/Icon";

type Props = {
  title: string;
  value: string;
  icon: string;
  iconTone?: "primary" | "danger";
  /** The small pill under the number. Left out when there is nothing to compare with. */
  badge?: { text: string; tone: Tone };
  /** Lets a card without a pill be as low as its number, instead of as high as its neighbours. */
  fitContent?: boolean;
};

/** One of the four big numbers at the top of the overview. */
export function StatCard({ title, value, icon, iconTone = "primary", badge, fitContent = false }: Props) {
  return (
    <Card className={clsx("flex flex-col", !fitContent && "h-[140px]")}>
      <div className="flex items-center justify-between gap-2">
        <h2 className="text-[13px] leading-[18px] text-ink-2">{title}</h2>
        <span
          className={clsx(
            "inline-flex size-7 items-center justify-center rounded-lg",
            iconTone === "danger" ? "bg-danger-soft text-danger-strong" : "bg-primary-soft text-brand",
          )}
        >
          <Icon name={icon} size={16} />
        </span>
      </div>
      <p className="mt-2 font-display text-[28px] leading-[31px] font-bold text-ink">{value}</p>
      {badge && (
        <Badge tone={badge.tone} className="mt-2 self-start">
          {badge.text}
        </Badge>
      )}
    </Card>
  );
}
