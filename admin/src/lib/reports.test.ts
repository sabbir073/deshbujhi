import { describe, expect, it } from "vitest";

import { fixOutcome, queueLine, questionTag, reportTabs, rewardLine, sourceChangeLine } from "./reports";

describe("reportTabs", () => {
  it("counts the open tab only, once the queue is known", () => {
    expect(reportTabs(undefined).map((tab) => tab.label)).toEqual(["Open", "Fixed", "Dismissed"]);
    const queue = { open: 7, fixed: 3, dismissed: 1, reward_coins: 20, items: [] };
    expect(reportTabs(queue).map((tab) => tab.label)).toEqual(["Open (7)", "Fixed", "Dismissed"]);
  });
});

describe("queueLine", () => {
  it("counts with Bangla digits", () => {
    expect(queueLine(7)).toBe("৭ open · players who report a real mistake get coins when it is fixed");
  });
});

describe("questionTag", () => {
  it("names the level and the number of the question", () => {
    expect(questionTag({ level_number: 4, number: 1182 })).toBe("Level 4 · Q-1182");
    expect(questionTag({ level_number: 0, number: 9 })).toBe("Event · Q-9");
  });
});

describe("sourceChangeLine", () => {
  it("says when the source changed and how many questions wait for a check", () => {
    const change = { title_bn: "পাসপোর্ট ফি ও প্রক্রিয়া", changed_at: "2026-09-02T06:00:00Z", flagged: 12 };
    expect(sourceChangeLine(change)).toBe('Source "পাসপোর্ট ফি ও প্রক্রিয়া" changed on 2 Sep. 12 linked questions are flagged.');
    expect(sourceChangeLine({ title_bn: "ক", flagged: 1 })).toBe('Source "ক" changed. 1 linked question is flagged.');
  });
});

describe("rewardLine", () => {
  it("says what the players who reported get", () => {
    expect(rewardLine(12, 20)).toBe(
      'When you mark it fixed, the 12 players who reported it get +২০ coins and a "thank you" notification.',
    );
    expect(fixOutcome(12, 20)).toBe('The 12 players who reported it get +২০ coins and a "thank you" notification.');
    expect(rewardLine(1, 0)).toBe('When you mark it fixed, the player who reported it gets a "thank you" notification.');
  });
});
