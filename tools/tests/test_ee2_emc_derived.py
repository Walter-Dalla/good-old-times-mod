#!/usr/bin/env python3
"""Test of the values tools/ee2-emc-table.py derives from recipes, and of the list of items without a value.

Usage (from any folder):
    python3 -I tools/tests/test_ee2_emc_derived.py

Reads the committed files, and runs the derivation over recipes written here; needs no reference. Exit 0 = every
case passed, 1 = a case failed.
"""

import importlib.util
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True  # importing the tool leaves no cache folder in the repository
TOOL = Path(__file__).resolve().parent.parent / "ee2-emc-table.py"
spec = importlib.util.spec_from_file_location("ee2_emc_table", TOOL)
tool = importlib.util.module_from_spec(spec)
spec.loader.exec_module(tool)

G = "good-old-times:"
failures = []


def check(what, found, expected):
    if found != expected:
        failures.append(what)
        print("FAIL %s: %r, expected %r" % (what, found, expected))


def shipped():
    table = json.loads(tool.read(tool.DATA / "emc.json"))
    without = json.loads(tool.read(tool.DATA / "no_emc.json"))
    curated = json.loads(tool.read(tool.TABLE))

    check("tin_block, nine ingots of 256", table[G + "tin_block"]["emc"], 2304)
    check("refined_iron_ingot, one iron ingot", table[G + "refined_iron_ingot"]["emc"], 256)
    # nine nuggets of a ninth, rounded down, would make an ingot worth more than they cost; a crop drops the small iron dust
    for name in ("electronic_circuit", "macerator", "copper_cable", "apatite", "tin_nugget", "silver_nugget", "small_iron_dust"):
        check(name + " has no value", G + name in without, True)
    check("ids in both files", sorted(set(table) & set(without)), [])
    check("the list is sorted, with no repeat", without, sorted(set(without)))
    check("derived ids without a value", [item for item in curated["derived"] if item not in table], [])
    check("the curated list has no repeat", len(set(curated["derived"])), len(curated["derived"]))
    check("planned ids", [item for item in curated["planned_without_value"] if item not in without], [])
    check("registered ids in neither file", sorted(tool.registered() - set(table) - set(without)), [])
    check("places of the derived entries", [table[item]["order"] for item in sorted(curated["derived"])],
          [[tool.DERIVED_ORDER, n] for n in range(len(curated["derived"]))])


def derivation():
    """Each rule of the derivation, over a game of a few recipes."""
    files = {"game": {
        "data/a/tags/item/metal.json": {"values": ["a:gold", {"id": "a:iron", "required": False}, "#a:none"]},
        "data/a/recipe/plate.json": {"pattern": ["MM", " M"], "key": {"M": "#a:metal"}, "result": {"id": "a:plate", "count": 2}},
        "data/a/recipe/gear.json": {"ingredients": [{"ingredient": "a:plate", "count": 2}, "a:gold"], "result": {"id": "a:gear"}},
        "data/a/recipe/gear_dear.json": {"ingredients": ["a:gold", "a:gold", "a:gold"], "result": {"id": "a:gear"}},
        "data/a/recipe/wet.json": {"ingredient": "minecraft:water_bucket", "result": {"id": "a:wet"}},
        "data/a/recipe/bath.json": {"ingredient": "a:iron", "fluid": "a:water", "result": {"id": "a:bath"}},
        "data/a/recipe/lost.json": {"ingredients": ["a:iron", "a:unknown"], "result": {"id": "a:lost"}},
        "data/a/recipe/pressed.json": {"ingredient": "a:iron", "count": 3, "result": {"id": "a:pressed"}},
        "data/a/recipe/iron.json": {"ingredient": "a:gold", "result": "a:iron"},
    }}
    entries = {item: {"emc": value} for item, value in {"a:iron": 5, "a:gold": 100, "minecraft:bucket": 768, "minecraft:water_bucket": 769}.items()}
    costs = tool.recipe_costs(entries, tool.recipes(files, tool.item_tags(files)))
    check("derivation", costs, {"a:plate": (7, "plate"),    # three of the cheapest metal, 15 // 2
                                "a:gear": (114, "gear"),    # 7 + 7 + 100, under the 300 of the other recipe
                                "a:pressed": (15, "pressed"),
                                "a:wet": (1, "wet")})       # the bucket comes back


def main():
    shipped()
    derivation()
    print("FAILED: %d" % len(failures) if failures else "EMC derived values OK")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
