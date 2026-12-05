import type { OfficeInput } from "./api/offices";
import type { Tone } from "@/components/ui/Badge";

export const officeLimits = { name: 80, summary: 120, reach: 80, hotline: 40, whenTitle: 40, source: 200, lines: 8 };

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
