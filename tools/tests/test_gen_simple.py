#!/usr/bin/env python3
"""Self-test of tools/gen-simple.py.

Usage (from any folder):
    python3 -I tools/tests/test_gen_simple.py [case...]      (no argument: every case)

Each case runs the generator on a throwaway tree in a temporary folder (two lang files with one key,
an ids.md with one section, a copy of CoreCreativeTab.java) and compares what it wrote, by equality,
with the text held here: whole files, or whole methods. Two cases are about tools/cut-sprites.py, which
reads the sprites of the tables: one on throwaway tables, one on the repository's own against the original
archives (without them, as on another machine, it says so and passes). Exit 0 = every case passed, 1 = a case failed
(the first differing line is printed), 2 = unknown case name.
"""

import importlib.util
import json
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent.parent
GENERATOR = REPO / "tools/gen-simple.py"
CUTTER = REPO / "tools/cut-sprites.py"
REFERENCE = Path("/home/walter/good-old-times/.reference/ftb-retro")  # not in git: only the main checkout has it
EXAMPLE = REPO / "tools/gen-simple.example.json"
JAVA = "src/main/java/com/goodoldtimes"
DATAGEN = "src/client/java/com/goodoldtimes/client/datagen"
TEST = "src/test/java/com/goodoldtimes"
TABS = JAVA + "/core/CoreCreativeTab.java"
EN = "src/main/resources/assets/good-old-times/lang/en_us.json"
PT = "src/main/resources/assets/good-old-times/lang/pt_br.json"
IDS = "docs/modpack/ids.md"
RECIPES = "src/main/generated/data/good-old-times/recipe"

START_EN = '{\n\t"item.good-old-times.start": "Start"\n}\n'
START_PT = '{\n\t"item.good-old-times.start": "Início"\n}\n'
START_IDS = """\
# Ids

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:start` | item | `core` | start |

### Teste

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:other` | item | `core` | start |
"""


class Failure(Exception):
    pass


class Tree:
    """A throwaway root; the tables handed to the generator stay outside it."""

    def __init__(self, folder):
        self.root = folder / "root"
        self.table = folder / "table.json"
        for path, text in ((EN, START_EN), (PT, START_PT), (IDS, START_IDS), (TABS, (REPO / TABS).read_text(encoding="utf-8"))):
            self.write(path, text)

    def write(self, path, text):
        (self.root / path).parent.mkdir(parents=True, exist_ok=True)
        (self.root / path).write_bytes(text.encode("utf-8"))

    def read(self, path):
        if not (self.root / path).is_file():
            raise Failure("%s was not written" % path)
        return (self.root / path).read_bytes().decode("utf-8")

    def files(self):
        return {str(path.relative_to(self.root)): path.read_bytes() for path in self.root.rglob("*") if path.is_file()}

    def generate(self, table, *options):
        """The finished run on `table`, a dictionary or the path of a table file."""
        if isinstance(table, dict):
            self.table.write_text(json.dumps(table, ensure_ascii=False), encoding="utf-8")
            table = self.table
        return subprocess.run([sys.executable, "-I", str(GENERATOR), "--root", str(self.root), *options, str(table)],
                              capture_output=True, text=True, encoding="utf-8")

    def run(self, table, *options):
        """A run that must pass; gives the paths it changed."""
        before = self.files()
        done = self.generate(table, *options)
        if done.returncode != 0:
            raise Failure("the generator failed: %s" % done.stderr.strip())
        after = self.files()
        return sorted(path for path in before.keys() | after.keys() if before.get(path) != after.get(path))

    def refuses(self, table, message, *options):
        """A run that must fail with `message` in its error and write nothing."""
        before = self.files()
        done = self.generate(table, *options)
        if done.returncode != 1 or message not in done.stderr:
            raise Failure("expected exit 1 and %r, got exit %d and %r" % (message, done.returncode, done.stderr.strip()))
        if self.files() != before:
            raise Failure("files were written although the table was refused (%s)" % message)


def same(what, expected, got):
    if expected == got:
        return
    if not isinstance(expected, str):
        raise Failure("%s: expected %r, got %r" % (what, expected, got))
    left, right = expected.split("\n"), got.split("\n")
    at = next((index for index, pair in enumerate(zip(left, right)) if pair[0] != pair[1]), min(len(left), len(right)))
    line = [repr(lines[at]) if at < len(lines) else "the end" for lines in (left, right)]
    raise Failure("%s, line %d: expected %s, got %s" % (what, at + 1, line[0], line[1]))


def table_of(*rows, **fields):
    return {"class": "ZzCase", "package": "core", "label": "Case", "section": "### Teste", "run": "test", "rows": list(rows), **fields}


def item(name, **fields):
    return {"id": name, "kind": "item", "en": "Name " + name, "pt": "Nome " + name, **fields}


def block(name, **fields):
    return {"id": name, "kind": "block", "en": "Name " + name, "pt": "Nome " + name, "hardness": 3, "resistance": 3, "color": "STONE",
            "tool": "PICKAXE", "tier": "IRON", "requires_tool": True, "drop": "self", **fields}


def part(text, first, last):
    """The lines of `text` from the one that is `first` to the next one that is `last`."""
    lines = text.split("\n")
    if first not in lines or last not in lines[lines.index(first):]:
        raise Failure("no lines from %r to %r" % (first, last))
    start = lines.index(first)
    return "\n".join(lines[start:lines.index(last, start) + 1]) + "\n"


# --- Cases ----------------------------------------------------------------------------------------

def example(tree):
    """The example table writes the five outputs of the header; a second run changes nothing."""
    expected = {
        JAVA + "/core/ZzExample.java": EXAMPLE_REGISTRATION,
        DATAGEN + "/ZzExampleData.java": EXAMPLE_DATA,
        TEST + "/core/ZzExampleDataTest.java": EXAMPLE_TEST,
        EN: EXAMPLE_EN,
        PT: EXAMPLE_PT,
        IDS: EXAMPLE_IDS,
    }
    same("files changed", sorted(expected), tree.run(EXAMPLE))
    for path, text in expected.items():
        same(path, text, tree.read(path))
    same("files changed by a second run", [], tree.run(EXAMPLE))


def refused_tab(tree):
    """A tab that is not the name of a constant is refused, and the error lists the names."""
    for tab in (True, False, None, ["IC2"], "ZZ_NO_TAB"):
        tree.refuses(table_of(item("zz_item", tab=tab)), "tab is %s: it must be the name of a CoreCreativeTab.Tab constant,"
                     " as \"tab\": \"IC2\" (one of IRON_CHESTS, IC2, " % json.dumps(tab))


