import type { Tone } from "@/components/ui/Badge";

import { fromDhakaField, toDhakaField } from "./announcements";
import type { Schemas } from "./api/client";
import { bn, toBnDigits } from "./format";

type Switches = Schemas["PushSwitches"];
type Audience = Schemas["PushAudience"];
type Opens = Schemas["PushOpens"];
type Push = Schemas["Push"];

/** The pushes the server sends on its own, in the order the page lists them. */
export const automaticPushes: { key: keyof Switches; title: string; when: string }[] = [
  { key: "daily_reminder", title: "Daily reminder", when: "If no round is done by the player's reminder time (default 8 PM)" },
  { key: "streak_warning", title: "Streak warning", when: "At the streak warning hour, only if the streak is about to break" },
  { key: "new_levels", title: "New levels", when: "To every player, when a level is published" },
  { key: "friends", title: "Friends", when: "When someone sends the player a friend request or accepts theirs" },
  { key: "duels", title: "Duels", when: "When a duel is offered, accepted, declined or over, and when it is the player's turn" },
  { key: "classes", title: "Classes", when: "To students: new work, a new notice, work due tomorrow, removal. To teachers: a new student" },
  { key: "league_result", title: "League result", when: "Sunday morning, to the players of the league week that ended" },
  { key: "report_fixed", title: "Report fixed", when: "To players who reported a fixed question" },
];

export const pushAudiences: { value: Audience; label: string }[] = [
  { value: "all", label: "All players" },
  { value: "streak_7", label: "Players with a 7+ day streak" },
  { value: "idle_today", label: "Players who have not played today" },
  { value: "teachers", label: "Teachers" },
];

export const pushScreens: { value: Opens; label: string }[] = [
  { value: "next_round", label: "Next open round" },
  { value: "daily", label: "Daily challenge" },
  { value: "event", label: "Special day quiz" },
  { value: "home", label: "Home" },
];

export function pushAudienceName(value: Audience): string {
  return pushAudiences.find((audience) => audience.value === value)!.label;
}

export function pushScreenName(value: Opens): string {
  return pushScreens.find((screen) => screen.value === value)!.label;
}

/** What the composer holds. sendAt is the value of a date field on the Dhaka clock, empty for right away. */
export type PushForm = { title: string; audience: Audience; opens: Opens; sendAt: string };

export const emptyPush: PushForm = { title: "", audience: "all", opens: "next_round", sendAt: "" };

export function toPushInput(form: PushForm): Schemas["PushInput"] {
  return { title_bn: form.title.trim(), audience: form.audience, opens: form.opens, send_at: fromDhakaField(form.sendAt) };
}

/** "Reaches about ৩৮,৪০০ players", or the same for one player. */
export function reachLine(players: number): string {
  return `Reaches about ${bn(players)} ${players === 1 ? "player" : "players"}`;
}

export function pushStatus(push: Pick<Push, "status" | "reached">): { label: string; tone: Tone } {
  if (push.status === "scheduled") return { label: "Scheduled", tone: "gold" };
  return { label: push.reached === undefined ? "Sent" : `Sent to ${bn(push.reached)}`, tone: "success" };
}

/** The part of the day as a Bangla clock names it. */
function dayPart(hour: number): string {
  if (hour < 4 || hour >= 20) return "রাত";
  if (hour < 6) return "ভোর";
  if (hour < 12) return "সকাল";
  if (hour < 15) return "দুপুর";
  if (hour < 18) return "বিকাল";
  return "সন্ধ্যা";
}

const lockWeekday = new Intl.DateTimeFormat("bn-BD", { weekday: "long", timeZone: "UTC" });
const lockDate = new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "long", timeZone: "UTC" });

/** The clock of the lock screen at the moment a push arrives, in Dhaka: "রাত ৮:০০" over "শুক্রবার, ৪ ডিসেম্বর". */
export function lockClock(iso: string): { time: string; day: string } {
  const field = toDhakaField(iso);
  const [hour, minute] = field.slice(11).split(":").map(Number) as [number, number];
  const time = `${dayPart(hour)} ${toBnDigits(`${hour % 12 || 12}:${String(minute).padStart(2, "0")}`)}`;
  const day = new Date(`${field.slice(0, 10)}T00:00:00Z`);
  return { time, day: `${lockWeekday.format(day)}, ${lockDate.format(day)}` };
}
