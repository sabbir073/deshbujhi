import { describe, expect, it } from "vitest";

import { answerOf, decisionsLine, shortQuote, typesLine } from "./aiDrafts";
import { emptyQuestion } from "./questions";

describe("answerOf", () => {
  it("gives the correct option", () => {
    const question = emptyQuestion({ level_number: 1 });
    question.options = [
      { text_bn: "থানায়", correct: false },
      { text_bn: "ভূমি অফিসে", correct: true },
    ];
    expect(answerOf(question)).toBe("ভূমি অফিসে");
  });

  it("gives the steps in order and the pairs side by side", () => {
    expect(answerOf({ ...emptyQuestion({ level_number: 1 }), type: "order", steps: ["আবেদন", "শুনানি", "আদেশ"] })).toBe("আবেদন → শুনানি → আদেশ");
    expect(answerOf({ ...emptyQuestion({ level_number: 1 }), type: "match", pairs: [{ left_bn: "৯৯৯", right_bn: "জরুরি সেবা" }] })).toBe(
      "৯৯৯ = জরুরি সেবা",
    );
  });
});

describe("shortQuote", () => {
  it("keeps a short passage whole", () => {
    expect(shortQuote(" অনলাইনেও আবেদন করা যায়। ")).toBe("“অনলাইনেও আবেদন করা যায়।”");
  });

  it("cuts a long passage", () => {
    expect(shortQuote("ক".repeat(100))).toBe(`“${"ক".repeat(60)}…”`);
  });
});

it("names the types of a run in one line", () => {
  expect(typesLine(["Multiple choice", "Scenario", "Put in order"])).toBe("Multiple choice, scenario, put in order");
});

it("counts the decisions", () => {
  const draft = (decision: "open" | "kept" | "discarded") => ({
    id: decision,
    decision,
    question: emptyQuestion({ level_number: 1 }),
    quote_found: true,
  });
  expect(decisionsLine([draft("kept"), draft("open"), draft("open"), draft("discarded")])).toBe(
    "1 kept · 1 discarded · 2 to go",
  );
});
