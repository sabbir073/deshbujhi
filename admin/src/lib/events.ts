import type { Tone } from "@/components/ui/Badge";

import type { Schemas } from "./api/client";
import { bn, toBnDigits } from "./format";

type AdminEvent = Schemas["AdminEvent"];
type EventInput = Schemas["EventInput"];
export type EventTheme = Schemas["EventTheme"];

/** The colour a custom day wears until the member picks one: the purple of the app. */
export const defaultAccent = "#4326e8";

/** The look of an event as the app draws it. The colours are the app's own, so the preview shows the real thing. */
export type ThemeLook = {
  value: EventTheme;
  /** The name of the national day, for the list of looks. */
  name: string;
  /** The colours in two words, as the table shows them. */
  colours: string;
  tone: Tone;
  /** The mascot's dress. */
  pose: string;
  /** The top of the home screen runs from one colour to the other. */
  from: string;
  to: string;
  /** The big disc behind the mascot, if the look has one. */
  disc?: string;
  /** The chip on the event card of the home screen. */
  chip: string;
  chipText: string;
  /** A day of remembrance is drawn straight down, without the festive slant. */
  calm: boolean;
};

export const themes: ThemeLook[] = [
  {
    value: "victory_day",
    name: "Victory Day",
    colours: "Green + red",
    tone: "success",
    pose: "Victory Day pose",
    from: "#00835f",
    to: "#003d2c",
    disc: "#f42a41",
    chip: "#ddf7ea",
    chipText: "#12925a",
    calm: false,
  },
  {
    value: "ekushe",
    name: "Ekushey",
    colours: "Dark, calm",
    tone: "neutral",
    pose: "Ekushey pose",
    from: "#2b2540",
    to: "#0e0b1c",
    chip: "#eeebfb",
    chipText: "#2b2540",
    calm: true,
  },
  {
    value: "independence_day",
    name: "Independence Day",
    colours: "Green + red",
    tone: "success",
    pose: "Independence Day pose",
    from: "#d81f3a",
    to: "#6e0a1a",
    disc: "#006a4e",
    chip: "#ffe0e5",
    chipText: "#c8102e",
    calm: false,
  },
  {
    value: "boishakh",
    name: "Pohela Boishakh",
    colours: "Red + white",
    tone: "danger",
    pose: "Boishakh pose",
    from: "#ff5a36",
    to: "#b3121c",
    disc: "rgb(255 255 255 / 0.14)",
    chip: "#fff0e0",
    chipText: "#c0141c",
    calm: false,
  },
  {
    value: "custom",
    name: "Any other day (your own picture)",
    colours: "Own picture",
    tone: "primary",
    pose: "Your own picture",
    from: defaultAccent,
    to: "#14103a",
    chip: "#eeebfb",
    chipText: defaultAccent,
    calm: false,
  },
];

/** The look of an event. A custom day wears the colour the member chose for it. */
export function themeLook(theme: EventTheme, accent?: string): ThemeLook {
  const look = themes.find((item) => item.value === theme) ?? themes[0]!;
  if (theme !== "custom" || !accent) return look;
  return { ...look, from: accent, chipText: accent };
}

/** "Themed (green + red)" */
export function shareCard(look: ThemeLook): string {
  return `Themed (${look.colours.toLowerCase()})`;
}

const dayMonth = new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "long", timeZone: "UTC" });
const dayOnly = new Intl.DateTimeFormat("bn-BD", { day: "numeric", timeZone: "UTC" });

function utc(isoDay: string): Date {
  return new Date(`${isoDay}T00:00:00Z`);
}

/** The days of an event: "১৪–১৮ ডিসেম্বর", "২৮ নভেম্বর – ২ ডিসেম্বর", or one day as "২১ ফেব্রুয়ারি". */
export function datesLine(startsOn: string, day: string): string {
  if (startsOn === day) return dayMonth.format(utc(day));
  if (startsOn.slice(0, 7) === day.slice(0, 7)) return `${dayOnly.format(utc(startsOn))}–${dayMonth.format(utc(day))}`;
  return `${dayMonth.format(utc(startsOn))} – ${dayMonth.format(utc(day))}`;
}

export function eventStatus(status: AdminEvent["status"]): { label: string; tone: Tone } {
  switch (status) {
    case "draft":
      return { label: "Draft", tone: "neutral" };
    case "scheduled":
      return { label: "Scheduled", tone: "primary" };
    case "live":
      return { label: "Live", tone: "success" };
    case "ended":
      return { label: "Ended", tone: "neutral" };
  }
}

/** "১০ প্রশ্ন · ১০ মিনিট" */
export function quizLine(questions: number, minutes: number): string {
  return `${bn(questions)} প্রশ্ন · ${bn(minutes)} মিনিট`;
}

/** What is still missing before players can see the quiz of an event, or nothing when it is full. */
export function questionsNeeded(have: number, need: number): string | undefined {
  if (have >= need) return undefined;
  const missing = need - have;
  return `The quiz has ${have} of the ${need} published questions it needs. Players see the event only once ${missing} more ${missing === 1 ? "is" : "are"} published.`;
}

/** What the editor holds for one event. */
export type EventForm = Omit<EventInput, "published">;

export function toForm(event: AdminEvent): EventForm {
  return {
    theme: event.theme,
    title_bn: event.title_bn,
    title_en: event.title_en,
    intro_bn: event.intro_bn,
    intro_en: event.intro_en,
    greeting_bn: event.greeting_bn,
    greeting_en: event.greeting_en,
    starts_on: event.starts_on,
    day: event.day,
    badge_key: event.badge_key,
    themed_home: event.themed_home,
    map_day: event.map_day,
    image_id: event.image_id ?? null,
    accent: event.accent ?? "",
  };
}

const texts = ["title_bn", "title_en", "intro_bn", "intro_en", "greeting_bn", "greeting_en"] as const;

/** An event can be saved when every text is there and it does not end before it starts. */
export function formIsComplete(form: Pick<EventForm, (typeof texts)[number] | "starts_on" | "day" | "theme" | "image_id">): boolean {
  // A day the app has no drawing for needs a picture of its own.
  const hasItsPicture = form.theme !== "custom" || Boolean(form.image_id);
  return (
    hasItsPicture && texts.every((name) => form[name].trim() !== "") && form.starts_on !== "" && form.day !== "" && form.starts_on <= form.day
  );
}

export function formChanged(form: EventForm, event: AdminEvent): boolean {
  const saved = toForm(event);
  return (Object.keys(saved) as (keyof EventForm)[]).some((name) => saved[name] !== form[name]);
}

/** The year an event falls in, for the name of its badge: "২০২৭". */
export function bnYear(isoDay: string): string {
  return toBnDigits(isoDay.slice(0, 4));
}