def block_fields(tree):
    """sound and instrument in the registration; block_tags on the block only, in the data class, its test and the names."""
    row = block("zz_ore", tags=["c:ores/zz"], sound="METAL", instrument="BASEDRUM", block_tags=["c:zz_only_block"])
    tree.run(table_of(row, tag_names={"c:zz_only_block": {"en": "Tag", "pt": "Etiqueta"}}))
    java = tree.read(JAVA + "/core/ZzCase.java")
    same("registration", BLOCK_FIELDS_REGISTRATION, java[:java.index("\tpublic static final BlockItem")])
    data, test = tree.read(DATAGEN + "/ZzCaseData.java"), tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("addProviders", BLOCK_FIELDS_TAGS, part(data, "\tstatic void addProviders(FabricDataGenerator.Pack pack) {", "\t}"))
    same("tags of the test", BLOCK_FIELDS_TEST, part(test, "\tstatic Stream<Arguments> tags() {", "\t}"))
    same("en_us.json", BLOCK_FIELDS_EN, tree.read(EN))
    only_block = {**table_of(block("zz_plain", block_tags=["c:zz"])), "class": "ZzOther"}
    tree.run(only_block)
    same("imports for a block tag alone", BLOCK_FIELDS_IMPORTS, part(tree.read(DATAGEN + "/ZzOtherData.java"),
         "import net.minecraft.client.data.models.BlockModelGenerators;", "import net.minecraft.world.level.block.Block;"))
    for fields, message in (({"sound": "metal"}, 'bad sound "metal"'), ({"instrument": 1}, "bad instrument 1"),
                            ({"block_tags": "c:zz"}, "block_tags must be a list"), ({"block_tags": ["zz"]}, 'bad tag "zz"'),
                            ({"tags": ["c:zz"], "block_tags": ["c:zz"]}, "the block already gets c:zz from tags")):
        tree.refuses(table_of(block("zz_bad", **fields)), message)
    tree.refuses(table_of(item("zz_bad", sound="METAL")), "unknown field 'sound'")


def recipes_and_drop(tree):
    """Several recipes with their category, and the drop as an object; the same facts in the generated test."""
    ore = {"item": "zz_gem", "fortune": True}
    tree.run(table_of(
        block("zz_gem_ore", drop={**ore, "min": 1, "max": 1},
              recipe={"type": "shaped", "pattern": ["GG"], "key": {"G": "zz_gem"}, "count": 1, "category": "building"}),
        block("zz_many_ore", drop={**ore, "min": 2, "max": 5}),
        block("zz_three_ore", drop={"item": "zz_gem", "min": 3, "max": 3, "fortune": False}),
        block("zz_one_ore", drop={"item": "zz_gem", "min": 1, "max": 1, "fortune": False}),
        block("zz_plain_ore", drop="zz_gem"),
        block("zz_self_ore"),
        item("zz_gem", recipes=[
            {"type": "shapeless", "id": "zz_gem_from_redstone", "in": ["minecraft:redstone"], "count": 9, "category": "redstone"},
            {"type": "shapeless", "id": "zz_gem_from_stick", "in": ["minecraft:stick"], "count": 1, "category": "equipment"},
            {"type": "smelting", "id": "zz_gem_from_smelting", "in": "zz_gem_ore", "ticks": 200, "xp": 0.5}])))
    data, test = tree.read(DATAGEN + "/ZzCaseData.java"), tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("buildRecipes", RECIPES_METHOD, part(data, "\t\t\t\tpublic void buildRecipes() {", "\t\t\t\t}"))
    same("loot", LOOT_METHOD, part(data, "\t\tpublic void generate() {", "\t\t}"))
    same("loot imports", LOOT_IMPORTS, part(data, "import net.minecraft.world.item.enchantment.Enchantments;",
         "import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;"))
    same("drops of the test", DROPS_TEST, part(test, "\tstatic Stream<Arguments> drops() {", "\t}"))
    same("recipes of the test", RECIPES_TEST, part(test, "\tstatic Stream<Arguments> recipes() {", "\t}"))
    one = {"type": "shapeless", "in": ["minecraft:stick"], "count": 1}
    smelting = {"type": "smelting", "in": "minecraft:stone", "ticks": 200, "xp": 0}
    for fields, message in (({"recipe": one, "recipes": [one]}, "without recipe beside it"), ({"recipes": []}, "must be a non-empty list"),
                            ({"recipes": [{**one, "id": "zz_a"}, one]}, "each of several recipes needs its own id"),
                            ({"recipes": [{**one, "id": "zz_a"}, {**one, "id": "zz_a"}]}, "recipe id 'zz_a' is used twice"),
                            ({"recipe": {**one, "category": "food"}}, "category is one of building, redstone, equipment, misc"),
                            ({"recipe": {**smelting, "category": "misc"}}, "unknown field 'category'")):
        tree.refuses(table_of(item("zz_bad", **fields)), message)
    for drop, message in (({**ore, "min": 2, "max": 1}, "min not above max"), ({**ore, "min": 0, "max": 1}, "min not above max"),
                          ({**ore, "min": 1}, "missing field 'max'"), ({**ore, "item": "zz_bad", "min": 1, "max": 1}, "another id of the table"),
                          (7, "another id of the table")):
        tree.refuses(table_of(block("zz_bad", drop=drop), item("zz_gem")), message)


def names_only(tree):
    """Only the two lang files and ids.md change, with no Java file there to read; a name or a row that differs is refused."""
    (tree.root / TABS).unlink()
    table = table_of({"id": "zz_machine", "kind": "block", "en": "Machine", "pt": "Máquina", "tags": ["c:zz"]}, item("zz_item", tab="IC2"),
                     tag_names={"c:zz": {"en": "Tag", "pt": "Etiqueta"}})
    same("files changed", sorted([EN, PT, IDS]), tree.run(table, "--names-only"))
    same(EN, NAMES_EN, tree.read(EN))
    same(PT, NAMES_PT, tree.read(PT))
    same(IDS, NAMES_IDS, tree.read(IDS))
    same("files changed by a second run", [], tree.run(table, "--names-only"))
    tree.refuses(table_of({**item("zz_item"), "en": "Other"}), 'item.good-old-times.zz_item is already "Name zz_item"', "--names-only")
    tree.refuses({**table_of(item("zz_item")), "run": "other"}, "another row has the id", "--names-only")
    tree.refuses(table_of(item("zz_new", nmae="x")), "unknown field 'nmae'", "--names-only")
    tree.refuses(table_of(item("zz_new", run="Other run")), "run must be an execution slug", "--names-only")
    later = {**table, "rows": [*table["rows"], item("zz_later", run="later-run")]}
    same("files changed by a row of a later run", sorted([EN, PT, IDS]), tree.run(later, "--names-only"))
    same(IDS, NAMES_IDS + "| `good-old-times:zz_later` | item | `core` | later-run |\n", tree.read(IDS))
    same("files changed by its second run", [], tree.run(later, "--names-only"))


