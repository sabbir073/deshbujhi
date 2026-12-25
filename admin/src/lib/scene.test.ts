import { describe, expect, it } from "vitest";

import { cropAt, focusAt, moodAfter, shadeOf, shadeProblem, suggestText } from "./scene";

/** A picture of grey rows, one number for each row. */
function rows(width: number, greys: number[]) {
  const data = greys.flatMap((grey) => Array.from({ length: width }, () => [grey, grey, grey, 255]).flat());
  return { width, height: greys.length, data };
}

describe("the mood of a day", () => {
  it("follows the kind of day until the member chooses it", () => {
    expect(moodAfter("festive", "custom", "ekushe")).toBe("calm");
    expect(moodAfter("calm", "ekushe", "boishakh")).toBe("festive");
    expect(moodAfter("calm", "victory_day", "custom")).toBe("calm");
    expect(moodAfter("festive", "ekushe", "custom")).toBe("festive");
  });
});

describe("focusAt", () => {
  it("turns a click into a place from 0 to 1", () => {
    expect(focusAt(50, 200)).toBe(0.25);
    expect(focusAt(1, 3)).toBe(0.33);
    expect(focusAt(-4, 200)).toBe(0);
    expect(focusAt(260, 200)).toBe(1);
    expect(focusAt(10, 0)).toBe(0.5);
  });
});

describe("cropAt", () => {
  it("brings the focus to the middle, and stops at the edges of the picture", () => {
    const twiceAsWide = (255 / 290) * 2;
    expect(cropAt(twiceAsWide, 0.5, 0.9)).toEqual({ x: 0.5, y: 0.5 });
    expect(cropAt(twiceAsWide, 0.6, 0.5).x).toBeCloseTo(0.7);
    expect(cropAt(twiceAsWide, 0.1, 0.5).x).toBe(0);
    expect(cropAt(twiceAsWide, 0.9, 0.5).x).toBe(1);
    expect(cropAt(255 / 290 / 2, 0.2, 0.6).y).toBeCloseTo(0.7);
  });
});

describe("the shade behind the texts", () => {
  it("is the chosen colour, or a tone of the colour of the day", () => {
    expect(shadeOf("#006a4e", "#123456", "light")).toBe("#123456");
    expect(shadeOf("#ff0000", "", "light")).toBe("#730000");
    expect(shadeOf("#ff0000", "", "dark")).toBe("#ffd9d9");
  });

  it("warns when the texts cannot be read on it", () => {
    expect(shadeProblem("", "dark")).toBeUndefined();
    expect(shadeProblem("#101010", "light")).toBeUndefined();
    expect(shadeProblem("#101010", "dark")).toContain("dark shade");
    expect(shadeProblem("#fff4d0", "light")).toContain("light shade");
  });
});

describe("suggestText", () => {
  it("looks at the part of the picture under the texts", () => {
    const brightTop = rows(9, [250, 250, 250, 250, 10, 10, 10, 10, 10, 10]);
    expect(suggestText(brightTop, 0.5, 0.5)).toBe("dark");
    expect(suggestText(rows(9, [10, 10, 10, 10, 250, 250, 250, 250, 250, 250]), 0.5, 0.5)).toBe("light");
    expect(suggestText(rows(9, Array<number>(10).fill(128)), 0.5, 0.5)).toBe("light");
  });

  it("follows the focus on a tall picture", () => {
    const tall = rows(4, [...Array<number>(10).fill(250), ...Array<number>(10).fill(10)]);
    expect(suggestText(tall, 0.5, 0)).toBe("dark");
    expect(suggestText(tall, 0.5, 1)).toBe("light");
  });
});
