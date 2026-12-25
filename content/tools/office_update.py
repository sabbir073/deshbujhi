"""Writes the SQL that carries wording changes in content/offices/offices.py onto a live server.

    python3 tools/office_update.py OLD_OFFICES_PY >> updates/NAME.sql

Each field changes only where it still reads as it did, so an edit made in the admin
panel is never overwritten, and running it twice changes nothing.
"""
import os, sys

here = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SCALARS = {"name": "name_bn", "summary": "summary_bn", "reach": "reach_bn",
           "when_title": "when_title_bn", "source": "source_title_bn"}
LISTS = {"does": "does_bn", "does_not": "does_not_bn", "confused_with": "confused_with_bn", "when": "when_bn"}


def load(path):
    ns = {}
    exec(open(path, encoding="utf-8").read(), ns)
    return {o["key"]: o for o in ns["OFFICES"]}


def sql(text):
    return "'" + text.replace("'", "''") + "'"


old, new = load(sys.argv[1]), load(os.path.join(here, "offices", "offices.py"))
lines = []
for key, b in new.items():
    a = old.get(key)
    if a is None:
        continue
    for field, column in SCALARS.items():
        if a[field][0] != b[field][0]:
            lines.append(f"UPDATE offices SET {column} = {sql(b[field][0])} "
                         f"WHERE key = {sql(key)} AND {column} = {sql(a[field][0])};")
    for field, column in LISTS.items():
        for before, after in zip(a[field], b[field]):
            if before[0] != after[0]:
                lines.append(f"UPDATE offices SET {column} = array_replace({column}, {sql(before[0])}, {sql(after[0])}) "
                             f"WHERE key = {sql(key)} AND {sql(before[0])} = ANY({column});")
print(f"-- {len(lines)} office card lines reworded.")
print("\n".join(lines))
