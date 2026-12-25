"use client";

import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Table, Td, Th } from "@/components/ui/Table";
import type { Announcement } from "@/lib/api/announcements";
import { audienceName, extras, sendTime, statusBadge } from "@/lib/announcements";
import { bn } from "@/lib/format";

type Props = {
  items: Announcement[];
  /** The message that is open in the composer, if one is. */
  openId?: string;
  /** False for a member who only reads: the buttons are left out. */
  canWrite: boolean;
  onEdit: (message: Announcement) => void;
  onDelete: (message: Announcement) => void;
};

/** What the last button of a row says: a sent message is taken back, the others are simply removed. */
function removeLabel(status: Announcement["status"]): string {
  if (status === "sent") return "Take back";
  return status === "scheduled" ? "Cancel" : "Delete";
}

/** Every message written so far: drafts first, then the newest. */
export function AnnouncementsTable({ items, openId, canWrite, onEdit, onDelete }: Props) {
  return (
    <Table wide>
      <thead>
        <tr>
          <Th>Announcement</Th>
          <Th className="w-[170px]">Audience</Th>
          <Th className="w-[190px]">Send at</Th>
          <Th className="w-[150px]">Also</Th>
          <Th className="w-[86px]">Opened</Th>
          <Th className="w-[110px]">Status</Th>
          {canWrite && <Th className="w-[170px]" />}
        </tr>
      </thead>
      <tbody>
        {items.map((message) => {
          const status = statusBadge(message.status);
          return (
            <tr key={message.id} className={message.id === openId ? "bg-canvas" : undefined}>
              <Td lang="bn">
                <span className="block font-semibold text-ink">{message.title_bn}</span>
                <span className="line-clamp-1 text-[13px] leading-[18px]">{message.body_bn}</span>
              </Td>
              <Td>{audienceName(message.audience)}</Td>
              <Td lang="bn">{message.status === "draft" ? "—" : sendTime(message.send_at)}</Td>
              <Td>{extras(message)}</Td>
              <Td>{message.status === "sent" ? bn(message.readers) : "—"}</Td>
              <Td>
                <Badge tone={status.tone}>{status.label}</Badge>
              </Td>
              {canWrite && (
                <Td>
                  <div className="flex justify-end gap-1">
                    {message.status !== "sent" && (
                      <Button variant="ghost" className="h-8 px-2.5" onClick={() => onEdit(message)}>
                        Edit
                      </Button>
                    )}
                    <Button variant="ghost" className="h-8 px-2.5 text-danger-strong" onClick={() => onDelete(message)}>
                      {removeLabel(message.status)}
                    </Button>
                  </div>
                </Td>
              )}
            </tr>
          );
        })}
        {items.length === 0 && (
          <tr>
            <Td colSpan={canWrite ? 7 : 6}>Nothing has been written to players yet.</Td>
          </tr>
        )}
      </tbody>
    </Table>
  );
}
