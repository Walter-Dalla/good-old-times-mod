"""Counts the cells of each original planter blueprint plane, by symbol.
Usage: python3 -I blueprint_counts.py <forestry source dir>
Prints: <file> <matrix name> rows x cols  {symbol: count}"""
import re, sys, collections, pathlib
root = pathlib.Path(sys.argv[1])
files = sorted((root / "cultivation/planters").glob("Planter[A-Z]*.java")) + [root / "StructureBlueprint.java"]
for f in files:
    src = f.read_text()
    for m in re.finditer(r"int\[\]\[\] (\w+) = new int\[\]\[\]\{(.*?)\};", src, re.S):
        rows = re.findall(r"\{([^{}]*)\}", m.group(2))
        cells = [c.strip() for r in rows for c in r.split(",")]
        print(f.name, m.group(1), f"{len(rows)}x{len(rows[0].split(','))}", dict(collections.Counter(cells)))
