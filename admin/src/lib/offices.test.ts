import { describe, expect, it } from "vitest";

import { emptyOffice, officeChanged, officeMatches, officeProblem } from "./offices";

const office = { ...emptyOffice, name_bn: "সিটি কর্পোরেশন", name_en: "City Corporation", summary_en: "Streets", hotline: "16106" };

describe("officeProblem", () => {
  it("lets a finished office through", () => {
    expect(officeProblem({ ...office, does_bn: ["রাস্তা", "", "ড্রেন"], source_url: "https://example.org/law" })).toBeUndefined();
  });

  it("says what the server would refuse", () => {
    expect(officeProblem({ ...office, name_en: " " })).toContain("both languages");
    expect(officeProblem({ ...office, does_en: Array(9).fill("x") })).toContain("has 9 lines");
    expect(officeProblem({ ...office, when_bn: ["ঠিক", "ক".repeat(201)] })).toContain("Line 2");
    expect(officeProblem({ ...office, source_url: "http://example.org" })).toContain("https://");
    expect(officeProblem({ ...office, level_number: NaN })).toContain("level");
  });
});

describe("officeChanged", () => {
  it("looks only at what the form can change", () => {
    const saved = { ...office, unlocked_by: 12 };
    expect(officeChanged(office, saved)).toBe(false);
    expect(officeChanged({ ...office, live: true }, saved)).toBe(true);
    expect(officeChanged(emptyOffice, null)).toBe(false);
    expect(officeChanged(office, null)).toBe(true);
  });
});

describe("officeMatches", () => {
  it("finds by either name and by the hotline in either digits", () => {
    for (const search of ["", "সিটি", "CITY", "161", "১৬১০"]) expect(officeMatches(office, search)).toBe(true);
    expect(officeMatches(office, "police")).toBe(false);
  });
});
