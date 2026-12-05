// Turns the SVG exports from Figma into Android vector drawables.
// Usage: node build.js   (run from design/figma-assets/tools)
const fs = require("fs");
const path = require("path");
const svg2vd = require("svg2vectordrawable");

const SRC = path.join(__dirname, "..");
const OUT = path.join(__dirname, "../../../android/core/designsystem/src/main/res/drawable");

// Returns the whole <g id="...">...</g> whose id matches, with nested groups balanced.
function group(svg, idPattern) {
  const open = new RegExp(`<g id="(${idPattern})"[^>]*>`).exec(svg);
  if (!open) return null;
  let depth = 1, i = open.index + open[0].length;
  const tag = /<g[\s>]|<\/g>/g;
  tag.lastIndex = i;
  let m;
  while ((m = tag.exec(svg))) {
    depth += m[0] === "</g>" ? -1 : 1;
    if (depth === 0) return { id: open[1], body: svg.slice(open.index, m.index + 4) };
  }
  return null;
}

// Keeps only the definitions the body points at.
function defsFor(svg, body) {
  const defs = /<defs>([\s\S]*?)<\/defs>/.exec(svg);
  if (!defs) return "";
  const used = new Set([...body.matchAll(/url\(#([^)]+)\)/g)].map((m) => m[1]));
  const kept = [...defs[1].matchAll(/<(clipPath|linearGradient|radialGradient|mask) id="([^"]+)"[\s\S]*?<\/\1>/g)]
    .filter((m) => used.has(m[2]))
    .map((m) => m[0]);
  return kept.length ? `<defs>${kept.join("")}</defs>` : "";
}

function standalone(body, defs, x, y, w, h) {
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" fill="none" xmlns="http://www.w3.org/2000/svg">` +
    `<g transform="translate(${-x} ${-y})">${body}</g>${defs}</svg>`;
}

async function write(name, svg) {
  const xml = await svg2vd(svg, { floatPrecision: 2, xmlTag: false });
  fs.writeFileSync(path.join(OUT, `${name}.xml`), xml.trim() + "\n");
}

async function main() {
  let count = 0;

  // Mascot poses, avatars and topic art were exported one symbol per file.
  for (const file of fs.readdirSync(path.join(SRC, "svg"))) {
    const svg = fs.readFileSync(path.join(SRC, "svg", file), "utf8");
    const base = file.replace(".svg", "");
    const size = /width="(\d+)" height="(\d+)"/.exec(svg);
    let g = null, name = base;
    if (base.startsWith("mascot_")) g = group(svg, "Pose=[^\"]+");
    else if (base.startsWith("avatar_")) g = group(svg, "Person=[^\"]+");
    else if (base.startsWith("topic_")) { g = group(svg, "Topic=[^\"]+"); name = "art_" + base; }
    else if (base === "google_logo") { g = group(svg, "Google logo"); name = "ic_google"; }
    // Event badges and backdrops were exported one picture per file.
    else if (base.startsWith("event_") || base.startsWith("league_")) { await write(base, svg); count++; continue; }
    else continue;
    if (!g) throw new Error("no group in " + file);
    await write(name, standalone(g.body, defsFor(svg, g.body), 0, 0, size[1], size[2]));
    count++;
  }

  // Icons sit on a 44px grid, 16 per row, in the order of the Figma frame.
  const icons = fs.readFileSync(path.join(SRC, "icons_sheet.svg"), "utf8");
  const iconGroups = [...icons.matchAll(/<g id="(icon\/[^"]+)"/g)].map((m) => m[1]);
  for (let i = 0; i < iconGroups.length; i++) {
    const g = group(icons, iconGroups[i].replace("/", "\/"));
    const x = 24 + 44 * (i % 16), y = 24 + 44 * Math.floor(i / 16);
    const name = "ic_" + iconGroups[i].slice(5);
    const body = g.body.replace(/fill="#1B1640"/g, 'fill="#000000"').replace(/stroke="#1B1640"/g, 'stroke="#000000"');
    await write(name, standalone(body, defsFor(icons, body), x, y, 24, 24));
    count++;
  }

  // Level art: two rows of ten, 160px apart.
  const levels = fs.readFileSync(path.join(SRC, "levels_sheet.svg"), "utf8");
  for (let n = 1; n <= 20; n++) {
    const g = group(levels, `Level=${n}`);
    const x = 24 + 160 * ((n - 1) % 10), y = n <= 10 ? 24 : 224;
    await write(`art_level_${String(n).padStart(2, "0")}`, standalone(g.body, defsFor(levels, g.body), x, y, 120, 120));
    count++;
  }
  console.log("wrote", count, "drawables to", OUT);
}

main().catch((e) => { console.error(e); process.exit(1); });
