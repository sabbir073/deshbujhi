import type { Schemas } from "./api/client";

type FairPlay = Schemas["FairPlay"];

/** The tabs of the page: the flagged players first, then the three boards. */
export type FairPlayTab = "flags" | "weekly" | "all_time" | "districts";

export function fairPlayTabs(page: FairPlay | undefined): { key: FairPlayTab; label: string }[] {
  return [
    { key: "flags", label: page ? `Flagged accounts (${page.flagged})` : "Flagged accounts" },
    { key: "weekly", label: "Weekly" },
    { key: "all_time", label: "All-time" },
    { key: "districts", label: "District" },
  ];
}

/** "Week 49 · resets Saturday". The week of the game runs from Sunday to Saturday in Dhaka. */
export function weekLine(weekNumber: number): string {
  return `Week ${weekNumber} · resets Saturday`;
}

/** The pill under the number of flags: "2 new" when players were flagged today. */
export function newFlagsBadge(flaggedToday: number): string | undefined {
  return flaggedToday > 0 ? `${flaggedToday} new` : undefined;
}

/** Where a player is from and how far they are: "ঢাকা · Level 18". A guest has told us neither. */
export function playerPlace(player: { guest: boolean; district_bn: string; level: number }): string {
  if (player.guest) return "—";
  return player.district_bn ? `${player.district_bn} · Level ${player.level}` : `Level ${player.level}`;
}