def keeps_javadoc(tree):
    """The javadoc of the empty methods an earlier lane left is still there, once, after the run and after a second one."""
    java, data = JAVA + "/core/ZzCase.java", DATAGEN + "/ZzCaseData.java"
    tree.write(java, EMPTY_CLASS)
    tree.write(data, EMPTY_DATA)
    table = table_of(item("zz_item", tab="IC2"))
    tree.run(table)
    same("registration", FILLED_CLASS, tree.read(java))
    same("addProviders", FILLED_ADD_PROVIDERS, part(tree.read(data), "\t/** Called from {@code CoreData}. */", "\t}"))
    same("files changed by a second run", [], tree.run(table))
    tree.write(java, EMPTY_CLASS.replace("register() {", "register() {\n\t\tSystem.gc();"))
    tree.refuses(table, "already exists with other content")


def several_tags(tree):
    """A block with two tags: the item row, then the block row, of each tag in turn."""
    tree.run(table_of(block("zz_a"), block("zz_b", drop="zz_a", tags=["c:x", "c:y"])))
    test = tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("tags of the test", SEVERAL_TAGS_TEST, part(test, "\tstatic Stream<Arguments> tags() {", "\t}"))


def family(tree):
    """A family row is one row per value, in list order, with its list; a table with the rows written out gives the same but the list."""
    dye = [{"key": "white", "en": "White", "pt": "Branca", "hard": 1}, {"key": "red", "en": "Red", "pt": "Vermelha", "hard": 2}]
    recipe = {"type": "shapeless", "in": ["{key}_zz_dye", "minecraft:{key}_wool"], "count": 1}
    lamp = block("{key}_zz_lamp", family="dye", en="{en} Lamp", pt="Lâmpada {pt}", hardness="{hard}", tab="IC2", recipe=recipe)
    colour = item("{key}_zz_dye", family="dye", en="{en} Dye", pt="Tinta {pt}")
    table = table_of(lamp, item("zz_alone"), colour, families={"dye": dye})
    tree.run(table)
    java = tree.read(JAVA + "/core/ZzCase.java")
    same("registration", FAMILY_REGISTRATION, part(java, java.split("\n")[0], "\tprivate ZzCase() {"))
    same("tab", FAMILY_REGISTER, part(java, "\tstatic void register() {", "\t}"))
    same("buildRecipes", FAMILY_RECIPES, part(tree.read(DATAGEN + "/ZzCaseData.java"), "\t\t\t\tpublic void buildRecipes() {", "\t\t\t\t}"))
    same("pt_br.json", FAMILY_PT, tree.read(PT))
    same("files changed by a second run", [], tree.run(table))
    written = tree.files()
    out = [block(one["key"] + "_zz_lamp", en=one["en"] + " Lamp", pt="Lâmpada " + one["pt"], hardness=one["hard"], tab="IC2",
                 recipe={**recipe, "in": [one["key"] + "_zz_dye", "minecraft:%s_wool" % one["key"]]}) for one in dye]
    out += [item("zz_alone")] + [item(one["key"] + "_zz_dye", en=one["en"] + " Dye", pt="Tinta " + one["pt"]) for one in dye]
    (tree.root / JAVA / "core/ZzCase.java").unlink()
    same("files changed by the rows written out", [JAVA + "/core/ZzCase.java"], tree.run(table_of(*out)))
    tree.write(JAVA + "/core/ZzCase.java", written[JAVA + "/core/ZzCase.java"].decode("utf-8"))
    for row, families, message in (
            ({**colour, "family": "wool"}, {"dye": dye}, 'unknown family "wool"'),
            (colour, None, 'unknown family "dye"'),
            ({**colour, "id": "zz_dye"}, {"dye": dye}, "the id of a family row needs {key}"),
            (colour, {"dye": dye + dye[:1]}, "the key white is there twice"),
            (colour, {"dye": []}, "must be a non-empty list"),
            (colour, {"dye": [{"key": "white", "en": "White"}]}, "missing field 'pt'"),
            (colour, {"dye": [{**dye[0], "hard": 1.5}]}, "field 'hard' must be a text or a whole number"),
            ({**colour, "en": "{name} Dye"}, {"dye": dye}, "the family has no field {name}")):
        tree.refuses(table_of(row, **({} if families is None else {"families": families})), message)
    tree.refuses(table_of(colour, item("red_zz_dye"), families={"dye": dye}), "RED_ZZ_DYE is declared twice")
    tree.refuses(table_of(colour, item("dye_zz_dye"), families={"dye": dye}), "DYE_ZZ_DYE, the list of a family row, is declared twice")
    tree.refuses(table_of(colour, {**colour, "kind": "item"}, families={"dye": dye}), "WHITE_ZZ_DYE is declared twice")


def own_class(tree):
    """Rows with a class of the package or a full name, args and properties, and rows whose model is written by hand."""
    for path in ("core/ZzLamp", "core/ZzLampItem", "core/ZzWand", "other/ZzStar"):
        tree.write("%s/%s.java" % (JAVA, path), "")
    table = table_of(
        block("zz_lamp", **{"class": "ZzLamp"}, args=["true", "ZzLamp.HIGH"], properties=["lightLevel(state -> 7)", "noOcclusion()"],
              item_class="ZzLampItem", model="none", recipe={"type": "shapeless", "in": ["zz_star"], "count": 1}),
        block("zz_plain", sound="METAL", properties=["noOcclusion()"]),
        item("zz_star", item_class="com.goodoldtimes.other.ZzStar", args=["3"], properties=["stacksTo(1)"], model="none"),
        item("{key}_wand", family="wands", model="flat", **{"class": "ZzWand"}, args=["{tier}", "new int[] {size}"]),
        families={"wands": [{"key": "zz_old", "en": "Old", "pt": "Velha", "tier": 1}, {"key": "zz_new", "en": "New", "pt": "Nova", "tier": 2}]})
    tree.run(table)
    java = tree.read(JAVA + "/core/ZzCase.java")
    same("registration", OWN_CLASS_REGISTRATION, part(java, java.split("\n")[0], "\tprivate ZzCase() {"))
    data, test = tree.read(DATAGEN + "/ZzCaseData.java"), tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("models", OWN_CLASS_MODELS, part(data, "\t\tpublic void generateBlockStateModels(BlockModelGenerators generators) {", "\t\tpublic String getName() {"))
    same("models of the test", OWN_CLASS_TEST, part(test, "\tstatic Stream<Arguments> models() {", "\t}"))
    same("loot", OWN_CLASS_LOOT, part(data, "\t\tpublic void generate() {", "\t\t}"))
    same("files changed by a second run", [], tree.run(table))
    tree.run({**table_of(block("zz_bare", model="none")), "class": "ZzNoModel"})
    data, test = tree.read(DATAGEN + "/ZzNoModelData.java"), tree.read(TEST + "/core/ZzNoModelDataTest.java")
    same("a mention of models with none to write", [], [word for word in ("Model", "models") if word in data.replace("ZzNoModel", "")])
    same("a mention of models in its test", [], [word for word in ("ASSETS", "models") if word in test])
    for row, message in ((block("zz_bad", **{"class": "ZzMissing"}), "there is no src/main/java/com/goodoldtimes/core/ZzMissing.java"),
                         (block("zz_bad", item_class="com.goodoldtimes.zz.ZzLamp"), "there is no src/main/java/com/goodoldtimes/zz/ZzLamp.java"),
                         (block("zz_bad", **{"class": "../ZzLamp"}), 'bad class "../ZzLamp"'),
                         (item("zz_bad", **{"class": "ZzWand"}, item_class="ZzWand"), "class or item_class, not both"),
                         (block("zz_bad", item_class="ZzLampItem", args=["1"]), "args needs class"),
                         (block("zz_bad", properties=[".noOcclusion()"]), "without the leading dot"),
                         (block("zz_bad", properties="noOcclusion()"), "properties must be a list"),
                         (block("zz_bad", model="flat"), 'is "cube" (the default) or "none"'),
                         (item("zz_bad", model="cube"), 'is "flat" (the default) or "none"')):
        tree.refuses(table_of(row), message)


