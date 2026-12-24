/** The longest side a picture keeps. A phone screen needs no more, and the file stays small. */
const longestSide = 1440;
/** The server takes no more than this. */
const maxBytes = 900 * 1024;

export class PictureError extends Error {}

/** The size a picture is drawn at so that its longest side fits. A small picture is never blown up. */
export function fittedSize(width: number, height: number, longest = longestSide): { width: number; height: number } {
  const scale = Math.min(1, longest / Math.max(width, height));
  return { width: Math.max(1, Math.round(width * scale)), height: Math.max(1, Math.round(height * scale)) };
}

/**
 * Scales a picture down in the browser and saves it as WebP, which keeps a see-through
 * background. A member can so pick a photo of any size straight from a camera or a designer.
 */
export async function shrinkPicture(file: File): Promise<File> {
  if (!/^image\/(png|jpeg|webp)$/.test(file.type)) throw new PictureError("Choose a PNG, JPEG or WebP picture.");
  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file);
  } catch {
    throw new PictureError("This picture cannot be read. Save it again as PNG or JPEG.");
  }
  const size = fittedSize(bitmap.width, bitmap.height);
  const canvas = document.createElement("canvas");
  canvas.width = size.width;
  canvas.height = size.height;
  canvas.getContext("2d")!.drawImage(bitmap, 0, 0, size.width, size.height);
  bitmap.close();

  // Each try packs harder, until the picture fits.
  for (const quality of [0.86, 0.72, 0.56, 0.4]) {
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, "image/webp", quality));
    if (blob && blob.size <= maxBytes) return new File([blob], "picture.webp", { type: blob.type });
  }
  throw new PictureError("This picture is too detailed to make small enough. Try a simpler one.");
}

/** The colours a member may type: "#1F7A4D" is kept as "#1f7a4d", anything else is not a colour. */
export function cleanColour(typed: string): string | undefined {
  const colour = typed.trim().toLowerCase();
  return /^#[0-9a-f]{6}$/.test(colour) ? colour : undefined;
}

/** White or dark ink, whichever reads better on a colour. */
export function inkOn(colour: string): "#ffffff" | "#14103a" {
  const channel = (at: number) => {
    const value = parseInt(colour.slice(at, at + 2), 16) / 255;
    return value <= 0.03928 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
  };
  const light = 0.2126 * channel(1) + 0.7152 * channel(3) + 0.0722 * channel(5);
  // The contrast of white against the colour, by the WCAG formula.
  return 1.05 / (light + 0.05) >= 4.5 ? "#ffffff" : "#14103a";
}
