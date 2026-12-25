#!/usr/bin/env python3
"""Writes the EMC table the mod ships: the pack's values with the owner's adjustments.

Usage (from the repository root, or any folder):
    python3 -I tools/ee2-emc-table.py [--reference <dir>] [--minecraft-jar <jar>]          write the table
    python3 -I tools/ee2-emc-table.py [--reference <dir>] [--minecraft-jar <jar>] --check  write nothing; exit 1
                                                                                           if a committed file differs
    python3 -I tools/ee2-emc-table.py [--reference <dir>] [--minecraft-jar <jar>] --candidates   print the items that
                                                                                           have a recipe and no value

<dir> holds decompiled-named/ and original/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder). When it is absent the tool says so and exits 0. The jar defaults to the common jar
of this Minecraft version in the .gradle/loom-cache of the checkout that holds the reference; the common item tags
(c:) come from the Fabric API jar in the Gradle cache of the user.

Runs tools/extract/ee2-emc.py into a temporary folder, applies tools/tables/ee2-emc.json and writes
src/main/resources/data/good-old-times/ee2/emc.json, one id per line, sorted, and beside it no_emc.json, the sorted
list of the project's items that have no value:
    {"<id>": {"emc": <int above 0>, "order": [<1.2.5 numeric id>, <meta>], "listed": <bool>}}
"order" is the place of the entry in the original's scan of results; "listed" says whether that scan reaches it.

tools/tables/ee2-emc.json (curated by hand, reviewed):
    lowered                 id -> [value of the pack, value here]; an error when the pack's value is another
    removed                 ids of the pack's table that ship without a value
    ee2                     the original's own entries -> id of the project; written once the project registers it, printed until then
    awaiting                the original's own entries with no id in the project yet (printed, not written)
    derived                 raw materials the pack gives no value: they get the cost of their cheapest recipe
    planned_without_value   ids without a value that a later wave registers
Anything the tool does not know is an error, never a guess. Python 3 standard library only.
"""

import argparse
import json
import re
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TABLE = ROOT / "tools/tables/ee2-emc.json"
DATA = ROOT / "src/main/resources/data/good-old-times/ee2"

# Ids of 26.4 that were one numeric id of 1.2.5 told apart by meta, and that the extractor adds without a row of
# their own (tools/extract/ee2-emc.py, "variants without a value of their own").
VARIANTS = {
    "minecraft:spruce_planks": ("Block.PLANKS", 1),
    "minecraft:birch_planks": ("Block.PLANKS", 2),
    "minecraft:jungle_planks": ("Block.PLANKS", 3),
    "minecraft:chiseled_sandstone": ("Block.SANDSTONE", 1),
    "minecraft:cut_sandstone": ("Block.SANDSTONE", 2),
    "minecraft:fern": ("Block.TALLGRASS", 2),
}
# The Iron Chests share one block id; the meta is the position in IronChestType.
IRON_CHESTS = {"good-old-times:%s_chest" % name: name.upper() for name in ("iron", "gold", "diamond", "silver", "crystal")}
IRON_CHESTS["minecraft:copper_chest"] = "COPPER"
IRON_CHEST_BLOCK = "IronChest.ironChestBlock"
ITEMS = ROOT / "src/main/generated/assets/good-old-times/items"
# Inputs that hand a container back, which is not spent.
CONTAINERS = {"minecraft:milk_bucket": "minecraft:bucket", "minecraft:water_bucket": "minecraft:bucket",
              "minecraft:lava_bucket": "minecraft:bucket", "good-old-times:oil_bucket": "minecraft:bucket",
              "minecraft:honey_bottle": "minecraft:glass_bottle"}
DERIVED_ORDER = 100000  # above every numeric id of 1.2.5: derived entries come after the pack's in the scan


class TableError(Exception):
    """The reference, the jar or the curated table does not say what this tool expects."""


def read(path):
    try:
        return path.read_text(encoding="utf-8").replace("\r\n", "\n")
    except FileNotFoundError:
        raise TableError("missing file: %s" % path) from None


def one(pattern, text, what):
    """The only match of a pattern; its groups when it has more than one."""
    found = set(re.findall(pattern, text))
    if len(found) != 1:
        raise TableError("%s: expected one match, found %d" % (what, len(found)))
    return found.pop()


# ---------- numeric ids of 1.2.5 ----------

