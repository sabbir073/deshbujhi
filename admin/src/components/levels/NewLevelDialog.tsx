"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { useCreateLevel } from "@/lib/api/content";
import type { LevelInput } from "@/lib/api/content";
import { errorMessage } from "@/lib/messages";

import { LevelChoiceFields, LevelTextFields } from "./LevelFields";

const emptyLevel: LevelInput = { title_bn: "", title_en: "", subtitle_bn: "", subtitle_en: "", difficulty: 1, topic: "mixed" };

/** Adds a level after the last one, as a draft, and opens its editor. */
export function NewLevelDialog({ nextNumber, onClose }: { nextNumber: number; onClose: () => void }) {
  const router = useRouter();
  const [input, setInput] = useState(emptyLevel);
  const create = useCreateLevel();

  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate(input, { onSuccess: (level) => router.push(`/levels/${level.id}`) });
  }

  return (
    <Dialog
      open
      onClose={onClose}
      title={`New level ${nextNumber}`}
      description="It starts as a draft. Players see it only after it is published."
    >
      <form onSubmit={submit} className="flex flex-col gap-4">
        <LevelTextFields value={input} onChange={setInput} />
        <LevelChoiceFields value={input} onChange={setInput} />
        {create.isError && <Notice tone="danger">{errorMessage(create.error)}</Notice>}
        <DialogActions>
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" icon="add" busy={create.isPending}>
            Add level
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
