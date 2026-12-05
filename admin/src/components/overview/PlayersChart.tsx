import clsx from "clsx";

import { Badge } from "@/components/ui/Badge";
import { Card, CardTitle } from "@/components/ui/Card";
import type { Schemas } from "@/lib/api/client";
import { bn, shortDay } from "@/lib/format";

const CHART_HEIGHT = 224;
/** A day without players still gets a sliver, so the row of days stays readable. */
const MIN_BAR = 4;

/** Players per day as bars, oldest day on the left and today in the strong colour. */
export function PlayersChart({ days }: { days: Schemas["DayCount"][] }) {
  const most = Math.max(1, ...days.map((day) => day.players));
  const first = days[0];
  const last = days[days.length - 1];

  return (
    <Card className="flex flex-col">
      <div className="flex items-center justify-between">
        <CardTitle>Players per day, last {days.length} days</CardTitle>
        <Badge tone="primary">Daily active</Badge>
      </div>

      <ol className="mt-3.5 flex items-end gap-2.5" style={{ height: CHART_HEIGHT }}>
        {days.map((day, index) => (
          <li
            key={day.day}
            title={`${shortDay(day.day)}: ${bn(day.players)}`}
            aria-label={`${shortDay(day.day)}: ${day.players} players`}
            className={clsx("flex-1 rounded-lg", index === days.length - 1 ? "bg-primary" : "bg-primary-soft")}
            style={{ height: Math.max(MIN_BAR, Math.round((day.players / most) * CHART_HEIGHT)) }}
          />
        ))}
      </ol>

      {first && last && (
        <p className="mt-3.5 text-xs text-ink-3">
          {shortDay(first.day)} {"· ".repeat(Math.max(0, days.length - 2))}
          {shortDay(last.day)}
        </p>
      )}
    </Card>
  );
}
