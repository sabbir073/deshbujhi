"use client";

import clsx from "clsx";
import { useState } from "react";

import { ClassPanel } from "@/components/classes/ClassPanel";
import { StatCard } from "@/components/overview/StatCard";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Badge } from "@/components/ui/Badge";
import { ButtonLink } from "@/components/ui/ButtonLink";
import { Table, Td, Th } from "@/components/ui/Table";
import { classesExportUrl, useClasses } from "@/lib/api/classes";
import { useCan } from "@/lib/api/hooks";
import { assignedWork, classStatus, classTitle, classesLine, playedShare } from "@/lib/classes";
import { bn } from "@/lib/format";

export default function ClassroomsPage() {
  // The class support clicked. Until then the first of the list is open.
  const [picked, setPicked] = useState<string>();
  const classes = useClasses();
  const canSupport = useCan("player_support");

  const data = classes.data;
  const items = data?.items ?? [];
  const open = items.find((item) => item.id === picked) ?? items[0];
  const share = data && playedShare(data.students_played, data.students);

  return (
    <>
      <PageHeader title="Classrooms" subtitle={data ? classesLine(data.classes, data.students) : undefined}>
        {canSupport && (
          <ButtonLink href={classesExportUrl} icon="download" download>
            Export
          </ButtonLink>
        )}
      </PageHeader>

      {classes.isPending && <PageLoading />}
      {classes.isError && <PageError error={classes.error} onRetry={() => classes.refetch()} />}
      {data && (
        <>
          <div className="grid grid-cols-3 items-start gap-4">
            <StatCard title="Active classes this week" value={bn(data.active_this_week)} icon="school" fitContent />
            <StatCard
              title="Students who played"
              value={bn(data.students_played)}
              icon="group"
              badge={share ? { text: share, tone: "success" } : undefined}
              fitContent={!share}
            />
            <StatCard
              title="Reported classes"
              value={bn(data.reported)}
              icon="flag"
              iconTone="danger"
              badge={data.reported > 0 ? { text: "Check", tone: "danger" } : undefined}
              fitContent={data.reported === 0}
            />
          </div>

          <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_400px] items-start gap-4">
            <Table>
              <thead>
                <tr>
                  <Th>Class</Th>
                  <Th className="w-[153px]">Teacher</Th>
                  <Th className="w-[92px]">Students</Th>
                  <Th className="w-[162px]">Assigned</Th>
                  <Th className="w-[118px]">Status</Th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => {
                  const status = classStatus(item);
                  const isOpen = item.id === open?.id;
                  return (
                    <tr
                      key={item.id}
                      aria-selected={isOpen}
                      onClick={() => setPicked(item.id)}
                      className={clsx("cursor-pointer hover:bg-canvas", isOpen && "bg-canvas")}
                    >
                      <Td lang="bn" className="py-3.5">
                        <button type="button" className="text-left font-semibold text-ink" onClick={() => setPicked(item.id)}>
                          {classTitle(item)}
                        </button>
                      </Td>
                      <Td>{item.teacher_name}</Td>
                      <Td>{bn(item.students)}</Td>
                      <Td>{assignedWork(item)}</Td>
                      <Td>
                        <Badge tone={status.tone}>{status.label}</Badge>
                      </Td>
                    </tr>
                  );
                })}
                {items.length === 0 && (
                  <tr>
                    <Td colSpan={5}>No teacher has opened a class yet.</Td>
                  </tr>
                )}
              </tbody>
            </Table>

            {open && <ClassPanel key={open.id} classId={open.id} />}
          </div>
        </>
      )}
    </>
  );
}
