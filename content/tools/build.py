import csv, random, sys, os
sys.path.insert(0, os.path.dirname(__file__))
ns = {}
exec(open(sys.argv[1]).read(), ns)
Q, SOURCES, SPARE = ns["Q"], ns["SOURCES"], ns.get("SPARE_PROMPTS", [])
level, subject, out_dir, stem = int(sys.argv[2]), sys.argv[3], sys.argv[4], sys.argv[5]
digits = str.maketrans("০১২৩৪৫৬৭৮৯", "0123456789")
def numval(t):
    t = t.translate(digits).replace("+", "").replace("½", ".5").strip()
    try: return float(t.split()[0].replace(",", ""))
    except Exception: return None
SUBJECT_BY_SOURCE = ns.get("SUBJECT_BY_SOURCE", {})
def subject_of(src, ref):
    for marker, key in ns.get("SUBJECT_BY_REF", {}).items():
        if marker in ref:
            return key
    return SUBJECT_BY_SOURCE.get(src, subject)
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
main = [x for x in Q if x[4] not in SPARE]
spare = [x for x in Q if x[4] in SPARE]
for name, items in ((stem, main), (stem + "-spare", spare)):
    if not items: continue
    with open(os.path.join(out_dir, name + ".csv"), "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f); w.writerow(header); w.writerows(rows(items))
used = sorted({x[2] for x in Q})
with open(os.path.join(out_dir, stem + "-sources.csv"), "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f); w.writerow(["title_bn","url","kind","tier"])
    for k in used: w.writerow(list(SOURCES[k]))
print(len(main), "questions,", len(spare), "spare,", len(used), "sources")
