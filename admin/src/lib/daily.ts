import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";
import { bn, bnPercent } from "./format";

type DailyDay = Schemas["DailyDay"];

/** The days of the week as the planner writes them, Sunday first. */
const weekdays = ["রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি"];
const dayMonth = new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "long", timeZone: "UTC" });

function utc(isoDay: string): Date {
  return new Date(`${isoDay}T00:00:00Z`);
}

/** The name over a day of the week: "আজ" for today, else the weekday as "শনি". */
export function dayName(isoDay: string, today: string): string {
  return isoDay === today ? "আজ" : weekdays[utc(isoDay).getUTCDay()]!;
}

/** "2026-12-04" becomes "৪ ডিসেম্বর". */
export function dayDate(isoDay: string): string {
  return dayMonth.format(utc(isoDay));
}

/** "৩/৫ questions" */
export function countLine(have: number, size: number): string {
  return `${bn(have)}/${bn(size)} questions`;
}

/** Where a day stands: players have it, it is full, it needs some more, or nothing is picked. */
export function dayStatus(day: Pick<DailyDay, "locked" | "questions">, size: number): { label: string; tone: Tone } {
  const have = day.questions.length;
  if (day.locked) return { label: "Live", tone: "success" };
  if (have >= size) return { label: "Ready", tone: "primary" };
  if (have === 0) return { label: "Empty", tone: "neutral" };
  return { label: `Needs ${size - have}`, tone: "gold" };
}

/** The heading over the questions that can be added: "Add 2 more", or why nothing can be. */
export function addTitle(day: Pick<DailyDay, "locked" | "questions">, size: number): string {
  if (day.locked) return "Players have this challenge";
  const missing = size - day.questions.length;
  return missing > 0 ? `Add ${missing} more` : "The day is full";
}

/** "৫২%", or a dash for a question nobody answered yet. */
export function correctRate(percent: number | undefined): string {
  return percent === undefined ? "—" : bnPercent(percent);
}
