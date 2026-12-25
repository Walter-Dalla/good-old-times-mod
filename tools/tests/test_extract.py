#!/usr/bin/env python3
"""Self-test of the extractors in tools/extract/.

Usage (from any folder):
    python3 -I tools/tests/test_extract.py [--reference <dir>] [--minecraft-jar <jar>] [--conventions-jar <jar>] [case...]
(no case: every case)

<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the
main checkout's folder). The two jars are looked for, by default, in the .gradle/loom-cache of the checkout that
holds the reference and in the Gradle cache of the user. A case whose input is not on this machine says so and is skipped. Exit 0 = every
case passed or was skipped, 1 = a case failed (the reason is printed), 2 = unknown case name.
"""

import argparse
import json
import os
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent.parent
DEFAULT_REFERENCE = REPO / ".reference/ftb-retro"
BEES = REPO / "tools/extract/forestry-bees.py"
CRATES = REPO / "tools/extract/forestry-crates.py"
CRATES_TABLE = REPO / "tools/tables/forestry-crates.json"
EMC = REPO / "tools/extract/ee2-emc.py"
EMC_CHECK = REPO / "tools/extract/ee2-emc-check.py"
CHARM = REPO / "tools/extract/ee2-repair-charm.py"
CHARM_TABLE = REPO / "src/main/resources/data/good-old-times/ee2/repair_charm.json"
CHARM_SOURCE = "decompiled-named/EE2ClientV1.4.6.7/ee/ItemRepairCharm.java"
COVERS = REPO / "tools/extract/redpower-covers.py"
COVERS_BASE = "decompiled-named/RedPowerCore-2.0pr5b2/RedPowerBase.java"
GATES = REPO / "tools/extract/redpower-gate-index.py"
GATE_STATES = REPO / "build/gate-index.tsv"
GATE_MODELS = REPO / "tools/extract/redpower-gate-models.py"
GATE_ARCHIVE = "original/mods/RedPowerLogic-2.0pr5b2.zip"
GATES_SOURCE = "decompiled-named/RedPowerLogic-2.0pr5b2/eloraam/logic/RenderLogicSimple.java"
LOGIC_RECIPES = REPO / "tools/extract/redpower-logic-recipes.py"
LOGIC_TABLE = REPO / "tools/tables/redpower-logic.json"
LOGIC_PARTS_TABLE = REPO / "tools/tables/redpower-logic-parts.json"
LOGIC_SOURCE = "decompiled-named/RedPowerLogic-2.0pr5b2/RedPowerLogic.java"
FORESTRY = "decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry"


class Failure(Exception):
    pass


class Skip(Exception):
    pass


def expect(what, got, wanted):
    if got != wanted:
        raise Failure(f"{what}: got {got}, expected {wanted}")


def execute(script, *arguments):
    return subprocess.run([sys.executable, "-I", str(script), *map(str, arguments)], capture_output=True, text=True)


def run(script, *arguments):
    done = execute(script, *arguments)
    if done.returncode:
        raise Failure(f"{script.name} exited {done.returncode}: {done.stderr.strip()[-600:]}")
    return done.stdout


def without_reference(script, folder, *arguments):
    """The script says so and exits 0, writing nothing, where .reference/ is missing."""
    out = folder / "nothing"
    printed = run(script, "--reference", folder / "absent", *arguments, out)
    expect(f"{script.name} lines without a reference", len(printed.splitlines()), 1)
    expect(f"{script.name} wrote without a reference", out.exists(), False)


