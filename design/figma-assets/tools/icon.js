// Builds the adaptive launcher icon layers from the Figma "Store & icon" page.
const fs = require("fs");
const path = require("path");
const svg2vd = require("svg2vectordrawable");

const RES = path.join(__dirname, "../../../android/app/src/main/res");

async function main() {
  const svg = fs.readFileSync(path.join(__dirname, "../svg/icon_adaptive_fg.svg"), "utf8");
  // The mascot is the first group inside the frame; the page fill, frame fill and safe-zone guide stay out.
  const start = svg.indexOf("<g id=\"Mascot");
  const end = svg.indexOf("<circle id=\"Safe zone\"") >= 0 ? svg.indexOf("<circle id=\"Safe zone\"") : svg.indexOf("<path id=\"Safe zone\"");
  if (start < 0 || end < 0) throw new Error("mascot or safe zone not found");
  const mascot = svg.slice(start, end);
  const fg = `<svg width="108" height="108" viewBox="0 0 216 216" fill="none" xmlns="http://www.w3.org/2000/svg">${mascot}</svg>`;
  const xml = await svg2vd(fg, { floatPrecision: 2, xmlTag: false });
  fs.writeFileSync(path.join(RES, "drawable/ic_launcher_foreground.xml"), xml.trim() + "\n");

  fs.writeFileSync(path.join(RES, "drawable/ic_launcher_background.xml"), `<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="216"
    android:viewportHeight="216">
    <path android:pathData="M0 0h216v216H0Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="30.86"
                android:startY="30.86"
                android:endX="185.14"
                android:endY="185.14"
                android:startColor="#FF6A4BFF"
                android:endColor="#FF2A1B7A" />
        </aapt:attr>
    </path>
</vector>
`);
}
main().catch((e) => { console.error(e); process.exit(1); });
