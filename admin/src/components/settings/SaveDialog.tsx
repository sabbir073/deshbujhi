"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { ReasonField, reasonIsGiven } from "@/components/ui/ReasonField";
import { errorMessage } from "@/lib/messages";

type Props = {
  onClose: () => void;
  onSave: (reason: string) => void;
  saving: boolean;
  error: unknown;
  /** What the change does to players, such as stopping everyone for maintenance. */
  warnings: string[];
};

/** Asks why the settings change before they are saved. */
export function SaveDialog({ onClose, onSave, saving, error, warnings }: Props) {
  const [reason, setReason] = useState("");

  function submit(event: FormEvent) {
    event.preventDefault();
    onSave(reason.trim());
  }

  return (
    <Dialog open onClose={onClose} title="Save app settings" description="The change reaches players within a few minutes.">
      <form onSubmit={submit} className="flex flex-col gap-4">
        {warnings.map((warning) => (
          <Notice key={warning} tone="danger">
            {warning}
          </Notice>
        ))}
        <ReasonField value={reason} onChange={setReason} />
        {error != null && <Notice tone="danger">{errorMessage(error)}</Notice>}
        <DialogActions>
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" icon="check" disabled={!reasonIsGiven(reason)} busy={saving}>
            Save changes
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