def bees(options, folder):
    without_reference(BEES, folder)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    first, second = folder / "bees-1.json", folder / "bees-2.json"
    run(BEES, "--reference", options.reference, first)
    run(BEES, "--reference", options.reference, second)
    counts = {key: len(value) for key, value in json.loads(first.read_text(encoding="utf-8")).items()}
    expect("counts", counts, {"species": 32, "alleles": 66, "mutations": 40, "never_registered": 5, "hives": 6, "climate": 23})
    expect("same bytes in two runs", first.read_bytes() == second.read_bytes(), True)

    # a statement the parser does not know, put at the start of a table method, is an error and not a silent loss
    shutil.copytree(options.reference / FORESTRY, folder / "changed" / FORESTRY)
    table = folder / "changed" / FORESTRY / "apiculture/genetics/SpeciesTemplates.java"
    text = table.read_text(encoding="utf-8")
    head = "getDefaultTemplate() {\n"
    expect("places to put the unknown statement", text.count(head), 1)
    table.write_text(text.replace(head, head + "      unknownStatement();\n"), encoding="utf-8")
    failed = execute(BEES, "--reference", folder / "changed", folder / "changed.json")
    expect("an unknown statement fails", failed.returncode != 0 and "unknownStatement" in failed.stderr, True)


def crates(options, folder):
    without_reference(CRATES, folder)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    out = folder / "crates.json"
    run(CRATES, "--reference", options.reference, out)
    extracted = json.loads(out.read_text(encoding="utf-8"))
    rule, originals = extracted["rule"], list(extracted["crates"].values())
    table = json.loads(CRATES_TABLE.read_text(encoding="utf-8"))
    family = table["families"]["all"]

    # the table keeps the order of the original's declarations
    expect("crates", (len(originals), len(family)), (57, 57))
    for original, crate in zip(originals, family):
        expect(f"tile of crated_{crate['key']}", crate["tile"], original["tile"])
    expect("tile of the empty crate", next(row for row in table["rows"] if row["id"] == "crate")["sprite"]["tile"], rule["empty_crate"]["tile"])

    expect("units packed, unpacked and thrown", [rule[way]["content"] for way in ("crating", "uncrating", "opening")], [9, 9, 9])
    water = lambda numbers: {"fluid": "minecraft:water", "amount": numbers["water"]}
    empty = rule["empty_crate"]
    wanted = {"crate": {"time": empty["time"], **water(empty), "pattern": empty["pattern"], "key": {"#": "#minecraft:logs"},
                        "result": {"id": "good-old-times:crate", "count": empty["count"]}}}
    for original, crate in zip(originals, family):
        full = f"good-old-times:crated_{crate['key']}"
        ore = original["ore"] or ""
        # an ingot goes in by its ore-dictionary name, today a tag; nikolite's dust has no tag
        content = f"#c:ingots/{ore[len('ingot'):].lower()}" if ore.startswith("ingot") else crate["content"]
        wanted[f"crating_{crate['key']}"] = {"time": rule["crating"]["time"], **water(rule["crating"]), "box": "good-old-times:crate",
                                             "pattern": ["###"] * 3, "key": {"#": content}, "result": {"id": full}}
        wanted[f"uncrating_{crate['key']}"] = {"time": rule["uncrating"]["time"], "pattern": ["#"], "key": {"#": full},
                                               "result": {"id": crate["content"], "count": rule["uncrating"]["content"]}}
    recipes = {recipe["id"]: recipe["recipe"] for recipe in table["machine_recipes"]}
    expect("recipe ids", sorted(recipes), sorted(wanted))
    for name, recipe in wanted.items():
        expect(f"recipe {name}", recipes[name], recipe)

    # a content the parser does not know is an error and not a silent loss
    shutil.copytree(options.reference / FORESTRY, folder / "changed" / FORESTRY)
    items = folder / "changed" / FORESTRY / "config/ConfigureItems.java"
    text = items.read_text(encoding="utf-8")
    known = "new ItemStack(Block.COBBLESTONE)"
    expect("places to put the unknown content", text.count(known), 1)
    items.write_text(text.replace(known, "unknownContent()"), encoding="utf-8")
    failed = execute(CRATES, "--reference", folder / "changed", folder / "changed.json")
    expect("an unknown content fails", failed.returncode != 0 and "unknownContent" in failed.stderr, True)


