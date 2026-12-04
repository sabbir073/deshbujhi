# Fonts

The app bundles three open fonts (SIL Open Font License 1.1) from
[google/fonts](https://github.com/google/fonts/tree/main/ofl):

| Font | Used for | Files in the app |
|---|---|---|
| Baloo Da 2 | display, titles, labels, numbers | `baloo_da_2.ttf` (variable, weights 700 to 800) |
| Hind Siliguri | body text | regular, medium, semibold |
| Nunito | Latin labels | bold |

To keep the app small the fonts are cut down to Bengali, basic Latin and the
punctuation the app uses. `subset.sh` does this with fonttools. Put the original
files from google/fonts in `in/` next to the script and run:

```sh
docker run --rm -v "$PWD:/fonts" python:3.13-alpine sh /fonts/subset.sh
```

Copy the files from `out/` to `android/core/designsystem/src/main/res/font/`.
The originals are about 1.5 MB together, the subsets about 650 KB.