def machine_recipes(tree):
    """Recipes of the mod's own types: a provider that hands each to TableRecipes, and a test that each file is there."""
    tree.write(RECIPES + "/macerating/zz.json", "{}")
    tree.write(IDS, START_IDS + "| `good-old-times:zz_press` | tipo de receita | `core` | start |\n")
    dust = {"type": "macerating", "id": "zz_dust", "recipe": {"ingredient": "#c:ingots/zz", "result": {"id": "good-old-times:zz_item", "count": 2}}}
    press = {"type": "zz_press", "id": "zz_dust", "recipe": {"note": "Pó \"fino\""}}
    table = table_of(item("zz_item", model="none"), machine_recipes=[dust, press])
    tree.run(table)
    same("data class", MACHINE_DATA, tree.read(DATAGEN + "/ZzCaseData.java"))
    test = tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("machine recipes of the test", MACHINE_TEST, part(test, "\tstatic Stream<Arguments> machineRecipes() {", "\t\tassertEquals(NS + type, "
         "read(DATA.resolve(\"good-old-times/recipe/\" + type + \"/\" + id + \".json\")).get(\"type\").getAsString(), id);"))
    same("files changed by a second run", [], tree.run(table))
    tree.run({**table_of(item("zz_both", recipe={"type": "shapeless", "in": ["minecraft:stick"], "count": 1}), machine_recipes=[dust]), "class": "ZzBoth"})
    same("addProviders", MACHINE_PROVIDERS, part(tree.read(DATAGEN + "/ZzBothData.java"), "\tstatic void addProviders(FabricDataGenerator.Pack pack) {", "\t}"))
    for entries, message in (([{**dust, "type": "zz_none"}], "no recipe type zz_none"),
                             ([{**dust, "recipe": {"type": "macerating"}}], "does not repeat the type"),
                             ([dust, dust], "machine recipe 2 (macerating/zz_dust): is there twice"),
                             ([{**dust, "id": "a/b"}], 'bad id "a/b"'), ([{"type": "macerating", "id": "zz"}], "missing field 'recipe'"),
                             ({}, "machine_recipes must be a list")):
        tree.refuses(table_of(item("zz_bad"), machine_recipes=entries), message)


def sprite_rows(tree):
    """sprite and sprites are accepted, change no file, and bring the reminder; tools/cut-sprites.py adds them to its rows."""
    dye = [{"key": "zz_red", "en": "Red", "pt": "Vermelho", "unlit": 16}, {"key": "zz_blue", "en": "Blue", "pt": "Azul", "unlit": 17}]
    lamp = block("{key}_lamp", family="dye")
    drawn = {"sprite": {"from": "IC2_ITEMS", "tile": "{unlit}"}, "sprites": {"block/{key}_lamp_lit.png": {"from": ["zz.zip", "a/b.png"], "whole": True}}}
    star = item("zz_star")
    tree.run(table_of(lamp, star, families={"dye": dye}))
    table = table_of({**lamp, **drawn}, {**star, "sprite": {"from": "PORTALGUN_BLOCKS", "tile": 0}}, families={"dye": dye})
    same("files changed by the sprites", [], tree.run(table))
    done = tree.generate(table)
    same("the reminder", True, "run python3 -I tools/cut-sprites.py" in done.stdout)
    same("no reminder without sprites", False, "cut-sprites" in tree.generate(table_of(star)).stdout)
    tile = {"from": "IC2_ITEMS", "tile": 1}
    for fields, message in (({"sprite": {**tile, "tile": 256}}, "tile goes from 0 to 255"), ({"sprite": {**tile, "tile": "1"}}, "field 'tile' must be"),
                            ({"sprite": {**tile, "whole": True}}, "unknown field 'tile'"), ({"sprite": {"from": "IC2_ITEMS", "whole": False}}, "whole can only be true"),
                            ({"sprite": {"tile": 1}}, "missing field 'from'"), ({"sprite": {**tile, "from": "ic2"}}, 'bad from "ic2"'),
                            ({"sprite": {**tile, "from": ["zz.zip"]}}, "[archive, entry]"), ({"sprites": {}}, "sprites must be a non-empty object"),
                            ({"sprites": {"../zz.png": tile}}, 'bad texture path "../zz.png"')):
        tree.refuses(table_of(item("zz_bad", **fields)), message)

    sys.dont_write_bytecode = True
    spec = importlib.util.spec_from_file_location("cut_sprites", CUTTER)
    cutter = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(cutter)
    folder = tree.root / "tools/tables"

    def added(**files):
        """What add_tables adds from these files alone ("sprites_x" goes in sprites/), or its error."""
        for old in folder.rglob("*.json"):
            old.unlink()
        for name, value in files.items():
            path = "tools/tables/%s.json" % name.replace("sprites_", "sprites/")
            tree.write(path, value if isinstance(value, str) else json.dumps(value))
        rows = {"item/zz_old.png": ("zz.zip", "old.png", 3)}
        try:
            cutter.add_tables(rows, folder)
        except ValueError as error:
            return str(error)
        return rows

    old, item_0 = {"item/zz_old.png": ("zz.zip", "old.png", 3)}, cutter.IC2_ITEMS
    same("rows of a table and of a plain map", {
        **old, "block/zz_red_lamp.png": (*item_0, 16), "block/zz_red_lamp_lit.png": ("zz.zip", "a/b.png", "whole"),
        "block/zz_blue_lamp.png": (*item_0, 17), "block/zz_blue_lamp_lit.png": ("zz.zip", "a/b.png", "whole"),
        "item/zz_star.png": ("portalgun", "portalgun/blocks.png", 0), "gui/zz/map.png": (*item_0, 1)},
        added(a=table, other_tool={"values": {}}, sprites_map={"gui/zz/map.png": tile}))
    for files, message in (
            ({"sprites_a": {"item/zz_old.png": tile}},
             "item/zz_old.png is given twice: in SPRITES of tools/cut-sprites.py and in tables/sprites/a.json"),
            ({"a": table, "sprites_b": {"item/zz_star.png": tile}}, "item/zz_star.png is given twice: in tables/a.json and in tables/sprites/b.json"),
            ({"sprites_a": '{"item/a.png": {}, "item/a.png": {}}'}, "tables/sprites/a.json: 'item/a.png' is given twice"),
            ({"sprites_a": {"item/a.png": {**tile, "from": "ZZ_NONE"}}}, "tables/sprites/a.json: item/a.png: unknown source ZZ_NONE:"
             " not an (archive, entry) constant of tools/cut-sprites.py"),
            ({"sprites_a": {"item/a.png": {**tile, "from": "SPRITES"}}}, "tables/sprites/a.json: item/a.png: unknown source SPRITES:"
             " not an (archive, entry) constant of tools/cut-sprites.py")):
        same("the error", message, added(**files))


