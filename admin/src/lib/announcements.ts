import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";
import { bn, bnDayOfMoment, hourLabel } from "./format";

type Announcement = Schemas["AdminAnnouncement"];
type Input = Schemas["AnnouncementInput"];
export type AnnouncementButton = Schemas["AnnouncementButton"];
export type Audience = Schemas["Audience"];

/** Dhaka keeps one clock all year, six hours ahead of UTC. */
const DHAKA_OFFSET = "+06:00";
const DHAKA_OFFSET_MS = 6 * 60 * 60 * 1000;

/** The buttons a message can have. The label is what the player reads on the button in the app. */
export const buttons: { value: AnnouncementButton; label: string; does: string }[] = [
  { value: "none", label: "", does: "No button" },
  { value: "play", label: "এখনই খেলুন", does: "opens the current level" },
  { value: "event", label: "ইভেন্ট দেখুন", does: "opens the event quiz" },
  { value: "reminder", label: "রিমাইন্ডার চালু করুন", does: "turns the daily reminder on" },
];

/** "এখনই খেলুন → opens the current level" */
export function buttonChoice(button: (typeof buttons)[number]): string {
  return button.label ? `${button.label} → ${button.does}` : button.does;
}

/** What the player reads on the button of a message. A message without a button is closed with "ঠিক আছে". */
export function buttonLabel(value: AnnouncementButton): string {
  return buttons.find((button) => button.value === value)?.label || "ঠিক আছে";
}

export const audiences: { value: Audience; label: string }[] = [
  { value: "all", label: "All players" },
  { value: "signed_in", label: "Players with an account" },
  { value: "guests", label: "Guests" },
  { value: "teachers", label: "Teachers" },
];

export function audienceName(value: Audience): string {
  return audiences.find((audience) => audience.value === value)?.label ?? value;
}

/** What the composer holds while a message is written. sendAt is Dhaka time as the browser's date field writes it. */
export type Draft = {
  title: string;
  body: string;
  button: AnnouncementButton;
  audience: Audience;
  sendAt: string;
  popup: boolean;
  push: boolean;
  pinned: boolean;
};

/** A new message starts the way most are sent: to everyone, as a pop-up and a push. */
export const emptyDraft: Draft = {
  title: "",
  body: "",
  button: "play",
  audience: "all",
  sendAt: "",
  popup: true,
  push: true,
  pinned: false,
};

/** A moment as the date field wants it, on the Dhaka clock: "2026-12-05T19:00". */
export function toDhakaField(iso: string): string {
  return new Date(new Date(iso).getTime() + DHAKA_OFFSET_MS).toISOString().slice(0, 16);
}

/** The moment a date field holds on the Dhaka clock, or nothing for an empty field. */
export function fromDhakaField(field: string): string | undefined {
  if (field === "") return undefined;
  return new Date(`${field}:00${DHAKA_OFFSET}`).toISOString();
}

/** A saved message back in the composer. A time that has passed is dropped, so the message would go out now. */
export function toDraft(message: Announcement, now: Date = new Date()): Draft {
  return {
    title: message.title_bn,
    body: message.body_bn,
    button: message.button,
    audience: message.audience,
    sendAt: new Date(message.send_at) > now ? toDhakaField(message.send_at) : "",
    popup: message.popup,
    push: message.push,
    pinned: message.pinned,
  };
}

export function toInput(draft: Draft, asDraft: boolean): Input {
  return {
    title_bn: draft.title.trim(),
    body_bn: draft.body.trim(),
    button: draft.button,
    audience: draft.audience,
    send_at: fromDhakaField(draft.sendAt),
    popup: draft.popup,
    push: draft.push,
    pinned: draft.pinned,
    draft: asDraft,
  };
}

/** A message needs a title and a text before it can be saved. */
export function isComplete(draft: Draft): boolean {
  return draft.title.trim() !== "" && draft.body.trim() !== "";
}

/** True while the time in the composer is still ahead, so the message waits for it. */
export function waitsForItsTime(draft: Pick<Draft, "sendAt">, now: Date = new Date()): boolean {
  const at = fromDhakaField(draft.sendAt);
  return at !== undefined && new Date(at) > now;
}

/** When a message goes out, as the team says it: "৫ ডিসেম্বর, সন্ধ্যা ৭টা", with the minutes when there are some. */
export function sendTime(iso: string): string {
  const [hour, minute] = toDhakaField(iso).slice(11).split(":").map(Number) as [number, number];
  const time = minute === 0 ? hourLabel(hour) : `${hourLabel(hour).replace("টা", "")}:${bn(minute).padStart(2, "০")}`;
  return `${bnDayOfMoment(iso)}, ${time}`;
}

export function statusBadge(status: Announcement["status"]): { label: string; tone: Tone } {
  switch (status) {
    case "draft":
      return { label: "Draft", tone: "neutral" };
    case "scheduled":
      return { label: "Scheduled", tone: "gold" };
    case "sent":
      return { label: "Sent", tone: "success" };
  }
}

/** The extras of a message in a few words: "Pop-up · Push · Pinned", or a dash. */
export function extras(message: Pick<Announcement, "popup" | "push" | "pinned">): string {
  const parts = [message.popup && "Pop-up", message.push && "Push", message.pinned && "Pinned"].filter(Boolean);
  return parts.length > 0 ? parts.join(" · ") : "—";
}
