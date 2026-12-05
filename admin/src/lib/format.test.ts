import { describe, expect, it } from "vitest";

import {
  ago,
  auditWhen,
  bn,
  bnChange,
  bnDay,
  bnDayOfMoment,
  hourLabel,
  longAge,
  longDay,
  shortAge,
  shortDay,
  toBnDigits,
} from "./format";

// Friday 4 December 2026, 11:00 in Dhaka.
const now = new Date("2026-12-04T05:00:00Z");

describe("ages", () => {
  const now = new Date("2026-12-05T12:00:00Z");
  it("uses the largest unit that fits", () => {
    expect(shortAge("2026-12-05T11:48:00Z", now)).toBe("12 min");
    expect(shortAge("2026-12-05T09:00:00Z", now)).toBe("3 h");
    expect(shortAge("2026-12-03T11:00:00Z", now)).toBe("2 d");
    expect(longAge("2026-12-04T11:00:00Z", now)).toBe("1 day");
    expect(longAge("2026-12-05T10:00:00Z", now)).toBe("2 hours");
    expect(longAge("2026-12-05T11:59:40Z", now)).toBe("under a minute");
  });
  it("shows a Dhaka day without the year", () => {
    expect(bnDayOfMoment("2026-12-01T19:00:00Z")).toBe("২ ডিসেম্বর");
  });
});

describe("numbers", () => {
  it("writes Bangla digits with separators", () => {
    expect(bn(12480)).toBe("১২,৪৮০");
    expect(toBnDigits("1.0.4")).toBe("১.০.৪");
  });

  it("gives a change its sign", () => {
    expect(bnChange(8)).toBe("+৮%");
    expect(bnChange(-2)).toBe("−২%");
    expect(bnChange(0)).toBe("+০%");
  });
});

describe("days", () => {
  it("names a day in words", () => {
    expect(longDay("2026-12-04")).toBe("Friday 4 December");
    expect(shortDay("2026-11-22")).toBe("22 Nov");
    expect(bnDay("2026-12-01")).toBe("১ ডিসেম্বর ২০২৬");
  });
});

describe("auditWhen", () => {
  it("says today and yesterday on the Dhaka calendar", () => {
    expect(auditWhen("2026-12-04T04:42:00Z", now)).toBe("আজ ১০:৪২");
    expect(auditWhen("2026-12-03T15:03:00Z", now)).toBe("গতকাল ২১:০৩");
  });

  it("counts a moment after Dhaka midnight as today, though it is yesterday in UTC", () => {
    expect(auditWhen("2026-12-03T18:30:00Z", now)).toBe("আজ ০০:৩০");
  });

  it("writes the date for older entries", () => {
    expect(auditWhen("2026-12-01T04:42:00Z", now)).toMatch(/^১ ডিসে.* ১০:৪২$/);
  });
});

describe("ago", () => {
  it("counts minutes, hours and days", () => {
    expect(ago("2026-12-04T04:59:40Z", now)).toBe("Just now");
    expect(ago("2026-12-04T04:48:00Z", now)).toBe("12 min ago");
    expect(ago("2026-12-04T04:00:00Z", now)).toBe("1 h ago");
    expect(ago("2026-12-03T10:00:00Z", now)).toBe("Yesterday");
    expect(ago("2026-12-01T10:00:00Z", now)).toBe("3 days ago");
  });

  it("keeps counting hours shortly after midnight", () => {
    const early = new Date("2026-12-03T19:00:00Z"); // 01:00 in Dhaka
    expect(ago("2026-12-03T16:00:00Z", early)).toBe("3 h ago");
  });
});

describe("hourLabel", () => {
  it("names the part of the day", () => {
    expect(hourLabel(20)).toBe("রাত ৮টা");
    expect(hourLabel(22)).toBe("রাত ১০টা");
    expect(hourLabel(9)).toBe("সকাল ৯টা");
    expect(hourLabel(0)).toBe("রাত ১২টা");
    expect(hourLabel(13)).toBe("দুপুর ১টা");
  });
});