def sprites_of_the_repository(tree):
    """Every sprite, those of the tables too, is the committed file."""
    if not REFERENCE.is_dir():
        print("     (no %s: the sprites were not compared)" % REFERENCE)
        return
    done = subprocess.run([sys.executable, "-I", str(CUTTER), "--check", "--reference", str(REFERENCE)], capture_output=True, text=True, encoding="utf-8")
    if done.returncode != 0 or not done.stdout.startswith("sprites OK:"):
        raise Failure("exit %d: %s" % (done.returncode, (done.stdout + done.stderr).strip()))


def mod_ingredient(tree):
    """An ingredient another class registers, one of the table by its full id, and the name of the criterion."""
    recipe = {"type": "shapeless", "in": ["good-old-times:other", "good-old-times:zz_a"], "count": 1}
    tree.run(table_of(item("zz_a"), item("zz_b", recipe={**recipe, "criterion": "has_zz"})))
    data, test = tree.read(DATAGEN + "/ZzCaseData.java"), tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("modItem", MOD_ITEM, part(data, "\t/** An item of the mod that another class registers. */", "\t}"))
    same("buildRecipes", MOD_RECIPES, part(data, "\t\t\t\tpublic void buildRecipes() {", "\t\t\t\t}"))
    same("ingredients of the test", True, '\\"ingredients\\": [\\"good-old-times:other\\", \\"good-old-times:zz_a\\"]' in test)
    tree.refuses(table_of(item("zz_bad", recipe={**recipe, "in": ["good-old-times:zz_none"]})), "good-old-times:zz_none has no item row in")
    tree.refuses(table_of(item("zz_bad", recipe={**recipe, "in": ["minecraft:stick"], "criterion": "Has"})), 'bad criterion "Has"')


CASES = {case.__name__: case for case in (example, refused_tab, block_fields, recipes_and_drop, names_only, keeps_javadoc,
                                           several_tags, family, own_class, machine_recipes, sprite_rows, sprites_of_the_repository,
                                           mod_ingredient)}


# --- Expected text --------------------------------------------------------------------------------

EXAMPLE_REGISTRATION = r'''package com.goodoldtimes.core;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Example; each creative tab lists its items in this order. */
public final class ZzExample {
	public static final Block ZZ_EXAMPLE_BLOCK = CoreBlocks.register("zz_example_block", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.5F, 6.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.STONE);

	public static final BlockItem ZZ_EXAMPLE_BLOCK_ITEM = CoreItems.register("zz_example_block", properties -> new BlockItem(ZZ_EXAMPLE_BLOCK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final Item ZZ_EXAMPLE_ITEM = CoreItems.register("zz_example_item", Item::new, new Item.Properties());
	public static final Item ZZ_EXAMPLE_DUST = CoreItems.register("zz_example_dust", Item::new, new Item.Properties());

	private ZzExample() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ZZ_EXAMPLE_BLOCK_ITEM, ZZ_EXAMPLE_ITEM, ZZ_EXAMPLE_DUST);
	}
}
'''

EXAMPLE_DATA = r'''package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.ZzExample;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Example: tags, recipes, loot and models of the plain blocks and items of {@link ZzExample}. */
final class ZzExampleData {
	private ZzExampleData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(itemTag("c:gems/zz_example"), ZzExample.ZZ_EXAMPLE_ITEM);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.MISC, ZzExample.ZZ_EXAMPLE_BLOCK_ITEM, 1).pattern("EE").pattern("EE")
							.define('E', ZzExample.ZZ_EXAMPLE_ITEM)
							.unlockedBy("has_zz_example_item", has(ZzExample.ZZ_EXAMPLE_ITEM))
							.save(output, key("zz_example_block"));
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(Items.STONE), RecipeCategory.MISC, CookingBookCategory.MISC,
									ZzExample.ZZ_EXAMPLE_ITEM, 0.1F, 200)
							.unlockedBy("has_stone", has(Items.STONE))
							.save(output, key("zz_example_item_from_smelting_stone"));
					shapeless(RecipeCategory.MISC, ZzExample.ZZ_EXAMPLE_DUST, 2)
							.requires(itemTag("c:gems/zz_example"))
							.requires(Items.REDSTONE)
							.unlockedBy("has_gems_zz_example", has(itemTag("c:gems/zz_example")))
							.save(output, key("zz_example_dust"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Example recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(ZzExample.ZZ_EXAMPLE_BLOCK, createSingleItemTableWithSilkTouch(ZzExample.ZZ_EXAMPLE_BLOCK, ZzExample.ZZ_EXAMPLE_ITEM));
		}

		@Override
		public String getName() {
			return "Example loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(ZzExample.ZZ_EXAMPLE_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(ZzExample.ZZ_EXAMPLE_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ZzExample.ZZ_EXAMPLE_DUST, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Example models";
		}
	}
}
'''

