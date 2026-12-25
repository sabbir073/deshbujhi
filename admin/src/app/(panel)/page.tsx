"use client";

import Link from "next/link";

import { ActivityCard } from "@/components/overview/ActivityCard";
import { FunnelCard } from "@/components/overview/FunnelCard";
import { LevelsTable } from "@/components/overview/LevelsTable";
import { PlayersChart } from "@/components/overview/PlayersChart";
import { StatCard } from "@/components/overview/StatCard";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import type { Tone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import type { Overview } from "@/lib/api/client";
import { useOverview } from "@/lib/api/hooks";
import { downloadText, toCsv } from "@/lib/download";
import { bn, bnChange, bnPercent, longDay } from "@/lib/format";

/** The pill under a number: green when it grew against last week, red when it fell. */
function changeBadge(change: number | null, suffix = ""): { text: string; tone: Tone } | undefined {
  if (change === null) return undefined;
  return { text: bnChange(change) + suffix, tone: change < 0 ? "danger" : "success" };
}

function exportOverview(overview: Overview) {
  const rows: (string | number | null)[][] = [
    ["Day", overview.day],
    ["Daily active players", overview.daily_active.value],
    ["Rounds played today", overview.rounds_today.value],
    ["Daily goal met (%)", overview.goal_met_percent],
    ["Open reports", overview.open_reports],
    [],
    ["Day", "Players"],
    ...overview.players_per_day.map((day) => [day.day, day.players]),
    [],
    ["New players this week", "Players"],
    ["Opened the app", overview.funnel.opened],
    ["Finished round 1", overview.funnel.finished_round],
    ["Signed in with Google", overview.funnel.signed_in],
    ["Played on day 2", overview.funnel.played_day_two],
    [],
    ["Level", "Title", "Players on it", "Pass rate (%)", "Status"],
    ...overview.levels.map((level) => [level.number, level.title_bn, level.players, level.pass_percent, level.status]),
  ];
  downloadText(`deshbujhi-overview-${overview.day}.csv`, "text/csv;charset=utf-8", toCsv(rows));
}

export default function OverviewPage() {
  const overview = useOverview();

  if (overview.isPending) return <PageLoading />;
  if (overview.isError) return <PageError error={overview.error} onRetry={() => overview.refetch()} />;
  const data = overview.data;

  return (
    <>
      <PageHeader title="Overview" subtitle={`Today, ${longDay(data.day)}`}>
        <Button variant="secondary" icon="download" onClick={() => exportOverview(data)}>
          Export
        </Button>
        <Link
          href="/announcements"
          className="inline-flex h-10 items-center gap-2 rounded-control bg-primary px-4 text-sm font-semibold text-white hover:bg-brand"
        >
          <Icon name="add" />
          New announcement
        </Link>
      </PageHeader>

      <div className="grid grid-cols-2 gap-4 xl:grid-cols-4">
        <StatCard
          title="Daily active players"
          value={bn(data.daily_active.value)}
          icon="group"
          badge={changeBadge(data.daily_active.change_percent, " vs last week")}
        />
        <StatCard
          title="Rounds played today"
          value={bn(data.rounds_today.value)}
          icon="play_arrow"
          badge={changeBadge(data.rounds_today.change_percent)}
        />
        <StatCard
          title="Daily goal met"
          value={bnPercent(data.goal_met_percent)}
          icon="task_alt"
          iconTone="danger"
          badge={changeBadge(data.goal_met_change)}
        />
        <StatCard
          title="Open reports"
          value={bn(data.open_reports)}
          icon="flag"
          badge={data.new_reports_today > 0 ? { text: `${bn(data.new_reports_today)} new today`, tone: "gold" } : undefined}
        />
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_420px] gap-4">
        <PlayersChart days={data.players_per_day} />
        <FunnelCard funnel={data.funnel} />
        <LevelsTable levels={data.levels} />
        <ActivityCard entries={data.activity} />
      </div>
    </>
  );
}
