"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";

import { ToggleChip } from "@/components/questions/FilterChip";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Avatar } from "@/components/ui/Avatar";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Icon } from "@/components/ui/Icon";
import { Table, Td, Th } from "@/components/ui/Table";
import { useCan } from "@/lib/api/hooks";
import { PLAYERS_PER_PAGE, playersExportUrl, usePlayers } from "@/lib/api/players";
import type { PlayerFilter, PlayerSort } from "@/lib/api/players";
import { bn, bnAgo, bnPercent } from "@/lib/format";
import { accountBadges, avatarTone, lakhCount, playerFilters, playerSorts, playerStatus, streakDays } from "@/lib/players";
import { useDebounced } from "@/lib/useDebounced";

/** "১,৮৪,২০৬ players · ৬২% signed in with Google" */
function totalsLine(players: number, withGoogle: number): string {
  const share = players === 0 ? 0 : Math.round((withGoogle * 100) / players);
  return `${bn(players)} players · ${bnPercent(share)} signed in with Google`;
}

function UsersList() {
  const [typed, setTyped] = useState(useSearchParams().get("search") ?? "");
  const [filter, setFilter] = useState<PlayerFilter>("everyone");
  const [sort, setSort] = useState<PlayerSort>("last_active");
  const [page, setPage] = useState(0);

  const query = { search: useDebounced(typed.trim()), filter, sort };
  const players = usePlayers(query, page);
  const canSupport = useCan("player_support");

  const data = players.data;
  const first = page * PLAYERS_PER_PAGE;
  const sortLabel = playerSorts.find((item) => item.key === sort)?.label;

  return (
    <>
      <PageHeader title="Users" subtitle={data ? totalsLine(data.players, data.with_google) : undefined}>
        {canSupport && (
          <ButtonLink href={playersExportUrl(query)} icon="download" download>
            Export CSV
          </ButtonLink>
        )}
      </PageHeader>

      <div className="flex flex-wrap items-center gap-2.5">
        <label className="flex h-[42px] w-[340px] items-center gap-2 rounded-control border border-line-strong bg-surface px-[13px] focus-within:border-primary focus-within:ring-2 focus-within:ring-primary-soft">
          <Icon name="search" className="text-ink-3" />
          <input
            type="search"
            aria-label="Search name, username or email"
            placeholder="Search name, username or email"
            value={typed}
            onChange={(event) => {
              setTyped(event.target.value);
              setPage(0);
            }}
            className="h-full w-full min-w-0 bg-transparent text-sm outline-none placeholder:text-ink-3"
          />
        </label>
        {playerFilters.map((item) => (
          <ToggleChip
            key={item.key}
            label={item.label}
            on={filter === item.key}
            onChange={() => {
              setFilter(item.key);
              setPage(0);
            }}
          />
        ))}
        <span className="flex-1" />
        <label className="relative text-[13px] leading-[18px] text-ink-2 focus-within:outline-2 focus-within:outline-offset-2 focus-within:outline-primary">
          Sort: {sortLabel}
          <select
            aria-label="Sort"
            value={sort}
            onChange={(event) => {
              setSort(event.target.value as PlayerSort);
              setPage(0);
            }}
            className="absolute inset-0 cursor-pointer opacity-0"
          >
            {playerSorts.map((item) => (
              <option key={item.key} value={item.key}>
                {item.label}
              </option>
            ))}
          </select>
        </label>
      </div>

      {players.isPending && <PageLoading />}
      {players.isError && <PageError error={players.error} onRetry={() => players.refetch()} />}
      {data && (
        <>
          <Table wide>
            <thead>
              <tr>
                <Th>Player</Th>
                <Th className="w-[132px]">District</Th>
                <Th className="w-[82px]">Level</Th>
                <Th className="w-[92px]">Streak</Th>
                <Th className="w-[112px]">Weekly XP</Th>
                <Th className="w-[112px]">Account</Th>
                <Th className="w-[122px]">Last active</Th>
                <Th className="w-[116px]">Status</Th>
              </tr>
            </thead>
            <tbody>
              {data.items.map((player) => {
                const status = playerStatus(player);
                const account = accountBadges[player.account];
                return (
                  <tr key={player.id} className="hover:bg-canvas">
                    <Td className="py-[11px]">
                      <Link href={`/users/${player.id}`} className="group flex items-center gap-3">
                        <Avatar name={player.name} tone={avatarTone(player.id)} size={28} />
                        <span className="flex min-w-0 flex-col">
                          <span className="truncate leading-5 font-semibold text-ink group-hover:text-brand">
                            {player.name}
                          </span>
                          <span className="truncate text-xs leading-[17px] text-ink-3">
                            {player.account === "guest" ? "—" : `@${player.username}`}
                          </span>
                        </span>
                      </Link>
                    </Td>
                    <Td lang="bn">{player.district_bn || "—"}</Td>
                    <Td>{bn(player.level)}</Td>
                    <Td lang="bn">{streakDays(player.streak)}</Td>
                    <Td>{bn(player.weekly_xp)}</Td>
                    <Td>
                      <Badge tone={account.tone}>{account.label}</Badge>
                    </Td>
                    <Td lang="bn">{bnAgo(player.last_active_at)}</Td>
                    <Td>
                      <Badge tone={status.tone}>{status.label}</Badge>
                    </Td>
                  </tr>
                );
              })}
              {data.items.length === 0 && (
                <tr>
                  <Td colSpan={8}>No players fit. Change the search or the filter.</Td>
                </tr>
              )}
            </tbody>
          </Table>

          <div className="flex items-center justify-between gap-3">
            <p className="text-[13px] text-ink-3">
              {data.total === 0
                ? "Showing 0 of 0"
                : `Showing ${lakhCount(first + 1)}–${lakhCount(first + data.items.length)} of ${lakhCount(data.total)}`}
            </p>
            <div className="flex gap-2">
              <Button variant="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>
                Previous
              </Button>
              <Button
                variant="secondary"
                disabled={first + data.items.length >= data.total}
                onClick={() => setPage(page + 1)}
              >
                Next
              </Button>
            </div>
          </div>
        </>
      )}
    </>
  );
}

/** Starts the list again when the search at the top leads here from the same page. */
function FromAddress() {
  return <UsersList key={useSearchParams().toString()} />;
}

export default function UsersPage() {
  return (
    <Suspense fallback={<PageLoading />}>
      <FromAddress />
    </Suspense>
  );
}
