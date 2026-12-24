"""Turns offices.py into the files the live server loads.

    python3 content/offices/build.py

writes, next to this file:
  offices.sql           the office cards; an office whose key exists is left alone
  offices.csv           the same cards as a sheet, for reading and review
  question_offices.csv  every linked question: level, question text, office
  question_offices.sql  links those questions on a server, matched by level and text

Questions are matched by level number and question text because their ids differ
from one server to another.
"""
import csv, os, re, sys, unicodedata
from collections import Counter

HERE = os.path.dirname(os.path.abspath(__file__))
LEVELS = os.path.join(HERE, "..", "levels")

ns = {}
exec(open(os.path.join(HERE, "offices.py"), encoding="utf-8").read(), ns)
OFFICES, LINKS, EXPLANATION_LEVELS = ns["OFFICES"], ns["LINKS"], ns["EXPLANATION_LEVELS"]

# The limits the admin panel checks when an office is saved (adminapi/office_handlers.go).
LIMITS = {"name": 80, "summary": 120, "reach": 80, "hotline": 40, "when_title": 40, "source": 200}
LINE_MAX, LINES_MAX = 200, 8
LIST_FIELDS = ("does", "does_not", "confused_with", "when")

problems = []
keys = set()
for o in OFFICES:
    k = o["key"]
    if not re.fullmatch(r"[a-z0-9_]{1,40}", k) or k in keys:
        problems.append(f"{k}: bad or repeated key")
    keys.add(k)
    if o["rarity"] not in ("common", "rare", "special") or o["area"] not in ("city", "union", "everywhere"):
        problems.append(f"{k}: bad rarity or area")
    for field, limit in LIMITS.items():
        values = [o[field]] if field == "hotline" else list(o[field])
        for v in values:
            if len(v) > limit:
                problems.append(f"{k}: {field} is {len(v)} characters, limit {limit}")
    for field in LIST_FIELDS:
        if len(o[field]) > LINES_MAX:
            problems.append(f"{k}: {field} has {len(o[field])} lines, limit {LINES_MAX}")
        for bn, en in o[field]:
            if max(len(bn), len(en)) > LINE_MAX:
                problems.append(f"{k}: a {field} line is longer than {LINE_MAX}")
    if not o["url"].startswith("https://"):
        problems.append(f"{k}: source link must be https")
for key, _, _ in LINKS:
    if key not in keys:
        problems.append(f"link rule names unknown office {key}")
if problems:
    sys.exit("\n".join(problems))


def sql_text(value):
    return "'" + value.replace("'", "''") + "'"


def sql_lines(pairs, side):
    if not pairs:
        return "'{}'::text[]"
    return "ARRAY[" + ", ".join(sql_text(p[side]) for p in pairs) + "]"


# offices.sql
order = {}
with open(os.path.join(HERE, "offices.sql"), "w", encoding="utf-8") as f:
    f.write("-- The office cards of the 20 launch levels. Load once, before question_offices.sql.\n"
            "-- An office whose key already exists is left as it is, so edits made in the admin\n"
            "-- panel survive a second run.\n\n")
    for o in OFFICES:
        order[o["level"]] = order.get(o["level"], 0) + 1
        sort_order = o["level"] * 100 + order[o["level"]] * 10
        serves_city = "false" if o["area"] == "union" else "true"
        serves_union = "false" if o["area"] == "city" else "true"
        values = [
            sql_text(o["key"]), str(o["level"]),
            sql_text(o["name"][0]), sql_text(o["name"][1]),
            sql_text(o["summary"][0]), sql_text(o["summary"][1]),
            sql_text(o["reach"][0]), sql_text(o["reach"][1]),
            serves_city, serves_union, sql_text(o["rarity"]),
            sql_lines(o["does"], 0), sql_lines(o["does"], 1),
            sql_lines(o["does_not"], 0), sql_lines(o["does_not"], 1),
            sql_lines(o["confused_with"], 0), sql_lines(o["confused_with"], 1),
            sql_text(o["when_title"][0]), sql_text(o["when_title"][1]),
            sql_lines(o["when"], 0), sql_lines(o["when"], 1),
            sql_text(o["source"][0]), sql_text(o["source"][1]), sql_text(o["url"]),
            sql_text(o["hotline"]), "true", str(sort_order),
        ]
        f.write("INSERT INTO offices (key, level_number, name_bn, name_en, summary_bn, summary_en, reach_bn, reach_en,\n"
                "                     serves_city, serves_union, rarity, does_bn, does_en, does_not_bn, does_not_en,\n"
                "                     confused_with_bn, confused_with_en, when_title_bn, when_title_en, when_bn, when_en,\n"
                "                     source_title_bn, source_title_en, source_url, hotline, is_active, sort_order)\n"
                "VALUES (" + ",\n        ".join(values) + ")\n"
                "ON CONFLICT (key) DO NOTHING;\n\n")

# offices.csv
with open(os.path.join(HERE, "offices.csv"), "w", encoding="utf-8", newline="") as f:
    w = csv.writer(f)
    w.writerow(["level", "key", "rarity", "area", "name_bn", "name_en", "hotline", "summary_bn",
                "reach_bn", "does_bn", "does_not_bn", "confused_with_bn", "when_bn", "source", "url"])
    for o in OFFICES:
        w.writerow([o["level"], o["key"], o["rarity"], o["area"], o["name"][0], o["name"][1], o["hotline"],
                    o["summary"][0], o["reach"][0],
                    *("\n".join(p[0] for p in o[field]) for field in LIST_FIELDS),
                    o["source"][0], o["url"]])


