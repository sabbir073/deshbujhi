import { describe, expect, it } from "vitest";

import { toCsv } from "./download";

describe("toCsv", () => {
  it("quotes cells with commas and quotes", () => {
    expect(toCsv([["a,b", 'say "hi"', 3, null]])).toBe('\u{feff}"a,b","say ""hi""",3,\r\n');
  });

  it("defuses text a spreadsheet would run as a formula", () => {
    expect(toCsv([["=SUM(A1)", -5]])).toBe("\u{feff}'=SUM(A1),-5\r\n");
  });
});
