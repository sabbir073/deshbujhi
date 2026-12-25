"use client";

import { useState } from "react";

import { RemoveDialog, SendDialog } from "@/components/announcements/AnnouncementDialogs";
import { AnnouncementsTable } from "@/components/announcements/AnnouncementsTable";
import { PhonePreview } from "@/components/announcements/PhonePreview";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { SelectField, TextAreaField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { Switch } from "@/components/ui/Switch";
import { useAnnouncements, useDeleteAnnouncement, useSaveAnnouncement } from "@/lib/api/announcements";
import type { Announcement } from "@/lib/api/announcements";
import { useCan } from "@/lib/api/hooks";
import { audiences, buttonChoice, buttonLabel, buttons, emptyDraft, isComplete, toDraft, toInput, waitsForItsTime } from "@/lib/announcements";
import type { AnnouncementButton, Audience, Draft } from "@/lib/announcements";
import { mayLeave, useLeaveGuard } from "@/lib/leaveGuard";
import { errorMessage } from "@/lib/messages";

/** One switch of the composer with what it turns on next to it. */
function Choice({ label, checked, disabled, onChange }: { label: string; checked: boolean; disabled: boolean; onChange: (on: boolean) => void }) {
  return (
    <div className="flex items-center gap-2.5 text-sm leading-5 text-ink">
      <Switch label={label} checked={checked} disabled={disabled} onChange={onChange} />
      {label}
    </div>
  );
}

export default function AnnouncementsPage() {
  const list = useAnnouncements();
  const save = useSaveAnnouncement();
  const remove = useDeleteAnnouncement();
  const canWrite = useCan("messaging");

  const [draft, setDraft] = useState<Draft>(emptyDraft);
  // The saved message the composer holds. A new message has none yet.
  const [editing, setEditing] = useState<string>();
  const [confirming, setConfirming] = useState(false);
  const [removing, setRemoving] = useState<Announcement>();
  // What the last save did, said under the form until the next change.
  const [saved, setSaved] = useState<string>();

  const complete = isComplete(draft);
  const waits = waitsForItsTime(draft);
  // The form as it was opened or last saved, to know what would be lost.
  const [before, setBefore] = useState<Draft>(emptyDraft);
  const changed = JSON.stringify(draft) !== JSON.stringify(before);
  useLeaveGuard(canWrite && changed);
  const onSchedule = list.data?.items.some((item) => item.id === editing && item.status === "scheduled") ?? false;

  function change(part: Partial<Draft>) {
    setDraft((current) => ({ ...current, ...part }));
    setSaved(undefined);
  }

  function startNew() {
    setDraft(emptyDraft);
    setBefore(emptyDraft);
    setSaved(undefined);
    setEditing(undefined);
    save.reset();
  }

  function edit(message: Announcement) {
    if (!mayLeave()) return;
    setDraft(toDraft(message));
    setBefore(toDraft(message));
    setEditing(message.id);
    setSaved(undefined);
    save.reset();
    // The page scrolls inside its frame, not in the window.
    document.querySelector("main")?.scrollTo({ top: 0, behavior: "smooth" });
  }

  function saveDraft() {
    save.mutate(
      { id: editing, input: toInput(draft, true) },
      {
        onSuccess: (message) => {
          setEditing(message.id);
          setBefore(draft);
          setSaved("Saved as a draft. No player sees it yet.");
        },
      },
    );
  }

  function send() {
    save.mutate(
      { id: editing, input: toInput(draft, false) },
      {
        onSuccess: (message) => {
          setConfirming(false);
          startNew();
          setSaved(message.status === "scheduled" ? "Scheduled. It is in the list below until its time." : "Sent. It is in the inbox of its players now.");
        },
      },
    );
  }

  function confirmRemove(message: Announcement) {
    remove.mutate(message.id, {
      onSuccess: () => {
        setRemoving(undefined);
        if (message.id === editing) startNew();
      },
    });
  }

  return (
    <>
      <PageHeader title={editing ? "Edit announcement" : "New announcement"} subtitle="Inbox message, optional pop-up, optional push">
        {canWrite && (
          <>
            {editing && (
              <Button variant="ghost" onClick={() => mayLeave() && startNew()}>
                New announcement
              </Button>
            )}
            <Button variant="secondary" busy={save.isPending && !confirming} disabled={!complete} onClick={saveDraft}>
              {onSchedule ? "Back to draft" : "Save draft"}
            </Button>
            <Button
              icon="schedule"
              className="h-[38px]"
              disabled={!complete}
              onClick={() => {
                save.reset();
                setConfirming(true);
              }}
            >
              {waits ? "Schedule" : "Send now"}
            </Button>
          </>
        )}
      </PageHeader>

      <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_255px] items-start gap-6">
        <Card className="flex flex-col gap-3.5 p-[21px]">
          <TextField
            label="Title (Bangla)"
            lang="bn"
            maxLength={80}
            disabled={!canWrite}
            value={draft.title}
            onChange={(event) => change({ title: event.target.value })}
          />
          <TextAreaField
            label="Message"
            lang="bn"
            rows={2}
            maxLength={2000}
            disabled={!canWrite}
            value={draft.body}
            onChange={(event) => change({ body: event.target.value })}
          />
          <SelectField
            label="Button"
            disabled={!canWrite}
            value={draft.button}
            onChange={(event) => change({ button: event.target.value as AnnouncementButton })}
          >
            {buttons.map((button) => (
              <option key={button.value} value={button.value}>
                {buttonChoice(button)}
              </option>
            ))}
          </SelectField>
          <div className="grid grid-cols-2 gap-3">
            <SelectField
              label="Audience"
              disabled={!canWrite}
              value={draft.audience}
              onChange={(event) => change({ audience: event.target.value as Audience })}
            >
              {audiences.map((audience) => (
                <option key={audience.value} value={audience.value}>
                  {audience.label}
                </option>
              ))}
            </SelectField>
            <TextField
              label="Send at"
              type="datetime-local"
              disabled={!canWrite}
              value={draft.sendAt}
              onChange={(event) => change({ sendAt: event.target.value })}
              hint="Dhaka time. Leave it empty to send right away."
            />
          </div>
          <Choice label="Show as a pop-up on next open" checked={draft.popup} disabled={!canWrite} onChange={(popup) => change({ popup })} />
          <Choice label="Also send a push notification" checked={draft.push} disabled={!canWrite} onChange={(push) => change({ push })} />
          <Choice label="Pin to the top of the inbox" checked={draft.pinned} disabled={!canWrite} onChange={(pinned) => change({ pinned })} />
          <p className="text-xs leading-[17px] text-ink-3">Push follows the player&apos;s own settings and the two-a-day limit.</p>
          {onSchedule && canWrite && (
            <Notice tone="gold">This announcement is scheduled. Going back to a draft takes it off the schedule, so nobody gets it until it is scheduled again.</Notice>
          )}
          {saved && <Notice tone="success">{saved}</Notice>}
          {save.isError && !confirming && <Notice tone="danger">{errorMessage(save.error)}</Notice>}
        </Card>

        <PhonePreview
          title={draft.title.trim()}
          body={draft.body.trim()}
          button={buttonLabel(draft.button)}
          canWait={draft.button !== "none"}
          popup={draft.popup}
        />
      </div>

      <h2 className="font-display text-lg leading-6 font-bold text-ink">Announcements so far</h2>
      {list.isPending && <PageLoading />}
      {list.isError && <PageError error={list.error} onRetry={() => list.refetch()} />}
      {list.data && (
        <AnnouncementsTable
          items={list.data.items}
          openId={editing}
          canWrite={canWrite}
          onEdit={edit}
          onDelete={(message) => {
            remove.reset();
            setRemoving(message);
          }}
        />
      )}

      {confirming && (
        <SendDialog draft={draft} busy={save.isPending} failure={save.error} onClose={() => setConfirming(false)} onConfirm={send} />
      )}
      {removing && (
        <RemoveDialog
          message={removing}
          busy={remove.isPending}
          failure={remove.error}
          onClose={() => setRemoving(undefined)}
          onConfirm={() => confirmRemove(removing)}
        />
      )}
    </>
  );
}
