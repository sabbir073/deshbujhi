import { describe, expect, it } from "vitest";

import { bnAgo } from "./format";
import { avatarTone, lakhCount, leagueName, minutesAndSeconds, playerStatus, roundTitle, starsOf } from "./players";

const now = new Date("2026-12-04T06:00:00Z");
const ago = (minutes: number) => new Date(now.getTime() - minutes * 60_000).toISOString();

describe("playerStatus", () => {
  const player = { suspended: false, flagged: false, teacher: false, last_active_at: ago(5) };

  it("puts what needs attention first", () => {
    expect(playerStatus({ ...player, suspended: true, flagged: true, teacher: true }, now).label).toBe("Suspended");
    expect(playerStatus({ ...player, flagged: true, teacher: true }, now).label).toBe("Flagged");
    expect(playerStatus({ ...player, teacher: true }, now).label).toBe("Teacher");
  });

  it("calls a player inactive after a week away", () => {
    expect(playerStatus(player, now).label).toBe("Active");
    expect(playerStatus({ ...player, last_active_at: ago(6 * 24 * 60) }, now).label).toBe("Active");
    expect(playerStatus({ ...player, last_active_at: ago(9 * 24 * 60) }, now).label).toBe("Inactive");
  });
});

describe("bnAgo", () => {
  it("counts minutes, then hours, then days of the Dhaka calendar", () => {
    expect(bnAgo(ago(0), now)).toBe("এইমাত্র");
    expect(bnAgo(ago(2), now)).toBe("২ মিনিট আগে");
    expect(bnAgo(ago(60), now)).toBe("১ ঘণ্টা আগে");
    // Noon in Dhaka: eight hours ago is still today, fourteen hours ago was yesterday.
    expect(bnAgo(ago(8 * 60), now)).toBe("আজ");
    expect(bnAgo(ago(14 * 60), now)).toBe("গতকাল");
    expect(bnAgo(ago(9 * 24 * 60), now)).toBe("৯ দিন আগে");
  });
});

it("names a round, its stars and its time", () => {
  const round = { kind: "level", level_number: 4, round_number: 5, correct: 9, total: 10, stars: 1, seconds: 422, finished_at: ago(1) } as const;
  expect(roundTitle(round)).toBe("লেভেল ৪ · রাউন্ড ৫");
  expect(roundTitle({ ...round, kind: "daily" })).toBe("দৈনিক চ্যালেঞ্জ");
  expect(starsOf(round)).toBe("★");
  expect(starsOf({ ...round, stars: 0 })).toBe("—");
  expect(minutesAndSeconds(422)).toBe("৭:০২");
  expect(minutesAndSeconds(130)).toBe("২:১০");
});

it("formats counts and names", () => {
  expect(lakhCount(184206)).toBe("1,84,206");
  expect(leagueName(2)).toBe("Padma league");
  expect(leagueName(9)).toBe("Shapla league");
  expect(avatarTone("abc")).toBe(avatarTone("abc"));
});
