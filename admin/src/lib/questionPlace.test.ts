import { describe, expect, it } from "vitest";

import { emptyQuestion, placeFromValue, placeLabel, placeValue } from "./questions";

describe("where a question belongs", () => {
  it("is a level or a special day, and survives a select", () => {
    expect(placeValue({ level_number: 3 })).toBe("level:3");
    expect(placeValue({ level_number: 0, event_key: "victory_day_2026" })).toBe("event:victory_day_2026");
    expect(placeFromValue("level:3")).toEqual({ level_number: 3, event_key: undefined });
    expect(placeFromValue("event:victory_day_2026")).toEqual({ level_number: 0, event_key: "victory_day_2026" });
  });

  it("is named for the team", () => {
    expect(placeLabel({ level_number: 4 })).toBe("Level 4");
    expect(placeLabel({ level_number: 0, event_key: "ekushe_2027" })).toBe("Special day");
  });

  it("is where a new question starts", () => {
    expect(emptyQuestion({ level_number: 0, event_key: "ekushe_2027" })).toMatchObject({ level_number: 0, event_key: "ekushe_2027" });
    expect(emptyQuestion({ level_number: 2 }).event_key).toBeUndefined();
  });
});