# Question links
def pattern(word):
    if word.startswith("#"):
        # A hotline, not an article, section or amount that happens to share its digits.
        return re.compile(r"(?<![০-৯0-9])" + re.escape(word[1:]) +
                          r"(?![০-৯0-9])(?!\s*(?:অনুচ্ছেদ|ধারা|জন|টাকা|দিন|বছর|শতাংশ|টি|সাল))")
    return re.compile(re.escape(word))


RULES = [(key, set(levels) if levels else None, [pattern(w) for w in words]) for key, levels, words in LINKS]


def offices_in(text, level):
    found = []
    for key, levels, patterns in RULES:
        if levels and level not in levels:
            continue
        if any(p.search(text) for p in patterns) and key not in found:
            found.append(key)
    return found


def answer_text(row):
    letters = "ABCDEF"
    if row["type"] in ("mcq", "gap", "number", "scenario") and row["correct"] in letters:
        return row["option_" + row["correct"].lower()]
    if row["type"] in ("order", "match", "odd_one_out"):
        return " ".join(row["option_" + c] for c in "abcdef")
    return ""


links, per_office, per_level = [], Counter(), Counter()
for name in sorted(os.listdir(LEVELS)):
    for file in ("questions.csv", "spare.csv"):
        path = os.path.join(LEVELS, name, file)
        if not os.path.exists(path):
            continue
        for row in csv.DictReader(open(path, encoding="utf-8")):
            level = int(row["level"])
            text = unicodedata.normalize("NFC", row["question"])
            # The question itself decides first, then its answer. A true-or-false statement may
            # name the wrong office on purpose, so its explanation goes first when it names one.
            # A matching or ordering question that spans several offices belongs to none.
            found = []
            if row["type"] == "true_false" and level in EXPLANATION_LEVELS:
                found = offices_in(row["explanation"], level)
                found = found if len(found) == 1 else []
                if not found and row["correct"] == "মিথ্যা":
                    continue
            found = found or offices_in(text, level)
            if not found and row["type"] in ("match", "order", "odd_one_out"):
                in_answer = offices_in(answer_text(row), level)
                found = in_answer if len(in_answer) == 1 else []
                if len(in_answer) > 1:
                    continue
            found = found or offices_in(answer_text(row), level)
            if not found and level in EXPLANATION_LEVELS:
                # A question that names no office may still be about one its explanation names,
                # but only when the explanation names exactly one.
                found = offices_in(row["explanation"], level)
                if len(found) != 1:
                    continue
            if not found:
                continue
            links.append((level, text, found[0], file))
            per_office[found[0]] += 1
            per_level[level] += 1

with open(os.path.join(HERE, "question_offices.csv"), "w", encoding="utf-8", newline="") as f:
    w = csv.writer(f)
    w.writerow(["level", "question", "office", "file"])
    w.writerows(links)

with open(os.path.join(HERE, "question_offices.sql"), "w", encoding="utf-8") as f:
    f.write("-- Links questions to their office cards. Load after offices.sql and after the levels.\n"
            "-- A question is found by its level number and its text, as ids differ between servers.\n"
            "-- A question that already has an office is left alone. Safe to run more than once.\n\n"
            "BEGIN;\n\n"
            "CREATE TEMP TABLE office_links (level_number integer, prompt_bn text, office_key text) ON COMMIT DROP;\n\n"
            "INSERT INTO office_links (level_number, prompt_bn, office_key) VALUES\n")
    f.write(",\n".join(f"({lv}, {sql_text(t)}, {sql_text(k)})" for lv, t, k, _ in links))
    f.write(";\n\n"
            "UPDATE questions q\n"
            "SET office_key = ol.office_key\n"
            "FROM office_links ol\n"
            "         JOIN levels l ON l.number = ol.level_number\n"
            "WHERE q.level_id = l.id\n"
            "  AND q.office_key IS NULL\n"
            "  AND regexp_replace(btrim(q.prompt_bn), '\\s+', ' ', 'g') = regexp_replace(btrim(ol.prompt_bn), '\\s+', ' ', 'g')\n"
            "  AND EXISTS (SELECT 1 FROM offices o WHERE o.key = ol.office_key);\n\n"
            "-- Links whose question was not found on this server, such as spare questions not loaded.\n"
            "SELECT ol.level_number, ol.office_key, ol.prompt_bn\n"
            "FROM office_links ol\n"
            "WHERE NOT EXISTS (SELECT 1\n"
            "                  FROM questions q\n"
            "                           JOIN levels l ON l.id = q.level_id\n"
            "                  WHERE l.number = ol.level_number\n"
            "                    AND regexp_replace(btrim(q.prompt_bn), '\\s+', ' ', 'g') = regexp_replace(btrim(ol.prompt_bn), '\\s+', ' ', 'g'))\n"
            "ORDER BY 1, 2;\n\n"
            "COMMIT;\n")

unused = [o["key"] for o in OFFICES if not per_office[o["key"]]]
print(f"{len(OFFICES)} offices, {len(links)} linked questions")
print("per level:", dict(sorted(per_level.items())))
print("per office:", dict(per_office.most_common()))
if unused:
    print("offices with no question:", unused)
