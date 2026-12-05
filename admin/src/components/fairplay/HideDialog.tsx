"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { ReasonField, reasonIsGiven } from "@/components/ui/ReasonField";
import type { FlaggedPlayer } from "@/lib/api/fairPlay";
import { errorMessage } from "@/lib/messages";

type Props = {
  player: FlaggedPlayer;
  busy: boolean;
  /** Why the last try was refused, if it was. */
  failure: unknown;
  onConfirm: (reason: string) => void;
  onClose: () => void;
};

/** Asks for the reason before a flagged player is left off the boards. The reason goes to the audit log. */
export function HideDialog({ player, busy, failure, onConfirm, onClose }: Props) {
  const [reason, setReason] = useState("");

  function confirm(event: FormEvent) {
    event.preventDefault();
    if (reasonIsGiven(reason)) onConfirm(reason.trim());
  }

  return (
    <Dialog open onClose={onClose} title="Hide from boards" description={`${player.name} · ${player.signal}`}>
      <form onSubmit={confirm} className="flex flex-col gap-4">
        <p className="text-sm leading-5 text-ink-2">
          The player is left off every board until the week ends. Their progress is kept, and they still see themselves, so
          nothing tells them. You can show them again at any time.
        </p>
        <ReasonField value={reason} onChange={setReason} />
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" variant="danger" busy={busy} disabled={!reasonIsGiven(reason)}>
            Hide from boards
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
