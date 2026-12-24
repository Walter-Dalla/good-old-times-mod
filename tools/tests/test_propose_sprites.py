#!/usr/bin/env python3
"""Self-test of tools/propose-sprites/.

Usage (from any folder):
    python3 -I tools/tests/test_propose_sprites.py [--reference <dir>] [case...]      (no case: every case)

<dir> holds decompiled-named/ and original/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder); a case that needs it is skipped with a message where it is missing. The case
`layer` needs no reference: it reads a small mod written here. Every case together takes about 2 min. Exit 0 =
every case passed or was skipped, 1 = a case failed (the reason is printed), 2 = unknown case name.
"""

import argparse
import contextlib
import io
import json
import re
import runpy
import subprocess
import sys
import tempfile
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent.parent
TOOL = REPO / "tools/propose-sprites"
PROPOSE = TOOL / "propose.py"
CUTTER = REPO / "tools/cut-sprites.py"
CONTACT = TOOL / "contact.py"
DEFAULT_REFERENCE = REPO / ".reference/ftb-retro"

# Measured with the prototype, before the move, at 60cfeccb:
#   python3 -I .impl/smart-strategies/proto/sprites/propose.py eval forestry logistics enderstorage
#   == forestry: 290 textures; colour votes {'wool': 0, 'dye': 0}; 418 catalog entries; 47 evaluator errors
#      tile: 126 -> SURE 42 (right 42), DOUBT 21 (right 20), NONE 63 (right 0)
#      whole: 164 -> SURE 13 (right 13), DOUBT 15 (right 7), NONE 136 (right 0)
#   == logistics: 41 textures; colour votes {'wool': 0, 'dye': 0}; 38 catalog entries; 3 evaluator errors
#      tile: 13 -> SURE 2 (right 2), DOUBT 3 (right 2), NONE 8 (right 0)
#      whole: 28 -> SURE 3 (right 3), DOUBT 14 (right 13), NONE 11 (right 0)
#   == enderstorage: 53 textures; colour votes {'wool': 0, 'dye': 0}; 3 catalog entries; 0 evaluator errors
#      tile: 50 -> SURE 0 (right 0), DOUBT 48 (right 0), NONE 2 (right 0)
#      whole: 3 -> SURE 1 (right 1), DOUBT 1 (right 1), NONE 1 (right 0)
# A row added to these groups in tools/cut-sprites.py moves the numbers: measure them again with the command.
RIGHT = {
    "forestry": {"tile": [130, 27, 0], "whole": [21, 8, 0]},
    "logistics": {"tile": [2, 2, 0], "whole": [3, 13, 0]},
    "enderstorage": {"tile": [0, 0, 0], "whole": [1, 1, 0]},
}

# A base game and a mod of two items, enough for the evaluator: one item with one tile, one drawn in layers.
GAME = """
public class Item {
   protected int sprite;
   public int id;
   private String key;
   public Item(int number) { this.id = 256 + number; }
   public Item setSprite(int index) { this.sprite = index; return this; }
   public Item setKey(String name) { this.key = "item." + name; return this; }
   public String getTranslationKey() { return this.key; }
   public int getSprite(int metadata) { return this.sprite; }
   public int getSprite(int metadata, int layer) { return this.getSprite(metadata); }
}
"""
MOD = {
    "mod_Sample": """
public class mod_Sample extends BaseMod {
   public static Item plainGadget;
   public static Item layeredGadget;
   public void load() {
      plainGadget = new SamplePlain(700).setSprite(3).setKey("plainGadget");
      layeredGadget = new SampleLayered(701).setSprite(4).setKey("layeredGadget");
   }
}
""",
    "SamplePlain": """
public class SamplePlain extends Item {
   public SamplePlain(int number) { super(number); }
   public String getTextureFile() { return "/sample/items.png"; }
}
""",
    "SampleLayered": """
public class SampleLayered extends SamplePlain {
   public SampleLayered(int number) { super(number); }
   public int getSprite(int metadata, int layer) { return layer == 0 ? 4 : 5; }
}
""",
}


class Failure(Exception):
    pass


class Skip(Exception):
    pass


def expect(what, got, wanted):
    if got != wanted:
        raise Failure(f"{what}: got {got}, expected {wanted}")


def run(script, *arguments):
    done = subprocess.run([sys.executable, "-I", str(script), *map(str, arguments)], capture_output=True, text=True)
    if done.returncode:
        raise Failure(f"{script.name} exited {done.returncode}: {done.stderr.strip()[-600:]}")
    return done.stdout


def need_reference(options):
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")


def evaluate(options, folder):
    """`eval` finds as many right rows as the prototype, in the groups this repository already cut."""
    need_reference(options)
    with ThreadPoolExecutor() as pool:         # one process per group: the groups do not depend on each other
        printed = dict(zip(RIGHT, pool.map(lambda group: run(PROPOSE, "eval", group, "--reference", options.reference), RIGHT)))
    for group, wanted in RIGHT.items():
        got = {}
        for line in printed[group].splitlines():
            found = re.match(r" +(tile|whole): \d+ -> ", line)
            if found:
                got[found[1]] = [int(n) for n in re.findall(r"\(right (\d+)\)", line)]
        expect(f"right rows of {group}, by SURE, DOUBT, NONE", got, wanted)


