"use client";

import { useState } from "react";

import { LockScreenPreview } from "@/components/push/LockScreenPreview";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { SelectField, TextField } from "@/components/ui/Field";
import { Notice } from "@/components/ui/Notice";
import { Switch } from "@/components/ui/Switch";
import { Table, Td, Th } from "@/components/ui/Table";
import { fromDhakaField, sendTime, waitsForItsTime } from "@/lib/announcements";
import { useCan } from "@/lib/api/hooks";
import { useCancelPush, usePushPage, usePushReach, useSchedulePush, useSendTestPush, useSetAutomaticPushes } from "@/lib/api/push";
import type { Push, PushAudience } from "@/lib/api/push";
import { mayLeave, useLeaveGuard } from "@/lib/leaveGuard";
import { errorMessage } from "@/lib/messages";
import {
  automaticPushes,
  emptyPush,
  lockClock,
  pushAudienceName,
  pushAudiences,
  pushScreenName,
  pushScreens,
  pushStatus,
  reachLine,
  toPushInput,
} from "@/lib/push";
import type { PushForm } from "@/lib/push";

const titleFieldId = "push-title";

export default function PushPage() {
  const page = usePushPage();
  const setAutomatic = useSetAutomaticPushes();
  const schedule = useSchedulePush();
  const test = useSendTestPush();
  const cancel = useCancelPush();
  const canWrite = useCan("messaging");

  const [form, setForm] = useState<PushForm>(emptyPush);
  const reach = usePushReach(form.audience);
  const [confirming, setConfirming] = useState(false);
  const [cancelling, setCancelling] = useState<Push>();
  // What the last action did, said under the form until the next change.
  const [done, setDone] = useState<string>();
  // The moment the page was opened: the clock of the preview for a push that goes out right away.
  const [opened] = useState(() => new Date().toISOString());

  const complete = form.title.trim() !== "";
  const waits = waitsForItsTime({ sendAt: form.sendAt });
  const at = fromDhakaField(form.sendAt);
  useLeaveGuard(canWrite && JSON.stringify(form) !== JSON.stringify(emptyPush));

  function change(part: Partial<PushForm>) {
    setForm((current) => ({ ...current, ...part }));
    setDone(undefined);
    schedule.reset();
    test.reset();
  }

  function startNew() {
    if (!mayLeave()) return;
    change(emptyPush);
    document.getElementById(titleFieldId)?.focus();
  }

  function send() {
    schedule.mutate(toPushInput(form), {
      onSuccess: () => {
        setConfirming(false);
        setForm(emptyPush);
        setDone(waits ? "Scheduled. It is in the list below until its time." : "Saved. It goes out with the next run of the push service.");
      },
    });
  }

  const data = page.data;
  return (
    <>
      <PageHeader title="Push notifications" subtitle="Automatic reminders and one-off messages">
        {canWrite && (
          <Button icon="add" onClick={startNew}>
            New push
          </Button>
        )}
      </PageHeader>

      {page.isPending && <PageLoading />}
      {page.isError && <PageError error={page.error} onRetry={() => page.refetch()} />}
      {data && (
        <>
          {!data.ready && (
            <Notice tone="gold">
              The server has no push service yet, so nothing reaches a phone. Switches and pushes are saved and start working once Firebase is
              connected.
            </Notice>
          )}
          <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_255px] items-start gap-6">
            <div className="flex min-w-0 flex-col gap-4">
              <Card className="flex flex-col gap-3.5 p-[21px]">
                <div className="flex items-center justify-between gap-2">
                  <h2 className="text-base leading-[22px] font-semibold text-ink">Automatic pushes</h2>
                  <Badge tone="gold">Max {data.daily_limit} a day per player</Badge>
                </div>
                <p className="text-xs leading-[17px] text-ink-3">
                  Friends, duels and classes do not count against this limit. Switched off, they still show in the list inside the app.
                </p>
                {automaticPushes.map((push) => (
                  <div key={push.key} className="flex items-center justify-between gap-3">
                    <div className="min-w-0">
                      <p className="text-sm leading-5 font-semibold text-ink">{push.title}</p>
                      <p className="text-xs leading-[17px] text-ink-3">{push.when}</p>
                    </div>
                    <Switch
                      label={push.title}
                      checked={data.automatic[push.key]}
                      disabled={!canWrite || setAutomatic.isPending}
                      onChange={(on) => setAutomatic.mutate({ ...data.automatic, [push.key]: on })}
                    />
                  </div>
                ))}
                {setAutomatic.isError && <Notice tone="danger">{errorMessage(setAutomatic.error)}</Notice>}
              </Card>

              <Card className="flex flex-col gap-3.5 p-[21px]">
                <h2 className="text-base leading-[22px] font-semibold text-ink">One-off push</h2>
                <div className="grid grid-cols-[minmax(0,1fr)_300px] gap-3">
                  <TextField
                    id={titleFieldId}
                    label="Title"
                    lang="bn"
                    maxLength={65}
                    disabled={!canWrite}
                    value={form.title}
                    onChange={(event) => change({ title: event.target.value })}
                  />
                  <SelectField
                    label="Audience"
                    disabled={!canWrite}
                    value={form.audience}
                    onChange={(event) => change({ audience: event.target.value as PushAudience })}
                  >
                    {pushAudiences.map((audience) => (
                      <option key={audience.value} value={audience.value}>
                        {audience.label}
                      </option>
                    ))}
                  </SelectField>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <SelectField
                    label="Opens"
                    disabled={!canWrite}
                    value={form.opens}
                    onChange={(event) => change({ opens: event.target.value as PushForm["opens"] })}
                  >
                    {pushScreens.map((screen) => (
                      <option key={screen.value} value={screen.value}>
                        {screen.label}
                      </option>
                    ))}
                  </SelectField>
                  <TextField
                    label="Send at"
                    type="datetime-local"
                    disabled={!canWrite}
                    value={form.sendAt}
                    onChange={(event) => change({ sendAt: event.target.value })}
                    hint="Dhaka time. Leave it empty to send right away."
                  />
                </div>
                <div className="flex flex-wrap items-center gap-2.5">
                  <p className="mr-auto text-[13px] leading-[18px] font-medium text-ink-2">{reach.data ? reachLine(reach.data.players) : " "}</p>
                  {canWrite && (
                    <>
                      <Button
                        variant="secondary"
                        busy={test.isPending}
                        disabled={!complete}
                        onClick={() => test.mutate(toPushInput(form), { onSuccess: () => setDone("The test is on its way to your phone.") })}
                      >
                        Send test to me
                      </Button>
                      <Button
                        icon="schedule"
                        className="h-[38px]"
                        disabled={!complete}
                        onClick={() => {
                          schedule.reset();
                          setConfirming(true);
                        }}
                      >
                        {waits ? "Schedule" : "Send now"}
                      </Button>
                    </>
                  )}
                </div>
                {done && <Notice tone="success">{done}</Notice>}
                {test.isError && <Notice tone="danger">{errorMessage(test.error)}</Notice>}
              </Card>
            </div>

            <LockScreenPreview title={form.title.trim()} clock={lockClock(waits && at ? at : opened)} />
          </div>

          {data.items.length > 0 && (
            <>
              <h2 className="font-display text-lg leading-6 font-bold text-ink">One-off pushes so far</h2>
              <Table wide>
                <thead>
                  <tr>
                    <Th>Title</Th>
                    <Th className="w-[230px]">Audience</Th>
                    <Th className="w-[150px]">Opens</Th>
                    <Th className="w-[190px]">Send at</Th>
                    <Th className="w-[130px]">Status</Th>
                    <Th className="w-[100px]">
                      <span className="sr-only">Actions</span>
                    </Th>
                  </tr>
                </thead>
                <tbody>
                  {data.items.map((push) => {
                    const status = pushStatus(push);
                    return (
                      <tr key={push.id}>
                        <Td lang="bn" className="text-ink">
                          {push.title_bn}
                        </Td>
                        <Td>{pushAudienceName(push.audience)}</Td>
                        <Td>{pushScreenName(push.opens)}</Td>
                        <Td lang="bn">{sendTime(push.send_at)}</Td>
                        <Td>
                          <Badge tone={status.tone}>{status.label}</Badge>
                        </Td>
                        <Td>
                          {canWrite && push.status === "scheduled" && (
                            <Button
                              variant="ghost"
                              onClick={() => {
                                cancel.reset();
                                setCancelling(push);
                              }}
                            >
                              Cancel
                            </Button>
                          )}
                        </Td>
                      </tr>
                    );
                  })}
                </tbody>
              </Table>
            </>
          )}
        </>
      )}

      {confirming && (
        <Dialog open onClose={() => setConfirming(false)} title={waits ? "Schedule this push" : "Send this push now"}>
          <div className="flex flex-col gap-4">
            <p className="text-sm leading-5 text-ink-2">
              <span lang="bn" className="font-semibold text-ink">
                {form.title.trim()}
              </span>{" "}
              goes to <span className="font-semibold text-ink">{pushAudienceName(form.audience).toLowerCase()}</span>
              {waits && at ? (
                <>
                  {" "}
                  on{" "}
                  <span lang="bn" className="font-semibold text-ink">
                    {sendTime(at)}
                  </span>
                  . Until then it can be cancelled.
                </>
              ) : (
                <> right away. A push that went out cannot be taken back.</>
              )}
            </p>
            {schedule.isError && <Notice tone="danger">{errorMessage(schedule.error)}</Notice>}
            <DialogActions>
              <Button variant="secondary" disabled={schedule.isPending} onClick={() => setConfirming(false)}>
                Cancel
              </Button>
              <Button busy={schedule.isPending} icon={waits ? "schedule" : undefined} onClick={send}>
                {waits ? "Schedule" : "Send now"}
              </Button>
            </DialogActions>
          </div>
        </Dialog>
      )}
      {cancelling && (
        <Dialog open onClose={() => setCancelling(undefined)} title="Cancel this push" description={cancelling.title_bn}>
          <div className="flex flex-col gap-4">
            <p className="text-sm leading-5 text-ink-2">The push is removed before its time, so no player gets it.</p>
            {cancel.isError && <Notice tone="danger">{errorMessage(cancel.error)}</Notice>}
            <DialogActions>
              <Button variant="secondary" disabled={cancel.isPending} onClick={() => setCancelling(undefined)}>
                Keep it
              </Button>
              <Button
                variant="danger"
                busy={cancel.isPending}
                onClick={() => cancel.mutate(cancelling.id, { onSuccess: () => setCancelling(undefined) })}
              >
                Cancel push
              </Button>
            </DialogActions>
          </div>
        </Dialog>
      )}
    </>
  );
}