EXAMPLE_TEST = r'''package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of Example written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class ZzExampleDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.zz_example_block", "Example Block", "Bloco de Exemplo"),
				Arguments.of("item.good-old-times.zz_example_item", "Example Item", "Item de Exemplo"),
				Arguments.of("item.good-old-times.zz_example_dust", "Example Dust", "Pó de Exemplo"),
				Arguments.of("tag.item.c.gems.zz_example", "Example Gems", "Gemas de Exemplo"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, folder of its model, texture slot, parent. */
	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("zz_example_block", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("zz_example_item", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("zz_example_dust", "item", "layer0", "minecraft:item/generated"));
	}

	@ParameterizedTest
	@MethodSource("models")
	void modelShowsItsOwnTexture(String id, String folder, String slot, String parent) throws IOException {
		String path = NS + folder + "/" + id;
		JsonObject model = read(ASSETS.resolve("models/" + folder + "/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(path, model.getAsJsonObject("textures").get(slot).getAsString(), id);
		assertEquals(path, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	/** Id, items its loot table names (the block first when Silk Touch matters), mining tool, lowest tier. */
	static Stream<Arguments> blocks() {
		return Stream.of(
				Arguments.of("zz_example_block", List.of(NS + "zz_example_block", NS + "zz_example_item"), "pickaxe", "stone"));
	}

	@ParameterizedTest
	@MethodSource("blocks")
	void blockDropsAndIsMinedAsTheTableSays(String id, List<String> drops, String tool, String tier) throws IOException {
		List<String> named = new ArrayList<>();
		itemNames(read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json")), named);
		assertEquals(drops, named, id + " loot");
		for (String one : List.of("pickaxe", "axe", "shovel", "hoe")) {
			assertEquals(one.equals(tool), tagged("minecraft/tags/block/mineable/" + one, id), id + " mineable/" + one);
		}
		for (String one : List.of("stone", "iron", "diamond")) {
			assertEquals(one.equals(tier), tagged("minecraft/tags/block/needs_" + one + "_tool", id), id + " needs_" + one);
		}
	}

	/** Tag file, id it holds. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/gems/zz_example", "zz_example_item"));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String tag, String id) throws IOException {
		assertTrue(tagged(tag, id), tag + " without " + id);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("zz_example_block", "{\"result\": {\"id\": \"good-old-times:zz_example_block\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"EE\", \"EE\"], \"key\": {\"E\": \"good-old-times:zz_example_item\"}}"),
				Arguments.of("zz_example_item_from_smelting_stone", "{\"result\": {\"id\": \"good-old-times:zz_example_item\"}, \"type\": \"minecraft:smelting\", \"cookingtime\": 200, \"ingredient\": \"minecraft:stone\", \"experience\": 0.1}"),
				Arguments.of("zz_example_dust", "{\"result\": {\"id\": \"good-old-times:zz_example_dust\", \"count\": 2}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#c:gems/zz_example\", \"minecraft:redstone\"]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	/** Whether the generated tag holds the id; a tag with no file holds nothing. */
	private static boolean tagged(String tag, String id) throws IOException {
		Path file = DATA.resolve(tag + ".json");
		return Files.isRegularFile(file) && read(file).getAsJsonArray("values").contains(new JsonPrimitive(NS + id));
	}

	/** Every {@code name} under {@code json}, in file order. */
	private static void itemNames(JsonElement json, List<String> into) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(one -> itemNames(one, into));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				if (entry.getKey().equals("name")) {
					into.add(entry.getValue().getAsString());
				} else {
					itemNames(entry.getValue(), into);
				}
			});
		}
	}
}
'''

EXAMPLE_EN = r'''{
	"item.good-old-times.start": "Start",
	"block.good-old-times.zz_example_block": "Example Block",
	"item.good-old-times.zz_example_item": "Example Item",
	"item.good-old-times.zz_example_dust": "Example Dust",
	"tag.item.c.gems.zz_example": "Example Gems"
}
'''

EXAMPLE_PT = r'''{
	"item.good-old-times.start": "Início",
	"block.good-old-times.zz_example_block": "Bloco de Exemplo",
	"item.good-old-times.zz_example_item": "Item de Exemplo",
	"item.good-old-times.zz_example_dust": "Pó de Exemplo",
	"tag.item.c.gems.zz_example": "Gemas de Exemplo"
}
'''

EXAMPLE_IDS = r'''# Ids

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:start` | item | `core` | start |

### Teste

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:other` | item | `core` | start |

### Exemplo

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:zz_example_block` | bloco | `core` | example |
| `good-old-times:zz_example_block` | item | `core` | example |
| `good-old-times:zz_example_item` | item | `core` | example |
| `good-old-times:zz_example_dust` | item | `core` | example |
'''

BLOCK_FIELDS_REGISTRATION = r'''package com.goodoldtimes.core;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Case; each creative tab lists its items in this order. */
public final class ZzCase {
	public static final Block ZZ_ORE = CoreBlocks.register("zz_ore", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 3.0F)
			.sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);

'''

BLOCK_FIELDS_TAGS = r'''	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(itemTag("c:ores/zz"), ZzCase.ZZ_ORE_ITEM);
		CoreData.blockTag(blockTag("c:ores/zz"), ZzCase.ZZ_ORE);
		CoreData.blockTag(blockTag("c:zz_only_block"), ZzCase.ZZ_ORE);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}
'''

BLOCK_FIELDS_TEST = r'''	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/ores/zz", "zz_ore"),
				Arguments.of("c/tags/block/ores/zz", "zz_ore"),
				Arguments.of("c/tags/block/zz_only_block", "zz_ore"));
	}
'''

BLOCK_FIELDS_EN = r'''{
	"item.good-old-times.start": "Start",
	"block.good-old-times.zz_ore": "Name zz_ore",
	"tag.block.c.zz_only_block": "Tag"
}
'''

BLOCK_FIELDS_IMPORTS = r'''import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
'''

RECIPES_METHOD = r'''				public void buildRecipes() {
					shaped(RecipeCategory.BUILDING_BLOCKS, ZzCase.ZZ_GEM_ORE_ITEM, 1).pattern("GG")
							.define('G', ZzCase.ZZ_GEM)
							.unlockedBy("has_zz_gem", has(ZzCase.ZZ_GEM))
							.save(output, key("zz_gem_ore"));
					shapeless(RecipeCategory.REDSTONE, ZzCase.ZZ_GEM, 9)
							.requires(Items.REDSTONE)
							.unlockedBy("has_redstone", has(Items.REDSTONE))
							.save(output, key("zz_gem_from_redstone"));
					shapeless(RecipeCategory.TOOLS, ZzCase.ZZ_GEM, 1)
							.requires(Items.STICK)
							.unlockedBy("has_stick", has(Items.STICK))
							.save(output, key("zz_gem_from_stick"));
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(ZzCase.ZZ_GEM_ORE_ITEM), RecipeCategory.MISC, CookingBookCategory.MISC,
									ZzCase.ZZ_GEM, 0.5F, 200)
							.unlockedBy("has_zz_gem_ore", has(ZzCase.ZZ_GEM_ORE_ITEM))
							.save(output, key("zz_gem_from_smelting"));
				}
'''