def minecraft_jar(options):
    if options.minecraft_jar:
        return options.minecraft_jar
    for root in (options.reference.resolve().parent.parent, REPO):
        found = sorted(root.glob(".gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-common-*/26.4/minecraft-common-*-26.4.jar"))
        if found:
            return found[0]
    raise Skip("no minecraft-common-*-26.4.jar: compile once, or pass --minecraft-jar")


def conventions_jar(options):
    if options.conventions_jar:
        return options.conventions_jar
    home = Path(os.environ.get("GRADLE_USER_HOME") or Path.home() / ".gradle")
    folder = home / "caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-convention-tags-v2"
    found = [jar for jar in folder.glob("*/*/*.jar") if not jar.stem.endswith("-sources")]
    if not found:
        raise Skip("no fabric-convention-tags-v2 jar in the Gradle cache: compile once, or pass --conventions-jar")
    return max(found, key=lambda jar: jar.stat().st_mtime)


def emc(options, folder):
    jars = ["--minecraft-jar", folder / "absent.jar"]
    without_reference(EMC, folder, *jars)
    without_reference(EMC_CHECK, folder, *jars, "--conventions-jar", folder / "absent.jar")
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    jars[1] = minecraft_jar(options)
    out = folder / "emc"
    run(EMC, "--reference", options.reference, *jars, out)

    # The numbers were measured with the prototype, before the move, at 60cfeccb:
    #   python3 -I .impl/smart-strategies/proto/ee2-emc/extract.py <repo> <folder with data/ of the 26.4 jar> <out>
    #   -> "entradas no mapa base: 288 | com addons: 350 | ids 26.4 distintos (com Iron Chests): 353"
    # The 7 legacy entries without an id are RedPower's handsaws, leaves and logs: when the project registers them
    # in docs/modpack/ids.md, both numbers below change with it.
    table = json.loads((out / "emc.json").read_text(encoding="utf-8"))
    lines = [line.split("\t") for line in (out / "emc.tsv").read_text(encoding="utf-8").splitlines()]
    expect("values in emc.json", len(table), 353)
    expect("columns of emc.tsv", lines[0], ["ordem", "legado", "meta", "EMC", "id_26.4", "origem"])
    expect("entries in emc.tsv", len(lines) - 1, 350)
    expect("entries without an id", sum(line[4] == "-" for line in lines[1:]), 7)
    expect("a few values", [table[f"minecraft:{name}"] for name in ("cobblestone", "iron_ingot", "gold_ingot", "diamond")], [1, 256, 2048, 8192])

    jars += ["--conventions-jar", conventions_jar(options)]
    run(EMC_CHECK, "--reference", options.reference, *jars, out)
    # Same source: python3 -I .impl/smart-strategies/proto/ee2-emc/check.py <repo> <data folder> <conventions jar> <out>
    # Only the 1.2.5 part is pinned: the counts of the project's own recipes move with every run that adds one.
    report = (out / "check.txt").read_text(encoding="utf-8").splitlines()
    expect("1.2.5 recipes read", report[0], "== 1.2.5: recipes read 177")
    totals = next((line for line in report if line.startswith("  equal to sum//n:")), "")
    expect("1.2.5 totals", totals.split(" | result without")[0],
           "  equal to sum//n: 144 | different: 23 | result worth more than the ingredients: 5")
    for title in ("== modern", "-- vanilla 26.4:", "-- vanilla + project:", "== items the project registers:", "== villager trades read:"):
        expect(f"sections '{title}' in check.txt", sum(line.startswith(title) for line in report), 1)


