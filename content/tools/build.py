"""Turns a level draft (drafts/levelNN.py) into the files an editor imports.

    python3 tools/build.py drafts/level02.py

writes levels/NN/questions.csv, spare.csv, sources.csv, sources.sql and level.json.
"""
import csv, json, os, random, sys
from datetime import date

ns = {}
exec(open(sys.argv[1], encoding="utf-8").read(), ns)
Q, SOURCES, SPARE = ns["Q"], ns["SOURCES"], ns.get("SPARE_PROMPTS", [])
LEVEL = ns["LEVEL"]
level, subject = LEVEL["number"], LEVEL["subject"]
out_dir = os.path.join(os.path.dirname(__file__), "..", "levels", f"{level:02d}")
os.makedirs(out_dir, exist_ok=True)

digits = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")
def numval(t):
    t = t.translate(digits).replace("+", "").replace("½", ".5").strip()
    try: return float(t.split()[0].replace(",", ""))
    except Exception: return None

def subject_of(src, ref):
    for marker, key in ns.get("SUBJECT_BY_REF", {}).items():
        if marker in ref:
            return key
    return ns.get("SUBJECT_BY_SOURCE", {}).get(src, subject)

rng = random.Random(f"level-{level}")
header = ["level","type","question","option_a","option_b","option_c","option_d","option_e","option_f",
          "correct","explanation","source","source_ref","subject","difficulty"]

def rows(items):
    for kind, d, src, ref, text, options, correct, why in items:
        opts = list(options)
        if kind in ("mcq","gap","odd_one_out","number","scenario"):
            right = opts[0]
            if kind == "number" and all(numval(o) is not None for o in opts):
                opts.sort(key=numval)
            else:
                rng.shuffle(opts)
            correct = "ABCD"[opts.index(right)]
        cells = opts + [""] * (6 - len(opts))
        yield [level, kind, text, *cells, correct, why, SOURCES[src][0], ref, subject_of(src, ref), d]

texts = [x[4] for x in Q]
dupes = {t for t in texts if texts.count(t) > 1}
if dupes:
    sys.exit("repeated questions: " + "; ".join(sorted(dupes)))

# The live import refuses a question whose text is already in any level, so
# compare against every other level's built files, not only this draft.
import glob, unicodedata
def norm(t): return " ".join(unicodedata.normalize("NFC", t).split())
taken = {}
for path in glob.glob(os.path.join(out_dir, "..", "*", "*.csv")):
    folder = os.path.basename(os.path.dirname(path))
    if folder == f"{level:02d}" or os.path.basename(path) not in ("questions.csv", "spare.csv"):
        continue
    with open(path, encoding="utf-8") as f:
        for r in csv.DictReader(f):
            taken[norm(r["question"])] = folder
clash = [f"{t} (level {taken[norm(t)]})" for t in texts if norm(t) in taken]
if clash:
    sys.exit("already in another level: " + "; ".join(clash))

for kind, _, _, _, text, options, _, _ in Q:
    if kind == "match":
        sides = list(zip(*(o.split(" = ", 1) for o in options)))
        if any(len(set(s)) < len(s) for s in sides):
            sys.exit("match pairs repeat a side: " + text)

main = [x for x in Q if x[4] not in SPARE]
spare = [x for x in Q if x[4] in SPARE]
for name, items in (("questions", main), ("spare", spare)):
    path = os.path.join(out_dir, name + ".csv")
    if not items:
        if os.path.exists(path): os.remove(path)
        continue
    with open(path, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f); w.writerow(header); w.writerows(rows(items))

used = sorted({x[2] for x in Q})
with open(os.path.join(out_dir, "sources.csv"), "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f); w.writerow(["title_bn","url","kind","tier"])
    for k in used: w.writerow(list(SOURCES[k]))

def lit(s): return "'" + str(s).replace("'", "''") + "'"
checked = LEVEL.get("checked", date.today().isoformat())
with open(os.path.join(out_dir, "sources.sql"), "w", encoding="utf-8") as f:
    f.write(f"-- The sources level {level} cites. Run once on a server before importing questions.csv;\n"
            "-- a source that already exists under the same title is left alone.\n")
    for k in used:
        title, url, kind, tier = SOURCES[k]
        f.write(f"\nINSERT INTO sources (title_bn, url, kind, tier, last_checked_on)\n"
                f"SELECT {lit(title)}, {lit(url)}, {lit(kind)}, {tier}, DATE {lit(checked)}\n"
                f"WHERE NOT EXISTS (SELECT 1 FROM sources WHERE title_bn = {lit(title)});\n")

meta = {k: LEVEL[k] for k in ("number","title_bn","title_en","description_bn","topic","subject","comments")}
meta["questions"] = len(main)
with open(os.path.join(out_dir, "level.json"), "w", encoding="utf-8") as f:
    json.dump(meta, f, ensure_ascii=False, indent=2); f.write("\n")

from collections import Counter
print(f"level {level}: {len(main)} questions, {len(spare)} spare, {len(used)} sources")
print("  difficulty", dict(sorted(Counter(x[1] for x in main).items())))
print("  types", dict(Counter(x[0] for x in main).most_common()))