LOOT_METHOD = r'''		public void generate() {
			add(ZzCase.ZZ_GEM_ORE, createOreDrop(ZzCase.ZZ_GEM_ORE, ZzCase.ZZ_GEM));
			add(ZzCase.ZZ_MANY_ORE, createSilkTouchDispatchTable(ZzCase.ZZ_MANY_ORE,
					applyExplosionDecay(ZzCase.ZZ_MANY_ORE, LootItem.lootTableItem(ZzCase.ZZ_GEM)
							.apply(SetItemCountFunction.setCount(ContextIntProviders.between(2, 5)))
							.apply(ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))))));
			add(ZzCase.ZZ_THREE_ORE, createSilkTouchDispatchTable(ZzCase.ZZ_THREE_ORE,
					applyExplosionDecay(ZzCase.ZZ_THREE_ORE, LootItem.lootTableItem(ZzCase.ZZ_GEM)
							.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(3))))));
			add(ZzCase.ZZ_ONE_ORE, createSingleItemTableWithSilkTouch(ZzCase.ZZ_ONE_ORE, ZzCase.ZZ_GEM));
			add(ZzCase.ZZ_PLAIN_ORE, createSingleItemTableWithSilkTouch(ZzCase.ZZ_PLAIN_ORE, ZzCase.ZZ_GEM));
			dropSelf(ZzCase.ZZ_SELF_ORE);
		}
'''

LOOT_IMPORTS = r'''import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
'''

DROPS_TEST = r'''	static Stream<Arguments> drops() {
		return Stream.of(
				Arguments.of("zz_gem_ore", "[{\"type\": \"minecraft:apply_bonus\", \"enchantment\": \"minecraft:fortune\", \"formula\": \"minecraft:ore_drops\"}, {\"type\": \"minecraft:explosion_decay\"}]"),
				Arguments.of("zz_many_ore", "[{\"type\": \"minecraft:set_count\", \"count\": {\"type\": \"minecraft:uniform\", \"min\": 2, \"max\": 5}}, {\"type\": \"minecraft:apply_bonus\", \"enchantment\": \"minecraft:fortune\", \"formula\": \"minecraft:ore_drops\"}, {\"type\": \"minecraft:explosion_decay\"}]"),
				Arguments.of("zz_three_ore", "[{\"type\": \"minecraft:set_count\", \"count\": 3}, {\"type\": \"minecraft:explosion_decay\"}]"));
	}
'''

RECIPES_TEST = r'''	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("zz_gem_ore", "{\"result\": {\"id\": \"good-old-times:zz_gem_ore\"}, \"category\": \"building\", \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"GG\"], \"key\": {\"G\": \"good-old-times:zz_gem\"}}"),
				Arguments.of("zz_gem_from_redstone", "{\"result\": {\"id\": \"good-old-times:zz_gem\", \"count\": 9}, \"category\": \"redstone\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"minecraft:redstone\"]}"),
				Arguments.of("zz_gem_from_stick", "{\"result\": {\"id\": \"good-old-times:zz_gem\"}, \"category\": \"equipment\", \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"minecraft:stick\"]}"),
				Arguments.of("zz_gem_from_smelting", "{\"result\": {\"id\": \"good-old-times:zz_gem\"}, \"type\": \"minecraft:smelting\", \"cookingtime\": 200, \"ingredient\": \"good-old-times:zz_gem_ore\", \"experience\": 0.5}"));
	}
'''

NAMES_EN = r'''{
	"item.good-old-times.start": "Start",
	"block.good-old-times.zz_machine": "Machine",
	"item.good-old-times.zz_item": "Name zz_item",
	"tag.item.c.zz": "Tag",
	"tag.block.c.zz": "Tag"
}
'''

NAMES_PT = r'''{
	"item.good-old-times.start": "Início",
	"block.good-old-times.zz_machine": "Máquina",
	"item.good-old-times.zz_item": "Nome zz_item",
	"tag.item.c.zz": "Etiqueta",
	"tag.block.c.zz": "Etiqueta"
}
'''

NAMES_IDS = START_IDS + r'''| `good-old-times:zz_machine` | bloco | `core` | test |
| `good-old-times:zz_machine` | item | `core` | test |
| `good-old-times:zz_item` | item | `core` | test |
'''

EMPTY_CLASS = r'''package com.goodoldtimes.core;

/** Filled in by a later lane. */
public final class ZzCase {
	private ZzCase() {
	}

	/** Called last, after the ores. */
	static void later() {
	}

	/**
	 * Called from {@code CoreItems},
	 * before the tabs.
	 */
	static void register() {
	}
}
'''

FILLED_CLASS = r'''package com.goodoldtimes.core;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of Case; each creative tab lists its items in this order. */
public final class ZzCase {
	public static final Item ZZ_ITEM = CoreItems.register("zz_item", Item::new, new Item.Properties());

	private ZzCase() {
	}

	/** Called last, after the ores. */
	static void later() {
	}

	/**
	 * Called from {@code CoreItems},
	 * before the tabs.
	 */
	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ZZ_ITEM);
	}
}
'''

EMPTY_DATA = r'''package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

final class ZzCaseData {
	private ZzCaseData() {
	}

	/** Called from {@code CoreData}. */
	static void addProviders(FabricDataGenerator.Pack pack) {
	}
}
'''

FILLED_ADD_PROVIDERS = r'''	/** Called from {@code CoreData}. */
	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}
'''

SEVERAL_TAGS_TEST = r'''	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/x", "zz_b"),
				Arguments.of("c/tags/block/x", "zz_b"),
				Arguments.of("c/tags/item/y", "zz_b"),
				Arguments.of("c/tags/block/y", "zz_b"));
	}
'''

FAMILY_REGISTRATION = r'''package com.goodoldtimes.core;

import java.util.List;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Case; each creative tab lists its items in this order. */
public final class ZzCase {
	public static final Block WHITE_ZZ_LAMP = CoreBlocks.register("white_zz_lamp", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.0F, 3.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);
	public static final Block RED_ZZ_LAMP = CoreBlocks.register("red_zz_lamp", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 3.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);

	public static final BlockItem WHITE_ZZ_LAMP_ITEM = CoreItems.register("white_zz_lamp", properties -> new BlockItem(WHITE_ZZ_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem RED_ZZ_LAMP_ITEM = CoreItems.register("red_zz_lamp", properties -> new BlockItem(RED_ZZ_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final Item ZZ_ALONE = CoreItems.register("zz_alone", Item::new, new Item.Properties());
	public static final Item WHITE_ZZ_DYE = CoreItems.register("white_zz_dye", Item::new, new Item.Properties());
	public static final Item RED_ZZ_DYE = CoreItems.register("red_zz_dye", Item::new, new Item.Properties());

	public static final List<Block> DYE_ZZ_LAMP = List.of(WHITE_ZZ_LAMP, RED_ZZ_LAMP);
	public static final List<BlockItem> DYE_ZZ_LAMP_ITEM = List.of(WHITE_ZZ_LAMP_ITEM, RED_ZZ_LAMP_ITEM);
	public static final List<Item> DYE_ZZ_DYE = List.of(WHITE_ZZ_DYE, RED_ZZ_DYE);

	private ZzCase() {
'''

