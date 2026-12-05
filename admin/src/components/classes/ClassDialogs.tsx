"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { ReasonField, reasonIsGiven } from "@/components/ui/ReasonField";
import type { ClassDetail } from "@/lib/api/classes";
import { errorMessage } from "@/lib/messages";

type Props = {
  group: ClassDetail;
  busy: boolean;
  /** Why the last try was refused, if it was. */
  failure: unknown;
  onClose: () => void;
};

/** Writes a message for the inbox of the teacher of a class. Players read Bangla, so the message is in Bangla. */
export function MessageTeacherDialog({ group, busy, failure, onClose, onSend }: Props & { onSend: (title: string, body: string) => void }) {
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const ready = title.trim() !== "" && body.trim() !== "";

  function send(event: FormEvent) {
    event.preventDefault();
    if (ready) onSend(title.trim(), body.trim());
  }

  return (
    <Dialog open onClose={onClose} title="Message teacher" description={`${group.teacher_name} · @${group.teacher_username}`}>
      <form onSubmit={send} className="flex flex-col gap-4">
        <TextField label="Title (Bangla)" lang="bn" maxLength={80} value={title} onChange={(event) => setTitle(event.target.value)} />
        <TextAreaField
          label="Message"
          lang="bn"
          rows={4}
          maxLength={1000}
          value={body}
          onChange={(event) => setBody(event.target.value)}
          hint="The teacher finds it in the inbox of the app. It is not sent as a push."
        />
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" busy={busy} disabled={!ready}>
            Send message
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}

/** Asks for the reason before a class is closed. The reason goes to the audit log. */
export function CloseClassDialog({ group, busy, failure, onClose, onConfirm }: Props & { onConfirm: (reason: string) => void }) {
  const [reason, setReason] = useState("");

  function confirm(event: FormEvent) {
    event.preventDefault();
    if (reasonIsGiven(reason)) onConfirm(reason.trim());
  }

  return (
    <Dialog open onClose={onClose} title="Close this class" description={`${group.name} · ${group.code}`}>
      <form onSubmit={confirm} className="flex flex-col gap-4">
        <p className="text-sm leading-5 text-ink-2">
          The class and its work are removed, and its students can join another class. Nobody loses progress. The teacher
          gets a notice in the app. This cannot be undone.
        </p>
        <ReasonField value={reason} onChange={setReason} />
        {failure != null && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" variant="danger" busy={busy} disabled={!reasonIsGiven(reason)}>
            Close class
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
