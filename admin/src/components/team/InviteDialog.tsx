"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { useInviteMember } from "@/lib/api/hooks";
import { errorMessage } from "@/lib/messages";

import { MemberFields } from "./MemberFields";
import type { MemberDraft } from "./MemberFields";

const emptyDraft: MemberDraft = { name: "", note: "", role: "editor" };

/** Adds a person to the team. They sign in with the Google account of the e-mail given here. */
export function InviteDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const [email, setEmail] = useState("");
  const [draft, setDraft] = useState(emptyDraft);
  const invite = useInviteMember();

  function close() {
    setEmail("");
    setDraft(emptyDraft);
    invite.reset();
    onClose();
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    const invitation = { ...draft, email: email.trim().toLowerCase(), name: draft.name.trim(), note: draft.note.trim() };
    invite.mutate(invitation, { onSuccess: close });
  }

  return (
    <Dialog
      open={open}
      onClose={close}
      title="Invite member"
      description="The person signs in with the Google account of this e-mail, then sets up two-step verification."
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <TextField
          label="Google e-mail"
          type="email"
          required
          autoFocus
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
        <MemberFields value={draft} onChange={setDraft} />
        {invite.isError && <Notice tone="danger">{errorMessage(invite.error)}</Notice>}
        <DialogActions>
          <Button variant="secondary" onClick={close}>
            Cancel
          </Button>
          <Button type="submit" icon="person_add" busy={invite.isPending}>
            Invite
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
