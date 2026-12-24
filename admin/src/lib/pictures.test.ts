import { describe, expect, it } from "vitest";

import { cleanColour, fittedSize, inkOn } from "./pictures";

describe("fittedSize", () => {
  it("scales the longest side down and keeps the shape", () => {
    expect(fittedSize(4000, 3000)).toEqual({ width: 1440, height: 1080 });
    expect(fittedSize(1000, 4000)).toEqual({ width: 360, height: 1440 });
  });
  it("never blows a small picture up", () => {
    expect(fittedSize(320, 200)).toEqual({ width: 320, height: 200 });
  });
});

describe("cleanColour", () => {
  it("keeps a six-digit colour in small letters", () => {
    expect(cleanColour(" #1F7A4D ")).toBe("#1f7a4d");
  });
  it("takes nothing else", () => {
    expect(cleanColour("green")).toBeUndefined();
    expect(cleanColour("#fff")).toBeUndefined();
  });
});

describe("inkOn", () => {
  it("picks the ink that can be read", () => {
    expect(inkOn("#4326e8")).toBe("#ffffff");
    expect(inkOn("#ffc21f")).toBe("#14103a");
  });
});
