#!/usr/bin/env python3
"""Reads the crates out of the decompiled Forestry and writes them as JSON (ids and numbers only).

Usage (from the repository root, or any folder):
    python3 -I tools/extract/forestry-crates.py [--reference <dir>] <out.json>

<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder). When it is absent the script says so and exits 0.

Keys written: crates and rule. A crate has the content as the code names it (symbol and metadata), who fills it
(file:line), its tile of the sheet, the ore-dictionary name whose every item is crated too, and the line that crates
it. The rule has the numbers of the two carpenter recipes and of opening a crate in the hand. A crate, a content or a
crating call the parser does not know is an error, so nothing is lost in silence. Python 3 standard library only.
"""
import argparse
import json
import re
import sys
from pathlib import Path

DEFAULT_REFERENCE = Path(__file__).resolve().parent.parent.parent / ".reference/ftb-retro"
FORESTRY = "decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry"
ITEMS, CARPENTER, IC2, ORES, CRATE = ("config/ConfigureItems.java", "factory/MachineCarpenter.java", "plugins/PluginIC2.java",
                                      "config/OreHandler.java", "ItemCrated.java")

parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with decompiled-named/")
parser.add_argument("out", type=Path, help="the JSON file to write")
options = parser.parse_args()
if not options.reference.is_dir():
    print(f"no reference at {options.reference}: nothing extracted")
    sys.exit(0)
src = options.reference / FORESTRY
text = {path: (src / path).read_text(encoding="utf-8") for path in (ITEMS, CARPENTER, IC2, ORES, CRATE)}


def need(condition, what):
    if not condition:
        sys.exit(f"forestry-crates: {what}")


def snake(symbol):
    return re.sub(r"(?<=[a-z])(?=[A-Z])", "_", symbol).lower()


def line(path, offset):
    return f"{path}:{text[path].count(chr(10), 0, offset) + 1}"


# ---- the declarations (ConfigureItems.java)
crates = {}
DECLARED = re.compile(r"ForestryItem\.crated(\w+) = \(ItemGenericCrate\)new ItemCrated\((.*?)\)\s*\.setKey\(\"crated(\w+)\"\)\s*\.setSprite\((\d+)\);", re.S)
OWN_ID = r'Config\.getOrCreateIntProperty\("crated\w+", "item", \d+\)'
for m in DECLARED.finditer(text[ITEMS]):
    arguments = re.sub(r"\s+", " ", m[2]).strip()
    need(m[1] == m[3], f"crated{m[1]} has the key crated{m[3]}")
    own = re.fullmatch(OWN_ID + r"(?:, (.+))?", arguments)
    need(own, f"unknown declaration of crated{m[1]}: {arguments}")
    crate = {"tile": int(m[4]), "content": None, "meta": 0, "filled_at": None, "ore": None, "crated_at": []}
    if own[1]:
        stack = re.fullmatch(r"new ItemStack\((\w+\.\w+)(?:, 1, (\d+))?\)|(ForestryItem\.ingot\w+)", own[1])
        need(stack, f"unknown content of crated{m[1]}: {own[1]}")
        crate.update(content=stack[1] or stack[3], meta=int(stack[2] or 0), filled_at=line(ITEMS, m.start()))
    crates[m[1]] = crate
need(len(crates) == len(re.findall(r"new ItemCrated\(", text[ITEMS])), "a declaration was not read")

# ---- the contents filled in later: IC2's items and the ore dictionary
filled = 0
body = text[IC2]
ic2_items = dict(re.findall(r'(\w+) = Items\.getItem\("(\w+)"\);', body[body.index("void initCrates()"):]))
for m in re.finditer(r"ForestryItem\.crated(\w+)\.contained = (\w+);", body):
    need(m[2] in ic2_items, f"unknown IC2 item: {m[0]}")
    crates[m[1]].update(content=f"ic2.{ic2_items[m[2]]}", filled_at=line(IC2, m.start()))
    filled += 1
