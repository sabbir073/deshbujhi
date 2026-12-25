import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";
import { bn, dhakaDay, toBnDigits } from "./format";

type ClassRow = Schemas["ClassRow"];

/** How many questions a round has, which is what an average score is out of. */
const ROUND_SIZE = 10;

/** "৩১২ classes · ৯,৮৪০ students" */
export function classesLine(classes: number, students: number): string {
  return `${bn(classes)} classes · ${bn(students)} students`;
}

/** The share of all students who played this week, for the pill under their number: "72%". */
export function playedShare(played: number, students: number): string | undefined {
  if (students === 0) return undefined;
  return `${Math.round((played * 100) / students)}%`;
}

/** A class name with its school: "নবম শ্রেণি · খ · চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়". */
export function classTitle(row: Pick<ClassRow, "name" | "school">): string {
  return row.school ? `${row.name} · ${row.school}` : row.name;
}

/** The work of a class: "Level 4 · due Fri" while the day is still ahead, "Level 6" after it, "—" without work. */
export function assignedWork(row: Pick<ClassRow, "assigned_level" | "due_on">, now: Date = new Date()): string {
  if (row.assigned_level === undefined) return "—";
  const level = `Level ${row.assigned_level}`;
  if (!row.due_on || row.due_on < dhakaDay(now)) return level;
  const weekday = new Intl.DateTimeFormat("en-US", { weekday: "short", timeZone: "UTC" }).format(
    new Date(`${row.due_on}T00:00:00Z`),
  );
  return `${level} · due ${weekday}`;
}

/** A reported class needs a look first. After that a class is active when a student played this week. */
export function classStatus(row: Pick<ClassRow, "reported" | "played_this_week">): { label: string; tone: Tone } {
  if (row.reported) return { label: "Reported", tone: "danger" };
  if (row.played_this_week > 0) return { label: "Active", tone: "success" };
  return { label: "Quiet", tone: "neutral" };
}

/** "২৪ of ৩৪" */
export function playedOf(played: number, students: number): string {
  return `${bn(played)} of ${bn(students)}`;
}

/** "৭.৮/১০", or a dash when nobody played this week. */
export function averageScore(average: number, played: number): string {
  if (played === 0) return "—";
  return `${toBnDigits(average.toFixed(1))}/${bn(ROUND_SIZE)}`;
}

/** "71% wrong" */
export function wrongShare(percent: number): string {
  return `${percent}% wrong`;
}

/** What a player picked when they reported another player. */
export function reportReasonName(reason: string): string {
  const names: Record<string, string> = { name: "Name", photo: "Photo", cheating: "Cheating", harassment: "Harassment", other: "Other" };
  return names[reason] ?? reason;
}
