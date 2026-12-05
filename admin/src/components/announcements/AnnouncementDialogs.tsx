"use client";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import type { Announcement } from "@/lib/api/announcements";
import { audienceName, fromDhakaField, sendTime, waitsForItsTime } from "@/lib/announcements";
import type { Draft } from "@/lib/announcements";
import { errorMessage } from "@/lib/messages";

type Props = {
  busy: boolean;
  /** Why the last try was refused, if it was. */
  failure: unknown;
  onClose: () => void;
  onConfirm: () => void;
};

/** The last look before a message goes to players: who gets it and when. */
export function SendDialog({ draft, busy, failure, onClose, onConfirm }: Props & { draft: Draft }) {
  const waits = waitsForItsTime(draft);
  const at = fromDhakaField(draft.sendAt);
  return (
    <Dialog open onClose={onClose} title={waits ? "Schedule this announcement" : "Send this announcement now"}>
      <div className="flex flex-col gap-4">
        <p className="text-sm leading-5 text-ink-2">
          <span lang="bn" className="font-semibold text-ink">
            {draft.title.trim()}
          </span>{" "}
          goes to <span className="font-semibold text-ink">{audienceName(draft.audience).toLowerCase()}</span>
          {waits && at ? (
            <>
              {" "}
              on <span lang="bn" className="font-semibold text-ink">{sendTime(at)}</span>. Until then it can be changed or cancelled.
            </>
          ) : (
            <> right away. Once players have it, it can only be taken back, not changed.</>
          )}
        </p>
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Cancel
          </Button>
          <Button busy={busy} icon={waits ? "schedule" : undefined} onClick={onConfirm}>
            {waits ? "Schedule" : "Send now"}
          </Button>
        </DialogActions>
      </div>
    </Dialog>
  );
}

const removal = {
  draft: { title: "Delete this draft", text: "The draft is removed. Nothing was sent to players.", button: "Delete draft" },
  scheduled: { title: "Cancel this announcement", text: "The message is removed before its time, so no player gets it.", button: "Cancel announcement" },
  sent: {
    title: "Take this announcement back",
    text: "The message leaves every inbox. Players who already read it, or got it as a push, have seen it.",
    button: "Take back",
  },
};

/** Asks before a message is removed, in the words that fit what removing it means. */
export function RemoveDialog({ message, busy, failure, onClose, onConfirm }: Props & { message: Announcement }) {
  const words = removal[message.status];
  return (
    <Dialog open onClose={onClose} title={words.title} description={message.title_bn}>
      <div className="flex flex-col gap-4">
        <p className="text-sm leading-5 text-ink-2">{words.text}</p>
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Keep it
          </Button>
          <Button variant="danger" busy={busy} onClick={onConfirm}>
            {words.button}
          </Button>
        </DialogActions>
      </div>
    </Dialog>
  );
}
