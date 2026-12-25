"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardTitle } from "@/components/ui/Card";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { TextField } from "@/components/ui/Field";
import { Icon } from "@/components/ui/Icon";
import { Notice } from "@/components/ui/Notice";
import type { Schemas } from "@/lib/api/client";
import { useRemoveLevelComment, useSaveLevelComment } from "@/lib/api/content";
import type { Level } from "@/lib/api/content";
import { errorMessage } from "@/lib/messages";

type Comment = Schemas["LevelComment"];

/** The pool of comments a player can win by passing the level. */
export function CommentsCard({ level, readOnly }: { level: Level; readOnly: boolean }) {
  // The comment in the dialog: one to edit, "new" for a blank one, or none.
  const [editing, setEditing] = useState<Comment | "new" | null>(null);
  const missing = level.min_comments - level.comments.length;

  return (
    <Card className="flex flex-col gap-3 self-start">
      <div className="flex items-center justify-between">
        <CardTitle>Level-up comments</CardTitle>
        {!readOnly && (
          <Button variant="ghost" icon="add" className="-mr-2" onClick={() => setEditing("new")}>
            Add
          </Button>
        )}
      </div>
      <p className="text-xs leading-[17px] text-ink-3">
        One is picked at random when a player passes this level and stays on their profile.
      </p>

      <ul className="flex flex-col gap-2.5">
        {level.comments.map((comment) => (
          <li key={comment.id} className="flex items-center gap-2.5 rounded-control bg-canvas px-3 py-2.5">
            <div lang="bn" className="min-w-0 flex-1">
              <p className="text-[13px] leading-[18px] font-semibold text-ink">{comment.text_bn}</p>
              <p className="text-xs leading-[17px] text-ink-3">{comment.title_bn}</p>
            </div>
            {!readOnly && (
              <button
                type="button"
                aria-label={`Edit comment: ${comment.title_bn}`}
                onClick={() => setEditing(comment)}
                className="inline-flex size-7 shrink-0 items-center justify-center rounded-lg text-ink-2 hover:bg-surface-muted"
              >
                <Icon name="edit" />
              </button>
            )}
          </li>
        ))}
      </ul>

      {missing > 0 && (
        <Badge tone="gold" className="self-start">
          Needs at least {level.min_comments} comments to publish
        </Badge>
      )}

      {editing && (
        <CommentDialog
          levelId={level.id}
          comment={editing === "new" ? null : editing}
          onClose={() => setEditing(null)}
        />
      )}
    </Card>
  );
}

function CommentDialog({ levelId, comment, onClose }: { levelId: number; comment: Comment | null; onClose: () => void }) {
  const [title, setTitle] = useState(comment?.title_bn ?? "");
  const [text, setText] = useState(comment?.text_bn ?? "");
  const save = useSaveLevelComment(levelId);
  const remove = useRemoveLevelComment(levelId);
  const [confirming, setConfirming] = useState(false);
  const failure = save.error ?? remove.error;
  const done = { onSuccess: onClose };

  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate({ commentId: comment?.id ?? null, body: { title_bn: title.trim(), text_bn: text.trim() } }, done);
  }

  return (
    <Dialog open changed={title !== (comment?.title_bn ?? "") || text !== (comment?.text_bn ?? "")} onClose={onClose} title={comment ? "Edit comment" : "Add comment"}>
      <form onSubmit={submit} className="flex flex-col gap-4">
        <TextField
          label="Comment"
          lang="bn"
          required
          autoFocus
          maxLength={200}
          value={text}
          onChange={(event) => setText(event.target.value)}
          hint="What the app says when the player passes the level."
        />
        <TextField
          label="Name it gives the player"
          lang="bn"
          required
          maxLength={60}
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          hint="Shown on the profile, such as “ভূমি বিশেষজ্ঞ”."
        />
        {failure && <Notice tone="danger">{errorMessage(failure)}</Notice>}
        <DialogActions>
          {comment && (
            <Button
              variant={confirming ? "danger" : "secondary"}
              icon="delete"
              className={confirming ? "mr-auto" : "mr-auto text-danger-strong"}
              busy={remove.isPending}
              onClick={() => (confirming ? remove.mutate(comment.id, done) : setConfirming(true))}
            >
              {confirming ? "Yes, remove it" : "Remove"}
            </Button>
          )}
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" icon="check" busy={save.isPending} disabled={!title.trim() || !text.trim()}>
            Save
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
