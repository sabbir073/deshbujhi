"use client";

import { useParams, useRouter } from "next/navigation";
import { useState } from "react";
import type { ReactNode } from "react";

import { StatCard } from "@/components/overview/StatCard";
import { ProfileCardDialog } from "@/components/players/ProfileCardDialog";
import { SupportDialog } from "@/components/players/SupportDialog";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Avatar, photoUrl } from "@/components/ui/Avatar";
import { Button } from "@/components/ui/Button";
import { Card, CardTitle } from "@/components/ui/Card";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useCan } from "@/lib/api/hooks";
import { usePlayer, useSupportAction } from "@/lib/api/players";
import type { Player, SupportAction } from "@/lib/api/players";
import { downloadText } from "@/lib/download";
import { auditWhen, bn } from "@/lib/format";
import { accountBadges, areaTypeName, languageName, leagueName, minutesAndSeconds, roundTitle, starsOf, streakDays } from "@/lib/players";

/** "@ayesha_ctg · joined 12 Oct 2026 · Google" */
function headerLine(player: Player): string {
  const joined = new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", year: "numeric", timeZone: "Asia/Dhaka" });
  return `@${player.username} · joined ${joined.format(new Date(player.joined_at))} · ${accountBadges[player.account].label}`;
}

/** One line of the profile card: what it is on the left, the value on the right. */
function ProfileRow({ label, lang, children }: { label: string; lang?: string; children: ReactNode }) {
  return (
    <div className="flex items-baseline justify-between gap-4 text-[13px] leading-[18px]">
      <dt className="shrink-0 text-ink-2">{label}</dt>
      <dd lang={lang} className="min-w-0 truncate text-right font-semibold text-ink">
        {children}
      </dd>
    </div>
  );
}

function deviceLine(player: Player): string {
  if (!player.device) return "—";
  return `Android ${player.device.os_version} · build ${player.device.app_version}`;
}

const supportButton = "w-full justify-start";