def config(text):
    """A Forge or RedPower config file as {dotted path: value}; a section opens with "name {" and closes with "}"."""
    values, path = {}, []
    for line in text.split("\n"):
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        if line.endswith("{"):
            path.append(line[:-1].strip())
        elif line == "}":
            path.pop()
        elif "=" in line:
            key, value = line.split("=", 1)
            values[".".join(path + [key.strip()])] = value.strip()
    return values


class LegacyIds:
    """Numeric id of a field the original's statements name ("Block.STONE", "EEItem.darkMatter", "IC2.resin").

    Each id is read where the game or the mod sets it: the constructor, or the config key the constructor reads.
    An item's constructor adds 256 to its argument; a block's does not.
    """

    def __init__(self, reference):
        code, original = reference / "decompiled-named", reference / "original"
        self.minecraft = code / "minecraft-1.2.5-forge/net/minecraft"
        self.ee = code / "EE2ClientV1.4.6.7/ee"
        self.ic2 = code / "industrialcraft-2-client_1.95b"
        self.redpower = "".join(read(code / path) for path in ("RedPowerCore-2.0pr5b2/RedPowerBase.java",
                                                               "RedPowerWorld-2.0pr5b2/RedPowerWorld.java"))
        self.chests = code / "mod_ironchests-client-3.4.2.28"
        self.buildcraft = read(code / "buildcraft-client-B-energy-3.1.5/BuildCraftEnergy.java")
        self.ee_ids = config(read(original / "mod_EE.props"))
        self.ic2_ids = config(read(original / "config/IC2.cfg"))
        self.redpower_ids = config(read(original / "redpower/redpower.cfg"))
        self.buildcraft_ids = config(read(original / "buildcraft/config/buildcraft.cfg"))
        self.chest_ids = config(read(original / "config/IronChest.cfg"))
        self.block_code = read(self.minecraft / "block/Block.java")
        self.item_code = read(self.minecraft / "item/Item.java")
        self.known = {}

    def of(self, field):
        if field not in self.known:
            self.known[field] = self.find(field)
        return self.known[field]

    def find(self, field):
        owner, _, name = field.partition(".")
        if owner in ("Block", "PlantBlock"):
            return self.vanilla(self.block_code, name, "block")
        if owner == "Item":
            return 256 + self.vanilla(self.item_code, name, "item")
        if owner in ("EEItem", "EEBlock"):
            key = one(r'\b%s = new \w+\(EEBase\.props\.getInt\("(\w+)"\)' % name, read(self.ee / (owner + ".java")), field)
            return self.number(self.ee_ids, key) + (256 if owner == "EEItem" else 0)
        if owner == "IC2":
            return self.ic2_id(name)
        if field == IRON_CHEST_BLOCK:
            key = one(r'getOrCreateBlockIdProperty\("(\w+)"', read(self.chests / "mod_IronChest.java"), field)
            return self.number(self.chest_ids, "block." + key)
        if not name and field.startswith("rp2"):
            target = one(r'\b%s = \(\w+\)Class\.forName\("RedPower\w+"\)\.getField\("(\w+)"\)' % field,
                         read(self.ee / "EEAddonRP2.java"), field)
            kind, key = one(r'\b%s = new \w+\(Config\.get(Item|Block)ID\("([\w.]+)"\)' % target, self.redpower, field)
            return self.number(self.redpower_ids, key) + (256 if kind == "Item" else 0)
        if not name and field.startswith("bc"):
            target = one(r'\b%s = \(Item\)Class\.forName\("BuildCraftEnergy"\)\.getField\("(\w+)"\)' % field,
                         read(self.ee / "EEAddonBC.java"), field)
            variable = one(r'\b%s = new \w+\(Integer\.parseInt\((\w+)\.value\)' % target, self.buildcraft, field)
            key, section = one(r'Property %s = \S+\.getOrCreateIntProperty\("([\w.]+)", "(\w+)"' % variable, self.buildcraft, field)
            return self.number(self.buildcraft_ids, section + "." + key) + 256
        raise TableError("no rule for the numeric id of %s" % field)

    def vanilla(self, code, name, folder):
        kind, number = one(r"\b%s = (?:\(\w+\))?\(?new (\w+)\((\d*)" % name, code, name)
        if number:
            return int(number)
        return int(one(r"super\((\d+)", read(self.minecraft / folder / (kind + ".java")), name))

    def ic2_id(self, name):
        code = read(self.ic2 / "mod_IC2.java")
        keys = re.findall(r'Ic2Items\.%s = new ItemStack\(\s*new \w+\(getItemIdFor\(config, "(\w+)"' % name, code)
        if keys:
            return 256 + self.number(self.ic2_ids, "item." + keys[0])
        owners = [path.stem for path in sorted((self.ic2 / "ic2/common").glob("Block*.java"))
                  if "Ic2Items.%s = new ItemStack(this)" % name in read(path)]
        if len(owners) != 1:
            raise TableError("IC2.%s: no class sets it" % name)
        return self.number(self.ic2_ids, "block." + one(r'new %s\(getBlockIdFor\(config, "(\w+)"' % owners[0], code, name))

    @staticmethod
    def number(values, key):
        if key not in values:
            raise TableError("no numeric id in the pack's config for %s" % key)
        return int(values[key])


