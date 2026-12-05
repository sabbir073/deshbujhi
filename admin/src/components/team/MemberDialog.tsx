"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { ReasonField, reasonIsGiven } from "@/components/ui/ReasonField";
import type { Member } from "@/lib/api/client";
import { useRemoveMember, useResetTwoStep, useUpdateMember } from "@/lib/api/hooks";
import { errorMessage } from "@/lib/messages";

import { MemberFields } from "./MemberFields";
import type { MemberDraft } from "./MemberFields";

type Props = {
  member: Member;
  /** True when the member shown is the one who is signed in. */
  isSelf: boolean;
  onClose: () => void;
};

/** Changes one member: name, task and role, a new two-step set-up, or removal from the team. */
export function MemberDialog({ member, isSelf, onClose }: Props) {
  const [draft, setDraft] = useState<MemberDraft>({ name: member.name, note: member.note, role: member.role });
  const [reason, setReason] = useState("");
  const [confirmingRemoval, setConfirmingRemoval] = useState(false);

  const update = useUpdateMember();
  const resetTwoStep = useResetTwoStep();
  const remove = useRemoveMember();
  const busy = update.isPending || resetTwoStep.isPending || remove.isPending;
  const failure = update.error ?? resetTwoStep.error ?? remove.error;
  const ready = reasonIsGiven(reason) && !busy;

  const target = { memberId: member.id, reason: reason.trim() };
  const done = { onSuccess: onClose };

  function save(event: FormEvent) {
    event.preventDefault();
    update.mutate({ ...target, name: draft.name.trim(), note: draft.note.trim(), role: draft.role }, done);
  }

  return (
    <Dialog open onClose={onClose} title={member.name} description={member.email}>
      <form onSubmit={save} className="flex flex-col gap-4">
        <MemberFields value={draft} onChange={setDraft} />
        <ReasonField value={reason} onChange={setReason} />
        {failure && <Notice tone="danger">{errorMessage(failure)}</Notice>}

        <div className="flex flex-col gap-2 rounded-control border border-line p-3">
          <p className="text-[13px] font-semibold text-ink">Other actions</p>
          <p className="text-xs text-ink-3">
            Both need the reason above. A reset makes the member set up a new authenticator at the next sign-in.
          </p>
          <div className="flex flex-wrap gap-2">
            <Button
              variant="secondary"
              disabled={!ready || !member.two_step}
              onClick={() => resetTwoStep.mutate(target, done)}
            >
              Reset two-step
            </Button>
            {confirmingRemoval ? (
              <Button variant="danger" icon="delete" disabled={!ready} onClick={() => remove.mutate(target, done)}>
                Yes, remove {member.name}
              </Button>
            ) : (
              <Button
                variant="secondary"
                icon="delete"
                className="text-danger-strong"
                disabled={!ready || isSelf}
                title={isSelf ? "You cannot remove yourself" : undefined}
                onClick={() => setConfirmingRemoval(true)}
              >
                Remove from team
              </Button>
            )}
          </div>
        </div>

        <DialogActions>
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" icon="check" disabled={!ready} busy={update.isPending}>
            Save changes
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
