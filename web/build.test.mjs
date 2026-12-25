import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import { test } from "node:test";

import { appResources } from "./app-legal.mjs";
import { assetLinks, loadSite } from "./build.mjs";
import { escapeHtml, href, page } from "./src/layout.mjs";
import { pages } from "./src/pages.mjs";

test("the environment replaces the values of site.json", async () => {
  const site = await loadSite({ SUPPORT_EMAIL: "help@example.org", SITE_URL: "https://example.org/", CERT_FINGERPRINTS: "AA:BB, CC:DD" });
  assert.equal(site.support_email, "help@example.org");
  assert.equal(site.site_url, "https://example.org");
  assert.deepEqual(site.cert_fingerprints, ["AA:BB", "CC:DD"]);
  assert.equal(site.play_url, `https://play.google.com/store/apps/details?id=${site.android_package}`);
});

test("an empty value in the environment keeps site.json", async () => {
  const site = await loadSite({ PUBLISHER: "" });
  assert.notEqual(site.publisher, "");
});

test("the asset links name the app and its certificates", async () => {
  const site = await loadSite({ CERT_FINGERPRINTS: "AA:BB" });
  const [link] = assetLinks(site);
  assert.equal(link.target.package_name, site.android_package);
  assert.deepEqual(link.target.sha256_cert_fingerprints, ["AA:BB"]);
});

test("Bangla lives at the root and English under /en/", () => {
  assert.equal(href("", "bn"), "/");
  assert.equal(href("", "en"), "/en/");
  assert.equal(href("privacy", "bn"), "/privacy/");
  assert.equal(href("privacy", "en"), "/en/privacy/");
});

test("text is escaped for HTML", () => {
  assert.equal(escapeHtml('<a href="x">&</a>'), "&lt;a href=&quot;x&quot;&gt;&amp;&lt;/a&gt;");
});

test("every page renders in both languages", async () => {
  const site = await loadSite({});
  for (const entry of pages) {
    for (const lang of ["bn", "en"]) {
      const html = page(site, entry, lang);
      assert.match(html, new RegExp(`<html lang="${lang}">`));
      assert.match(html, /<h1>/);
      assert.doesNotMatch(html, /undefined|\[object/);
    }
  }
});

test("the delete page offers Google sign-in only when a client ID is set", async () => {
  const entry = pages.find((candidate) => candidate.slug === "delete-account");
  const without = page(await loadSite({}), entry, "en");
  assert.doesNotMatch(without, /accounts\.google\.com/);
  assert.match(without, /two ways/);
  assert.doesNotMatch(without, /On this page|\b3\. By/);
  assert.match(page(await loadSite({}), entry, "bn"), /দুটি উপায়[^]*২\. ইমেইল করে/);
  const withId = page(await loadSite({ GOOGLE_CLIENT_ID: "123.apps.googleusercontent.com" }), entry, "en");
  assert.match(withId, /three ways[^]*2\. On this page[^]*3\. By e-mail/);
  assert.match(withId, /accounts\.google\.com\/gsi\/client/);
  assert.match(withId, /data-client-id="123\.apps\.googleusercontent\.com"/);
});

test("a shared page shows its own name, address and a picture that exists", async () => {
  const site = await loadSite({ SITE_URL: "https://example.org/" });
  const html = page(site, pages.find((entry) => entry.slug === "terms"), "en");
  assert.match(html, /og:url" content="https:\/\/example\.org\/en\/terms\/"/);
  assert.match(html, /og:locale" content="en_US"/);
  assert.match(html, /hreflang="x-default" href="https:\/\/example\.org\/terms\/"/);
  assert.match(html, /<a href="\/en\/terms\/" aria-current="page">/);
  assert.match(html, /og:image" content="https:\/\/example\.org\/share\.jpg"/);
  assert.ok(existsSync(new URL("./static/share.jpg", import.meta.url)));
});

// The website is also built where the source of the app is not, such as on the server.
const withoutApp = existsSync(appResources) ? false : "the source of the app is not here";

test("the app carries the same privacy policy and terms as the website", { skip: withoutApp }, async () => {
  const { appLegal, forApp } = await import("./app-legal.mjs");
  const { readFile } = await import("node:fs/promises");
  const { join } = await import("node:path");
  for (const [path, text] of appLegal(await loadSite({}))) {
    const inApp = await readFile(join(appResources, path), "utf8");
    assert.equal(inApp, text, `${path} is out of date: run "node app-legal.mjs" in web/`);
  }
  assert.equal(forApp('<p class="dated">See <a href="/terms/">the terms</a> or <a href="mailto:a@b.c">a@b.c</a></p>'),
    '<p>See the terms or <a href="mailto:a@b.c">a@b.c</a></p>');
});