for m in re.finditer(r'if \(oreClass == "(\w+)"\) \{(.*?)\n         \}', text[ORES], re.S):
    crated = re.search(r"addCrating\(ore, new ItemStack\(ForestryItem\.crated(\w+)\)\)", m[2])
    need(crated, f"the ore {m[1]} is not crated")
    crates[crated[1]]["ore"] = m[1]
    if inner := re.search(r"ForestryItem\.crated(\w+)\.contained = ore;", m[2]):
        need(inner[1] == crated[1], f"the ore {m[1]} fills crated{inner[1]}")
        crates[crated[1]].update(content=f"ore.{m[1]}", filled_at=line(ORES, m.start(2) + inner.start()))
        filled += 1
everywhere = sum(len(re.findall(r"ForestryItem\.\w+\.contained = ", path.read_text(encoding="utf-8"))) for path in src.rglob("*.java"))
need(filled == everywhere, f"{everywhere} contents are filled in later and {filled} were read")

# ---- who is crated
CRATING = re.compile(r"carpenterManager\.addCrating\((?:(\w+), new ItemStack\()?ForestryItem\.crated(\w+)\)")
calls = 0
for path in (CARPENTER, IC2, ORES):
    for m in CRATING.finditer(text[path]):
        need(m[1] in (None, "ore") or crates[m[2]]["content"] == f"ic2.{ic2_items.get(m[1])}", f"crated{m[2]} is crated from {m[1]}")
        crates[m[2]]["crated_at"].append(line(path, m.start()))
        calls += 1
everywhere = sum(path.read_text(encoding="utf-8").count("carpenterManager.addCrating(") for path in src.rglob("*.java"))
need(calls == everywhere, f"{everywhere} crating calls and {calls} were read")
for name, crate in crates.items():
    need(crate["content"] and crate["crated_at"], f"crated{name} has no content or is never crated")

# ---- the numbers
crating = re.search(r"this\.addRecipe\((\d+), new LiquidStack\(Block\.WATER\.id, (\d+)\), new ItemStack\(ForestryItem\.crate\), crated, "
                    r'new Object\[\]\{"###", "###", "###", \'#\', toCrate\}\);', text[CARPENTER])
uncrating = re.search(r"this\.addRecipe\(null, new ItemStack\(toCrate\.id, (\d+), toCrate\.getMetadata\(\)\), new Object\[\]\{\"#\", '#', crated\}\);",
                      text[CARPENTER])
no_time = re.search(r"addRecipe\(ItemStack box, ItemStack product, Object\[\] materials\) \{\s*this\.addRecipe\((\d+), null, box, product, materials\);",
                    text[CARPENTER])
empty = re.search(r"\.addRecipe\((\d+), new LiquidStack\(Block\.WATER\.id, (\d+)\), null, new ItemStack\(ForestryItem\.crate, (\d+)\), "
                  r'new Object\[\]\{(" # ", "# #", " # "), \'#\', Block\.LOG\}\);', text[CARPENTER])
opened = re.search(r"new ItemStack\(this\.contained\.id, (\d+), this\.contained\.getMetadata\(\)\)", text[CRATE])
delay = re.search(r"entity\.pickUpDelay = (\d+);", text[CRATE])
empty_tile = re.search(r'ForestryItem\.crate = new ItemForestry\(.*?\)\.setKey\("crate"\)\.setSprite\((\d+)\);', text[ITEMS])
need(all((crating, uncrating, no_time, empty, opened, delay, empty_tile)), "a rule of the crates was not read")
rule = {
    "crating": {"time": int(crating[1]), "water": int(crating[2]), "content": 9, "at": line(CARPENTER, crating.start())},
    "uncrating": {"time": int(no_time[1]), "content": int(uncrating[1]), "at": line(CARPENTER, uncrating.start())},
    "empty_crate": {"time": int(empty[1]), "water": int(empty[2]), "count": int(empty[3]), "pattern": re.findall(r'"(.*?)"', empty[4]),
                    "tile": int(empty_tile[1]), "at": line(CARPENTER, empty.start())},
    "opening": {"content": int(opened[1]), "pickup_delay": int(delay[1]), "at": line(CRATE, opened.start())},
}

options.out.parent.mkdir(parents=True, exist_ok=True)
result = {"crates": {snake(name): crate for name, crate in crates.items()}, "rule": rule}
options.out.write_text(json.dumps(result, indent=1) + "\n", encoding="utf-8")
print("crates", len(crates), "crating calls", calls, "filled later", filled, "with an ore name", sum(c["ore"] is not None for c in crates.values()))
