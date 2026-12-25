"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { ReasonField, reasonIsGiven } from "@/components/ui/ReasonField";
import type { Player, SupportAction } from "@/lib/api/players";
import { errorMessage } from "@/lib/messages";

/** What the dialog says for each action: its title, what will happen, and the word on the button. */
const texts: Record<SupportAction, { title: string; explains: string; confirm: string; danger?: boolean }> = {
  suspend: {
    title: "Suspend this player",
    explains: "The player is signed out and cannot sign in again until the suspension is lifted. Their progress is kept.",
    confirm: "Suspend",
    danger: true,
  },
  unsuspend: {
    title: "Lift the suspension",
    explains: "The player can sign in and play again.",
    confirm: "Lift suspension",
  },
  photo: {
    title: "Remove the photo",
    explains: "The photo is deleted and the player shows a drawn picture. They cannot upload a new photo for 30 days.",
    confirm: "Remove photo",
    danger: true,
  },
  shield: {
    title: "Give a streak shield",
    explains: "A shield saves the streak on a day the player misses. A player holds five at most.",
    confirm: "Give a shield",
  },
  reset: {
    title: "Reset this player's progress",
    explains:
      "Levels, stars, XP, mistakes, badges, office cards and the running streak start again from level 1. Coins, shop items, friends and the class stay. This cannot be undone.",
    confirm: "Reset progress",
    danger: true,
  },
  export: {
    title: "Export this player's data",
    explains: "You get a JSON file with everything the game holds about this player, to send to them when they ask for it.",
    confirm: "Export data",
  },
  delete: {
    title: "Delete this account",
    explains:
      "A guest is removed at once. An account with Google sign-in is closed now and removed for good after a week, the same as when the player deletes it in the app.",
    confirm: "Delete account",
    danger: true,
  },
};

type Props = {
  player: Player;
  action: SupportAction;
  busy: boolean;
  /** Why the last try was refused, if it was. */
  failure: unknown;
  onConfirm: (reason: string) => void;
  onClose: () => void;
};

/** Asks for the reason of a support action before it runs. The reason goes to the audit log. */
export function SupportDialog({ player, action, busy, failure, onConfirm, onClose }: Props) {
  const [reason, setReason] = useState("");
  const text = texts[action];

  function confirm(event: FormEvent) {
    event.preventDefault();
    if (reasonIsGiven(reason)) onConfirm(reason.trim());
  }

  return (
    <Dialog open onClose={onClose} title={text.title} description={`${player.name} · @${player.username}`}>
      <form onSubmit={confirm} className="flex flex-col gap-4">
        <p className="text-sm leading-5 text-ink-2">{text.explains}</p>
        <ReasonField value={reason} onChange={setReason} />
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" variant={text.danger ? "danger" : "primary"} busy={busy} disabled={!reasonIsGiven(reason)}>
            {text.confirm}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
