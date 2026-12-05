"use client";

import { useState } from "react";

import { DistrictBoardTable, PlayerBoardTable } from "@/components/fairplay/BoardTables";
import { FlagsTable } from "@/components/fairplay/FlagsTable";
import { StatCard } from "@/components/overview/StatCard";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Notice } from "@/components/ui/Notice";
import { Tabs } from "@/components/ui/Tabs";
import { useFairPlay, weekExportUrl } from "@/lib/api/fairPlay";
import { useCan } from "@/lib/api/hooks";
import { fairPlayTabs, newFlagsBadge, weekLine } from "@/lib/fairPlay";
import type { FairPlayTab } from "@/lib/fairPlay";
import { bn } from "@/lib/format";

export default function LeaderboardsPage() {
  const [tab, setTab] = useState<FairPlayTab>("flags");
  const page = useFairPlay();
  const canSupport = useCan("player_support");

  const data = page.data;
  const newFlags = data && newFlagsBadge(data.flagged_today);

  return (
    <>
      <PageHeader title="Leaderboards and fair play" subtitle={data ? weekLine(data.week_number) : undefined}>
        {canSupport && (
          <ButtonLink href={weekExportUrl} icon="download" download>
            Export week
          </ButtonLink>
        )}
      </PageHeader>

      {page.isPending && <PageLoading />}
      {page.isError && <PageError error={page.error} onRetry={() => page.refetch()} />}
      {data && (
        <>
          <div className="grid grid-cols-3 items-start gap-4">
            <StatCard title="Players in leagues" value={bn(data.players_in_leagues)} icon="trophy" fitContent />
            <StatCard
              title="Flagged this week"
              value={bn(data.flagged_this_week)}
              icon="flag"
              iconTone="danger"
              badge={newFlags ? { text: newFlags, tone: "danger" } : undefined}
              fitContent={!newFlags}
            />
            <StatCard title="Hidden from boards" value={bn(data.hidden)} icon="visibility" iconTone="danger" fitContent />
          </div>

          <Tabs label="Flags and boards" tabs={fairPlayTabs(data)} active={tab} onChange={setTab} />

          {tab === "flags" && (
            <>
              <FlagsTable flags={data.flags} />
              <Notice tone="info">
                Flags come from server checks on round timing and devices. Hiding removes a player from boards for the week;
                their own progress is kept. The player is not told why, to avoid teaching cheats.
              </Notice>
            </>
          )}
          {tab === "weekly" && <PlayerBoardTable board="weekly" />}
          {tab === "all_time" && <PlayerBoardTable board="all_time" />}
          {tab === "districts" && <DistrictBoardTable />}
        </>
      )}
    </>
  );
}
