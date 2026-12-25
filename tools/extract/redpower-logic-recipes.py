#!/usr/bin/env python3
"""Reads the crafting recipes of RedPower 2's logic gates and stone parts, and checks our two tables against them.

Reads every recipe of RedPowerLogic.java in the modpack copy under .reference/ (git-ignored, only in the main
checkout): the 25 gates and 9 of the 10 parts, each on the crafting grid. The tenth, the furnace recipe of the stone
wafer, takes another block here on purpose: its line must be the known one, and it is not compared. A recipe it cannot
read, or an item without an id of today, is an error, so nothing of the original is lost in silence.
Python 3 standard library only; the build does not run it.

Usage (from any folder):
    python3 -I tools/extract/redpower-logic-recipes.py [--reference <dir>]          print the recipes, one per line
    python3 -I tools/extract/redpower-logic-recipes.py [--reference <dir>] --check  exit 1 if a table differs
    --gates <table> and --parts <table>  other tables to compare (default: the two below)
<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main
checkout's folder). When it is absent the script says so and exits 0.

Tables checked, by grid, ingredients and count:
    tools/tables/redpower-logic.json        the gates
    tools/tables/redpower-logic-parts.json  the parts
"""

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
GATES = ROOT / "tools/tables/redpower-logic.json"
PARTS = ROOT / "tools/tables/redpower-logic-parts.json"
SOURCE = "decompiled-named/RedPowerLogic-2.0pr5b2/RedPowerLogic.java"
OURS = "good-old-times:"

# metadata of the original's gate block -> our id
GATE_IDS = {
    0: "redpower_timer", 1: "sequencer", 2: "state_cell",
    256: "rs_latch", 257: "nor_gate", 258: "redpower_or_gate", 259: "nand_gate", 260: "redpower_and_gate", 261: "xnor_gate",
    262: "xor_gate", 263: "pulse_former", 264: "toggle_latch", 265: "not_gate", 266: "buffer_gate", 267: "multiplexer",
    268: "redpower_repeater", 269: "synchronizer", 270: "randomizer", 271: "transparent_latch", 272: "light_sensor",
    512: "null_cell", 513: "invert_cell", 514: "non_invert_cell", 768: "redpower_counter", 1024: "bus_transceiver",
}
# metadata of the original's part item -> our id
PART_IDS = {0: "stone_wafer", 1: "stone_wire", 2: "stone_anode", 3: "stone_cathode", 4: "stone_pointer", 5: "stone_redwire",
            6: "plate_assembly", 7: "silicon_chip", 8: "tainted_silicon_chip", 9: "stone_bundle"}
# an ingredient that is no part of the logic -> today's item
OTHERS = {
    "Item.REDSTONE": "minecraft:redstone",
    "Item.STICK": "minecraft:stick",
    "Item.GLOWSTONE_DUST": "minecraft:glowstone_dust",
    "Block.REDSTONE_TORCH": "minecraft:redstone_torch",
    "Block.STONE": "minecraft:stone",
    "Block.LEVER": "minecraft:lever",
    "RedPowerBase.itemIngotRed": OURS + "red_alloy_ingot",
    "RedPowerBase.itemWaferRed": OURS + "red_doped_wafer",
    "RedPowerBase.itemWaferBlue": OURS + "blue_doped_wafer",
    "new ItemStack(RedPowerBase.blockMicro, 1, 256)": OURS + "red_alloy_wire",
    "new ItemStack(RedPowerBase.blockMicro, 1, 768)": OURS + "bundled_cable",
}

FURNACE = "SmeltingManager.getInstance().register(Block.STONE.id, new ItemStack(itemParts, 2, 0));"
PART = re.compile(r"(\w+) = new ItemStack\(itemParts, 1, (\d+)\);")
RECIPE = re.compile(r"ModLoader\.add(Shapeless)?Recipe\((.+?), new Object\[\]\{(.+)\}\);")
STACK = re.compile(r"new ItemStack\((blockLogic|itemParts), (\d+), (\d+)\)")
COPY = re.compile(r"CoreLib\.copyStack\((\w+), (\d+)\)")
ROWS = re.compile(r'((?:"[^"]+", )+)(\'.*)')
KEY = re.compile(r"'(.)', (new ItemStack\([^)]*\)|[\w.]+)(?:, |$)")


def fail(message):
    sys.exit(f"redpower-logic-recipes: {message}")


def statements(text):
    """The statements of the file that name a recipe or a part, each on one line, with the number of its first line."""
    lines = text.splitlines()
    at = 0
    while at < len(lines):
        first, statement = at, lines[at].strip()
        if re.search(r"Recipe\b|Smelting\w*\.|new ItemStack\(itemParts", statement):
            while not statement.endswith(";") and at + 1 < len(lines):
                at += 1
                statement += " " + lines[at].strip()
            if not statement.startswith("import "):
                yield first + 1, re.sub(r"\( ", "(", re.sub(r" \)", ")", statement))
        at += 1


