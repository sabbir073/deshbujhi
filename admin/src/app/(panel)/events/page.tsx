"use client";

import clsx from "clsx";
import { useState } from "react";

import { EventEditor } from "@/components/events/EventEditor";
import type { EventPictures } from "@/components/events/EventEditor";
import { HomePreview } from "@/components/events/HomePreview";
import { NewEventDialog } from "@/components/events/NewEventDialog";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Table, Td, Th } from "@/components/ui/Table";
import { useEvents } from "@/lib/api/events";
import { useCan } from "@/lib/api/hooks";
import { datesLine, eventStatus, themeLook, toForm } from "@/lib/events";
import type { EventForm } from "@/lib/events";
import { mayLeave } from "@/lib/leaveGuard";

export default function EventsPage() {
  const events = useEvents();
  const canWrite = useCan("messaging");
  // The event the member clicked. Until then the first of the list is open.
  const [picked, setPicked] = useState<string>();
  const [adding, setAdding] = useState(false);
  // What the editor holds right now, with the event it belongs to, so the preview follows the typing.
  const [typed, setTyped] = useState<{ key: string; form: EventForm; pictures: EventPictures }>();

  const data = events.data;
  const items = data?.items ?? [];
  const open = items.find((item) => item.key === picked) ?? items[0];
  const typedHere = typed?.key === open?.key ? typed : undefined;
  const shown = open && (typedHere?.form ?? toForm(open));

  function pick(key: string) {
    if (key === open?.key || !mayLeave()) return;
    setPicked(key);
    setTyped(undefined);
  }

  return (
    <>
      <PageHeader title="Special days" subtitle="Any day of the year, with its own picture, colour and quiz">
        {canWrite && (
          <Button icon="add" className="h-[38px]" onClick={() => mayLeave() && setAdding(true)}>
            New event
          </Button>
        )}
      </PageHeader>

      {events.isPending && <PageLoading />}
      {events.isError && <PageError error={events.error} onRetry={() => events.refetch()} />}
      {data && (
        <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_255px] items-start gap-6">
          <div className="flex min-w-0 flex-col gap-4">
            <Table>
              <thead>
                <tr>
                  <Th>Event</Th>
                  <Th className="w-[162px]">Dates</Th>
                  <Th className="w-[122px]">Theme</Th>
                  <Th className="w-[126px]">Status</Th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => {
                  const look = themeLook(item.theme, item.accent);
                  const status = eventStatus(item.status);
                  const isOpen = item.key === open?.key;
                  return (
                    <tr
                      key={item.key}
                      aria-selected={isOpen}
                      onClick={() => pick(item.key)}
                      className={clsx("cursor-pointer hover:bg-canvas", isOpen && "bg-canvas")}
                    >
                      <Td lang="bn" className="py-3.5">
                        <button type="button" className="text-left font-semibold text-ink">
                          {item.title_bn}
                        </button>
                      </Td>
                      <Td lang="bn">{datesLine(item.starts_on, item.day)}</Td>
                      <Td>
                        <Badge tone={look.tone}>{look.colours}</Badge>
                      </Td>
                      <Td>
                        <Badge tone={status.tone}>{status.label}</Badge>
                      </Td>
                    </tr>
                  );
                })}
                {items.length === 0 && (
                  <tr>
                    <Td colSpan={4}>No event has been added yet.</Td>
                  </tr>
                )}
              </tbody>
            </Table>

            {open && (
              <EventEditor
                key={open.key}
                event={open}
                badges={data.badges}
                quizQuestions={data.quiz_questions}
                quizMinutes={data.quiz_minutes}
                canWrite={canWrite}
                onChange={(form, pictures) => setTyped({ key: open.key, form, pictures })}
              />
            )}
          </div>

          {shown && (
            <HomePreview
              look={themeLook(shown.theme, shown.accent)}
              picture={typedHere ? typedHere.pictures.day : open.image_url}
              front={typedHere ? typedHere.pictures.front : open.front_image_url}
              scene={shown}
              title={shown.title_bn.trim()}
              greeting={shown.greeting_bn.trim()}
              themed={shown.themed_home}
            />
          )}
        </div>
      )}

      {adding && (
        <NewEventDialog
          onClose={() => setAdding(false)}
          onCreated={(event) => {
            setAdding(false);
            setPicked(event.key);
          }}
        />
      )}
    </>
  );
}