def covers(options, folder):
    printed = run(COVERS, "--reference", folder / "absent", "--check")
    expect("lines without a reference", len(printed.splitlines()), 1)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    expect("the committed table", run(COVERS, "--reference", options.reference, "--check"), "redpower covers OK: 59\n")

    # an addMaterial of an unknown form, a block without a block of today and a changed value are errors, not a silent loss
    for module in ("RedPowerCore-2.0pr5b2", "RedPowerWorld-2.0pr5b2"):
        shutil.copytree(options.reference / "decompiled-named" / module, folder / "changed/decompiled-named" / module)
    base = folder / "changed" / COVERS_BASE
    text = base.read_text(encoding="utf-8")
    known = 'CoverLib.addMaterial(1, 1, Block.STONE, "stone", "Stone");'
    expect("places to put the change", text.count(known), 1)
    for change, complaint in (("CoverLib.addMaterial(unknownForm());", "unknownForm"),
                              (known.replace("Block.STONE", "Block.SPONGE"), "no block of today for Block.SPONGE"),
                              (known.replace("(1, 1,", "(1, 2,"), "MicroMaterials.java differs")):
        base.write_text(text.replace(known, change), encoding="utf-8")
        failed = execute(COVERS, "--reference", folder / "changed", "--check")
        expect(f"{change} fails", failed.returncode != 0 and complaint in failed.stderr, True)


def charm(options, folder):
    without_reference(CHARM, folder)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    out = folder / "charm.json"
    run(CHARM, "--reference", options.reference, out)
    expect("the committed table", out.read_bytes() == CHARM_TABLE.read_bytes(), True)
    rows = json.loads(out.read_text(encoding="utf-8"))
    expect("rows of each dust", {dust: sum(row["dust"] == dust for row in rows.values()) for dust in ("low", "medium", "high")},
           {"low": 16, "medium": 24, "high": 9})
    expect("a few rows", [rows[f"minecraft:{name}"] for name in ("wooden_pickaxe", "bow", "diamond_shovel")],
           [{"dust": "low", "wear": 20}, {"dust": "low", "wear": 128}, {"dust": "high", "wear": 1550}])

    # a line, a condition or a row the parser does not know is an error and not a silent loss
    changed = folder / "changed" / CHARM_SOURCE
    changed.parent.mkdir(parents=True)
    text = (options.reference / CHARM_SOURCE).read_text(encoding="utf-8")
    for known, change, complaint in (("covalenceValueArray[0] = 20;", "covalenceValueArray[0] = 20;\n      unknownLine();", "unknownLine"),
                                     ("covalenceValueArray[0] = 20;", "", "a row was not read"),
                                     ("i == 46", "i != 46", "getCovalenceType")):
        expect(f"places with {known}", text.count(known), 1)
        changed.write_text(text.replace(known, change), encoding="utf-8")
        failed = execute(CHARM, "--reference", folder / "changed", folder / "changed.json")
        expect(f"{complaint} fails", failed.returncode != 0 and complaint in failed.stderr, True)


