"use client";

import * as RadixDialog from "@radix-ui/react-dialog";
import clsx from "clsx";
import type { ReactNode } from "react";

import { mayDiscard } from "@/lib/leaveGuard";

import { Button } from "./Button";
import { Icon } from "./Icon";

type Props = {
  open: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  /** More room, for a form with long lines of text. */
  wide?: boolean;
  /** True while the form in it holds something typed. A click beside the window then asks before it is lost. */
  changed?: boolean;
  children: ReactNode;
};

/** A window over the page for one task, such as inviting a member. */
export function Dialog({ open, onClose, title, description, wide = false, changed = false, children }: Props) {
  return (
    <RadixDialog.Root open={open} onOpenChange={(next) => !next && mayDiscard(changed) && onClose()}>
      <RadixDialog.Portal>
        <RadixDialog.Overlay className="fixed inset-0 z-40 bg-ink/40" />
        <RadixDialog.Content
          aria-describedby={description ? undefined : ""}
          className={clsx(
            "fixed top-1/2 left-1/2 z-50 max-h-[calc(100vh-48px)] max-w-[calc(100vw-32px)] -translate-x-1/2 -translate-y-1/2 overflow-y-auto rounded-card border border-line bg-surface p-6 shadow-xl",
            wide ? "w-[640px]" : "w-[480px]",
          )}
        >
          <div className="flex items-start justify-between gap-4">
            <RadixDialog.Title className="font-display text-xl leading-7 font-bold text-ink">{title}</RadixDialog.Title>
            <RadixDialog.Close
              aria-label="Close"
              className="-mt-1 -mr-2 inline-flex size-8 items-center justify-center rounded-control text-ink-2 hover:bg-surface-muted"
            >
              <Icon name="close" />
            </RadixDialog.Close>
          </div>
          {description && (
            <RadixDialog.Description className="mt-1 text-sm text-ink-2">{description}</RadixDialog.Description>
          )}
          <div className="mt-5">{children}</div>
        </RadixDialog.Content>
      </RadixDialog.Portal>
    </RadixDialog.Root>
  );
}

type ConfirmProps = {
  title: string;
  /** What happens, in one or two sentences. */
  children: ReactNode;
  confirm: string;
  busy?: boolean;
  onClose: () => void;
  onConfirm: () => void;
};

/** Asks once more before something that players notice or that loses work. */
export function ConfirmDialog({ title, children, confirm, busy = false, onClose, onConfirm }: ConfirmProps) {
  return (
    <Dialog open onClose={onClose} title={title}>
      <p className="text-sm leading-5 text-ink-2">{children}</p>
      <DialogActions>
        <Button variant="secondary" disabled={busy} onClick={onClose}>
          Cancel
        </Button>
        <Button variant="danger" busy={busy} onClick={onConfirm}>
          {confirm}
        </Button>
      </DialogActions>
    </Dialog>
  );
}

/** The row of buttons at the bottom of a dialog. */
export function DialogActions({ children }: { children: ReactNode }) {
  return <div className="mt-6 flex flex-wrap justify-end gap-3">{children}</div>;
}
