import type { OfficeInput } from "./api/offices";
import { toBnDigits } from "./format";
import type { Tone } from "@/components/ui/Badge";

export const officeLimits = { name: 80, summary: 120, reach: 80, hotline: 40, whenTitle: 40, source: 200, line: 200, lines: 8 };

export const areaLabels: Record<OfficeInput["area"], string> = {
  city: "City",
  union: "Union",
  everywhere: "Everywhere",
};

export const rarityLabels: Record<OfficeInput["rarity"], string> = {
  common: "Common",
  rare: "Rare",
  special: "Special",
};

/** The colours the round letters of the list take in turn. */
export const officeTones: Tone[] = ["danger", "primary", "success", "gold", "info"];

/** A new office before anything is typed. It starts as a draft. */
export const emptyOffice: OfficeInput = {
  name_bn: "",
  name_en: "",
  summary_bn: "",
  summary_en: "",
  hotline: "",
  area: "everywhere",
  reach_bn: "",
  reach_en: "",
  level_number: 1,
  rarity: "common",
  does_bn: [],
  does_en: [],
  does_not_bn: [],
  does_not_en: [],
  confused_with_bn: [],
  confused_with_en: [],
  when_title_bn: "কখন যাবেন",
  when_title_en: "When to go",
  when_bn: [],
  when_en: [],
  source_title_bn: "",
  source_title_en: "",
  source_url: "",
  live: false,
};

/** The first letter of a Bangla name with its vowel sign: "সিটি কর্পোরেশন" gives "সি". */
export function firstLetter(name: string): string {
  const [first] = new Intl.Segmenter("bn", { granularity: "grapheme" }).segment(name.trim());
  return first?.segment ?? "?";
}

/** The lines of a card as the text of a box, one line each. */
export function linesToText(lines: string[]): string {
  return lines.join("\n");
}

/** The text of a box as lines. Empty lines stay while typing; the server drops them. */
export function textToLines(text: string): string[] {
  return text === "" ? [] : text.split("\n");
}

/** The names of the boxes that hold lines, for the message about one of them. */
const lineBoxes = {
  does_bn: "কী করে",
  does_not_bn: "কী করে না",
  confused_with_bn: "প্রায়ই যার সঙ্গে গুলিয়ে ফেলে",
  when_bn: "the last list in Bangla",
  does_en: "What it does",
  does_not_en: "What it does not do",
  confused_with_en: "Often confused with",
  when_en: "the last list in English",
} as const;

/** What keeps an office from being saved, or nothing when it can be. The API checks the same rules. */
export function officeProblem(input: OfficeInput): string | undefined {
  if (input.name_bn.trim() === "" || input.name_en.trim() === "") return "Give the office a name in both languages.";
  for (const [box, name] of Object.entries(lineBoxes) as [keyof typeof lineBoxes, string][]) {
    const lines = input[box].map((line) => line.trim()).filter(Boolean);
    if (lines.length > officeLimits.lines) return `“${name}” has ${lines.length} lines. It can hold ${officeLimits.lines}.`;
    const long = lines.findIndex((line) => [...line].length > officeLimits.line);
    if (long >= 0) return `Line ${long + 1} of “${name}” is too long. A line can hold ${officeLimits.line} characters.`;
  }
  const link = input.source_url.trim();
  if (link !== "" && !/^https:\/\/\S+$/.test(link)) return "The link must start with https://.";
  if (!Number.isInteger(input.level_number) || input.level_number < 1) return "Pick the level at which the card is won.";
  return undefined;
}

/** True when an office differs from what is saved. Without a saved one, when anything is typed. */
export function officeChanged(input: OfficeInput, saved: OfficeInput | null): boolean {
  const before = saved ?? emptyOffice;
  return (Object.keys(emptyOffice) as (keyof OfficeInput)[]).some((name) => JSON.stringify(input[name]) !== JSON.stringify(before[name]));
}

type Listed = { name_bn: string; name_en: string; summary_en: string; hotline: string };

/** Finds an office by a part of its name in either language, of its summary or of its hotline. */
export function officeMatches(office: Listed, search: string): boolean {
  const wanted = search.trim().toLowerCase();
  return [office.name_bn, office.name_en, office.summary_en, office.hotline, toBnDigits(office.hotline)].some((text) => text.toLowerCase().includes(wanted));
}
