import { describe, expect, it } from "vitest";

import { lockClock, pushStatus, reachLine, toPushInput } from "./push";

describe("the push composer", () => {
  it("sends a trimmed title and the Dhaka time as a moment", () => {
    expect(toPushInput({ title: " ধারা ধরে রাখুন ", audience: "streak_7", opens: "next_round", sendAt: "2026-12-04T20:00" })).toEqual({
      title_bn: "ধারা ধরে রাখুন",
      audience: "streak_7",
      opens: "next_round",
      send_at: "2026-12-04T14:00:00.000Z",
    });
    expect(toPushInput({ title: "ক", audience: "all", opens: "home", sendAt: "" }).send_at).toBeUndefined();
  });

  it("says how many players a push reaches", () => {
    expect(reachLine(38400)).toBe("Reaches about ৩৮,৪০০ players");
    expect(reachLine(1)).toBe("Reaches about ১ player");
  });

  it("names where a push stands", () => {
    expect(pushStatus({ status: "scheduled" }).label).toBe("Scheduled");
    expect(pushStatus({ status: "sent", reached: 120 }).label).toBe("Sent to ১২০");
    expect(pushStatus({ status: "sent" }).label).toBe("Sent");
  });
});

describe("lockClock", () => {
  it("shows the Dhaka clock the way a phone does", () => {
    expect(lockClock("2026-12-04T14:00:00Z")).toEqual({ time: "রাত ৮:০০", day: "শুক্রবার, ৪ ডিসেম্বর" });
    expect(lockClock("2026-12-04T03:30:00Z").time).toBe("সকাল ৯:৩০");
    expect(lockClock("2026-12-04T18:05:00Z")).toEqual({ time: "রাত ১২:০৫", day: "শনিবার, ৫ ডিসেম্বর" });
  });
});