export default function PlayerPage() {
  const { playerId } = useParams<{ playerId: string }>();
  const router = useRouter();
  const player = usePlayer(playerId);
  const support = useSupportAction(playerId);
  const canSupport = useCan("player_support");
  // The support action whose reason is being asked for.
  const [asking, setAsking] = useState<SupportAction | null>(null);
  const [showingCard, setShowingCard] = useState(false);

  if (player.isPending) return <PageLoading />;
  if (player.isError) return <PageError error={player.error} onRetry={() => player.refetch()} />;
  const data = player.data;

  function ask(action: SupportAction) {
    support.reset();
    setAsking(action);
  }

  function run(action: SupportAction, reason: string) {
    support.mutate(
      { action, reason },
      {
        onSuccess: (result) => {
          setAsking(null);
          if (result.data) {
            downloadText(`deshbujhi-player-${data.username}.json`, "application/json", JSON.stringify(result.data, null, 2));
          }
          if (action === "delete") router.replace("/users");
        },
      },
    );
  }

  return (
    <>
      <PageHeader title={data.name} subtitle={headerLine(data)}>
        <Button variant="ghost" className="h-[38px]" onClick={() => setShowingCard(true)}>
          View their profile card
        </Button>
        {canSupport && !data.suspended && (
          <Button variant="danger" icon="error" className="h-[38px]" onClick={() => ask("suspend")}>
            Suspend
          </Button>
        )}
        {canSupport && data.suspended && (
          <Button variant="secondary" icon="restart_alt" className="h-[38px]" onClick={() => ask("unsuspend")}>
            Lift suspension
          </Button>
        )}
      </PageHeader>

      {data.suspended && <Notice tone="danger">This player is suspended and cannot sign in.</Notice>}
      {data.flag_signal && <Notice tone="gold">Flagged by the fair-play checks: {data.flag_signal}</Notice>}

      <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_380px] items-start gap-4">
        <div className="flex min-w-0 flex-col gap-4">
          <div className="grid grid-cols-2 2xl:grid-cols-4 items-start gap-4">
            <StatCard title="Level" value={bn(data.level)} icon="style" fitContent />
            <StatCard title="Streak" value={streakDays(data.streak)} icon="local_fire_department_f" fitContent />
            <StatCard
              title="Weekly XP"
              value={bn(data.weekly_xp)}
              icon="bolt"
              badge={{ text: leagueName(data.league_tier), tone: "primary" }}
            />
            <StatCard title="Coins" value={bn(data.coins)} icon="paid_f" fitContent />
          </div>

          <Table>
            <thead>
              <tr>
                <Th>Recent rounds</Th>
                <Th className="w-[92px]">Score</Th>
                <Th className="w-[92px]">Stars</Th>
                <Th className="w-[92px]">Time</Th>
                <Th className="w-[136px]">When</Th>
              </tr>
            </thead>
            <tbody>
              {data.recent_rounds.map((round) => (
                <tr key={round.finished_at}>
                  <Td lang="bn" className="font-semibold text-ink">
                    {roundTitle(round)}
                  </Td>
                  <Td>
                    {bn(round.correct)}/{bn(round.total)}
                  </Td>
                  <Td>{starsOf(round)}</Td>
                  <Td>{minutesAndSeconds(round.seconds)}</Td>
                  <Td lang="bn">{auditWhen(round.finished_at)}</Td>
                </tr>
              ))}
              {data.recent_rounds.length === 0 && (
                <tr>
                  <Td colSpan={5}>This player has not finished a round yet.</Td>
                </tr>
              )}
            </tbody>
          </Table>
        </div>

        <div className="flex flex-col gap-4">
          <Card className="flex flex-col gap-3.5">
            <CardTitle>Profile</CardTitle>
            {photoUrl(data.avatar) && <Avatar name={data.name} size={72} picture={data.avatar} />}
            <dl className="flex flex-col gap-[10px]">
              {data.email && <ProfileRow label="E-mail">{data.email}</ProfileRow>}
              <ProfileRow label="District" lang="bn">
                {data.district_bn || "—"}
              </ProfileRow>
              <ProfileRow label="Area type" lang="bn">
                {areaTypeName(data.area_type)}
              </ProfileRow>
              <ProfileRow label="Language" lang="bn">
                {languageName(data.language)}
              </ProfileRow>
              <ProfileRow label="Class" lang="bn">
                {data.class_name || (data.teacher ? "Teacher" : "—")}
              </ProfileRow>
              <ProfileRow label="Reports sent">
                {bn(data.reports_sent)} ({bn(data.reports_accepted)} accepted)
              </ProfileRow>
              <ProfileRow label="Streak shields">{bn(data.shields)}</ProfileRow>
              <ProfileRow label="Device">{deviceLine(data)}</ProfileRow>
            </dl>
          </Card>

          {canSupport && (
            <Card className="flex flex-col gap-3.5">
              <CardTitle>Support actions</CardTitle>
              {photoUrl(data.avatar) && (
                <Button variant="secondary" icon="remove" className={supportButton} onClick={() => ask("photo")}>
                  Remove the photo
                </Button>
              )}
              <Button variant="secondary" icon="shield_f" className={supportButton} onClick={() => ask("shield")}>
                Give a streak shield
              </Button>
              <Button variant="secondary" icon="restart_alt" className={supportButton} onClick={() => ask("reset")}>
                Reset this player&apos;s progress
              </Button>
              <Button variant="secondary" icon="download" className={supportButton} onClick={() => ask("export")}>
                Export this player&apos;s data
              </Button>
              <Button variant="danger" icon="delete" className={`${supportButton} h-[38px]`} onClick={() => ask("delete")}>
                Delete account
              </Button>
              <p className="text-xs leading-[17px] text-ink-3">
                Every action is written to the audit log with your name and a reason.
              </p>
            </Card>
          )}
        </div>
      </div>

      {asking && (
        <SupportDialog
          key={asking}
          player={data}
          action={asking}
          busy={support.isPending}
          failure={support.error}
          onConfirm={(reason) => run(asking, reason)}
          onClose={() => setAsking(null)}
        />
      )}
      {showingCard && <ProfileCardDialog player={data} onClose={() => setShowingCard(false)} />}
    </>
  );
}