FAMILY_REGISTER = r'''	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, WHITE_ZZ_LAMP_ITEM, RED_ZZ_LAMP_ITEM);
	}
'''

FAMILY_RECIPES = r'''				public void buildRecipes() {
					shapeless(RecipeCategory.MISC, ZzCase.WHITE_ZZ_LAMP_ITEM, 1)
							.requires(ZzCase.WHITE_ZZ_DYE)
							.requires(Items.WHITE_WOOL)
							.unlockedBy("has_white_zz_dye", has(ZzCase.WHITE_ZZ_DYE))
							.save(output, key("white_zz_lamp"));
					shapeless(RecipeCategory.MISC, ZzCase.RED_ZZ_LAMP_ITEM, 1)
							.requires(ZzCase.RED_ZZ_DYE)
							.requires(Items.RED_WOOL)
							.unlockedBy("has_red_zz_dye", has(ZzCase.RED_ZZ_DYE))
							.save(output, key("red_zz_lamp"));
				}
'''

FAMILY_PT = r'''{
	"item.good-old-times.start": "Início",
	"block.good-old-times.white_zz_lamp": "Lâmpada Branca",
	"block.good-old-times.red_zz_lamp": "Lâmpada Vermelha",
	"item.good-old-times.zz_alone": "Nome zz_alone",
	"item.good-old-times.white_zz_dye": "Tinta Branca",
	"item.good-old-times.red_zz_dye": "Tinta Vermelha"
}
'''

OWN_CLASS_REGISTRATION = r'''package com.goodoldtimes.core;

import java.util.List;

import com.goodoldtimes.other.ZzStar;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Case; each creative tab lists its items in this order. */
public final class ZzCase {
	public static final ZzLamp ZZ_LAMP = CoreBlocks.register("zz_lamp", properties -> new ZzLamp(properties, true, ZzLamp.HIGH), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 3.0F)
			.lightLevel(state -> 7)
			.noOcclusion(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);
	public static final Block ZZ_PLAIN = CoreBlocks.register("zz_plain", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 3.0F)
			.sound(BlockSoundSets.METAL)
			.noOcclusion(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);

	public static final ZzLampItem ZZ_LAMP_ITEM = CoreItems.register("zz_lamp", properties -> new ZzLampItem(ZZ_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem ZZ_PLAIN_ITEM = CoreItems.register("zz_plain", properties -> new BlockItem(ZZ_PLAIN, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final ZzStar ZZ_STAR = CoreItems.register("zz_star", properties -> new ZzStar(properties, 3), new Item.Properties()
			.stacksTo(1));
	public static final ZzWand ZZ_OLD_WAND = CoreItems.register("zz_old_wand", properties -> new ZzWand(properties, 1, new int[] {size}), new Item.Properties());
	public static final ZzWand ZZ_NEW_WAND = CoreItems.register("zz_new_wand", properties -> new ZzWand(properties, 2, new int[] {size}), new Item.Properties());

	public static final List<ZzWand> WANDS_WAND = List.of(ZZ_OLD_WAND, ZZ_NEW_WAND);

	private ZzCase() {
'''

OWN_CLASS_MODELS = r'''		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(ZzCase.ZZ_PLAIN);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(ZzCase.ZZ_OLD_WAND, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ZzCase.ZZ_NEW_WAND, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
'''

OWN_CLASS_TEST = r'''	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("zz_plain", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("zz_old_wand", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("zz_new_wand", "item", "layer0", "minecraft:item/generated"));
	}
'''

OWN_CLASS_LOOT = r'''		public void generate() {
			dropSelf(ZzCase.ZZ_LAMP);
			dropSelf(ZzCase.ZZ_PLAIN);
		}
'''

MACHINE_DATA = r'''package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.core.ZzCase;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Case: tags, recipes and loot of the plain blocks and items of {@link ZzCase}. */
final class ZzCaseData {
	private ZzCaseData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(MachineRecipes::new);
	}

	static final class MachineRecipes extends FabricRecipeProvider {
		MachineRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					TableRecipes.accept(output, registries, "macerating", "zz_dust",
							"{\"ingredient\": \"#c:ingots/zz\", \"result\": {\"id\": \"good-old-times:zz_item\", \"count\": 2}}");
					TableRecipes.accept(output, registries, "zz_press", "zz_dust",
							"{\"note\": \"Pó \\\"fino\\\"\"}");
				}
			};
		}

		@Override
		public String getName() {
			return "Case machine recipes";
		}
	}
}
'''

MACHINE_TEST = r'''	static Stream<Arguments> machineRecipes() {
		return Stream.of(
				Arguments.of("macerating", "zz_dust"),
				Arguments.of("zz_press", "zz_dust"));
	}

	@ParameterizedTest
	@MethodSource("machineRecipes")
	void machineRecipeIsWritten(String type, String id) throws IOException {
		assertEquals(NS + type, read(DATA.resolve("good-old-times/recipe/" + type + "/" + id + ".json")).get("type").getAsString(), id);
'''

MACHINE_PROVIDERS = r'''	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(MachineRecipes::new);
		pack.addProvider(Models::new);
	}
'''

MOD_ITEM = r'''	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}
'''

MOD_RECIPES = r'''				public void buildRecipes() {
					shapeless(RecipeCategory.MISC, ZzCase.ZZ_B, 1)
							.requires(modItem("other"))
							.requires(ZzCase.ZZ_A)
							.unlockedBy("has_zz", has(modItem("other")))
							.save(output, key("zz_b"));
				}
'''


# --- Main -----------------------------------------------------------------------------------------

def main(names):
    unknown = [name for name in names if name not in CASES]
    if unknown:
        print("unknown case %s; the cases are %s" % (", ".join(unknown), ", ".join(CASES)), file=sys.stderr)
        return 2
    failed = 0
    for name in names or CASES:
        with tempfile.TemporaryDirectory() as folder:
            try:
                CASES[name](Tree(Path(folder)))
                print("ok   %s" % name)
            except Failure as failure:
                failed += 1
                print("FAIL %s: %s" % (name, failure))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
