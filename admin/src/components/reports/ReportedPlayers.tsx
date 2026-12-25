"use client";

import Link from "next/link";
import { useState } from "react";
import type { FormEvent } from "react";

import { PageError, PageLoading } from "@/components/shell/PageState";
import { Avatar } from "@/components/ui/Avatar";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { ReasonField, reasonIsGiven } from "@/components/ui/ReasonField";
import { Table, Td, Th } from "@/components/ui/Table";
import { useCan } from "@/lib/api/hooks";
import { useReportedPlayers, useSettlePlayerReports } from "@/lib/api/players";
import type { ReportedPlayer } from "@/lib/api/players";
import { reportReasonName } from "@/lib/classes";
import { auditWhen, bn } from "@/lib/format";
import { errorMessage } from "@/lib/messages";
import { avatarTone } from "@/lib/players";

/** The players other players reported. The page of a player holds what can be done: remove the photo or suspend. */
export function ReportedPlayers() {
  const canSupport = useCan("player_support");
  const reported = useReportedPlayers();
  const [closing, setClosing] = useState<ReportedPlayer | null>(null);

  if (reported.isPending) return <PageLoading />;
  if (reported.isError) return <PageError error={reported.error} onRetry={() => reported.refetch()} />;

  return (
    <>
      <p className="text-[13px] text-ink-2">
        Open a player to remove the photo or to suspend them, then close the reports.
      </p>
      <Table>
        <thead>
          <tr>
            <Th>Player</Th>
            <Th className="w-[210px]">Reported for</Th>
            <Th>Newest note</Th>
            <Th className="w-[86px]">Reports</Th>
            <Th className="w-[136px]">Last report</Th>
            {canSupport && <Th className="w-[136px]">Action</Th>}
          </tr>
        </thead>
        <tbody>
          {reported.data.map((player) => (
            <tr key={player.player_id}>
              <Td className="py-3">
                <Link href={`/users/${player.player_id}`} className="group flex items-center gap-3">
                  <Avatar name={player.name} tone={avatarTone(player.player_id)} size={72} picture={player.avatar} />
                  <span className="flex min-w-0 flex-col">
                    <span className="truncate leading-5 font-semibold text-ink group-hover:text-brand">{player.name}</span>
                    <span className="truncate text-xs leading-[17px] text-ink-3">
                      @{player.username}
                      {player.suspended && " · suspended"}
                    </span>
                  </span>
                </Link>
              </Td>
              <Td>
                <span className="flex flex-wrap gap-1">
                  {player.reasons.map((reason) => (
                    <Badge key={reason} tone={reason === "photo" || reason === "harassment" ? "danger" : "neutral"}>
                      {reportReasonName(reason)}
                    </Badge>
                  ))}
                </span>
              </Td>
              <Td lang="bn" className="break-words">
                {player.note || "—"}
              </Td>
              <Td>{bn(player.reports)}</Td>
              <Td lang="bn">{auditWhen(player.last_reported_at)}</Td>
              {canSupport && (
                <Td>
                  <Button variant="secondary" onClick={() => setClosing(player)}>
                    Close
                  </Button>
                </Td>
              )}
            </tr>
          ))}
          {reported.data.length === 0 && (
            <tr>
              <Td colSpan={canSupport ? 6 : 5}>No player is reported. When a player reports another, it shows here.</Td>
            </tr>
          )}
        </tbody>
      </Table>
      {closing && <CloseReportsDialog player={closing} onClose={() => setClosing(null)} />}
    </>
  );
}

/** Asks what was found before the reports about a player leave the queue. */
function CloseReportsDialog({ player, onClose }: { player: ReportedPlayer; onClose: () => void }) {
  const settle = useSettlePlayerReports();
  const [reason, setReason] = useState("");

  function confirm(event: FormEvent) {
    event.preventDefault();
    if (reasonIsGiven(reason)) {
      settle.mutate({ playerId: player.player_id, reason: reason.trim() }, { onSuccess: onClose });
    }
  }

  return (
    <Dialog open onClose={onClose} title="Close the reports" description={`${player.name} · @${player.username}`}>
      <form onSubmit={confirm} className="flex flex-col gap-4">
        <p className="text-sm leading-5 text-ink-2">The reports leave this list. The player and those who reported them are not told.</p>
        <ReasonField value={reason} onChange={setReason} />
        {settle.isError && <Notice tone="danger">{errorMessage(settle.error)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={settle.isPending} onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" busy={settle.isPending} disabled={!reasonIsGiven(reason)}>
            Close reports
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
