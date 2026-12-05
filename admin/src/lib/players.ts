import type { AvatarTone } from "@/components/ui/Avatar";
import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";
import { bn } from "./format";

type PlayerFilter = Schemas["PlayerFilter"];
type PlayerSort = Schemas["PlayerSort"];
type PlayerRound = Schemas["PlayerRound"];

const DAY_MS = 24 * 60 * 60 * 1000;

/** A player who was away this long shows as inactive. */
const INACTIVE_AFTER_DAYS = 7;

export const playerFilters: { key: PlayerFilter; label: string }[] = [
  { key: "everyone", label: "All" },
  { key: "guests", label: "Guests" },
  { key: "google", label: "Google" },
  { key: "flagged", label: "Flagged" },
  { key: "teachers", label: "Teachers" },
];

export const playerSorts: { key: PlayerSort; label: string }[] = [
  { key: "last_active", label: "last active" },
  { key: "level", label: "level" },
  { key: "weekly_xp", label: "weekly XP" },
  { key: "streak", label: "streak" },
  { key: "joined", label: "newest" },
];

export const accountBadges: Record<Schemas["PlayerAccount"], { label: string; tone: Tone }> = {
  google: { label: "Google", tone: "info" },
  guest: { label: "Guest", tone: "neutral" },
};

/** The leagues of the weekly board, from the lowest tier up. */
const leagues = ["Shapla", "Padma", "Meghna", "Jamuna", "Surma"];

export function leagueName(tier: number): string {
  return `${leagues[tier - 1] ?? "Shapla"} league`;
}

const areaTypes: Record<string, string> = {
  city_corporation: "সিটি কর্পোরেশন",
  pourashava: "পৌরসভা",
  union_parishad: "ইউনিয়ন পরিষদ",
};

export function areaTypeName(areaType: string): string {
  return areaTypes[areaType] ?? "—";
}

export function languageName(language: string): string {
  return language === "en" ? "English" : "বাংলা";
}

type Standing = { suspended: boolean; flagged: boolean; teacher: boolean; last_active_at: string };

/** The one word that sums up a player in the list. What needs attention comes first. */
export function playerStatus(player: Standing, now: Date = new Date()): { label: string; tone: Tone } {
  if (player.suspended) return { label: "Suspended", tone: "danger" };
  if (player.flagged) return { label: "Flagged", tone: "danger" };
  if (player.teacher) return { label: "Teacher", tone: "primary" };
  const away = now.getTime() - new Date(player.last_active_at).getTime();
  if (away > INACTIVE_AFTER_DAYS * DAY_MS) return { label: "Inactive", tone: "neutral" };
  return { label: "Active", tone: "success" };
}

const avatarTones: AvatarTone[] = ["success", "gold", "primary", "info", "neutral"];

/** A colour for the round letter of a player. The same player always gets the same one. */
export function avatarTone(playerId: string): AvatarTone {
  let sum = 0;
  for (const letter of playerId) sum += letter.charCodeAt(0);
  return avatarTones[sum % avatarTones.length] ?? "neutral";
}

/** "13 days" of a streak, as the app says it: "১৩ দিন". */
export function streakDays(days: number): string {
  return `${bn(days)} দিন`;
}

/** What was played: "লেভেল ৪ · রাউন্ড ৫" or "দৈনিক চ্যালেঞ্জ". */
export function roundTitle(round: PlayerRound): string {
  if (round.kind === "daily") return "দৈনিক চ্যালেঞ্জ";
  return `লেভেল ${bn(round.level_number)} · রাউন্ড ${bn(round.round_number)}`;
}

/** The stars of a round as "★★★", or a dash when it earned none. */
export function starsOf(round: PlayerRound): string {
  return round.stars > 0 ? "★".repeat(round.stars) : "—";
}

/** A length of time as minutes and seconds: 422 becomes "৭:০২". */
export function minutesAndSeconds(seconds: number): string {
  const whole = Math.max(0, Math.round(seconds));
  const rest = String(whole % 60).padStart(2, "0");
  return `${bn(Math.floor(whole / 60))}:${rest.replace(/\d/g, (digit) => bn(Number(digit)))}`;
}

/** A count in English digits with the commas of Bangladesh: 184206 becomes "1,84,206". */
export function lakhCount(count: number): string {
  return new Intl.NumberFormat("en-IN").format(count);
}
