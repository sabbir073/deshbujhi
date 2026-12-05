import { describe, expect, it } from "vitest";

import { assignedWork, averageScore, classStatus, classTitle, classesLine, playedOf, playedShare } from "./classes";

// Noon in Dhaka on Friday 4 December 2026.
const now = new Date("2026-12-04T06:00:00Z");

describe("classesLine", () => {
  it("counts classes and students with Bangla digits", () => {
    expect(classesLine(312, 9840)).toBe("৩১২ classes · ৯,৮৪০ students");
  });
});

describe("playedShare", () => {
  it("gives the share of students who played, and nothing without students", () => {
    expect(playedShare(7120, 9840)).toBe("72%");
    expect(playedShare(0, 0)).toBeUndefined();
  });
});

describe("classTitle", () => {
  it("adds the school when the teacher gave one", () => {
    expect(classTitle({ name: "নবম শ্রেণি · খ", school: "চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়" })).toBe(
      "নবম শ্রেণি · খ · চট্টগ্রাম সরকারি উচ্চ বিদ্যালয়",
    );
    expect(classTitle({ name: "Test class 123", school: "" })).toBe("Test class 123");
  });
});

describe("assignedWork", () => {
  it("names the day while the work is still due", () => {
    expect(assignedWork({ assigned_level: 4, due_on: "2026-12-11" }, now)).toBe("Level 4 · due Fri");
    expect(assignedWork({ assigned_level: 4, due_on: "2026-12-04" }, now)).toBe("Level 4 · due Fri");
    expect(assignedWork({ assigned_level: 6, due_on: "2026-12-03" }, now)).toBe("Level 6");
    expect(assignedWork({}, now)).toBe("—");
  });
});

describe("classStatus", () => {
  it("puts a report before everything else", () => {
    expect(classStatus({ reported: true, played_this_week: 5 }).label).toBe("Reported");
    expect(classStatus({ reported: false, played_this_week: 5 }).label).toBe("Active");
    expect(classStatus({ reported: false, played_this_week: 0 }).label).toBe("Quiet");
  });
});

describe("the numbers of a class", () => {
  it("are written with Bangla digits", () => {
    expect(playedOf(24, 34)).toBe("২৪ of ৩৪");
    expect(averageScore(7.8, 24)).toBe("৭.৮/১০");
    expect(averageScore(0, 0)).toBe("—");
  });
});