def gates(options, folder):
    printed = run(GATES, "--reference", folder / "absent", "--check")
    expect("lines without a reference", len(printed.splitlines()), 1)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    expect("the tiles", run(GATES, "--reference", options.reference).splitlines()[-1], "446 tiles: 197 of sheet 0, 247 of sheet 1, 2 of sheet 2")
    expect("the committed pieces", run(GATES, "--reference", options.reference, "--parts", "--check").startswith("redpower gate parts OK"), True)

    # a call the stand-ins do not have is an error, not a silent loss
    for module in ("RedPowerCore-2.0pr5b2", "RedPowerLogic-2.0pr5b2"):
        shutil.copytree(options.reference / "decompiled-named" / module, folder / "changed/decompiled-named" / module)
    source = folder / "changed" / GATES_SOURCE
    text = source.read_text(encoding="utf-8")
    for known, change, complaint, arguments in (("this.renderWafer(tx);", "this.renderWafer(tx); this.unknownCall();", "unknownCall", ()),
                                                ("(0.28, -0.25, 0.0, 0.7)", "(0.28, -0.25, 0.1, 0.7)", "table of GateParts.java differs", ("--parts", "--check"))):
        expect(f"places with {known}", text.count(known), 1)
        source.write_text(text.replace(known, change), encoding="utf-8")
        failed = execute(GATES, "--reference", folder / "changed", *arguments)
        expect(f"{change} fails", failed.returncode != 0 and complaint in failed.stderr, True)

    # a wrong tile, a wrong lit piece and a state left out are caught, each named
    if not GATE_STATES.is_file():
        raise Skip(f"the planted faults: no {GATE_STATES.relative_to(REPO)}, run GateIndexTest first")
    rows = GATE_STATES.read_text(encoding="utf-8").splitlines()
    states = folder / "states.tsv"
    against = ("--reference", options.reference, "--check", "--states", states)
    states.write_text("\n".join(rows), encoding="utf-8")
    expect("the states as written", run(GATES, *against), "redpower gate index OK: 2390 states, 446 tiles\n")
    at = next(n for n, row in enumerate(rows) if row.startswith("nor_gate\t"))
    *state, tile, lit = rows[at].split("\t")
    for planted, complaint in ((["\t".join((*state, str(int(tile) + 1), lit))], ": tile "),
                               (["\t".join((*state, tile, str(int(lit) ^ 1)))], ": pieces lit "), ([], ": not compared")):
        states.write_text("\n".join(rows[:at] + planted + rows[at + 1:]), encoding="utf-8")
        failed = execute(GATES, *against)
        expect(f"the fault '{complaint}' is caught alone", (failed.returncode, "1 differences" in failed.stderr, complaint in failed.stderr), (1, True, True))


def gate_models(options, folder):
    printed = run(GATE_MODELS, "--reference", folder / "absent", "--check")
    expect("lines without a reference", len(printed.splitlines()), 1)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    expect("the committed models", run(GATE_MODELS, "--reference", options.reference, "--check"),
           "redpower gate models OK: arraycells 16 groups, 95 faces, busxcvr 136 groups, 224 faces, 4 items\n")

    # an unknown line, a shade that is not the face's and a moved corner are errors, not a silent loss
    names = [f"eloraam/logic/{name}.obj" for name in ("arraycells", "busxcvr")]
    with zipfile.ZipFile(options.reference / GATE_ARCHIVE) as archive:
        texts = {name: archive.read(name).decode("ascii") for name in names}
    first = next(line for line in texts[names[0]].splitlines() if line.startswith("vtc"))
    changed = folder / "changed" / GATE_ARCHIVE
    changed.parent.mkdir(parents=True)
    for module in ("RedPowerCore-2.0pr5b2", "RedPowerLogic-2.0pr5b2"):
        shutil.copytree(options.reference / "decompiled-named" / module, folder / "changed/decompiled-named" / module)
    for known, change, complaint in ((first, "vn 0 0 1", "unknown line"), (first, first[:-8] + "0.300000", "a shade"),
                                     ("0.187500", "0.187000", "gate_models.json differs")):
        with zipfile.ZipFile(changed, "w") as archive:
            for name in names:
                archive.writestr(name, texts[name].replace(known, change, 1 if known == first else -1) if name == names[0] else texts[name])
        failed = execute(GATE_MODELS, "--reference", folder / "changed", "--check")
        expect(f"{change} fails", failed.returncode != 0 and complaint in failed.stderr, True)


def gate_items(options, folder):
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    expect("the committed items", run(GATES, "--reference", options.reference, "--items", "--check"), "redpower gate items OK: 25 items\n")

    # an item with other torches lit, or with the torches of another gate, is caught
    for module in ("RedPowerCore-2.0pr5b2", "RedPowerLogic-2.0pr5b2"):
        shutil.copytree(options.reference / "decompiled-named" / module, folder / "changed/decompiled-named" / module)
    source = folder / "changed" / GATES_SOURCE
    text = source.read_text(encoding="utf-8")
    for method, known, change, complaint in (("int getInvTorchState(", "return 7;", "return 5;", "differs from the reference (--items)"),
                                             ("[] getInvTorchVectors(", "return torchMapOr;", "return torchMapNor;", "are not those of the gate just placed")):
        expect(f"places with {method}", text.count(method), 1)
        at = text.index(known, text.index(method))
        source.write_text(text[:at] + change + text[at + len(known):], encoding="utf-8")
        failed = execute(GATES, "--reference", folder / "changed", "--items", "--check")
        expect(f"{change} fails", failed.returncode != 0 and complaint in failed.stderr, True)


