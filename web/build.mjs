// Writes the website to dist/: every page in Bangla and in English, the link pages,
// the fonts and the file Android reads to trust our links.
//
//   node build.mjs
//
// The values of site.json can be replaced from the environment, so a deploy sets the
// real e-mail address, Google client ID and signing certificate without touching the code:
// PUBLISHER, SUPPORT_EMAIL, SITE_URL, GOOGLE_CLIENT_ID, CERT_FINGERPRINTS (comma-separated).
import { cp, mkdir, readFile, rm, writeFile } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

import { linkPage, page } from "./src/layout.mjs";
import { pages } from "./src/pages.mjs";

const root = dirname(fileURLToPath(import.meta.url));
const dist = join(root, "dist");

/** site.json with the environment laid over it. */
export async function loadSite(env = process.env) {
  const site = JSON.parse(await readFile(join(root, "site.json"), "utf8"));
  const fromEnv = {
    publisher: env.PUBLISHER,
    support_email: env.SUPPORT_EMAIL,
    site_url: env.SITE_URL,
    google_client_id: env.GOOGLE_CLIENT_ID,
    cert_fingerprints: env.CERT_FINGERPRINTS?.split(",").map((print) => print.trim()).filter(Boolean),
  };
  for (const [key, value] of Object.entries(fromEnv)) {
    if (value !== undefined && value.length > 0) site[key] = value;
  }
  site.site_url = site.site_url.replace(/\/+$/, "");
  site.play_url = `https://play.google.com/store/apps/details?id=${site.android_package}`;
  return site;
}

/** What Android asks for before it opens our links in the app without a chooser. */
export function assetLinks(site) {
  return [
    {
      relation: ["delegate_permission/common.handle_all_urls"],
      target: { namespace: "android_app", package_name: site.android_package, sha256_cert_fingerprints: site.cert_fingerprints },
    },
  ];
}

async function write(path, text) {
  const file = join(dist, path);
  await mkdir(dirname(file), { recursive: true });
  await writeFile(file, text);
}

const fonts = [
  ["hind-siliguri", [400, 500, 600]],
  ["baloo-da-2", [700, 800]],
];

async function build() {
  const site = await loadSite();
  await rm(dist, { recursive: true, force: true });

  for (const entry of pages) {
    for (const lang of ["bn", "en"]) {
      const prefix = lang === "en" ? "en/" : "";
      const folder = entry.slug === "" ? "" : `${entry.slug}/`;
      await write(`${prefix}${folder}index.html`, page(site, entry, lang));
    }
  }
  // One page answers every link of a kind, such as /d/K7P4Q2. The web server sends them all here.
  for (const kind of ["d", "c", "f", "u"]) {
    await write(`${kind}/index.html`, linkPage(site, kind));
  }

  await cp(join(root, "static"), dist, { recursive: true });
  await cp(join(root, "src", "site.css"), join(dist, "site.css"));
  await cp(join(root, "src", "link.js"), join(dist, "link.js"));
  await cp(join(root, "src", "delete-account.js"), join(dist, "delete-account.js"));
  for (const [family, weights] of fonts) {
    for (const weight of weights) {
      for (const script of ["bengali", "latin"]) {
        const name = `${family}-${script}-${weight}-normal.woff2`;
        await cp(join(root, "node_modules", "@fontsource", family, "files", name), join(dist, "fonts", name));
      }
    }
  }

  await write(".well-known/assetlinks.json", JSON.stringify(assetLinks(site), null, 2) + "\n");
  await write("robots.txt", `User-agent: *\nDisallow: /d/\nDisallow: /c/\nDisallow: /f/\nDisallow: /u/\nSitemap: ${site.site_url}/sitemap.txt\n`);
  const listed = pages.filter((entry) => !entry.unlisted);
  await write(
    "sitemap.txt",
    listed.flatMap((entry) => ["", "en/"].map((prefix) => `${site.site_url}/${prefix}${entry.slug === "" ? "" : `${entry.slug}/`}`)).join("\n") + "\n",
  );
  console.log(`Wrote ${pages.length * 2 + 4} pages to dist/`);
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  await build();
}
