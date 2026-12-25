// Cuts Noto Serif Bengali down to the width and weights the app uses. See README.md.
import { readFileSync, writeFileSync } from "node:fs";
import { create } from "fontkit";
import subset from "subset-font";

const [source, target] = process.argv.slice(2);
const font = readFileSync(source);

// Every letter stays. One width is enough, and no text is lighter than 400 or bolder than 700.
const letters = create(font).characterSet.map((code) => String.fromCodePoint(code)).join("");
const cut = await subset(font, letters, {
  targetFormat: "sfnt",
  variationAxes: { wdth: 100, wght: { min: 400, max: 700 } },
});
writeFileSync(target, cut);
console.log(`${font.length} -> ${cut.length} bytes`);
