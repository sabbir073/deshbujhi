import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";

type QuestionType = Schemas["QuestionType"];
type QuestionInput = Schemas["QuestionInput"];
type QuestionEvent = Schemas["QuestionEvent"];
type QuestionOrigin = Schemas["QuestionOrigin"];

export const questionTypes: QuestionType[] = ["mcq", "true_false", "scenario", "order", "match"];

export const questionTypeLabels: Record<QuestionType, string> = {
  mcq: "Multiple choice",
  true_false: "True or false",
  scenario: "Scenario",
  order: "Put in order",
  match: "Match pairs",
};

export const questionStatusBadges: Record<Schemas["QuestionStatus"], { label: string; tone: Tone }> = {
  draft: { label: "Draft", tone: "neutral" },
  in_review: { label: "In review", tone: "gold" },
  approved: { label: "Approved", tone: "success" },
  retired: { label: "Retired", tone: "danger" },
};

/** Where a question came from, as the review queue names it. */
export const questionOriginLabels: Record<QuestionOrigin, string> = {
  editor: "editor",
  import: "import",
  ai: "AI draft",
};

/** The letters before the options of a question, as in the app. */
export const optionLetters = ["ক", "খ", "গ", "ঘ"];

export const MCQ_OPTIONS = 4;
export const MIN_OPTIONS = 2;
export const MAX_OPTIONS = 4;
export const MIN_STEPS = 3;
export const MAX_STEPS = 6;
export const MIN_PAIRS = 3;
export const MAX_PAIRS = 5;
export const MAX_QUESTION_DIFFICULTY = 5;

const blankOptions = (count: number) => Array.from({ length: count }, () => ({ text_bn: "", correct: false }));

/** Where a question belongs: a level, or a special day when the level number is 0. */
export type QuestionPlace = { level_number: number; event_key?: string };

/** A place as the value of a select: "level:3" or "event:victory_day_2026". */
export function placeValue(place: QuestionPlace): string {
  return place.event_key ? `event:${place.event_key}` : `level:${place.level_number}`;
}

export function placeFromValue(value: string): QuestionPlace {
  if (value.startsWith("event:")) return { level_number: 0, event_key: value.slice("event:".length) };
  return { level_number: Number(value.slice("level:".length)), event_key: undefined };
}

/** "Level 4", or "Special day" for a question of a special day. */
export function placeLabel(place: QuestionPlace): string {
  return place.event_key ? "Special day" : `Level ${place.level_number}`;
}

/** A new, empty question for a level or a special day. */
export function emptyQuestion(place: QuestionPlace): QuestionInput {
  return {
    type: "mcq",
    level_number: place.level_number,
    event_key: place.event_key,
    prompt_bn: "",
    prompt_en: "",
    explanation_bn: "",
    action_bn: "",
    options: blankOptions(MCQ_OPTIONS),
    steps: [],
    pairs: [],
    difficulty: 1,
    source_id: null,
    source_ref: "",
    source_quote: "",
    office_key: null,
    area_note: "",
    checked_on: null,
  };
}

/**
 * Gives a question the starting shape of another type. What was typed for the old type is
 * dropped, except that the options carry over between the types that have options.
 */
export function withType(input: QuestionInput, type: QuestionType): QuestionInput {
  const next: QuestionInput = { ...input, type, options: [], steps: [], pairs: [] };
  switch (type) {
    case "true_false":
      next.options = [
        { text_bn: "সত্য", correct: true },
        { text_bn: "মিথ্যা", correct: false },
      ];
      break;
    case "mcq":
    case "scenario": {
      const kept = input.type === "mcq" || input.type === "scenario" ? input.options : [];
      next.options = [...kept, ...blankOptions(MCQ_OPTIONS)].slice(0, MCQ_OPTIONS);
      break;
    }
    case "order":
      next.steps = Array.from({ length: 4 }, () => "");
      break;
    case "match":
      next.pairs = Array.from({ length: 4 }, () => ({ left_bn: "", right_bn: "" }));
      break;
  }
  return next;
}

/** Moves one item of a list to another place and gives the new list. */
export function moved<T>(items: T[], from: number, to: number): T[] {
  if (from === to || from < 0 || to < 0 || from >= items.length || to >= items.length) return items;
  const next = [...items];
  const [item] = next.splice(from, 1);
  next.splice(to, 0, item as T);
  return next;
}

/** One line of a question's history: "v3 approved by Reviewer R". */
export function historyLine(step: QuestionEvent, origin: QuestionOrigin): string {
  const by = `by ${step.member_name}`;
  const what: Record<string, string> = {
    created: origin === "ai" ? "AI draft from source" : origin === "import" ? `imported ${by}` : `written ${by}`,
    edited: `edited ${by}`,
    sent_to_review: `sent to review ${by}`,
    first_approval: `first approval ${by}`,
    approved: `approved ${by}`,
    sent_back: `sent back ${by}`,
    rejected: `rejected ${by}`,
    retired: `retired ${by}`,
    restored: `restored ${by}`,
  };
  return `v${step.version} ${what[step.action] ?? `${step.action} ${by}`}`;
}

/** The answers typed so far for each shape of answer. Two types share the options of a choice. */
export type KeptAnswers = Partial<Record<"choice" | "true_false" | "order" | "match", Pick<QuestionInput, "options" | "steps" | "pairs">>>;

function answerShape(type: QuestionType): keyof KeptAnswers {
  return type === "mcq" || type === "scenario" ? "choice" : type;
}

/** Changes the type like withType, and brings back the answers that were typed for the new type before. */
export function switchType(input: QuestionInput, type: QuestionType, kept: KeptAnswers): { input: QuestionInput; kept: KeptAnswers } {
  const from = answerShape(input.type);
  const to = answerShape(type);
  const nowKept = { ...kept, [from]: { options: input.options, steps: input.steps, pairs: input.pairs } };
  const next = withType(input, type);
  return { input: from === to ? next : { ...next, ...kept[to] }, kept: nowKept };
}
