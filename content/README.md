# Question bank content

The questions of the levels, ready to import through the admin panel
(Questions → Import), together with the sources they cite.

```
levels/NN/questions.csv   the level's question bank, in the import format
levels/NN/sources.csv     the sources the questions cite
levels/NN/sources.sql     the same sources as SQL; run once before the import
levels/NN/spare.csv       good questions kept back for a harder level later
drafts/levelNN.py         the questions as written, with their sources
tools/build.py            turns a draft into the three CSV files
```

## Loading a level on a server

1. The server must run migration `00032_knowledge_base.sql` or later
   (it adds the `book`, `report` and `news` source kinds and the subjects).
2. Create the level in the admin panel if it does not exist yet.
3. Run `sources.sql` against the database, or add the sources by hand in
   Sources with exactly the titles in `sources.csv`.
4. Import `questions.csv`. The questions land in the review queue, where a
   reviewer checks each one against its source before it is published.

## Rebuilding and checking a level

```
python3 tools/build.py drafts/level01.py 1 identity /tmp/out level-01
cd ../backend && CONTENT_LEVEL=../content/levels/01 go test ./internal/adminapi -run TestContentLevel -v
```

The test imports the level into a fresh database and fails on any row the
import refuses.

## Level 1: জাতীয় প্রতীক ও পরিচয়

200 questions: 160 at difficulty 1 and 40 at difficulty 2, the zone 1 mix.
Types: 85 multiple choice, 59 true or false, 22 fill the gap, 15 year or number,
10 odd one out, 7 match and 2 put in order. Sources are the Constitution
(articles 1 to 5, 48 and 65), Banglapedia, the 2026 holiday list and news
reports for recent decisions. Questions that rest on a Wikipedia or news page
are marked tier 3 so reviewers check them first.

## Office cards

`offices/offices.py` holds the 42 offices and helplines the levels teach. Each one is
a card a player wins by passing its level, and an entry on the admin Offices page.
`offices/build.py` turns it into:

- `offices.sql`: the cards. An office whose key exists is left alone, so admin edits survive.
- `question_offices.sql`: links questions to their office by level number and question
  text, because question ids differ between servers. A question that already has an
  office is left alone.
- `offices.csv` and `question_offices.csv`: the same, as sheets for review.

Load the levels first, then `offices.sql`, then `question_offices.sql`. To test:

```
python3 offices/build.py
cd ../backend && CONTENT_DIR=../content go test ./internal/adminapi -run TestContentOffices -v
```
