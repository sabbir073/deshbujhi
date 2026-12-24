/** The folder the panel lives under, such as "/admin" when it shares an address with the website. */
export const basePath = process.env.NEXT_PUBLIC_BASE_PATH ?? "";

/** The address of a file in public/. Next adds the folder to pages and links, but not to pictures. */
export function asset(path: string): string {
  return `${basePath}${path}`;
}
