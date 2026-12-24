import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";

type SourceKind = Schemas["SourceKind"];
type LevelTopic = Schemas["LevelTopic"];

export const sourceKinds: SourceKind[] = ["act", "rule", "gazette", "website", "book", "report", "news", "other"];

export const sourceKindLabels: Record<SourceKind, string> = {
  act: "Act",
  rule: "Rules",
  gazette: "Gazette",
  website: "Website",
  book: "Book or textbook",
  report: "Report",
  news: "News",
  other: "Other",
};

/** The letter on the round badge of a source: আইন, বিধি, গেজেট, ওয়েবসাইট, অন্যান্য. */
export const sourceKindLetters: Record<SourceKind, string> = {
  act: "আ",
  rule: "বি",
  gazette: "গে",
  website: "ও",
  book: "ব",
  report: "প্র",
  news: "সং",
  other: "অ",
};

export const sourceStatusBadges: Record<Schemas["SourceStatus"], { label: string; tone: Tone }> = {
  up_to_date: { label: "Up to date", tone: "success" },
  check_due: { label: "Check due", tone: "gold" },
  changed: { label: "Changed", tone: "danger" },
};

export const levelTopics: LevelTopic[] = [
  "emergency",
  "documents",
  "utilities",
  "local_government",
  "rights",
  "state",
  "mixed",
];

export const levelTopicLabels: Record<LevelTopic, string> = {
  emergency: "Emergency services",
  documents: "Documents and identity",
  utilities: "Utilities and bills",
  local_government: "Local government",
  rights: "Rights and laws",
  state: "The state",
  mixed: "Mixed challenge",
};

export const MAX_DIFFICULTY = 5;

/** The host of a link, as shown under a source: "bdlaws.minlaw.gov.bd". */
export function linkHost(url: string): string {
  try {
    return new URL(url).host.replace(/^www\./, "");
  } catch {
    return "";
  }
}
