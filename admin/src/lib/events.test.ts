import { describe, expect, it } from "vitest";

import { datesLine, formChanged, formIsComplete, formProblem, questionsNeeded, quizLine, shareCard, themeLook, toForm } from "./events";

const event = {
  key: "victory_day_2026",
  theme: "victory_day",
  title_bn: "বিজয় দিবস কুইজ",
  title_en: "Victory Day quiz",
  intro_bn: "১০টি প্রশ্ন।",
  intro_en: "Ten questions.",
  greeting_bn: "শুভ বিজয় দিবস!",
  greeting_en: "Happy Victory Day!",
  starts_on: "2026-12-14",
  day: "2026-12-18",
  badge_key: "victory_day_2026",
  badge_title_bn: "বিজয় দিবস ২০২৬",
  themed_home: true,
  map_day: false,
  status: "scheduled",
  questions: 15,
  players: 0,
} as const;

describe("datesLine", () => {
  it("writes the days of an event the short way", () => {
    expect(datesLine("2026-12-14", "2026-12-18")).toBe("১৪–১৮ ডিসেম্বর");
    expect(datesLine("2027-02-21", "2027-02-21")).toBe("২১ ফেব্রুয়ারি");
    expect(datesLine("2026-11-28", "2026-12-02")).toBe("২৮ নভেম্বর – ২ ডিসেম্বর");
  });
});

describe("the look of an event", () => {
  it("names its colours, pose and share card", () => {
    const look = themeLook("victory_day");
    expect(look.colours).toBe("Green + red");
    expect(look.pose).toBe("Victory Day pose");
    expect(shareCard(look)).toBe("Themed (green + red)");
    expect(themeLook("ekushe").calm).toBe(true);
  });

  it("wears the colour of the member on any day, as the app does", () => {
    expect(themeLook("victory_day").accent).toBe("#006a4e");
    expect(themeLook("victory_day", "#123456").accent).toBe("#123456");
    expect(themeLook("custom", "").accent).toBe("#4326e8");
  });
});

describe("the quiz of an event", () => {
  it("is described in Bangla", () => {
    expect(quizLine(10, 10)).toBe("১০ প্রশ্ন · ১০ মিনিট");
  });

  it("says what is missing", () => {
    expect(questionsNeeded(15, 10)).toBeUndefined();
    expect(questionsNeeded(9, 10)).toContain("only once 1 more is published");
    expect(questionsNeeded(0, 10)).toContain("only once 10 more are published");
  });
});

describe("the editor of an event", () => {
  it("says what is still missing", () => {
    const form = toForm(event);
    expect(formProblem(form)).toBeUndefined();
    expect(formProblem({ ...form, theme: "custom", image_id: null })).toContain("picture");
    expect(formProblem({ ...form, title_en: " ", greeting_bn: "" })).toBe("Still empty: name in English, greeting in Bangla.");
    expect(formProblem({ ...form, day: "2026-12-01" })).toContain("ends before it starts");
  });

  it("knows when something changed", () => {
    const form = toForm(event);
    expect(formChanged(form, event)).toBe(false);
    expect(formChanged({ ...form, themed_home: false }, event)).toBe(true);
    expect(formChanged({ ...form, day: "2026-12-16" }, event)).toBe(true);
  });

  it("fills in the scene and notices every change to it", () => {
    const form = toForm(event);
    expect(form).toMatchObject({ mood: "festive", focus_x: 0.5, focus_y: 0.5, front_image_id: null, shade_color: "", text_on_image: "light" });
    const parts = [{ mood: "calm" }, { focus_x: 0 }, { focus_y: 1 }, { front_image_id: "a" }, { shade_color: "#0b3d2c" }, { text_on_image: "dark" }] as const;
    for (const part of parts) expect(formChanged({ ...form, ...part }, event)).toBe(true);
    const saved = { ...event, focus_x: 0, front_image_id: "a", mood: "calm" } as const;
    expect(toForm(saved)).toMatchObject({ focus_x: 0, front_image_id: "a", mood: "calm" });
    expect(formChanged(toForm(saved), saved)).toBe(false);
  });

  it("needs every text and days in the right order", () => {
    const form = toForm(event);
    expect(formIsComplete(form)).toBe(true);
    expect(formIsComplete({ ...form, greeting_en: " " })).toBe(false);
    expect(formIsComplete({ ...form, starts_on: "2026-12-19" })).toBe(false);
  });
});
