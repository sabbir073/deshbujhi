import { describe, expect, it } from "vitest";

import { fairPlayTabs, newFlagsBadge, playerPlace, weekLine } from "./fairPlay";

describe("fairPlayTabs", () => {
  it("counts the flagged accounts once the page is known", () => {
    expect(fairPlayTabs(undefined).map((tab) => tab.label)[0]).toBe("Flagged accounts");
    const page = {
      week_number: 49,
      week_start: "2026-11-29",
      players_in_leagues: 98210,
      flagged: 5,
      flagged_this_week: 5,
      flagged_today: 2,
      hidden: 2,
      flags: [],
    };
    expect(fairPlayTabs(page).map((tab) => tab.label)).toEqual(["Flagged accounts (5)", "Weekly", "All-time", "District"]);
  });
});

describe("weekLine", () => {
  it("names the week and the day it resets", () => {
    expect(weekLine(49)).toBe("Week 49 · resets Saturday");
  });
});

describe("newFlagsBadge", () => {
  it("shows only when a player was flagged today", () => {
    expect(newFlagsBadge(2)).toBe("2 new");
    expect(newFlagsBadge(0)).toBeUndefined();
  });
});

describe("playerPlace", () => {
  it("gives the district and the level, and nothing for a guest", () => {
    expect(playerPlace({ guest: false, district_bn: "ঢাকা", level: 18 })).toBe("ঢাকা · Level 18");
    expect(playerPlace({ guest: false, district_bn: "", level: 9 })).toBe("Level 9");
    expect(playerPlace({ guest: true, district_bn: "", level: 1 })).toBe("—");
  });
});
