// Writes the privacy policy and the terms of use into the Android app, so the app can show
// them on its own screens in the language it runs in. The words come from src/pages.mjs,
// the same ones the website shows, with the values of site.json.
//
//   node app-legal.mjs
//
// Run it after the policy, the terms or site.json change. A test fails while the copies
// in the app differ from the website.
import { mkdir, writeFile } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

import { loadSite } from "./build.mjs";
import { pages } from "./src/pages.mjs";

const root = dirname(fileURLToPath(import.meta.url));

/** Where Android looks: Bangla is the app's own language, English sits in the "en" folder. */
export const appResources = join(root, "..", "android", "feature", "settings", "src", "main", "res");

const folders = { bn: "raw", en: "raw-en" };

/**
 * The body of a page as the app shows it. Links to other pages of the website become plain
 * text, because the app has its own screens for them; mail links stay.
 */
export function forApp(html) {
  return html
    .replace(/<a href="(?!mailto:)[^"]*">([\s\S]*?)<\/a>/g, "$1")
    .replace(/ class="[^"]*"/g, "")
    .trim();
}

/** Every file the app needs, as [path under res, text]. */
export function appLegal(site) {
  const files = [];
  for (const slug of ["privacy", "terms"]) {
    const entry = pages.find((page) => page.slug === slug);
    for (const lang of ["bn", "en"]) {
      files.push([join(folders[lang], `legal_${slug}.html`), `${forApp(entry.body(site, lang))}\n`]);
    }
  }
  return files;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  // The copies in the app never depend on the machine that wrote them.
  const site = await loadSite({});
  for (const [path, text] of appLegal(site)) {
    const file = join(appResources, path);
    await mkdir(dirname(file), { recursive: true });
    await writeFile(file, text);
  }
}
