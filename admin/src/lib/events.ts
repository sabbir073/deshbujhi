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
  /** The main colour, as in EventArt.kt of the app, until the member picks another. */
  accent: string;
  /** A day of remembrance starts with the calm mood. */
  calm: boolean;
};

export const themes: ThemeLook[] = [
  {
    value: "victory_day",
    name: "Victory Day",
    colours: "Green + red",
    tone: "success",
    pose: "Victory Day pose",
    accent: "#006a4e",
    calm: false,
  },
  {
    value: "ekushe",
    name: "Ekushey",
    colours: "Dark, calm",
    tone: "neutral",
    pose: "Ekushey pose",
    accent: "#3a3350",
    calm: true,
  },
  {
    value: "independence_day",
    name: "Independence Day",
    colours: "Green + red",
    tone: "success",
    pose: "Independence Day pose",
    accent: "#b3142e",
    calm: false,
  },
  {
    value: "boishakh",
    name: "Pohela Boishakh",
    colours: "Red + white",
    tone: "danger",
    pose: "Boishakh pose",
    accent: "#c42f1d",
    calm: false,
  },
  {
    value: "custom",
    name: "Any other day (your own picture)",
    colours: "Own picture",
    tone: "primary",
    pose: "Your own picture",
    accent: defaultAccent,
    calm: false,
  },
];

/** The look of an event, in the colour the member chose for it if there is one. */
export function themeLook(theme: EventTheme, accent?: string): ThemeLook {
  const look = themes.find((item) => item.value === theme) ?? themes[0]!;
  return accent ? { ...look, accent } : look;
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
export type EventForm = Omit<EventInput, SceneField | "published"> & Required<Pick<EventInput, SceneField>>;
type SceneField = "mood" | "focus_x" | "focus_y" | "front_image_id" | "shade_color" | "text_on_image";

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
    mood: event.mood ?? "festive",
    focus_x: event.focus_x ?? 0.5,
    focus_y: event.focus_y ?? 0.5,
    front_image_id: event.front_image_id ?? null,
    shade_color: event.shade_color ?? "",
    text_on_image: event.text_on_image ?? "light",
  };
}

const texts = ["title_bn", "title_en", "intro_bn", "intro_en", "greeting_bn", "greeting_en"] as const;
const textNames: Record<(typeof texts)[number], string> = {
  title_bn: "name in Bangla",
  title_en: "name in English",
  intro_bn: "about the quiz in Bangla",
  intro_en: "about the quiz in English",
  greeting_bn: "greeting in Bangla",
  greeting_en: "greeting in English",
};

type Checked = Pick<EventForm, (typeof texts)[number] | "starts_on" | "day" | "theme" | "image_id">;

/** What keeps an event from being saved, said to the member, or nothing when it can be. */
export function formProblem(form: Checked): string | undefined {
  if (form.starts_on === "" || form.day === "") return "Pick the first and the last day.";
  if (form.starts_on > form.day) return "The event ends before it starts. Check the two days.";
  // A day the app has no drawing for needs a picture of its own.
  if (form.theme === "custom" && !form.image_id) return "Upload the picture of the day.";
  const empty = texts.filter((name) => form[name].trim() === "").map((name) => textNames[name]);
  return empty.length > 0 ? `Still empty: ${empty.join(", ")}.` : undefined;
}

/** An event can be saved when every text is there and it does not end before it starts. */
export function formIsComplete(form: Checked): boolean {
  return formProblem(form) === undefined;
}

export function formChanged(form: EventForm, event: AdminEvent): boolean {
  const saved = toForm(event);
  return (Object.keys(saved) as (keyof EventForm)[]).some((name) => saved[name] !== form[name]);
}

/** The year an event falls in, for the name of its badge: "২০২৭". */
export function bnYear(isoDay: string): string {
  return toBnDigits(isoDay.slice(0, 4));
}