def logic_recipes(options, folder):
    printed = run(LOGIC_RECIPES, "--reference", folder / "absent", "--check")
    expect("lines without a reference", len(printed.splitlines()), 1)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    expect("the committed tables", run(LOGIC_RECIPES, "--reference", options.reference, "--check"), "redpower logic recipes OK: 25 gates, 9 parts\n")

    # a wrong cell, a wrong count and a recipe left out of a table are caught, each named alone
    for option, name, known, change in (("--gates", "redpower_timer", '"BWB", "WPW", "ACA"', '"BWB", "WPW", "CAC"'),
                                        ("--gates", "bus_transceiver", '"W": "good-old-times:red_doped_wafer"', '"W": "good-old-times:blue_doped_wafer"'),
                                        ("--parts", "stone_redwire", '"count": 1', '"count": 2'),
                                        ("--parts", "stone_bundle", '"recipe": ', '"was": ')):
        rows = (LOGIC_TABLE if option == "--gates" else LOGIC_PARTS_TABLE).read_text(encoding="utf-8").splitlines()
        at = next(n for n, row in enumerate(rows) if f'"id": "{name}"' in row)
        expect(f"places in {name} with {known}", rows[at].count(known), 1)
        rows[at] = rows[at].replace(known, change)
        planted = folder / "planted.json"
        planted.write_text("\n".join(rows), encoding="utf-8")
        failed = execute(LOGIC_RECIPES, "--reference", options.reference, "--check", option, planted)
        expect(f"the wrong {name} is caught alone", (failed.returncode, len(failed.stderr.splitlines()), f": {name} is " in failed.stderr), (1, 1, True))

    # a statement, an ingredient or a recipe the parser does not know is an error, not a silent loss
    changed = folder / "changed" / LOGIC_SOURCE
    changed.parent.mkdir(parents=True)
    text = (options.reference / LOGIC_SOURCE).read_text(encoding="utf-8")
    known = "ModLoader.addShapelessRecipe("
    for change, complaint in (("ModLoader.addUnknownRecipe(", "unknown statement"), (f"ModLoader.addRecipe(unknownForm());\n{known}", "unknown statement"),
                              ("// ", "no recipe for ['tainted_silicon_chip']")):
        expect(f"places with {known}", text.count(known), 1)
        changed.write_text(text.replace(known, change), encoding="utf-8")
        failed = execute(LOGIC_RECIPES, "--reference", folder / "changed", "--check")
        expect(f"{change} fails", failed.returncode != 0 and complaint in failed.stderr, True)
    changed.write_text(text.replace("Item.STICK", "Item.BOWL"), encoding="utf-8")
    failed = execute(LOGIC_RECIPES, "--reference", folder / "changed", "--check")
    expect("an unknown ingredient fails", failed.returncode != 0 and "no item of today for Item.BOWL" in failed.stderr, True)


CASES = {"bees": bees, "charm": charm, "covers": covers, "crates": crates, "emc": emc, "gate-items": gate_items, "gate-models": gate_models,
         "gates": gates, "logic-recipes": logic_recipes}


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with decompiled-named/")
    parser.add_argument("--minecraft-jar", type=Path, help="the 26.4 common jar (default: searched)")
    parser.add_argument("--conventions-jar", type=Path, help="the fabric-convention-tags-v2 jar (default: searched)")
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
