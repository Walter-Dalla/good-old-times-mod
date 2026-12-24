#!/usr/bin/env python3
"""Writes the table of what covalence dust repairs, from the original Equivalent Exchange 2.

Reads every AddRepairRecipe statement of the original (the vanilla items in EEMaps, the
IndustrialCraft 2 and RedPower 2 items in the addon classes) and writes, per item, the grade of
the dust and how many it takes: src/main/resources/data/good-old-times/ee2/repair.json. A
statement the script cannot read, or an addon item it does not know, stops it. An addon item with
no row in docs/modpack/ids.md is left out and printed. Python 3 standard library only.

Usage (from the repository root, or any folder):
    python3 -I tools/ee2-repair-table.py [--reference <dir>]          write the file
    python3 -I tools/ee2-repair-table.py [--reference <dir>] --check  exit 1 if the committed file differs

<dir> holds decompiled-named/ (default .reference/ftb-retro; an agent worktree has none, so pass
the main checkout's folder). When it is absent the script says so and exits 0.
"""

import argparse
import json
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
TARGET = REPO / "src/main/resources/data/good-old-times/ee2/repair.json"
IDS = REPO / "docs/modpack/ids.md"
SOURCES = "decompiled-named/EE2ClientV1.4.6.7/ee"
FILES = ("EEMaps.java", "EEAddonIC2.java", "EEAddonRP2.java", "EEAddonBC.java")
VANILLA_ROWS = 49

GRADES = {"lcov": "low", "mcov": "medium", "hcov": "high"}

# Addon item in the original -> path of the project's id.
ADDON = {
    "treetap": "treetap",
    "rubberBoots": "rubber_boots",
    "compositeArmor": "composite_vest",
    "wrench": "ic2_wrench",
    "cutter": "cutter",
}
ADDON.update({f"bronze{piece}": f"bronze_{piece.lower()}" for piece in (
    "Pickaxe", "Axe", "Sword", "Shovel", "Hoe", "Helmet", "Chestplate", "Leggings", "Boots")})
ADDON.update({f"rp2{tool}{gem}": f"{gem.lower()}_{tool.lower()}"
              for tool in ("Pickaxe", "Axe", "Sword", "Hoe", "Shovel", "Sickle")
              for gem in ("Ruby", "Emerald", "Sapphire")})
ADDON.update({
    "rp2SickleWood": "wooden_sickle",
    "rp2SickleStone": "stone_sickle",
    "rp2SickleIron": "iron_sickle",
    "rp2SickleGold": "golden_sickle",
    "rp2SickleDiamond": "diamond_sickle",
})

STATEMENT = re.compile(r"(?<!void )\bAddRepairRecipe\((?P<arguments>[^;]*)\);")
VANILLA = re.compile(r"new ItemStack\(Item\.([A-Z_]+), 1, -1\), multiStack\((\w+)\(\), (\d+)\)")
ADDED = re.compile(r'getRepairable\((?:Items\.getItem\("(\w+)"\)|(\w+))\), new Object\[\]\{((?:EEMaps\.\w+\(\)(?:, )?)+)\}')


def fail(message: str) -> None:
    sys.exit(f"ee2-repair-table: {message}")


def grade(name: str, where: str) -> str:
    if name not in GRADES:
        fail(f"{where}: unknown dust {name}()")
    return GRADES[name]


def read_rows(folder: Path, registered: set) -> tuple:
    """The rows of every statement and the addon items the project does not have."""
    rows, skipped, vanilla = {}, [], 0
    for file in FILES:
        source = (folder / file).read_text(encoding="utf-8")
        for statement in STATEMENT.finditer(source):
            where = f"{file}:{source.count(chr(10), 0, statement.start()) + 1}"
            arguments = " ".join(statement["arguments"].split())
            if match := VANILLA.fullmatch(arguments):
                item = "minecraft:" + match[1].lower()
                dust, count = grade(match[2], where), int(match[3])
                vanilla += 1
            elif match := ADDED.fullmatch(arguments):
                name = match[1] or match[2]
                if name not in ADDON:
                    fail(f"{where}: unknown addon item {name}")
                item = "good-old-times:" + ADDON[name]
                dusts = re.findall(r"EEMaps\.(\w+)\(\)", match[3])
                if len(set(dusts)) != 1:
                    fail(f"{where}: more than one grade of dust")
                dust, count = grade(dusts[0], where), len(dusts)
                if item not in registered:
                    skipped.append(f"{name} ({item})")
                    continue
            else:
                fail(f"{where}: cannot read AddRepairRecipe({arguments})")
            if item in rows:
                fail(f"{where}: second row for {item}")
            rows[item] = {"dust": dust, "count": count}
    if vanilla != VANILLA_ROWS:
        fail(f"{vanilla} vanilla rows, {VANILLA_ROWS} expected")
    return rows, skipped


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=REPO / ".reference/ftb-retro", help="folder with decompiled-named/")
    parser.add_argument("--check", action="store_true", help="compare with the committed file instead of writing")
    args = parser.parse_args()
    folder = args.reference / SOURCES
    if not folder.is_dir():
        print(f"no reference at {args.reference}: nothing read")
        return 0
    registered = set(re.findall(r"^\| `(good-old-times:\w+)` \| item \|", IDS.read_text(encoding="utf-8"), re.MULTILINE))
    rows, skipped = read_rows(folder, registered)
    for item in skipped:
        print(f"skipped, not in the project: {item}")
    lines = [f"  {json.dumps(item)}: {json.dumps(rows[item])}" for item in sorted(rows)]
    text = "{\n" + ",\n".join(lines) + "\n}\n"
    if args.check:
        if not TARGET.is_file() or TARGET.read_text(encoding="utf-8") != text:
            print(f"differs: {TARGET.relative_to(REPO)}", file=sys.stderr)
            return 1
        print(f"ee2 repair table OK: {len(rows)}")
        return 0
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    TARGET.write_text(text, encoding="utf-8")
    print(f"wrote {TARGET.relative_to(REPO)}: {len(rows)} rows")
    return 0


if __name__ == "__main__":
    sys.exit(main())