def made(text, parts, where):
    """The id and the count of what a recipe makes."""
    if stack := STACK.fullmatch(text):
        ids = GATE_IDS if stack[1] == "blockLogic" else PART_IDS
        if int(stack[3]) in ids:
            return ids[int(stack[3])], int(stack[2])
    elif (copy := COPY.fullmatch(text)) and copy[1] in parts:
        return parts[copy[1]], int(copy[2])
    elif text in parts:
        return parts[text], 1
    fail(f"{where}: unknown result: {text}")


def taken(text, parts, where):
    if text in parts:
        return OURS + parts[text]
    if text not in OTHERS:
        fail(f"{where}: no item of today for {text}")
    return OTHERS[text]


def grid(content, parts, where):
    """The item of each cell, row by row, None where it is empty; a letter that no cell uses is dropped."""
    split = ROWS.fullmatch(content)
    if not split:
        fail(f"{where}: unknown recipe: {content}")
    pattern = re.findall(r'"([^"]+)"', split[1])
    if "".join(key[0] for key in KEY.finditer(split[2])) != split[2]:
        fail(f"{where}: unknown ingredients: {split[2]}")
    keys = {key[1]: taken(key[2], parts, where) for key in KEY.finditer(split[2])}
    missing = set("".join(pattern)) - {" "} - set(keys)
    if missing:
        fail(f"{where}: no ingredient for {sorted(missing)}")
    return [[keys.get(cell) for cell in row] for row in pattern]


def extract(reference):
    """{id: {"count": n, "grid": rows of ids} or {"count": n, "in": ids in alphabetical order}}"""
    parts, recipes, furnace = {}, {}, 0
    for number, statement in statements((reference / SOURCE).read_text(encoding="utf-8")):
        where = f"{Path(SOURCE).name}:{number}"
        if part := PART.fullmatch(statement):
            if int(part[2]) not in PART_IDS:
                fail(f"{where}: unknown part: {statement}")
            parts[part[1]] = PART_IDS[int(part[2])]
        elif statement == FURNACE:
            furnace += 1
        elif recipe := RECIPE.fullmatch(statement):
            name, count = made(recipe[2], parts, where)
            if name in recipes:
                fail(f"{where}: a second recipe of {name}")
            if recipe[1]:
                recipes[name] = {"count": count, "in": sorted(taken(one, parts, where) for one in recipe[3].split(", "))}
            else:
                recipes[name] = {"count": count, "grid": grid(recipe[3], parts, where)}
        else:
            fail(f"{where}: unknown statement: {statement}")
    if furnace != 1:
        fail(f"{furnace} furnace recipes of the stone wafer")
    lost = {*GATE_IDS.values(), *PART_IDS.values()} - {"stone_wafer"} - set(recipes)
    if lost:
        fail(f"no recipe for {sorted(lost)}")
    return recipes


def full(item):
    return item if ":" in item else OURS + item


def read_table(path):
    """The recipes of a table, in the form of extract; one of another type stays as it is written."""
    recipes = {}
    for row in json.loads(path.read_text(encoding="utf-8"))["rows"]:
        recipe = row.get("recipe")
        if recipe and recipe["type"] == "shaped":
            key = {letter: full(item) for letter, item in recipe["key"].items()}
            recipes[row["id"]] = {"count": recipe["count"], "grid": [[key.get(cell) for cell in line] for line in recipe["pattern"]]}
        elif recipe and recipe["type"] == "shapeless":
            recipes[row["id"]] = {"count": recipe["count"], "in": sorted(map(full, recipe["in"]))}
        else:
            recipes[row["id"]] = recipe
    return recipes


def compare(recipes, path, ids):
    ours = read_table(path)
    ours.pop("stone_wafer", None)
    wanted = {name: recipes[name] for name in ids if name in recipes}
    different = [name for name in {**wanted, **ours} if wanted.get(name) != ours.get(name)]
    for name in different:
        print(f"redpower-logic-recipes: {path.name}: {name} is {json.dumps(ours.get(name))}, the original has {json.dumps(wanted.get(name))}",
              file=sys.stderr)
    return len(different)


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="folder with decompiled-named/")
    parser.add_argument("--check", action="store_true", help="compare with the tables")
    parser.add_argument("--gates", type=Path, default=GATES, help="the table of the gates")
    parser.add_argument("--parts", type=Path, default=PARTS, help="the table of the parts")
    options = parser.parse_args(argv)
    if not options.reference.is_dir():
        print(f"no reference at {options.reference}: nothing extracted")
        return 0
    recipes = extract(options.reference)
    if not options.check:
        for name, recipe in recipes.items():
            print(json.dumps({"id": name, **recipe}))
        return 0
    if compare(recipes, options.gates, GATE_IDS.values()) + compare(recipes, options.parts, PART_IDS.values()):
        return 1
    gates = sum(name in recipes for name in GATE_IDS.values())
    print(f"redpower logic recipes OK: {gates} gates, {len(recipes) - gates} parts")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
