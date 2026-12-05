"use client";

import Link from "next/link";
import { useState } from "react";

import { Avatar } from "@/components/ui/Avatar";
import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { Table, Td, Th } from "@/components/ui/Table";
import { useFlagAction } from "@/lib/api/fairPlay";
import type { FlaggedPlayer } from "@/lib/api/fairPlay";
import { useCan } from "@/lib/api/hooks";
import { playerPlace } from "@/lib/fairPlay";
import { bn } from "@/lib/format";
import { errorMessage } from "@/lib/messages";
import { avatarTone } from "@/lib/players";

import { HideDialog } from "./HideDialog";

/** The flagged players with what the checks noticed, and what support can do about each. */
export function FlagsTable({ flags }: { flags: FlaggedPlayer[] }) {
  const canSupport = useCan("player_support");
  const change = useFlagAction();
  // The player support is about to hide, while the dialog asks for the reason.
  const [hiding, setHiding] = useState<FlaggedPlayer | null>(null);
  // A click on Clear or Show acts at once, so its refusal shows above the table.
  const failedAtOnce = change.isError && change.variables.action !== "hide";

  return (
    <>
      {failedAtOnce && <Notice tone="danger">{errorMessage(change.error)}</Notice>}
      <Table>
        <thead>
          <tr>
            <Th>Player</Th>
            <Th>Signal</Th>
            <Th className="w-[112px]">Weekly XP</Th>
            {canSupport && <Th className="w-[276px]">Action</Th>}
          </tr>
        </thead>
        <tbody>
          {flags.map((player) => {
            const busy = change.isPending && change.variables.playerId === player.player_id;
            return (
              <tr key={player.player_id}>
                <Td className="py-[14px]">
                  <Link href={`/users/${player.player_id}`} className="group flex items-center gap-2.5">
                    <Avatar name={player.name} tone={avatarTone(player.player_id)} />
                    <span className="flex min-w-0 flex-col">
                      <span className="truncate leading-5 font-semibold text-ink group-hover:text-brand">{player.name}</span>
                      <span lang="bn" className="truncate text-xs leading-[17px] text-ink-3">
                        {playerPlace(player)}
                      </span>
                    </span>
                  </Link>
                </Td>
                <Td>{player.signal}</Td>
                <Td>{bn(player.weekly_xp)}</Td>
                {canSupport && (
                  <Td className="py-3">
                    <div className="flex items-center gap-2">
                      <Button
                        variant="secondary"
                        disabled={busy}
                        onClick={() => change.mutate({ action: "clear", playerId: player.player_id })}
                      >
                        Clear
                      </Button>
                      {player.hidden ? (
                        <Button
                          variant="secondary"
                          className="h-[38px]"
                          disabled={busy}
                          onClick={() => change.mutate({ action: "show", playerId: player.player_id })}
                        >
                          Show on boards
                        </Button>
                      ) : (
                        <Button
                          variant="danger"
                          className="h-[38px]"
                          disabled={busy}
                          onClick={() => {
                            change.reset();
                            setHiding(player);
                          }}
                        >
                          Hide from boards
                        </Button>
                      )}
                    </div>
                  </Td>
                )}
              </tr>
            );
          })}
          {flags.length === 0 && (
            <tr>
              <Td colSpan={canSupport ? 4 : 3}>No player is flagged. The checks run after every round.</Td>
            </tr>
          )}
        </tbody>
      </Table>

      {hiding && (
        <HideDialog
          player={hiding}
          busy={change.isPending}
          failure={change.error}
          onConfirm={(reason) =>
            change.mutate({ action: "hide", playerId: hiding.player_id, reason }, { onSuccess: () => setHiding(null) })
          }
          onClose={() => setHiding(null)}
        />
      )}
    </>
  );
}
