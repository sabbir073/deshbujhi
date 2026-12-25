# Fonts

The app and the share cards of the server use one open font: Noto Serif Bengali from
[google/fonts](https://github.com/google/fonts/tree/main/ofl/notoserifbengali), under the
SIL Open Font License 1.1 (`OFL.txt`). It is a variable font, so one file serves every
weight from 400 to 700. Its letters look like those of newspapers and school books.

The fonts of lipighor.com may not be handed out with an app: their terms forbid passing
the font files on. Ask them for written permission before using one.

To cut the original file down, in an empty folder:

```sh
npm install subset-font fontkit
node subset.mjs NotoSerifBengali.ttf noto_serif_bengali.ttf
```

Copy the result to `android/core/designsystem/src/main/res/font/` and to
`backend/internal/sharecard/art/`. The original is 980 KB, the result about 391 KB.