def highest_metas(reference, ids):
    """Numeric id -> highest meta the original registers for it; the scan of results stops there (0 when absent)."""
    ee = reference / "decompiled-named/EE2ClientV1.4.6.7/ee"
    metas = {}
    for name in ("EEMaps", "EEAddonRP2"):
        for field, meta in re.findall(r"^\s+(?:EEMaps\.)?addMeta\(([\w.]+)\.id, (\d+)\);", read(ee / (name + ".java")), re.M):
            metas[ids.of(field)] = int(meta)  # the original's map keeps the last one too
    if "addMeta.invoke(null, ironChestBlock.id, IronChestType.values().length - 1)" not in read(ids.chests / "mod_IronChest.java"):
        raise TableError("the Iron Chests no longer register their highest meta")
    metas[ids.of(IRON_CHEST_BLOCK)] = len(chest_types(ids)) - 1
    return metas


def chest_types(ids):
    return re.findall(r"^   ([A-Z]+)\(\d+, \d+, (?:true|false), \"", read(ids.chests / "cpw/mods/ironchest/IronChestType.java"), re.M)


# ---------- the pack's table ----------

def minecraft_version():
    return one(r"(?m)^minecraft_version=(\S+)$", read(ROOT / "gradle.properties"), "minecraft_version")


def default_jar(reference):
    cache = reference.resolve().parent.parent / ".gradle/loom-cache"
    jars = sorted(cache.glob("**/minecraft-common-*-%s.jar" % minecraft_version()))
    if not jars:
        raise TableError("no Minecraft common jar under %s: compile once there, or pass --minecraft-jar" % cache)
    return jars[0]


def extract(reference, jar):
    """What tools/extract/ee2-emc.py writes: the rows of emc.tsv as (field, meta, value, id) and emc.json."""
    with tempfile.TemporaryDirectory() as folder:
        run = subprocess.run([sys.executable, "-I", str(ROOT / "tools/extract/ee2-emc.py"), "--reference", str(reference),
                              "--minecraft-jar", str(jar), folder], capture_output=True, text=True)
        if run.returncode != 0:
            raise TableError("the extractor failed:\n" + run.stderr)
        lines = read(Path(folder) / "emc.tsv").splitlines()[1:]
        values = json.loads(read(Path(folder) / "emc.json"))
    rows = []
    for line in lines:
        _, field, meta, value, item, _ = line.split("\t")
        rows.append((field, int(meta), int(value), item))
    return rows, values


def pack_table(reference, jar, table):
    """The entries that come from the pack, id -> entry, and the original's own entries left for a later run."""
    rows, values = extract(reference, jar)
    ids = LegacyIds(reference)
    if ids.of("Item.IRON_INGOT") != 265:
        raise TableError("numeric ids are off: the iron ingot is %d, not 265" % ids.of("Item.IRON_INGOT"))
    metas = highest_metas(reference, ids)

    places = {}
    for field, meta, _, item in rows:
        if item != "-":
            places.setdefault(item, []).append((ids.of(field), meta))
    for item, (field, meta) in VARIANTS.items():
        places.setdefault(item, []).append((ids.of(field), meta))
    types = chest_types(ids)
    for item, kind in IRON_CHESTS.items():
        places.setdefault(item, []).append((ids.of(IRON_CHEST_BLOCK), types.index(kind)))
    if set(places) != set(values):
        raise TableError("no numeric id for: %s" % sorted(set(values) ^ set(places)))

    entries, awaiting, present = {}, [], registered()
    for item, value in values.items():
        # Two items of the pack may be one today (the tin ingots of IC2 and RedPower): the first the scan reaches.
        listed = [place for place in places[item] if place[1] <= metas.get(place[0], 0)]
        entry = {"emc": value, "order": list(min(listed or places[item])), "listed": bool(listed)}
        if item.startswith("ee2:"):
            if item in table["awaiting"]:
                awaiting.append(item)
                continue
            if item not in table["ee2"]:
                raise TableError("entry of the original with no id in the project: %s" % item)
            item = table["ee2"][item]
            if item not in present:  # the block or item comes in a later run
                awaiting.append(item)
                continue
        if item in entries:
            raise TableError("two entries for %s" % item)
        entries[item] = entry
    unused = (set(table["ee2"]) | set(table["awaiting"])) - set(values)
    if unused:
        raise TableError("not in the original's table: %s" % sorted(unused))

    for item in table["removed"]:
        if entries.pop(item, None) is None:
            raise TableError("removed, but the pack gives it no value: %s" % item)
    for item, (old, new) in table["lowered"].items():
        if item not in entries or entries[item]["emc"] != old:
            raise TableError("lowered from %d, but the pack gives %s: %s" % (old, entries.get(item, {}).get("emc"), item))
        if not 0 < new < old:
            raise TableError("not lower: %s" % item)
        entries[item]["emc"] = new
    return entries, awaiting


