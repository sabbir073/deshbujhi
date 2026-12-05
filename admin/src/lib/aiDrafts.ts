import type { Schemas } from "./api/client";

type QuestionInput = Schemas["QuestionInput"];
type AiDraft = Schemas["AiDraft"];

export const MAX_AI_DRAFTS = 20;
export const DEFAULT_AI_DRAFTS = 10;

/** How many letters of the quoted passage the small chip under a draft shows. */
const QUOTE_LETTERS = 60;

const RUN_FAILED = "The model could not be reached. Try again in a moment.";

/** Why a run gave nothing, in words. The keys are the ones the API sends. */
const failures: Record<string, string> = {
  refused: "The model declined to write questions from this text. Try another section.",
  cut_off: "The answer was cut off before it was complete. Ask for fewer questions.",
  nothing_usable: "The model answered, but no draft was usable. Try again, or narrow the section.",
  timed_out: "The model took too long to answer. Try again.",
  failed: RUN_FAILED,
};

export function runFailure(key: string): string {
  return failures[key] ?? RUN_FAILED;
}

/** The right answer of a draft in one line, as the card shows it. */
export function answerOf(question: QuestionInput): string {
  switch (question.type) {
    case "order":
      return question.steps.join(" → ");
    case "match":
      return question.pairs.map((pair) => `${pair.left_bn} = ${pair.right_bn}`).join(" · ");
    default:
      return question.options.find((option) => option.correct)?.text_bn ?? "";
  }
}

/** The start of the quoted passage in quotation marks: “নামজারির আবেদন…”. */
export function shortQuote(quote: string): string {
  const letters = Array.from(quote.trim());
  const text = letters.length > QUOTE_LETTERS ? `${letters.slice(0, QUOTE_LETTERS).join("").trimEnd()}…` : letters.join("");
  return `“${text}”`;
}

/** The types of a run as the settings name them: "Multiple choice, scenario, order". */
export function typesLine(labels: string[]): string {
  return labels.map((label, index) => (index === 0 ? label : label.toLowerCase())).join(", ");
}

/** "3 kept · 1 discarded · 6 to go" */
export function decisionsLine(drafts: AiDraft[]): string {
  const count = (decision: AiDraft["decision"]) => drafts.filter((draft) => draft.decision === decision).length;
  return `${count("kept")} kept · ${count("discarded")} discarded · ${count("open")} to go`;
}
