# Fonts

The app bundles one open font (SIL Open Font License 1.1): Anek Bangla from
[google/fonts](https://github.com/google/fonts/tree/main/ofl/anekbangla). It is a
variable font, so one file serves every weight from 500 to 800.

To keep the app small the font is cut down to Bengali, basic Latin and the symbols
the app uses. `subset.sh` does this with fonttools. Put the original file in
`in/AnekBangla.ttf` next to the script and run:

```sh
docker run --rm -v "$PWD:/fonts" python:3.13-alpine sh /fonts/subset.sh
```

Copy `out/anek_bangla.ttf` to `android/core/designsystem/src/main/res/font/`.
The original is 1.3 MB, the subset about 400 KB.
