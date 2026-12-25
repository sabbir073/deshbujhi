"""Writes the SQL that carries wording changes in content/levels onto a live server.

    python3 tools/text_update.py OLD_LEVELS_DIR NAME

compares OLD_LEVELS_DIR (the levels as they were loaded) with content/levels and
writes updates/NAME.sql and updates/NAME.csv. Questions are found by level number and
their old text, because ids differ between servers. Answers and their order never
change here; only the words of a question, its explanation and its options.
"""
import csv, os, sys

old_dir, name = sys.argv[1], sys.argv[2]
here = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
new_dir = os.path.join(here, "levels")


def sql(text):
    return "'" + text.replace("'", "''") + "'"


def halves(row, letter):
    text = row["option_" + letter]
    if row["type"] == "match":
        left, _, right = text.partition("=")
        return [left.strip(), right.strip()]
    return [text.strip()]


changes = []
for level in sorted(os.listdir(new_dir)):
    for file in ("questions.csv", "spare.csv"):
        new_path, old_path = os.path.join(new_dir, level, file), os.path.join(old_dir, level, file)
        if not (os.path.exists(new_path) and os.path.exists(old_path)):
            continue
        new = list(csv.DictReader(open(new_path, encoding="utf-8")))
        old = list(csv.DictReader(open(old_path, encoding="utf-8")))
        if len(new) != len(old):
            sys.exit(f"level {level} {file}: row counts differ")
        for a, b in zip(old, new):
            if (a["type"], a["correct"], a["difficulty"]) != (b["type"], b["correct"], b["difficulty"]):
                sys.exit(f"level {level}: an answer changed in {a['question']}")
            if a != b:
                changes.append((int(level), file, a, b))

match = "regexp_replace(btrim(q.prompt_bn), '\\s+', ' ', 'g') = regexp_replace(btrim({}), '\\s+', ' ', 'g')"
with open(os.path.join(here, "updates", name + ".sql"), "w", encoding="utf-8") as f:
    f.write(f"-- {len(changes)} questions reworded into everyday Bangla. Facts and answers are unchanged.\n"
            "-- Each question is found by its level number and old text. Safe to run twice:\n"
            "-- a question already reworded no longer matches its old text.\n\nBEGIN;\n\n")
    for level, file, a, b in changes:
        target = (f"SELECT q.id FROM questions q JOIN levels l ON l.id = q.level_id "
                  f"WHERE l.number = {level} AND {match.format(sql(a['question']))}")
        f.write(f"-- level {level}: {b['question']}\n")
        for letter in "abcdef":
            if a["option_" + letter] != b["option_" + letter]:
                for before, after in zip(halves(a, letter), halves(b, letter)):
                    if before != after:
                        f.write(f"UPDATE question_items SET text_bn = {sql(after)} "
                                f"WHERE text_bn = {sql(before)} AND question_id IN ({target});\n")
        if a["explanation"] != b["explanation"]:
            f.write(f"UPDATE questions SET explanation_bn = {sql(b['explanation'])}, updated_at = now() "
                    f"WHERE id IN ({target});\n")
        if a["question"] != b["question"]:
            f.write(f"UPDATE questions SET prompt_bn = {sql(b['question'])}, updated_at = now() "
                    f"WHERE id IN ({target});\n")
        f.write("\n")
    f.write("COMMIT;\n")

with open(os.path.join(here, "updates", name + ".csv"), "w", encoding="utf-8", newline="") as f:
    w = csv.writer(f)
    w.writerow(["level", "file", "field", "before", "after"])
    for level, file, a, b in changes:
        for key in a:
            if a[key] != b[key]:
                w.writerow([level, file, key, a[key], b[key]])
print(f"{len(changes)} questions changed")
