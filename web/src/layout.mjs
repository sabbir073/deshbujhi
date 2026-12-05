// The frame every page shares: the head, the top bar and the footer.

const words = {
  bn: {
    name: "দেশ বুঝি",
    home: "হোম",
    privacy: "গোপনীয়তা নীতি",
    terms: "ব্যবহারের শর্ত",
    sources: "সূত্র ও দায়মুক্তি",
    contact: "যোগাযোগ",
    remove: "অ্যাকাউন্ট মুছুন",
    other: "English",
    independent: "স্বাধীন শিক্ষামূলক অ্যাপ · সরকারি নয়",
    skip: "মূল লেখায় যান",
    menu: "পাতাগুলো",
  },
  en: {
    name: "Desh Bujhi",
    home: "Home",
    privacy: "Privacy policy",
    terms: "Terms of use",
    sources: "Sources and disclaimer",
    contact: "Contact",
    remove: "Delete account",
    other: "বাংলা",
    independent: "Independent learning app · not a government app",
    skip: "Skip to the text",
    menu: "Pages",
  },
};

const footerLinks = [
  ["privacy", "privacy"],
  ["terms", "terms"],
  ["sources", "sources"],
  ["contact", "contact"],
  ["delete-account", "remove"],
];

/** Text that is safe between tags and inside a quoted attribute. */
export function escapeHtml(text) {
  return String(text).replace(/[&<>"]/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[char]);
}

/** The address of a page in a language: Bangla lives at the root, English under /en/. */
export function href(slug, lang) {
  return `${lang === "en" ? "/en" : ""}/${slug === "" ? "" : `${slug}/`}`;
}

function head({ site, lang, title, description, path, noindex, scripts = [] }) {
  const other = lang === "bn" ? "en" : "bn";
  return `<!doctype html>
<html lang="${lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${escapeHtml(title)}</title>
<meta name="description" content="${escapeHtml(description)}">
${noindex ? '<meta name="robots" content="noindex">' : `<link rel="canonical" href="${site.site_url}${path[lang]}">
<link rel="alternate" hreflang="${lang}" href="${site.site_url}${path[lang]}">
<link rel="alternate" hreflang="${other}" href="${site.site_url}${path[other]}">`}
<meta property="og:title" content="${escapeHtml(title)}">
<meta property="og:description" content="${escapeHtml(description)}">
<meta property="og:type" content="website">
<meta name="theme-color" content="#2a1b7a">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<link rel="preload" href="/fonts/hind-siliguri-bengali-400-normal.woff2" as="font" type="font/woff2" crossorigin>
<link rel="stylesheet" href="/site.css">
${scripts.join("\n")}
</head>`;
}

function topBar(lang, otherHref) {
  const w = words[lang];
  return `<a class="skip" href="#main">${w.skip}</a>
<header class="top">
  <a class="brand" href="${href("", lang)}">
    <img src="/mascot.svg" alt="" width="36" height="36">
    <span>${w.name}</span>
  </a>
  ${otherHref ? `<a class="lang" href="${otherHref}" lang="${lang === "bn" ? "en" : "bn"}">${w.other}</a>` : ""}
</header>`;
}

function footer(site, lang) {
  const w = words[lang];
  const links = footerLinks.map(([slug, key]) => `<a href="${href(slug, lang)}">${w[key]}</a>`).join("\n    ");
  return `<footer class="foot">
  <nav aria-label="${w.menu}">
    ${links}
  </nav>
  <p>${w.independent}</p>
  <p>© ${site.policy_date.slice(0, 4)} ${escapeHtml(site.publisher)}</p>
</footer>`;
}

/** One page of the site in one language. */
export function page(site, entry, lang) {
  const path = { bn: href(entry.slug, "bn"), en: href(entry.slug, "en") };
  const w = words[lang];
  const title = entry.slug === "" ? `${w.name} · ${entry.title[lang]}` : `${entry.title[lang]} · ${w.name}`;
  const scripts = (entry.scripts ?? []).map((script) => script(site));
  return `${head({ site, lang, title, description: entry.description[lang], path, scripts })}
<body class="${entry.wide ? "wide" : "text"}">
${topBar(lang, path[lang === "bn" ? "en" : "bn"])}
<main id="main">
${entry.body(site, lang)}
</main>
${footer(site, lang)}
</body>
</html>
`;
}

/**
 * The page behind a shared link. A phone with the app opens the link in the app and never
 * sees this page. Everyone else gets the code and the way to the app. link.js fills in
 * the words for the kind of link and the code from the address.
 */
export function linkPage(site, kind) {
  return `${head({
    site,
    lang: "bn",
    title: "দেশ বুঝি",
    description: "দেশ বুঝি অ্যাপে খেলার আমন্ত্রণ।",
    path: {},
    noindex: true,
    scripts: ['<script src="/link.js" defer></script>'],
  })}
<body class="link" data-kind="${kind}" data-play="${site.play_url}">
${topBar("bn", null)}
<main id="main">
  <section class="invite">
    <img src="/mascot.svg" alt="" width="96" height="96">
    <h1 id="invite-title">দেশ বুঝি-তে আমন্ত্রণ</h1>
    <p id="invite-title-en" lang="en" class="second">You are invited to Desh Bujhi</p>
    <p class="code" id="invite-code" aria-live="polite"></p>
    <p id="invite-how">অ্যাপটি খুলে কোডটি লিখুন।</p>
    <p id="invite-how-en" lang="en" class="second">Open the app and enter the code.</p>
    <a class="button" href="${site.play_url}">Google Play থেকে অ্যাপ নিন</a>
    <p lang="en" class="second">Get the app on Google Play</p>
  </section>
</main>
${footer(site, "bn")}
</body>
</html>
`;
}