# ---------- values derived from recipes ----------

def conventions_jar():
    """The jar with the common tags (c:) that the Fabric API of this project brings."""
    cache = Path.home() / ".gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api"
    version = one(r"(?m)^fabric_api_version=(\S+)$", read(ROOT / "gradle.properties"), "fabric_api_version")
    poms = sorted((cache / "fabric-api" / version).glob("*/*.pom"))
    if not poms:
        raise TableError("no Fabric API %s under %s: compile once" % (version, cache))
    tags = one(r"<artifactId>fabric-convention-tags-v2</artifactId>\s*<version>([^<]+)<", read(poms[0]), "version of the common tags")
    jars = [jar for jar in sorted((cache / "fabric-convention-tags-v2" / tags).glob("*/*.jar")) if not jar.stem.endswith("-sources")]
    if not jars:
        raise TableError("no jar of fabric-convention-tags-v2 %s under %s: compile once" % (tags, cache))
    return jars[0]


def game_data(jar):
    """Recipes and item tags of the game, the Fabric API and the project: path from data/ on -> content."""
    files = {}
    for archive in (jar, conventions_jar()):
        with zipfile.ZipFile(archive) as source:
            files[archive.name] = {name: json.loads(source.read(name)) for name in sorted(source.namelist())
                                   if re.fullmatch(r"data/[^/]+/(?:recipe|tags/item)/.+\.json", name)}
    for tree in ("generated", "resources"):
        base = ROOT / "src/main" / tree
        files[tree] = {str(path.relative_to(base)): json.loads(read(path)) for path in sorted(base.glob("data/*/**/*.json"))
                       if re.match(r"data/[^/]+/(?:recipe|tags/item)/", str(path.relative_to(base)))}
    return files


def item_tags(files):
    tags = {}
    for tree in files.values():
        for name, content in tree.items():
            found = re.fullmatch(r"data/([^/]+)/tags/item/(.+)\.json", name)
            if found:
                members = tags.setdefault("#%s:%s" % found.groups(), set())
                members.update(value if isinstance(value, str) else value["id"] for value in content.get("values", []))
    return tags


def members(ingredient, tags):
    """The items an ingredient accepts: an id, "#tag", a list of them, or one of these inside an object (with a count,
    or with the components it asks for)."""
    if isinstance(ingredient, list):
        return set().union(*(members(one_of, tags) for one_of in ingredient))
    if isinstance(ingredient, dict):
        return members(ingredient["ingredient" if "ingredient" in ingredient else "base"], tags)
    if ingredient.startswith("#"):
        return set().union(*(members(value, tags) for value in tags.get(ingredient, ())))
    return {ingredient if ":" in ingredient else "minecraft:" + ingredient}


def recipes(files, tags):
    """(name, result, count, [items accepted by each input]) of every recipe with items in and one item out, no fluid."""
    found = []
    for tree in files.values():
        for name, content in tree.items():
            result = content.get("result") if "/recipe/" in name else None
            if isinstance(result, str):
                result = {"id": result}
            if not result or "id" not in result or "fluid" in content:
                continue
            if "pattern" in content:
                inputs = [content["key"][sign] for sign in "".join(content["pattern"]) if sign != " "]
            elif "ingredients" in content:
                inputs = [one_of for one_of in content["ingredients"]
                          for _ in range(one_of.get("count", 1) if isinstance(one_of, dict) else 1)]
            elif "ingredient" in content:
                inputs = [content["ingredient"]] * content.get("count", 1)
            elif "base" in content and "addition" in content:
                inputs = [content[part] for part in ("template", "base", "addition") if part in content]
            elif "input" in content and "material" in content:
                inputs = [content["input"], content["material"]]
            else:
                continue
            found.append((Path(name).stem, result["id"], result.get("count", 1), [members(one_of, tags) for one_of in inputs]))
    return found