def tables(options, folder):
    """`eval` also measures the rows that only a table of tools/tables/ gives (RedPower's lamps)."""
    need_reference(options)
    lamp = "block/white_lamp.png"
    expect(f"{lamp} written in tools/cut-sprites.py itself", lamp in runpy.run_path(str(CUTTER), run_name="cut")["SPRITES"], False)
    out = folder / "eval.json"
    run(PROPOSE, "eval", "redpower", "--reference", options.reference, "--out", out)
    rows = {row["path"]: row["want"] for row in json.loads(out.read_text(encoding="utf-8"))["redpower"]}
    expect(f"row of {lamp} in eval", rows.get(lamp), ["RedPowerLighting-2.0pr5b2.zip", "eloraam/lighting/lighting1.png", 16])


def todo(options, folder):
    """The animated oil and fuel are never SURE, and the Portal Gun is not proposed."""
    need_reference(options)
    proposals = folder / "todo.json"
    printed = run(PROPOSE, "todo", "buildcraft", "portalgun", "--rows", "--reference", options.reference, "--out", proposals)
    lines = printed.splitlines()
    for path in ("block/oil_still.png", "block/oil_flow.png", "block/fuel_still.png", "block/fuel_flow.png"):
        rows = [line for line in lines if f" {path} " in line]
        expect(f"rows of {path}", len(rows), 1)
        expect(f"{path} is DOUBT", rows[0].split()[0], "DOUBT")
        expect(f"{path} says why", "animated in game" in rows[0], True)
    expect("line of the portalgun group", [line for line in lines if "portalgun" in line], ["== portalgun: no texture to replace"])
    sheet = folder / "sheet.png"
    printed = run(CONTACT, proposals, sheet, "--status", "DOUBT", "--only", "block/oil_", "--reference", options.reference)
    expect("tiles on the contact sheet", re.findall(r"(oil_\w+)=", printed), ["oil_still", "oil_flow"])
    expect("the contact sheet is a PNG", sheet.read_bytes()[:8], b"\x89PNG\r\n\x1a\n")


def layer(options, folder):
    """An item whose sprite method takes a layer is DOUBT; the same item without that method is SURE."""
    sys.dont_write_bytecode = True
    sys.path.insert(0, str(TOOL))
    import catalog
    import propose

    game = folder / "decompiled-named" / catalog.MC
    mod = folder / "decompiled-named/sample"
    mods = folder / "original/mods"
    for path in (game, mod, mods):
        path.mkdir(parents=True)
    (game / "Item.java").write_text(GAME, encoding="utf-8")
    for name, text in MOD.items():
        (mod / f"{name}.java").write_text(text, encoding="utf-8")
    encode = runpy.run_path(str(CUTTER), run_name="cut")["encode"]
    with zipfile.ZipFile(mods / "sample.zip", "w") as archive:
        archive.writestr("sample/items.png", encode([[(200, 40, 40, 255)] * 256 for _ in range(256)]))

    catalog.GROUPS["sample"] = (["sample"], [], [])
    archives = propose.Archive(str(folder))
    matcher = propose.Matcher("sample", archives)
    names = propose.Names()
    plain, layered = (matcher.propose(names.parse(f"item/{name}_gadget.png")) for name in ("plain", "layered"))
    expect("item with one tile", (plain["status"], plain["row"], plain["why"]), ("SURE", ("sample.zip", "sample/items.png", 3), []))
    expect("item drawn in layers", (layered["status"], layered["why"]),
           ("DOUBT", ["the sprite method of SampleLayered takes a layer: the original draws more than one tile"]))

    printed = io.StringIO()
    with contextlib.redirect_stdout(printed):
        propose.listing("sample", archives)
    listed = {line.split()[2]: (line.split()[0], line.endswith("takes a layer: SampleLayered"))
              for line in printed.getvalue().splitlines() if line.startswith("  ")}
    expect("the listing: status, and whether it names the layer", listed,
           {"SamplePlain#0": ("SURE", False), "SampleLayered#0": ("DOUBT", True)})


def absent(options, folder):
    """Without the reference each command says so in one line, exits 0 and writes nothing."""
    where = ("--reference", folder / "absent")
    for printed in (run(PROPOSE, "todo", "ic2", "--out", folder / "out.json", *where),
                    run(CONTACT, folder / "out.json", folder / "out.png", *where),
                    run(TOOL / "catalog.py", "ic2", *where)):
        expect("lines without a reference", len(printed.splitlines()), 1)
    expect("files written without a reference", list(folder.iterdir()), [])


CASES = {"absent": absent, "layer": layer, "todo": todo, "tables": tables, "eval": evaluate}


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with decompiled-named/ and original/")
    parser.add_argument("cases", nargs="*", metavar="case", help=", ".join(CASES))
    options = parser.parse_args(argv)
    unknown = [name for name in options.cases if name not in CASES]
    if unknown:
        print(f"unknown case: {', '.join(unknown)} (known: {', '.join(CASES)})", file=sys.stderr)
        return 2
    failed = 0
    for name in options.cases or CASES:
        with tempfile.TemporaryDirectory() as folder:
            try:
                CASES[name](options, Path(folder))
                print(f"ok   {name}")
            except Skip as reason:
                print(f"skip {name}: {reason}")
            except Failure as reason:
                failed += 1
                print(f"FAIL {name}: {reason}", file=sys.stderr)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
