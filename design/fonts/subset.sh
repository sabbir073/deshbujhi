#!/bin/sh
# Cuts Anek Bangla down to the letters and weights the app uses. Run it in a Python container, see README.md.
set -e
pip install --quiet --root-user-action=ignore fonttools
cd /fonts
mkdir -p out

# Bengali, basic Latin, the danda, joiners, general punctuation, the taka sign, arrows and maths signs.
UNICODES="U+0020-007E,U+00A0-00FF,U+0964-0965,U+0980-09FF,U+200B-200D,U+2010-2026,U+2030,U+2039-203A,U+20B9,U+2190-2193,U+2212,U+25CC"

# One width is enough, and no text is lighter than 500.
fonttools varLib.instancer in/AnekBangla.ttf wdth=100 wght=500:800 -o /tmp/anek.ttf
# Every layout feature stays: Bangla conjuncts and vowel signs depend on them.
pyftsubset /tmp/anek.ttf --unicodes="$UNICODES" --layout-features='*' --no-hinting --desubroutinize \
    --drop-tables+=DSIG --output-file=out/anek_bangla.ttf
ls -l out
