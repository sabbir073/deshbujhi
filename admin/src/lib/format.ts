// Numbers are shown in Bangla digits, as in the app. Times follow the Dhaka clock,
// wherever the team member sits.

const DHAKA = "Asia/Dhaka";
const DAY_MS = 24 * 60 * 60 * 1000;

const bnNumber = new Intl.NumberFormat("bn-BD");
const bnDigits = "০১২৩৪৫৬৭৮৯";

/** 12480 becomes "১২,৪৮০". */
export function bn(value: number): string {
  return bnNumber.format(value);
}

/** Turns the digits of a text into Bangla digits and leaves the rest alone. */
export function toBnDigits(text: string): string {
  return text.replace(/\d/g, (digit) => bnDigits.charAt(Number(digit)));
}

/** 64 becomes "৬৪%". */
export function bnPercent(value: number): string {
  return `${bn(value)}%`;
}

/** A change against an earlier value, with its sign: "+৮%" or "−২%". */
export function bnChange(value: number): string {
  const sign = value < 0 ? "−" : "+";
  return `${sign}${bn(Math.abs(value))}%`;
}

/** "2026-12-04" becomes "Friday 4 December". */
export function longDay(isoDay: string): string {
  return new Intl.DateTimeFormat("en-GB", {
    weekday: "long",
    day: "numeric",
    month: "long",
    timeZone: "UTC",
  }).format(new Date(`${isoDay}T00:00:00Z`));
}

/** "2026-11-22" becomes "22 Nov". */
export function shortDay(isoDay: string): string {
  return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", timeZone: "UTC" }).format(
    new Date(`${isoDay}T00:00:00Z`),
  );
}

/** "2026-12-01" becomes "১ ডিসেম্বর ২০২৬". */
export function bnDay(isoDay: string): string {
  return new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" })
    .format(new Date(`${isoDay}T00:00:00Z`))
    .replace(",", "");
}

/** The Dhaka calendar day of a moment, as "2026-12-04". */
export function dhakaDay(moment: Date): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: DHAKA }).format(moment);
}

/** How many Dhaka calendar days lie between a moment and now. Today is 0. */
function daysAgo(moment: Date, now: Date): number {
  const then = Date.parse(`${dhakaDay(moment)}T00:00:00Z`);
  const today = Date.parse(`${dhakaDay(now)}T00:00:00Z`);
  return Math.round((today - then) / DAY_MS);
}

/** The time of an audit entry, as the log shows it: "আজ ১০:৪২", "গতকাল ২১:০৩", "২ ডিসে ১০:৪২". */
export function auditWhen(iso: string, now: Date = new Date()): string {
  const moment = new Date(iso);
  const time = new Intl.DateTimeFormat("bn-BD", {
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
    timeZone: DHAKA,
  }).format(moment);

  const days = daysAgo(moment, now);
  if (days === 0) return `আজ ${time}`;
  if (days === 1) return `গতকাল ${time}`;

  const day = new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "short", timeZone: DHAKA }).format(moment);
  return `${day} ${time}`;
}

/** How long ago a player was last seen, as the list of players says it: "২ মিনিট আগে", "১ ঘণ্টা আগে", "আজ", "গতকাল", "৯ দিন আগে". */
export function bnAgo(iso: string, now: Date = new Date()): string {
  const moment = new Date(iso);
  const minutes = Math.floor((now.getTime() - moment.getTime()) / 60_000);
  if (minutes < 1) return "এইমাত্র";
  if (minutes < 60) return `${bn(minutes)} মিনিট আগে`;
  if (minutes < 6 * 60) return `${bn(Math.floor(minutes / 60))} ঘণ্টা আগে`;

  const days = daysAgo(moment, now);
  if (days === 0) return "আজ";
  if (days === 1) return "গতকাল";
  return `${bn(days)} দিন আগে`;
}

/** How long ago something happened: "Just now", "12 min ago", "1 h ago", "Yesterday", "3 days ago". */
export function ago(iso: string, now: Date = new Date()): string {
  const moment = new Date(iso);
  const minutes = Math.floor((now.getTime() - moment.getTime()) / 60_000);
  if (minutes < 1) return "Just now";
  if (minutes < 60) return `${minutes} min ago`;

  const days = daysAgo(moment, now);
  if (days === 0 || minutes < 12 * 60) return `${Math.floor(minutes / 60)} h ago`;
  if (days === 1) return "Yesterday";
  if (days < 30) return `${days} days ago`;
  return new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", year: "numeric", timeZone: DHAKA }).format(
    moment,
  );
}

/** How long something has waited, in few letters: "12 min", "3 h", "2 d". */
export function shortAge(iso: string, now: Date = new Date()): string {
  const minutes = Math.max(0, Math.floor((now.getTime() - new Date(iso).getTime()) / 60_000));
  if (minutes < 60) return `${minutes} min`;
  if (minutes < 24 * 60) return `${Math.floor(minutes / 60)} h`;
  return `${Math.floor(minutes / (24 * 60))} d`;
}

/** How long something has waited, in words: "under a minute", "12 minutes", "1 hour", "2 days". */
export function longAge(iso: string, now: Date = new Date()): string {
  const [count, unit] = shortAge(iso, now).split(" ") as [string, string];
  if (count === "0") return "under a minute";
  const word = { min: "minute", h: "hour", d: "day" }[unit] ?? unit;
  return `${count} ${word}${count === "1" ? "" : "s"}`;
}

/** The Dhaka day of a moment without the year: "২ ডিসেম্বর". */
export function bnDayOfMoment(iso: string): string {
  return new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "long", timeZone: DHAKA }).format(new Date(iso));
}

/** An hour of the day as people say it in Bangla: 20 becomes "রাত ৮টা". */
export function hourLabel(hour: number): string {
  let part = "রাত";
  if (hour >= 4 && hour < 6) part = "ভোর";
  else if (hour >= 6 && hour < 12) part = "সকাল";
  else if (hour >= 12 && hour < 15) part = "দুপুর";
  else if (hour >= 15 && hour < 18) part = "বিকেল";
  else if (hour >= 18 && hour < 20) part = "সন্ধ্যা";
  return `${part} ${bn(hour % 12 || 12)}টা`;
}

/** The first letter of a name, for the round avatar. */
export function initial(name: string): string {
  return name.trim().charAt(0).toUpperCase() || "?";
}
