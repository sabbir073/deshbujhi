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

const locales = { bn: "bn_BD", en: "en_US" };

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

function head({ site, lang, title, description, path, scripts = [] }) {
  const other = lang === "bn" ? "en" : "bn";
  return `<!doctype html>
<html lang="${lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${escapeHtml(title)}</title>
<meta name="description" content="${escapeHtml(description)}">
<link rel="canonical" href="${site.site_url}${path[lang]}">
<link rel="alternate" hreflang="${lang}" href="${site.site_url}${path[lang]}">
<link rel="alternate" hreflang="${other}" href="${site.site_url}${path[other]}">
<link rel="alternate" hreflang="x-default" href="${site.site_url}${path.bn}">
<meta property="og:site_name" content="${words[lang].name}">
<meta property="og:url" content="${site.site_url}${path[lang]}">
<meta property="og:locale" content="${locales[lang]}">
<meta property="og:locale:alternate" content="${locales[other]}">
<meta property="og:title" content="${escapeHtml(title)}">
<meta property="og:description" content="${escapeHtml(description)}">
<meta property="og:type" content="website">
<meta property="og:image" content="${site.site_url}/share.jpg">
<meta property="og:image:type" content="image/jpeg">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="${words[lang].name}">
<meta name="twitter:card" content="summary_large_image">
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
  ${otherHref ? `<a class="lang" href="${otherHref}" lang="${lang === "bn" ? "en" : "bn"}" hreflang="${lang === "bn" ? "en" : "bn"}">${w.other}</a>` : ""}
</header>`;
}

function footer(site, lang, open) {
  const w = words[lang];
  const links = footerLinks.map(([slug, key]) => `<a href="${href(slug, lang)}"${slug === open ? ' aria-current="page"' : ""}>${w[key]}</a>`).join("\n    ");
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
${footer(site, lang, entry.slug)}
</body>
</html>
`;
}
