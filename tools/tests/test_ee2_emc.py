#!/usr/bin/env python3
"""Test of tools/ee2-emc-table.py: the values that come from the pack, and the adjustments.

Usage (from any folder):
    python3 -I tools/tests/test_ee2_emc.py [--reference <dir>]

Builds the table twice in memory from the original's code and compares the result with facts fixed here and with
the committed file. <dir> defaults to .reference/ftb-retro of this checkout or, in an agent worktree, of the main
checkout that holds it; without one the test says so and exits 0. Exit 0 = every case passed, 1 = a case failed.
"""

import argparse
import importlib.util
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True  # importing the tool leaves no cache folder in the repository
ROOT = Path(__file__).resolve().parent.parent.parent
TOOL = ROOT / "tools/ee2-emc-table.py"
spec = importlib.util.spec_from_file_location("ee2_emc_table", TOOL)
tool = importlib.util.module_from_spec(spec)
spec.loader.exec_module(tool)

G, M = "good-old-times:", "minecraft:"
LOWERED = {M + "iron_door": 512, M + "oak_door": 16, M + "oak_sign": 17, M + "mossy_cobblestone": 9, M + "brick_stairs": 64,
           M + "nether_brick_stairs": 4, M + "nether_brick_fence": 3, M + "stone_button": 1}
VALUES = {M + "iron_ingot": 256, M + "diamond": 8192, M + "oak_planks": 8, M + "spruce_planks": 8,
          G + "bronze_ingot": 255,  # Forestry's own bronze is worth 128 in its integration, which the pack never runs
          G + "dark_matter": 139264, G + "red_matter": 466944, G + "klein_star_omega": 25165824,
          G + "alchemical_chest": 8987, G + "transmutation_tablet": 260,
          # the original reads another entry before writing it: these come out too low, and stay so
          M + "fishing_rod": 12, M + "red_bed": 144, M + "jack_o_lantern": 144, M + "fire_charge": 298}
REMOVED = [M + "emerald", M + "brewing_stand"] + [G + "emerald_" + kind for kind in ("axe", "hoe", "pickaxe", "shovel", "sickle", "sword")]
ORDER = {M + "oak_log": [17, 0], M + "charcoal": [263, 1], M + "iron_ingot": [265, 0]}
# Highest metas the integrations register, after the original's own list: gems and ingots of RedPower, its stones,
# the Iron Chests. The tungsten ore is the one of RedPower's ores with a value, and its meta is registered by nobody.
LISTED = {G + "sapphire": True, G + "basalt_brick": True, G + "crystal_chest": True, G + "tungsten_ore": False,
          M + "chiseled_stone_bricks": False}

failures = []


def check(what, found, expected):
    if found != expected:
        failures.append(what)
        print("FAIL %s: %r, expected %r" % (what, found, expected))


def reference_folder():
    """This checkout's reference, or the one of the checkout a worktree under .claude/worktrees/ belongs to."""
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path)
    given = parser.parse_args().reference
    if given:
        return given
    folders = [base / ".reference/ftb-retro" for base in (ROOT, *ROOT.parents)]
    return next((folder for folder in folders if folder.is_dir()), folders[0])


def main():
    reference = reference_folder()
    if not reference.is_dir():
        print("no reference at %s: nothing tested" % reference)
        return 0
    files, awaiting = tool.build(reference)
    again, _ = tool.build(reference)
    check("a second run changes no byte", again, files)
    path = tool.DATA / "emc.json"
    check("the committed file is what the tool writes", path.is_file() and path.read_text(encoding="utf-8") == files[path], True)

    table = json.loads(files[path])
    for item, value in {**LOWERED, **VALUES}.items():
        check(item, table.get(item, {}).get("emc"), value)
    check("curated list of lowered values", {item: new for item, (_, new) in json.loads(tool.read(tool.TABLE))["lowered"].items()}, LOWERED)
    for item in REMOVED:
        check(item + " has no value", item in table, False)
    for item, order in ORDER.items():
        check(item + " order", table[item]["order"], order)
    for item, listed in LISTED.items():
        check(item + " listed", table[item]["listed"], listed)
    check("no entry left with an original name", [item for item in table if item.startswith("ee2:")], [])
    mapped = json.loads(tool.read(tool.TABLE))["ee2"].values()
    present = tool.registered()
    check("entries left for a later run", sorted(awaiting), sorted(item for item in mapped if item not in present))
    check("an unregistered id is not written", [item for item in awaiting if item in table], [])
    unregistered(reference, mapped)
    check("keys are sorted", list(table), sorted(table))
    check("one order per entry", len({tuple(entry["order"]) for entry in table.values()}), len(table))

    curated = tool.read(tool.TABLE)
    for what, old, new in (("an old value that is not the pack's", "[1536, 512]", "[1535, 512]"),
                           ("a removed id the pack does not value", '"minecraft:emerald"', '"minecraft:bedrock"'),
                           ("an entry of the original nobody names", '"ee2:eeTorch:0"', '"ee2:eeTorch:1"')):
        refused(what, reference, curated, old, new)

    print("FAILED: %d" % len(failures) if failures else "EMC pack table OK: %d entries" % len(table))
    return 1 if failures else 0


def unregistered(reference, mapped):
    """An entry of the original is written only once the project registers its id."""
    real, present, torch = tool.registered, tool.registered(), G + "interdiction_torch"
    try:
        for what, items, written in (("registered", present | set(mapped), True), ("not registered", present - {torch}, False)):
            tool.registered = lambda: items
            entries, awaiting = tool.pack_table(reference, tool.default_jar(reference), json.loads(tool.read(tool.TABLE)))
            check("a %s id is written" % what, torch in entries, written)
            check("a %s id waits" % what, torch in awaiting, not written)
    finally:
        tool.registered = real


def refused(what, reference, curated, old, new):
    """The tool stops when the curated table says something the original does not."""
    check(what + " (text to change)", old in curated, True)
    wrong = json.loads(curated.replace(old, new))
    try:
        tool.pack_table(reference, tool.default_jar(reference), wrong)
    except tool.TableError:
        return
    check(what + " is refused", False, True)


if __name__ == "__main__":
    sys.exit(main())
