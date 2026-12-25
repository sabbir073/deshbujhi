import { describe, expect, it } from "vitest";

import type { AppSettings } from "./api/client";
import { invalidSetting, numberText, saveWarnings, wholeNumber } from "./settings";

const saved: AppSettings = {
  versions: { latest_name: "0.3.0", latest_code: 5, min_code: 2, suggest_code: 4 },
  maintenance: { enabled: false, message_bn: "", message_en: "" },
  game: { reminder_hour: 20, streak_warning_hour: 22, free_shields_per_week: 1, report_reward_coins: 20 },
  features: { duels: true, classroom: true, district_board: true, daily_percent: true, review_prompt: true, english: true },
  map: { per_million: 5000, least: 5000, step: 4 },
  sky: { enabled: true, storm_wind: 14, windy: 10, heat: 36, cold: 10 },
  links: { privacy_url: "", delete_url: "https://example.org/delete", support_email: "" },
};

describe("a number box", () => {
  it("stays empty when it is emptied", () => {
    expect(numberText(wholeNumber(""))).toBe("");
    expect(numberText(wholeNumber("-4"))).toBe(-4);
  });
});

describe("invalidSetting", () => {
  it("lets good settings through", () => {
    expect(invalidSetting(saved)).toBeUndefined();
  });

  it("never lets the minimum version pass the versions that exist", () => {
    expect(invalidSetting({ ...saved, versions: { ...saved.versions, min_code: 5 } })).toBe("versions.min_code");
    expect(invalidSetting({ ...saved, versions: { ...saved.versions, suggest_code: 6 } })).toBe("versions.suggest_code");
  });

  it("refuses an emptied number, also where zero would be allowed", () => {
    expect(invalidSetting({ ...saved, game: { ...saved.game, report_reward_coins: NaN } })).toBe("game.report_reward_coins");
    expect(invalidSetting({ ...saved, sky: { ...saved.sky, cold: NaN } })).toBe("sky.cold");
  });

  it("wants links that start with https", () => {
    expect(invalidSetting({ ...saved, links: { ...saved.links, privacy_url: "http://example.org" } })).toBe("links.privacy_url");
  });
});

describe("saveWarnings", () => {
  it("is quiet for a harmless change", () => {
    expect(saveWarnings(saved, { ...saved, map: { ...saved.map, least: 100 } })).toEqual([]);
  });

  it("names what stops players or takes something from them", () => {
    const after: AppSettings = {
      ...saved,
      maintenance: { ...saved.maintenance, enabled: true },
      versions: { ...saved.versions, min_code: 4 },
      map: { ...saved.map, step: 5 },
    };
    const warnings = saveWarnings(saved, after);
    expect(warnings).toHaveLength(3);
    expect(warnings[1]).toContain("below code 4");
  });
});