def recipe_costs(entries, known):
    """Item without a value -> (cost of its cheapest recipe, name of the recipe); integer division, as in the original."""
    values, chosen, changed = {item: entry["emc"] for item, entry in entries.items()}, {}, True
    while changed:
        changed = False
        for name, result, count, inputs in known:
            if result in entries:
                continue
            total = 0
            for accepted in inputs:
                prices = [values[item] - values.get(CONTAINERS.get(item), 0) for item in accepted if item in values]
                if not prices:
                    break
                total += min(prices)
            else:
                cost = total // count
                if result not in values or cost < values[result]:
                    values[result], chosen[result], changed = cost, name, True
    return {item: (values[item], name) for item, name in chosen.items()}


def registered():
    items = {"good-old-times:" + path.stem for path in ITEMS.glob("*.json")}
    if not items:
        raise TableError("no item under %s: run runDatagen" % ITEMS)
    return items


def add_derived(entries, costs, wanted):
    unknown = set(wanted) - registered()
    if unknown:
        raise TableError("derived, but the project does not register: %s" % sorted(unknown))
    for position, item in enumerate(sorted(wanted)):
        if item in entries:
            raise TableError("derived, but the pack gives it a value: %s" % item)
        if costs.get(item, (0,))[0] < 1:
            raise TableError("derived, but no recipe gives it a value: %s" % item)
        entries[item] = {"emc": costs[item][0], "order": [DERIVED_ORDER, position], "listed": True}


# ---------- output ----------

def render_entries(entries):
    lines = ["  %s: %s" % (json.dumps(item), json.dumps(entries[item])) for item in sorted(entries)]
    return "{\n" + ",\n".join(lines) + "\n}\n"


def render_list(items):
    return "[\n" + ",\n".join("  " + json.dumps(item) for item in sorted(items)) + "\n]\n"


def derivation(reference, jar=None):
    """The curated table, the pack's entries, the entries left for a later run and the recipe costs of the others."""
    table = json.loads(read(TABLE))
    jar = jar or default_jar(reference)
    entries, awaiting = pack_table(reference, jar, table)
    files = game_data(jar)
    return table, entries, awaiting, recipe_costs(entries, recipes(files, item_tags(files)))


def build(reference, jar=None):
    """The files to ship, path -> text, and the entries of the original left for a later run."""
    table, entries, awaiting, costs = derivation(reference, jar)
    add_derived(entries, costs, table["derived"])
    without = (registered() | set(table["planned_without_value"])) - set(entries)
    return {DATA / "emc.json": render_entries(entries), DATA / "no_emc.json": render_list(without)}, awaiting


def print_candidates(reference, jar):
    table, _, _, costs = derivation(reference, jar)
    for item in sorted(set(costs) & registered()):
        print("%s %d <- %s%s" % (item, *costs[item], " (derived)" if item in table["derived"] else ""))


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="folder with decompiled-named/ and original/")
    parser.add_argument("--minecraft-jar", type=Path, help="the common jar of this Minecraft version")
    parser.add_argument("--check", action="store_true", help="write nothing; exit 1 if a committed file differs")
    parser.add_argument("--candidates", action="store_true", help="print the items with a recipe and no value of the pack, and stop")
    options = parser.parse_args()
    if not options.reference.is_dir():
        print("no reference at %s: nothing written or checked" % options.reference)
        return 0
    try:
        if options.candidates:
            print_candidates(options.reference, options.minecraft_jar)
            return 0
        files, awaiting = build(options.reference, options.minecraft_jar)
    except TableError as error:
        print("ee2-emc-table: %s" % error, file=sys.stderr)
        return 1

    if awaiting:
        print("waiting for a later run, not written: %s" % " ".join(awaiting))
    differ = [path for path, text in files.items() if not path.is_file() or path.read_text(encoding="utf-8") != text]
    if options.check:
        for path in differ:
            print("DIFFERS: %s" % path.relative_to(ROOT))
        if differ:
            print("fix: python3 -I tools/ee2-emc-table.py --reference <dir>")
            return 1
    else:
        for path in differ:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(files[path], encoding="utf-8")
    print("EMC table OK: %s" % ", ".join("%s %d" % (path.name, len(json.loads(text))) for path, text in files.items()))
    return 0


if __name__ == "__main__":
    sys.exit(main())
