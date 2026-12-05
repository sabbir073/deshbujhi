import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";
import { bn } from "./format";

type ReportState = Schemas["ReportState"];
type ReportReason = Schemas["ReportReason"];
type ReportQueue = Schemas["ReportQueue"];
type ReportedQuestion = Schemas["ReportedQuestion"];

/** What a player can say is wrong with a question, as the queue names it. */
export const reportReasons: Record<ReportReason, { label: string; tone: Tone }> = {
  wrong_answer: { label: "Wrong answer", tone: "danger" },
  outdated: { label: "Outdated", tone: "gold" },
  typo: { label: "Typo", tone: "neutral" },
  unclear: { label: "Unclear", tone: "info" },
  broken_source: { label: "Broken source", tone: "gold" },
  other: { label: "Other", tone: "neutral" },
};

/** The tabs of the queue. Only the open tab says how much waits in it. */
export function reportTabs(queue: ReportQueue | undefined): { key: ReportState; label: string }[] {
  return [
    { key: "open", label: queue ? `Open (${queue.open})` : "Open" },
    { key: "fixed", label: "Fixed" },
    { key: "dismissed", label: "Dismissed" },
  ];
}

/** "৭ open · players who report a real mistake get coins when it is fixed" */
export function queueLine(open: number): string {
  return `${bn(open)} open · players who report a real mistake get coins when it is fixed`;
}

/** "Level 4 · Q-1182". A question of a special-day event has no level. */
export function questionTag(question: Pick<ReportedQuestion, "level_number" | "number">): string {
  const number = `Q-${question.number}`;
  return question.level_number > 0 ? `Level ${question.level_number} · ${number}` : `Event · ${number}`;
}

/** The Dhaka day of a moment as "2 Sep". */
function dayAndMonth(iso: string): string {
  const parts = new Intl.DateTimeFormat("en-US", { day: "numeric", month: "short", timeZone: "Asia/Dhaka" }).formatToParts(new Date(iso));
  const part = (type: string) => parts.find((item) => item.type === type)?.value ?? "";
  return `${part("day")} ${part("month")}`;
}

/** 'Source "পাসপোর্ট ফি ও প্রক্রিয়া" changed on 2 Sep. 12 linked questions are flagged.' */
export function sourceChangeLine(change: NonNullable<ReportedQuestion["source_change"]>): string {
  const day = change.changed_at ? ` on ${dayAndMonth(change.changed_at)}` : "";
  const flagged =
    change.flagged === 1 ? "1 linked question is flagged." : `${change.flagged} linked questions are flagged.`;
  return `Source "${change.title_bn}" changed${day}. ${flagged}`;
}

/** What the players who reported a question get once it is fixed, as the end of a sentence. */
function reportersGet(reports: number, coins: number): string {
  const players = reports === 1 ? "the player who reported it gets" : `the ${reports} players who reported it get`;
  if (coins === 0) return `${players} a "thank you" notification.`;
  return `${players} +${bn(coins)} coins and a "thank you" notification.`;
}

/** The hint under the actions: what marking the question fixed will do. */
export function rewardLine(reports: number, coins: number): string {
  return `When you mark it fixed, ${reportersGet(reports, coins)}`;
}

/** The same as a sentence of its own, for the question before the fix is confirmed. */
export function fixOutcome(reports: number, coins: number): string {
  const line = reportersGet(reports, coins);
  return line.charAt(0).toUpperCase() + line.slice(1);
}
