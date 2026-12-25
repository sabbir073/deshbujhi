// Draws the pictures behind the share cards: the sky and landmark of every level, the white
// panel and the name of the app. The API writes the words of a share into the panel.
//
//   node backend/tools/sharecard/render.mjs <folder with scene_01.svg to scene_20.svg>
//
// Needs Chrome; set CHROME to its path. Run it again only when the scenes or the layout change,
// and keep the numbers in step with backend/internal/sharecard/layout.go.
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "../../..");
const scenes = resolve(process.argv[2]);
const chrome = process.env.CHROME ?? "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = join(root, "backend/internal/sharecard/art");
const work = mkdtempSync(join(tmpdir(), "sharecard-"));

const font = pathToFileURL(join(root, "android/core/designsystem/src/main/res/font/noto_serif_bengali.ttf"));
const mascot = pathToFileURL(join(root, "web/static/mascot.svg"));

const formats = {
  // The picture a chat or social app shows next to a link.
  wide: { width: 1200, height: 630, sun: { x: 942, y: 400, scale: 1.55 }, panel: { x: 48, y: 48, w: 640, h: 534 } },
  // The picture a player sends or posts.
  square: { width: 1080, height: 1080, sun: { x: 540, y: 372, scale: 1.7 }, panel: { x: 56, y: 560, w: 968, h: 464 } },
};

/** The parts of a scene that are drawn again at another width: the sky colours and the landmark. */
function parts(svg) {
  const sky = svg.match(/<rect width="412" height="404" fill="(#\w+)"/)[1];
  const rings = [...svg.matchAll(/<circle cx="206" cy="290" r="([\d.]+)" fill="(#\w+)"\/>/g)].map((m) => ({ r: +m[1], fill: m[2] }));
  const far = svg.match(/<rect y="358" width="412" height="50" fill="(#\w+)"/)[1];
  const landmark = svg.match(/<g transform="translate\(206 372\) scale\([\d.]+\)">[\s\S]*?<\/g>/)[0];
  const near = svg.match(/<path d="M0 378Q[^"]*" fill="(#\w+)"/)[1];
  return { sky, rings, far, landmark, near };
}

function drawing(scene, { width, height, sun, panel }) {
  const { sky, rings, far, landmark, near } = scene;
  // Scene units: the sun stands at 206,290 and the ground at 372.
  const left = 206 - sun.x / sun.scale;
  const top = 290 - sun.y / sun.scale;
  const right = left + width / sun.scale;
  const bottom = top + height / sun.scale;
  const crowns = [14, 22, 30, 18, 26];
  const trees = [];
  for (let i = Math.floor(left / 30) - 1; i * 30 < right + 30; i++) {
    const r = crowns[((i % 5) + 5) % 5];
    trees.push(`<circle cx="${i * 30 - 4}" cy="${360 - r * 0.4}" r="${r}" fill="${far}"/>`);
  }
  const hill = `M${left} 380Q${(left + 206) / 2} 366 206 378T${right} 372V${bottom}H${left}Z`;
  return `<!doctype html><meta charset="utf-8"><style>
@font-face{font-family:Noto;src:url("${font}");font-weight:400 700}
*{margin:0;box-sizing:border-box}body{width:${width}px;height:${height}px;overflow:hidden;position:relative}
svg.scene{position:absolute;inset:0}
.panel{position:absolute;left:${panel.x}px;top:${panel.y}px;width:${panel.w}px;height:${panel.h}px;background:#fff;border-radius:40px}
.brand{position:absolute;left:36px;bottom:26px;display:flex;align-items:center;gap:12px;font:700 32px/1 Noto;color:#4b32d6}
.brand img{width:52px;height:52px;border-radius:50%}
</style><svg class="scene" xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="${left} ${top} ${right - left} ${bottom - top}">
<rect x="${left}" y="${top}" width="${right - left}" height="${bottom - top}" fill="${sky}"/>
${rings.map((ring) => `<circle cx="206" cy="290" r="${ring.r}" fill="${ring.fill}"/>`).join("")}
${trees.join("")}<rect x="${left}" y="358" width="${right - left}" height="60" fill="${far}"/>
${landmark}<path d="${hill}" fill="${near}"/></svg>
<div class="panel"><div class="brand"><img src="${mascot}" alt=""><span>দেশ বুঝি</span></div></div>`;
}

/** Saves the page as a picture of that size. */
function photograph(page, width, height, name) {
  execFileSync(chrome, [
    "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
    "--allow-file-access-from-files", "--virtual-time-budget=2000", `--user-data-dir=${join(work, "profile")}`,
    `--window-size=${width},${height}`, `--screenshot=${join(out, name)}`, pathToFileURL(page).href,
  ], { stdio: "ignore" });
}

for (let level = 1; level <= 20; level++) {
  const number = String(level).padStart(2, "0");
  const scene = parts(readFileSync(join(scenes, `scene_${number}.svg`), "utf8"));
  for (const [name, format] of Object.entries(formats)) {
    const page = join(work, `${name}_${number}.html`);
    writeFileSync(page, drawing(scene, format));
    photograph(page, format.width, format.height, `${name}_${number}.png`);
  }
}

for (const avatar of ["rafi", "nusrat", "ayesha", "tanvir", "mitu", "karim", "sadia", "jahid"]) {
  const picture = pathToFileURL(join(root, `design/figma-assets/svg/avatar_${avatar}.svg`));
  const page = join(work, `avatar_${avatar}.html`);
  writeFileSync(page, `<style>*{margin:0}img{display:block;width:600px;height:600px}</style><img src="${picture}">`);
  photograph(page, 600, 600, `avatar_${avatar}.png`);
}
