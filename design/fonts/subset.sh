set -e
pip install -q fonttools brotli >/dev/null 2>&1
BN="U+0020-007E,U+00A0,U+00D7,U+0964,U+0965,U+0980-09FF,U+200C,U+200D,U+2013,U+2014,U+2018,U+2019,U+201C,U+201D,U+2022,U+2026,U+20B9,U+25CC"
LATIN="U+0020-007E,U+00A0,U+00D7,U+2013,U+2014,U+2018,U+2019,U+201C,U+201D,U+2022,U+2026"
cd /fonts
# Baloo Da 2: keep only the Bold to ExtraBold range of the variable font.
fonttools varLib.instancer in/BalooDa2.ttf wght=700:800 -o /tmp/baloo.ttf -q
pyftsubset /tmp/baloo.ttf --unicodes="$BN" --layout-features='*' --no-hinting --desubroutinize --output-file=out/baloo_da_2.ttf
for w in Regular Medium SemiBold; do
  lw=$(echo $w | tr 'A-Z' 'a-z')
  pyftsubset in/HindSiliguri-$w.ttf --unicodes="$BN" --layout-features='*' --no-hinting --desubroutinize --output-file=out/hind_siliguri_$lw.ttf
done
fonttools varLib.instancer in/Nunito.ttf wght=700 -o /tmp/nunito.ttf -q
pyftsubset /tmp/nunito.ttf --unicodes="$LATIN" --layout-features='kern,liga,tnum,lnum' --no-hinting --desubroutinize --output-file=out/nunito_bold.ttf
ls -la out
