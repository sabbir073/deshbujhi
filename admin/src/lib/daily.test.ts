import { describe, expect, it } from "vitest";

import { addTitle, correctRate, countLine, dayDate, dayName, dayStatus } from "./daily";

const question = { id: "1", prompt_bn: "ক", level: 1 };
const day = (count: number, locked = false) => ({ locked, questions: Array.from({ length: count }, () => question) });

describe("a day of the week", () => {
  it("is named by its weekday, and today by name", () => {
    expect(dayName("2026-12-04", "2026-12-04")).toBe("আজ");
    expect(dayName("2026-12-05", "2026-12-04")).toBe("শনি");
    expect(dayName("2026-12-10", "2026-12-04")).toBe("বৃহঃ");
    expect(dayDate("2026-12-04")).toBe("৪ ডিসেম্বর");
  });

  it("counts its questions in Bangla digits", () => {
    expect(countLine(3, 5)).toBe("৩/৫ questions");
  });

  it("says where it stands", () => {
    expect(dayStatus(day(5, true), 5).label).toBe("Live");
    expect(dayStatus(day(5), 5).label).toBe("Ready");
    expect(dayStatus(day(3), 5)).toEqual({ label: "Needs 2", tone: "gold" });
    expect(dayStatus(day(0), 5).label).toBe("Empty");
  });

  it("says how many more it takes", () => {
    expect(addTitle(day(3), 5)).toBe("Add 2 more");
    expect(addTitle(day(5), 5)).toBe("The day is full");
    expect(addTitle(day(5, true), 5)).toBe("Players have this challenge");
  });
});

describe("correctRate", () => {
  it("leaves a question nobody answered without a number", () => {
    expect(correctRate(52)).toBe("৫২%");
    expect(correctRate(undefined)).toBe("—");
  });
});
