#!/usr/bin/env python3
"""Reads the table of the Talisman of Repair out of the decompiled Equivalent Exchange 2 and writes it as JSON (ids and numbers only).

Usage (from the repository root, or any folder):
    python3 -I tools/extract/ee2-repair-charm.py [--reference <dir>] <out.json>

The committed table is src/main/resources/data/good-old-times/ee2/repair_charm.json. <dir> holds decompiled-named/
(default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main checkout's folder). When it is
absent the script says so and exits 0.

One row per item, in the original's order: the covalence dust it takes and the wear one dust mends. A line of the table
or a condition of the dust that the parser does not know is an error, so nothing is lost in silence. Python 3 standard
library only.
"""
import argparse
import json
import re
import sys
from pathlib import Path

DEFAULT_REFERENCE = Path(__file__).resolve().parent.parent.parent / ".reference/ftb-retro"
SOURCE = "decompiled-named/EE2ClientV1.4.6.7/ee/ItemRepairCharm.java"
DUSTS = ("low", "medium", "high")
TYPE = (r"if \(i <= (\d+) \|\| i >= (\d+) && i <= (\d+) \|\| i == (\d+)\) \{ return 0; \} "
        r"else if \(\(i < (\d+) \|\| i > (\d+)\) && \(i < (\d+) \|\| i > (\d+)\) && i != (\d+) && i != (\d+)\) \{ "
        r"return \(i < (\d+) \|\| i > (\d+)\) && \(i < (\d+) \|\| i > (\d+)\) \? 0 : 2; \} else \{ return 1; \}")

parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with decompiled-named/")
parser.add_argument("out", type=Path, help="the JSON file to write")
options = parser.parse_args()
if not options.reference.is_dir():
    print(f"no reference at {options.reference}: nothing extracted")
    sys.exit(0)
text = (options.reference / SOURCE).read_text(encoding="utf-8")


def need(condition, what):
    if not condition:
        sys.exit(f"ee2-repair-charm: {what}")


def body(head):
    """The lines between ``head`` and the brace that closes it, at the indent of a member of the class."""
    need(text.count(head) == 1, f"{text.count(head)} places with {head.strip()}")
    return text.split(head)[1].split("\n   }")[0].strip()


size = re.search(r"repairItemArray = new Item\[(\d+)\];", text)
need(size, "the size of the table was not read")

chosen = re.fullmatch(TYPE, re.sub(r"\s+", " ", body("public int getCovalenceType(int i) {")))
need(chosen, "unknown conditions in getCovalenceType")
low, low2, low3, low4, mid, mid2, mid3, mid4, mid5, mid6, high, high2, high3, high4 = map(int, chosen.groups())


def dust(i):
    if i <= low or low2 <= i <= low3 or i == low4:
        return 0
    if mid <= i <= mid2 or mid3 <= i <= mid4 or i in (mid5, mid6):
        return 1
    return 2 if high <= i <= high2 or high3 <= i <= high4 else 0


items, wears = {}, {}
for line in filter(None, map(str.strip, body("static {").splitlines())):
    if item := re.fullmatch(r"repairItemArray\[(\d+)\] = Item\.(\w+);", line):
        found, index, value = items, int(item[1]), f"minecraft:{item[2].lower()}"
    elif wear := re.fullmatch(r"covalenceValueArray\[(\d+)\] = (\d+);", line):
        found, index, value = wears, int(wear[1]), int(wear[2])
    else:
        sys.exit(f"ee2-repair-charm: unknown line: {line}")
    need(index not in found, f"the row {index} is written twice")
    found[index] = value
rows = range(int(size[1]))
need(sorted(items) == sorted(wears) == list(rows), "a row was not read")
need(len(set(items.values())) == len(items), "an item has two rows")

lines = [f"  {json.dumps(items[i])}: {json.dumps({'dust': DUSTS[dust(i)], 'wear': wears[i]})}" for i in rows]
options.out.parent.mkdir(parents=True, exist_ok=True)
options.out.write_text("{\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8")
print("rows", len(lines))
