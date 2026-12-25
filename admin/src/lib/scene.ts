import type { Schemas } from "./api/client";
import type { EventForm, EventTheme } from "./events";
import { themeLook } from "./events";
import { inkOn } from "./pictures";

export type EventMood = Schemas["EventMood"];
export type TextOnImage = Schemas["TextOnImage"];

/** How the scene of a day is drawn on its picture. */
export type Scene = Required<Pick<EventForm, "mood" | "focus_x" | "focus_y" | "shade_color" | "text_on_image">>;

/** The mood a kind of day starts with. */
export function usualMood(theme: EventTheme): EventMood {
  return themeLook(theme).calm ? "calm" : "festive";
}

/** The mood after another kind of day is picked. A mood the member chose against the usual one stays. */
export function moodAfter(mood: EventMood, from: EventTheme, to: EventTheme): EventMood {
  return mood === usualMood(from) ? usualMood(to) : mood;
}

/** A place on a picture as the server keeps it: from 0 to 1, in steps of a hundredth. */
export function focusAt(offset: number, size: number): number {
  if (size <= 0) return 0.5;
  return Math.round(Math.min(1, Math.max(0, offset / size)) * 100) / 100;
}

/** A share of one colour in another, both like "#1f7a4d". */
function mix(colour: string, share: number, other: string): string {
  const part = (at: number) => {
    const value = parseInt(colour.slice(at, at + 2), 16) * share + parseInt(other.slice(at, at + 2), 16) * (1 - share);
    return Math.round(value).toString(16).padStart(2, "0");
  };
  return `#${part(1)}${part(3)}${part(5)}`;
}

/** The shade behind the texts: the chosen one, or a dark or light tone of the colour of the day. */
export function shadeOf(accent: string, shade: string, text: TextOnImage): string {
  if (shade) return shade;
  return text === "dark" ? mix(accent, 0.15, "#ffffff") : mix(accent, 0.45, "#000000");
}

/** Said when the chosen shade works against the texts on it. */
export function shadeProblem(shade: string, text: TextOnImage): string | undefined {
  if (!shade) return undefined;
  const wantsLightText = inkOn(shade) === "#ffffff";
  if (wantsLightText && text === "dark") return "Dark texts are hard to read on this dark shade. Pick a lighter shade or light texts.";
  if (!wantsLightText && text === "light") return "Light texts are hard to read on this light shade. Pick a darker shade or dark texts.";
  return undefined;
}

/** A small copy of a picture: four numbers from 0 to 255 for every pixel, row by row. */
export type Sample = { width: number; height: number; data: ArrayLike<number> };

/** The shape of the scene on the home screen, width by height. */
const sceneShape = 255 / 290;

/**
 * Where the crop of one side stands, from 0 (its start) to 1 (its end). As in the app, the focus
 * comes as near to the middle as the picture allows. `share` is how much of the side stays visible.
 */
function cropPlace(focus: number, share: number): number {
  if (share >= 1) return 0.5;
  return Math.min(1, Math.max(0, (focus - share / 2) / (1 - share)));
}

/** The crop of a picture around its focus, for a picture of the given shape (width by height). */
export function cropAt(shape: number, focusX: number, focusY: number): { x: number; y: number } {
  return { x: cropPlace(focusX, sceneShape / shape), y: cropPlace(focusY, shape / sceneShape) };
}

/** The texts stand on this part of the scene, from its top. */
const textPart = 0.45;

/** The texts that read best on a picture: dark ones only when the part under them is really bright. */
export function suggestText({ width, height, data }: Sample, focusX: number, focusY: number): TextOnImage {
  // The part of the picture that is left when it is cropped to the scene around the focus.
  const cropWidth = Math.min(width, height * sceneShape);
  const cropHeight = Math.min(height, width / sceneShape);
  const place = cropAt(width / height, focusX, focusY);
  const left = Math.floor((width - cropWidth) * place.x);
  const top = Math.floor((height - cropHeight) * place.y);
  const right = Math.min(width, Math.max(left + 1, Math.ceil(left + cropWidth)));
  const bottom = Math.min(height, Math.max(top + 1, Math.ceil(top + cropHeight * textPart)));

  const linear = (value: number) => (value / 255) ** 2.2;
  let sum = 0;
  for (let y = top; y < bottom; y++) {
    for (let x = left; x < right; x++) {
      const at = (y * width + x) * 4;
      sum += 0.2126 * linear(data[at]!) + 0.7152 * linear(data[at + 1]!) + 0.0722 * linear(data[at + 2]!);
    }
  }
  return sum / ((right - left) * (bottom - top)) > 0.5 ? "dark" : "light";
}

/** Reads a small copy of a picture on the page, or nothing when the browser does not allow it. */
export function samplePicture(picture: HTMLImageElement): Sample | undefined {
  const longest = Math.max(picture.naturalWidth, picture.naturalHeight);
  if (longest === 0) return undefined;
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round((picture.naturalWidth / longest) * 64));
  canvas.height = Math.max(1, Math.round((picture.naturalHeight / longest) * 64));
  const context = canvas.getContext("2d");
  if (!context) return undefined;
  try {
    context.drawImage(picture, 0, 0, canvas.width, canvas.height);
    return context.getImageData(0, 0, canvas.width, canvas.height);
  } catch {
    return undefined;
  }
}
