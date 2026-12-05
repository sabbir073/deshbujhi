"use client";

import Link from "next/link";

import { PageError, PageLoading } from "@/components/shell/PageState";
import { Avatar } from "@/components/ui/Avatar";
import { Badge } from "@/components/ui/Badge";
import { Table, Td, Th } from "@/components/ui/Table";
import { useDistrictBoard, usePlayerBoard } from "@/lib/api/fairPlay";
import type { BoardKind } from "@/lib/api/fairPlay";
import { bn } from "@/lib/format";
import { avatarTone, leagueName } from "@/lib/players";

/** The top players of the week or of all time. The team also sees who is hidden from the players. */
export function PlayerBoardTable({ board }: { board: BoardKind }) {
  const players = usePlayerBoard(board, true);
  if (players.isPending) return <PageLoading />;
  if (players.isError) return <PageError error={players.error} onRetry={() => players.refetch()} />;
  const rows = players.data.rows;

  return (
    <Table>
      <thead>
        <tr>
          <Th className="w-[72px]">Rank</Th>
          <Th>Player</Th>
          <Th className="w-[160px]">District</Th>
          <Th className="w-[92px]">Level</Th>
          <Th className="w-[92px]">Stars</Th>
          <Th className="w-[112px]">League</Th>
          <Th className="w-[112px]">{board === "weekly" ? "Weekly XP" : "Total XP"}</Th>
          <Th className="w-[150px]">Status</Th>
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={row.player_id} className="hover:bg-canvas">
            <Td className="font-semibold text-ink">{bn(row.rank)}</Td>
            <Td className="py-[11px]">
              <Link href={`/users/${row.player_id}`} className="group flex items-center gap-3">
                <Avatar name={row.name} tone={avatarTone(row.player_id)} size={28} />
                <span className="flex min-w-0 flex-col">
                  <span className="truncate leading-5 font-semibold text-ink group-hover:text-brand">{row.name}</span>
                  <span className="truncate text-xs leading-[17px] text-ink-3">{row.guest ? "—" : `@${row.username}`}</span>
                </span>
              </Link>
            </Td>
            <Td lang="bn">{row.district_bn || "—"}</Td>
            <Td>{bn(row.level)}</Td>
            <Td>{bn(row.stars)}</Td>
            <Td>{leagueName(row.league_tier)}</Td>
            <Td>{bn(row.score)}</Td>
            <Td>
              <span className="flex gap-1.5">
                {row.hidden && <Badge tone="danger">Hidden</Badge>}
                {row.flagged && <Badge tone="gold">Flagged</Badge>}
                {!row.hidden && !row.flagged && <Badge tone="success">On board</Badge>}
              </span>
            </Td>
          </tr>
        ))}
        {rows.length === 0 && (
          <tr>
            <Td colSpan={8}>{board === "weekly" ? "Nobody has earned XP this week yet." : "No players yet."}</Td>
          </tr>
        )}
      </tbody>
    </Table>
  );
}

/** The districts by the XP their players earned this week. */
export function DistrictBoardTable() {
  const districts = useDistrictBoard(true);
  if (districts.isPending) return <PageLoading />;
  if (districts.isError) return <PageError error={districts.error} onRetry={() => districts.refetch()} />;
  const rows = districts.data.rows;

  return (
    <Table>
      <thead>
        <tr>
          <Th className="w-[72px]">Rank</Th>
          <Th>District</Th>
          <Th className="w-[160px]">Players</Th>
          <Th className="w-[160px]">Weekly XP</Th>
          <Th className="w-[160px]">Total XP</Th>
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={row.district_id}>
            <Td className="font-semibold text-ink">{bn(row.rank)}</Td>
            <Td lang="bn" className="font-semibold text-ink">
              {row.name_bn}
            </Td>
            <Td>{bn(row.players)}</Td>
            <Td>{bn(row.weekly_xp)}</Td>
            <Td>{bn(row.xp_total)}</Td>
          </tr>
        ))}
        {rows.length === 0 && (
          <tr>
            <Td colSpan={5}>No player has picked a district yet.</Td>
          </tr>
        )}
      </tbody>
    </Table>
  );
}
