import { Card, CardTitle } from "@/components/ui/Card";
import type { Schemas } from "@/lib/api/client";
import { bn } from "@/lib/format";

/** What became of the players who installed the app this week, step by step. */
export function FunnelCard({ funnel }: { funnel: Schemas["Funnel"] }) {
  const steps = [
    { label: "Opened the app", value: funnel.opened },
    { label: "Finished round 1", value: funnel.finished_round },
    { label: "Signed in with Google", value: funnel.signed_in },
    { label: "Played on day 2", value: funnel.played_day_two },
  ];
  const most = Math.max(1, funnel.opened);

  return (
    <Card className="self-start">
      <CardTitle>New players, this week</CardTitle>
      <dl className="mt-3.5 flex flex-col gap-3.5">
        {steps.map((step) => (
          <div key={step.label} className="flex flex-col gap-1">
            <div className="flex items-center justify-between text-[13px] leading-[18px]">
              <dt className="text-ink-2">{step.label}</dt>
              <dd className="font-semibold text-ink">{bn(step.value)}</dd>
            </div>
            <div aria-hidden className="h-2.5 rounded-full bg-gold" style={{ width: `${Math.min(100, (step.value / most) * 100)}%`, minWidth: 10 }} />
          </div>
        ))}
      </dl>
    </Card>
  );
}
