#!/usr/bin/env python3
"""Writes the mechanical part of plain blocks and items from a table, once.

Usage (from any folder):
    python3 -I tools/gen-simple.py [--root <dir>] [--names-only] <table.json>

Every path below is under --root (default: this repository). Self-test: tools/tests/test_gen_simple.py.

From the table (example: tools/gen-simple.example.json) it writes, in the patterns of the repo:
    src/main/java/com/goodoldtimes/<package>/<class>.java             registration, creative tabs
    src/client/java/com/goodoldtimes/client/datagen/<class>Data.java  tags, recipes, loot, models
    src/test/java/com/goodoldtimes/<package>/<class>DataTest.java     the generated data and names
    lang/en_us.json and lang/pt_br.json                               names, appended
    docs/modpack/ids.md                                               id rows of the section

It is a scaffold: the result is ordinary code to go on editing by hand. An empty class that an earlier
lane left (only a private constructor and empty static methods) is filled in, keeping its other empty
methods and the javadoc above each method (its other comments and its imports are replaced); a Java file
with any other content is refused, and so is a name or an id row that says something else. With any
error nothing is written. Running it again on an untouched result changes nothing.

--names-only writes only the names and the id rows, and neither reads nor writes a Java file. The same
table serves; a block row may also leave out the fields marked "block only", and the values that only
the Java files use (tab, the block fields, the recipes) are not checked.

By hand afterwards: the two wiring lines it prints (when not there yet), the textures (block/<id>.png, item/<id>.png),
`runDatagen`, and whatever the table cannot say.

Table (an unknown or missing field is an error):
    class, package, label   Java class, package under com.goodoldtimes, name of the data providers
    section, run            "### ..." heading in ids.md (created at the end if missing), execution slug
    tag_names               optional: {"c:gems/x": {"en": "...", "pt": "..."}} for each new tag
    families                optional: {"<name>": [{"key": "white", "en": "White", "pt": "Branca"}, ...]}, the
                            values of the rows that name the family; a value may have more fields, each a
                            text or a whole number
    rows                    list, in the order each creative tab shows them; each row:
        id, kind, en, pt    kind is "item" (flat) or "block" (a cube with one texture)
        tab                 optional, the creative tab that lists it: a constant of CoreCreativeTab.Tab,
                            as "IC2"; without the field no tab lists the row
        run                 optional, the execution slug of this row in ids.md, when a later run adds it to
                            the table of another
        family              optional, the name of a family: the row stands for one row per value, in list
                            order, and everything said here holds for each of those. {key}, {en}, {pt} and
                            any other field of the value are replaced in every text of the row (the id needs
                            {key}); a text that is only "{field}" becomes the value itself, a number too
                            (not in args and properties, which stay Java texts).
                            The class also gets the List of them, <FAMILY>_<ROW ID WITHOUT {key}>: family
                            "dye" and id "{key}_lamp" give DYE_LAMP, on a block row DYE_LAMP_ITEM too
        tags                optional item tags, "c:gems/x"; on a block also the block tag
        block only:         hardness, resistance, color (MapColor constant), tool and tier (enums of
                            CoreBlocks), requires_tool, drop ("self", or an id of this table: that
                            item, the block itself with Silk Touch; or an object, the same with a
                            count between min and max and, with fortune, the game's ore bonus:
                            {"item": <id>, "min": 1, "max": 1, "fortune": true})
        block, optional:    sound (BlockSoundSets constant, default the game's), instrument
                            (NoteBlockInstrument constant, default none written), block_tags (a list
                            like tags, only on the block and not on its item; a tag that is also in
                            the row's tags is refused)
        class               optional, the row's own class: "LampBlock", a class of the table's package, or
                            its full name; its source file must be there. Its constructor takes the
                            properties, then the args. On an item row it is the item's class
        args                optional, with class: a list of Java expressions
        properties          optional: a list of Java calls added to the properties of the block, or of the
                            item on an item row, without the dot: "lightLevel(state -> 7)"
        item_class          optional, as class. On a block row the class of its item, whose constructor takes
                            the block and the properties; on an item row another way to write class
        model               optional: "cube" (a block row's default) or "flat" (an item row's), the model of
                            the kind, or "none": blockstate, models and item model are written by hand in
                            another class, and the data test does not look at them
                            (args and properties name a class outside the table's package by its full name)
        sprite              optional, the original sprite of the row's texture, block/<id>.png or item/<id>.png:
                            {"from": <source>, "tile": 0-255} or {"from": <source>, "whole": true}; <source> is
                            a constant of tools/cut-sprites.py, as "IC2_ITEMS", or ["<archive>", "<entry>"].
                            tools/cut-sprites.py reads it from the tables in tools/tables/ and writes the PNG
        sprites             optional, for several textures: {"block/<name>.png": <as sprite>, ...}, each path
                            under the textures folder
        recipe              optional, one, making this row; "id" is the file name (default: the row's):
            {"type": "shaped", "pattern": ["MM", "MM"], "key": {"M": <ing>}, "count": 4}
            {"type": "shapeless", "in": [<ing>, ...], "count": 1}
            {"type": "smelting", "in": <ing>, "ticks": 200, "xp": 0.1}
                            "category" on a shaped or shapeless one, optional: "building", "redstone",
                            "equipment" or "misc" (default), the tab of the recipe book; refused on a
                            smelting one
                            "criterion" on any, optional: the name of what unlocks the recipe, having its
                            first ingredient (default "has_<that ingredient>")
        recipes             optional, in place of recipe: a list of them, each with its own "id" when
                            more than one
        <ing>               an id of this table, "minecraft:<id>", "#<tag>" or "good-old-times:<id>", an item
                            of the mod with a row in ids.md
    machine_recipes         optional: [{"type": "macerating", "id": "<file name>", "recipe": {...}}, ...], recipes
                            of the mod's own types, written to recipe/<type>/<id>.json. type is the path of
                            a type that has generated recipes or a "tipo de receita" row in ids.md; recipe
                            holds the fields of the file as the type reads them, without "type", every id in
                            full. runDatagen fails on a recipe its type does not read
"""

import argparse
import json
import math
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent  # --root replaces it
JAVA = "src/main/java/com/goodoldtimes"
DATAGEN = "src/client/java/com/goodoldtimes/client/datagen"
TEST = "src/test/java/com/goodoldtimes"
LANG = "src/main/resources/assets/good-old-times/lang"
IDS = "docs/modpack/ids.md"
RECIPES = "src/main/generated/data/good-old-times/recipe"
TABS = JAVA + "/core/CoreCreativeTab.java"
NS = "good-old-times"

ID = re.compile(r"[a-z][a-z0-9_]*")
CLASS = re.compile(r"[A-Z][A-Za-z0-9]*")
PLACEHOLDER = re.compile(r"\{([a-z][a-z0-9_]*)\}")  # of a family row
TAG = re.compile(r"[a-z0-9_.-]+:[a-z0-9_./-]+")
CONSTANT = re.compile(r"[A-Z][A-Z0-9_]*")
CLASS_NAME = re.compile(r"(?:[a-z][a-z0-9_]*\.)*" + CLASS.pattern)  # alone, or with its package
TEXTURE = re.compile(r"(?:[a-z0-9_]+/)+[a-z0-9_]+\.png")
CALL = re.compile(r"[a-z][A-Za-z0-9]*\(.*\)")
TOOLS = ("PICKAXE", "AXE", "SHOVEL", "HOE", "NONE")
TIERS = ("ANY", "STONE", "IRON", "DIAMOND")
TOP = {"class": str, "package": str, "label": str, "section": str, "run": str, "rows": list}
ROW = {"id": str, "kind": str, "en": str, "pt": str}
BLOCK = {"hardness": float, "resistance": float, "color": str, "tool": str, "tier": str, "requires_tool": bool, "drop": object}
BLOCK_OPTIONAL = ("sound", "instrument", "block_tags")
OWN_CLASS = ("class", "args", "properties", "item_class", "model")
MODELS = {"block": "cube", "item": "flat"}  # the model each kind gets
DROP = {"item": str, "min": int, "max": int, "fortune": bool}
CATEGORIES = {"building": "BUILDING_BLOCKS", "redstone": "REDSTONE", "equipment": "TOOLS", "misc": "MISC"}  # RecipeCategory constants
RECIPE = {
    "shaped": {"type": str, "pattern": list, "key": dict, "count": int},
    "shapeless": {"type": str, "in": list, "count": int},
    "smelting": {"type": str, "in": str, "ticks": int, "xp": float},
}


class TableError(Exception):
    pass


def fail(where, message):
    raise TableError("%s: %s" % (where, message))


def fields(where, value, required, optional=()):
    """Every required field with its type, and no field outside the two lists."""
    if not isinstance(value, dict):
        fail(where, "must be an object")
    for name in value:
        if name not in required and name not in optional:
            fail(where, "unknown field '%s'" % name)
    for name, kind in required.items():
        if name not in value:
            fail(where, "missing field '%s'" % name)
        got = value[name]
        if kind in (int, float):
            good = isinstance(got, (int, float) if kind is float else int) and not isinstance(got, bool) and math.isfinite(got)
        else:
            good = isinstance(got, kind)
        if not good or got == "" or got == []:
            fail(where, "field '%s' must be a non-empty %s" % (name, kind.__name__))


def need(where, pattern, text, what):
    if not isinstance(text, str) or not pattern.fullmatch(text):
        fail(where, "bad %s %s" % (what, json.dumps(text, ensure_ascii=False)))


def ingredient(where, text, ids):
    if isinstance(text, str) and text.startswith("#"):
        need(where, TAG, text[1:], "tag")
    elif isinstance(text, str) and text.startswith("minecraft:"):
        need(where, ID, text[len("minecraft:"):], "item id")
    elif isinstance(text, str) and text.startswith(NS + ":"):
        need(where, ID, text[len(NS) + 1:], "item id")
        if text[len(NS) + 1:] not in ids and "| `%s` | item |" % text not in (ROOT / IDS).read_text(encoding="utf-8"):
            fail(where, "ingredient %s has no item row in %s" % (text, IDS))
    elif text not in ids:
        fail(where, "ingredient %s is not an id of the table, minecraft:<id>, %s:<id> or #<tag>" % (json.dumps(text), NS))


def tab_names():
    """The constants of CoreCreativeTab.Tab, read from the enum."""
    body = re.search(r"\benum Tab \{(.*?);", (ROOT / TABS).read_text(encoding="utf-8"), re.S)
    names = re.findall(r"^\s*([A-Z][A-Z0-9_]*)\(", body.group(1), re.M) if body else []
    if not names:
        fail(TABS, "no constants found in the enum Tab")
    return names


def expand(table):
    """The table with one row per value in place of each family row, and what each family row became:
    (constant of its list, kind, ids). A table or a row of the wrong shape is left for check()."""
    if not isinstance(table, dict) or not isinstance(table.get("rows"), list):
        return table, []
    families = table.get("families", {})
    if not isinstance(families, dict):
        fail("table", "families must be an object")
    for name, members in families.items():
        check_family(name, members)
    rows, lists = [], []
    for number, row in enumerate(table["rows"], 1):
        if not isinstance(row, dict) or "family" not in row:
            rows.append(row)
            continue
        where = "row %d (%s)" % (number, row.get("id"))
        family, name = row["family"], row.get("id")
        if not isinstance(family, str) or family not in families:
            fail(where, "unknown family %s" % json.dumps(family, ensure_ascii=False))
        if not isinstance(name, str) or "{key}" not in name:
            fail(where, "the id of a family row needs {key}")
        plain = {field: value for field, value in row.items() if field != "family"}
        members = [{field: fill(where, value, member, field in ("args", "properties")) for field, value in plain.items()} for member in families[family]]
        rows += members
        rest = [word for word in PLACEHOLDER.sub("", name).split("_") if word]
        lists.append(("_".join([family] + rest).upper(), row.get("kind"), [member["id"] for member in members]))
    return {**{field: value for field, value in table.items() if field != "families"}, "rows": rows}, lists


def check_family(name, members):
    where = "family %s" % name
    need(where, ID, name, "name")
    if not isinstance(members, list) or not members:
        fail(where, "must be a non-empty list")
    keys = set()
    for member in members:
        extra = tuple(member) if isinstance(member, dict) else ()
        fields(where, member, {"key": str, "en": str, "pt": str}, extra)
        need(where, ID, member["key"], "key")
        if member["key"] in keys:
            fail(where, "the key %s is there twice" % member["key"])
        keys.add(member["key"])
        for field, value in member.items():
            need(where, ID, field, "field")
            if not isinstance(value, (str, int)) or isinstance(value, bool):
                fail(where, "field '%s' must be a text or a whole number" % field)


def fill(where, value, member, java=False):
    """`value` with every {field} of the family value `member` replaced, in lists and objects too. In Java
    texts the result is always a text, and braces that name no field are the text's own."""
    if java and isinstance(value, str):
        return PLACEHOLDER.sub(lambda match: str(member.get(match.group(1), match.group(0))), value)
    if isinstance(value, list):
        return [fill(where, one, member, java) for one in value]
    if isinstance(value, dict):
        out = {}
        for name, one in value.items():
            name = str(fill(where, name, member))
            if name in out:
                fail(where, "'%s' is there twice once the family is filled in" % name)
            out[name] = fill(where, one, member)
        return out
    if not isinstance(value, str):
        return value
    for field in PLACEHOLDER.findall(value):
        if field not in member:
            fail(where, "the family has no field {%s}" % field)
    whole = PLACEHOLDER.fullmatch(value)
    return member[whole.group(1)] if whole else PLACEHOLDER.sub(lambda match: str(member[match.group(1)]), value)


def check(table, names_only, lists=()):
    fields("table", table, TOP, ("tag_names", "machine_recipes"))
    need("table", CLASS, table["class"], "class")
    need("table", ID, table["package"], "package")
    if not re.fullmatch(r"### \S.*", table["section"]):
        fail("table", "section must be one line starting with '### '")
    if '"' in table["label"] or "\\" in table["label"]:
        fail("table", "label cannot have quotes or backslashes")
    ids = [row.get("id") if isinstance(row, dict) else None for row in table["rows"]]
    names, recipes, tabs = set(), set(), () if names_only else tab_names()
    for number, row in enumerate(table["rows"], 1):
        where = "row %d (%s)" % (number, ids[number - 1])
        block = isinstance(row, dict) and row.get("kind") == "block"
        optional = ("tab", "run", "tags", "recipe", "recipes", "sprite", "sprites", *OWN_CLASS) + ((*BLOCK_OPTIONAL, *BLOCK) if block else ())
        fields(where, row, {**ROW, **BLOCK} if block and not names_only else ROW, optional)
        need(where, ID, row["id"], "id")
        if "run" in row and not (isinstance(row["run"], str) and re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", row["run"])):
            fail(where, "run must be an execution slug, as \"redpower-signals\"")
        if row["kind"] not in ("item", "block"):
            fail(where, "kind must be item or block")
        for name in constants(row):
            if name in names:
                fail(where, "%s is declared twice" % name)
            names.add(name)
        for field in ("tags", "block_tags"):
            if not isinstance(row.get(field, []), list):
                fail(where, "%s must be a list" % field)
            for tag in row.get(field, []):
                need(where, TAG, tag, "tag")
        for tag in row.get("block_tags", []):
            if tag in row.get("tags", []):
                fail(where, "the block already gets %s from tags" % tag)
        if names_only:
            continue
        if "tab" in row and row["tab"] not in tabs:
            fail(where, "tab is %s: it must be the name of a CoreCreativeTab.Tab constant, as \"tab\": \"IC2\" (one of %s), or be left out for no tab"
                 % (json.dumps(row["tab"], ensure_ascii=False), ", ".join(tabs)))
        check_class(where, row, table["package"])
        sprites_of(where, row)
        if block:
            for field in ("color", "sound", "instrument"):
                if field in row:
                    need(where, CONSTANT, row[field], field)
            if row["tool"] not in TOOLS or row["tier"] not in TIERS:
                fail(where, "tool is one of %s and tier one of %s" % (TOOLS, TIERS))
            if row["hardness"] < 0 or row["resistance"] < 0:
                fail(where, "hardness and resistance cannot be negative")
            check_drop(where, row, ids)
        if "recipes" in row and ("recipe" in row or not isinstance(row["recipes"], list) or not row["recipes"]):
            fail(where, "recipes must be a non-empty list, without recipe beside it")
        for recipe in recipes_of(row):
            check_recipe(where + " recipe", row, recipe, ids)
            if len(recipes_of(row)) > 1 and "id" not in recipe:
                fail(where, "each of several recipes needs its own id")
            if recipe_id(row, recipe) in recipes:
                fail(where, "recipe id '%s' is used twice" % recipe_id(row, recipe))
            recipes.add(recipe_id(row, recipe))
    for name in (one for constant, kind, _ in lists for one in constants({"id": constant, "kind": kind})):
        if name in names:
            fail("families", "%s, the list of a family row, is declared twice" % name)
        names.add(name)
    if not names_only:
        check_machine_recipes(table.get("machine_recipes", []))
    tag_names = table.get("tag_names", {})
    if not isinstance(tag_names, dict):
        fail("table", "tag_names must be an object")
    used = all_tags(table)
    for tag, value in tag_names.items():
        if tag not in used:
            fail("tag_names", "no row has the tag %s" % tag)
        fields("tag_names " + tag, value, {"en": str, "pt": str})


def check_class(where, row, package):
    for field in ("class", "item_class"):
        if field in row:
            need(where, CLASS_NAME, row[field], field)
            path = "src/main/java/%s.java" % full_name(row[field], package).replace(".", "/")
            if not (ROOT / path).is_file():
                fail(where, "%s is %s, but there is no %s" % (field, row[field], path))
    if row["kind"] == "item" and "class" in row and "item_class" in row:
        fail(where, "an item row has class or item_class, not both")
    for field in ("args", "properties"):
        value = row.get(field, [])
        if not isinstance(value, list) or not all(isinstance(one, str) and one.strip() for one in value):
            fail(where, "%s must be a list of Java texts" % field)
    if "args" in row and own_class(row) is None:
        fail(where, "args needs class")
    for call in row.get("properties", []):
        need(where, CALL, call, "call (without the leading dot) in properties")
    if row.get("model", "none") not in ("none", MODELS[row["kind"]]):
        fail(where, "model of a row of this kind is \"%s\" (the default) or \"none\"" % MODELS[row["kind"]])


def check_sprite(where, sprite):
    """The shape of a sprite; whether the source constant exists is for tools/cut-sprites.py to say."""
    whole = isinstance(sprite, dict) and "whole" in sprite
    fields(where, sprite, {"from": object, "whole" if whole else "tile": bool if whole else int})
    source = sprite["from"]
    if isinstance(source, list):
        if len(source) != 2 or not all(isinstance(one, str) and one for one in source):
            fail(where, "from is a constant of tools/cut-sprites.py or [archive, entry]")
    else:
        need(where, CONSTANT, source, "from")
    if whole and not sprite["whole"]:
        fail(where, "whole can only be true")
    if not whole and not 0 <= sprite["tile"] <= 255:
        fail(where, "tile goes from 0 to 255")


def sprites_of(where, row):
    """The checked sprites of a row: [(path under the textures folder, sprite)]. tools/cut-sprites.py calls it too."""
    out = [("%s/%s.png" % (row["kind"], row["id"]), row["sprite"])] if "sprite" in row else []
    several = row.get("sprites", {})
    if not isinstance(several, dict) or "sprites" in row and not several:
        fail(where, "sprites must be a non-empty object")
    out += several.items()
    for path, sprite in out:
        need(where, TEXTURE, path, "texture path")
        check_sprite("%s sprite %s" % (where, path), sprite)
    return out


def check_drop(where, row, ids):
    drop = row["drop"]
    if drop == "self":
        return
    if isinstance(drop, dict):
        fields(where + " drop", drop, DROP)
        if not 1 <= drop["min"] <= drop["max"] <= 64:
            fail(where, "the drop's min and max go from 1 to 64, min not above max")
        drop = drop["item"]
    if drop not in ids or drop == row["id"]:
        fail(where, "drop must be 'self' or another id of the table, alone or as the item of an object")


def check_recipe(where, row, recipe, ids):
    kind = recipe.get("type") if isinstance(recipe, dict) else None
    if kind not in RECIPE:
        fail(where, "type is one of %s" % ", ".join(RECIPE))
    fields(where, recipe, RECIPE[kind], ("id", "criterion") if kind == "smelting" else ("id", "criterion", "category"))
    need(where, ID, recipe_id(row, recipe), "recipe id")
    if "criterion" in recipe:
        need(where, ID, recipe["criterion"], "criterion")
    if kind == "smelting":
        ingredient(where, recipe["in"], ids)
        if recipe["ticks"] < 1 or recipe["xp"] < 0:
            fail(where, "ticks must be positive and xp not negative")
        return
    if recipe.get("category", "misc") not in tuple(CATEGORIES):
        fail(where, "category is one of %s" % ", ".join(CATEGORIES))
    if not 1 <= recipe["count"] <= 64:
        fail(where, "count goes from 1 to 64")
    if kind == "shapeless":
        if len(recipe["in"]) > 9:
            fail(where, "at most 9 ingredients")
        for one in recipe["in"]:
            ingredient(where, one, ids)
        return
    pattern = recipe["pattern"]
    if len(pattern) > 3 or any(not isinstance(line, str) or not 1 <= len(line) <= 3 or len(line) != len(pattern[0]) for line in pattern):
        fail(where, "the pattern has 1 to 3 lines of the same width, 1 to 3")
    if set("".join(pattern)) - {" "} != set(recipe["key"]):
        fail(where, "the letters of the pattern and of the key differ")
    for letter, one in recipe["key"].items():
        if not re.fullmatch(r"[A-Za-z]", letter):
            fail(where, "a key is one letter")
        ingredient(where, one, ids)


def check_machine_recipes(entries):
    if not isinstance(entries, list):
        fail("table", "machine_recipes must be a list")
    ids = (ROOT / IDS).read_text(encoding="utf-8") if entries else ""
    seen = set()
    for number, entry in enumerate(entries, 1):
        where = "machine recipe %d" % number
        fields(where, entry, {"type": str, "id": str, "recipe": dict})
        need(where, ID, entry["type"], "type")
        need(where, ID, entry["id"], "id")
        path = machine_recipe_path(entry)
        where += " (%s)" % path
        if not (ROOT / RECIPES / entry["type"]).is_dir() and "| `%s:%s` | tipo de receita |" % (NS, entry["type"]) not in ids:
            fail(where, "no recipe type %s: neither a folder in %s nor a \"tipo de receita\" row in %s" % (entry["type"], RECIPES, IDS))
        if "type" in entry["recipe"]:
            fail(where, "the recipe itself does not repeat the type")
        if path in seen:
            fail(where, "is there twice")
        seen.add(path)


def machine_recipe_path(entry):
    return "%s/%s" % (entry["type"], entry["id"])


def block_tags(row):
    """The tags of the row's block: the shared ones, then its own."""
    return row.get("tags", []) + row.get("block_tags", []) if row["kind"] == "block" else []


def all_tags(table):
    return {tag for row in table["rows"] for tag in row.get("tags", []) + block_tags(row)}


def recipes_of(row):
    return row["recipes"] if "recipes" in row else [row["recipe"]] if "recipe" in row else []


def recipe_id(row, recipe):
    return recipe.get("id", row["id"])


def drop_of(row):
    """The drop as an object, or None when the block drops itself."""
    drop = row["drop"]
    if drop == "self":
        return None
    return drop if isinstance(drop, dict) else {"item": drop, "min": 1, "max": 1, "fortune": False}


def constants(row):
    """Java constants of the row: the block and its item, or the item."""
    name = row["id"].upper()
    return (name, name + "_ITEM") if row["kind"] == "block" else (name,)


def item_constant(row):
    return constants(row)[-1]


def has_model(row):
    return row.get("model") != "none"


def own_class(row):
    """The class the table gives the row, the block's on a block row; None = the plain one."""
    return row.get("class", row.get("item_class") if row["kind"] == "item" else None)


def full_name(name, package):
    return name if "." in name else "com.goodoldtimes.%s.%s" % (package, name)


def java_types(row):
    """Java types of constants(row), as the table writes them."""
    if row["kind"] == "item":
        return (own_class(row) or "Item",)
    return own_class(row) or "Block", row.get("item_class", "BlockItem")


def simple(name):
    return name.rsplit(".", 1)[-1]


def number(value, suffix):
    return repr(float(value)) + suffix


# --- Java files -------------------------------------------------------------------------------

def registration(table, lists=()):
    rows = table["rows"]
    blocks = [row for row in rows if row["kind"] == "block"]
    items = [row for row in rows if row["kind"] == "item"]
    out = []
    for row in blocks:
        cls = simple(java_types(row)[0])
        out.append("\tpublic static final %s %s = CoreBlocks.register(\"%s\", %s, BlockBehaviour.Properties.of()"
                   % (cls, constants(row)[0], row["id"], factory(cls, row)))
        calls = ["mapColor(MapColor.%s)" % row["color"]]
        if "instrument" in row:
            calls.append("instrument(NoteBlockInstrument.%s)" % row["instrument"])
        if row["requires_tool"]:
            calls.append("requiresCorrectToolForDrops()")
        calls.append("strength(%s, %s)" % (number(row["hardness"], "F"), number(row["resistance"], "F")))
        if "sound" in row:
            calls.append("sound(BlockSoundSets.%s)" % row["sound"])
        out += ["\t\t\t." + call for call in calls + row.get("properties", [])]
        out[-1] += ", CoreBlocks.Tool.%s, CoreBlocks.Tier.%s);" % (row["tool"], row["tier"])
    if blocks:
        out.append("")
    for row in blocks:
        cls = simple(java_types(row)[1])
        out.append("\tpublic static final %s %s = CoreItems.register(\"%s\", properties -> new %s(%s, properties),"
                   % (cls, item_constant(row), row["id"], cls, constants(row)[0]))
        out.append("\t\t\tnew Item.Properties().useBlockDescriptionPrefix());")
    if blocks and items:
        out.append("")
    for row in items:
        cls = simple(java_types(row)[0])
        out.append("\tpublic static final %s %s = CoreItems.register(\"%s\", %s, new Item.Properties()"
                   % (cls, item_constant(row), row["id"], factory(cls, row)))
        out += ["\t\t\t." + call for call in row.get("properties", [])]
        out[-1] += ");"
    types = {name for row in rows for name in java_types(row)}
    if lists:
        out.append("")
    for constant, kind, ids in lists:
        members = [row for row in rows if row["id"] in ids and row["kind"] == kind]
        for at, name in enumerate(constants({"id": constant, "kind": kind})):
            element = {java_types(row)[at] for row in members}
            element = element.pop() if len(element) == 1 else "Item" if kind == "item" else ("Block", "BlockItem")[at]
            types.add(element)
            out.append("\tpublic static final List<%s> %s = List.of(%s);"
                       % (simple(element), name, wrap([constants(row)[at] for row in members], "\t\t\t")))
    tabs = {}
    for row in rows:
        if "tab" in row:
            tabs.setdefault(row["tab"], []).append(item_constant(row))
    imports = ["com.goodoldtimes.core.CoreItems", "net.minecraft.world.item.Item"]
    if lists:
        imports.append("java.util.List")
    if tabs:
        imports.append("com.goodoldtimes.core.CoreCreativeTab")
    if blocks:
        imports += ["com.goodoldtimes.core.CoreBlocks", "net.minecraft.world.level.block.state.BlockBehaviour",
                    "net.minecraft.world.level.material.MapColor"]
    game = {"Item": "net.minecraft.world.item.Item", "BlockItem": "net.minecraft.world.item.BlockItem", "Block": "net.minecraft.world.level.block.Block"}
    imports += [game.get(name) or full_name(name, table["package"]) for name in types]
    if any("sound" in row for row in blocks):
        imports.append("net.minecraft.world.level.block.sounds.BlockSoundSets")
    if any("instrument" in row for row in blocks):
        imports.append("net.minecraft.world.level.block.state.properties.NoteBlockInstrument")
    same = "com.goodoldtimes.%s." % table["package"]
    imports = {name for name in imports if name.rsplit(".", 1)[0] + "." != same}
    for name in imports:
        if [simple(one) for one in imports].count(simple(name)) > 1:
            fail("table", "two classes named %s in the same file" % simple(name))
    body = ["\tprivate %s() {" % table["class"], "\t}", "", "\tstatic void register() {"]
    for tab, names in tabs.items():
        body.append("\t\tCoreCreativeTab.add(%s);" % wrap(["CoreCreativeTab.Tab." + tab] + names, "\t\t\t\t"))
    body.append("\t}")
    return "\n".join(["package com.goodoldtimes.%s;" % table["package"], ""] + import_lines(imports) + [
        "/** Registration of the plain blocks and items of %s; each creative tab lists its items in this order. */" % table["label"],
        "public final class %s {" % table["class"]] + out + [""] + body + ["}", ""])


def factory(cls, row):
    """What makes the block or the item from its properties."""
    if not row.get("args"):
        return cls + "::new"
    return "properties -> new %s(%s)" % (cls, ", ".join(["properties"] + row["args"]))


def wrap(names, indent):
    """Comma separated, at most about 120 columns a line."""
    lines, line = [], ""
    for name in names:
        piece = name if not line else line + ", " + name
        if line and len(piece) > 100:
            lines.append(line + ",")
            piece = name
        line = piece
    return ("\n" + indent).join(lines + [line])


def import_lines(names):
    """The repo's import groups: java, the mod, Fabric, the game."""
    out = []
    for prefix in ("java.", "com.goodoldtimes", "net.fabricmc", "net.minecraft"):
        group = sorted({name for name in names if name.startswith(prefix)})
        if group:
            out += ["import %s;" % name for name in group] + [""]
    return out


def data_class(table):
    rows, cls = table["rows"], table["class"]
    by_id = {row["id"]: row for row in rows}
    blocks = [row for row in rows if row["kind"] == "block"]
    recipes = [(row, recipe) for row in rows for recipe in recipes_of(row)]
    models = [row for row in rows if has_model(row)]
    imports = {"net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator", "com.goodoldtimes.%s.%s" % (table["package"], cls)}
    machine = table.get("machine_recipes", [])
    if recipes or machine or blocks or models:
        imports.add("net.fabricmc.fabric.api.datagen.v1.FabricPackOutput")
    uses_item_tag = any(row.get("tags") for row in rows) or any(one.startswith("#") for _, recipe in recipes for one in ingredients(recipe))
    uses_block_tag = any(block_tags(row) for row in blocks)

    def outside(one):
        """Whether it is an item of the mod that another class registers."""
        return one.startswith(NS + ":") and one[len(NS) + 1:] not in by_id

    def java(one):
        if one.startswith("#"):
            return "itemTag(\"%s\")" % one[1:]
        if one.startswith("minecraft:"):
            imports.add("net.minecraft.world.item.Items")
            return "Items." + one[len("minecraft:"):].upper()
        if outside(one):
            return "modItem(\"%s\")" % one[len(NS) + 1:]
        one = one.split(":")[-1]
        return cls + "." + item_constant(by_id[one])

    def unlocked(recipe, one):
        name = recipe.get("criterion", "has_" + re.sub(r"[^a-z0-9]+", "_", one.split(":")[-1]))
        return ".unlockedBy(\"%s\", has(%s))" % (name, java(one))

    out = ["\tprivate %sData() {" % cls, "\t}", ""]
    if uses_item_tag or uses_block_tag:
        imports |= {"net.minecraft.core.registries.Registries", "net.minecraft.resources.Identifier", "net.minecraft.tags.TagKey"}
    if uses_item_tag:
        imports.add("net.minecraft.world.item.Item")
        out += ["\tprivate static TagKey<Item> itemTag(String id) {", "\t\treturn TagKey.create(Registries.ITEM, Identifier.parse(id));", "\t}", ""]
    if uses_block_tag:
        imports.add("net.minecraft.world.level.block.Block")
        out += ["\tprivate static TagKey<Block> blockTag(String id) {", "\t\treturn TagKey.create(Registries.BLOCK, Identifier.parse(id));", "\t}", ""]
    if any(outside(one) for _, recipe in recipes for one in ingredients(recipe)):
        imports |= {"com.goodoldtimes.GoodOldTimes", "net.minecraft.core.registries.BuiltInRegistries", "net.minecraft.world.item.Item"}
        out += ["\t/** An item of the mod that another class registers. */", "\tprivate static Item modItem(String id) {",
                "\t\treturn BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException(\"no item \" + id));", "\t}", ""]
    out.append("\tstatic void addProviders(FabricDataGenerator.Pack pack) {")
    for row in rows:
        for tag in row.get("tags", []):
            out.append("\t\tCoreData.itemTag(itemTag(\"%s\"), %s.%s);" % (tag, cls, item_constant(row)))
            if row["kind"] == "block":
                out.append("\t\tCoreData.blockTag(blockTag(\"%s\"), %s.%s);" % (tag, cls, constants(row)[0]))
        for tag in row.get("block_tags", []):
            out.append("\t\tCoreData.blockTag(blockTag(\"%s\"), %s.%s);" % (tag, cls, constants(row)[0]))
    out += ["\t\tpack.addProvider(%s::new);" % name for name, used in (("Recipes", recipes), ("MachineRecipes", machine), ("Loot", blocks), ("Models", models)) if used]
    out += ["\t}", ""]

    if recipes or machine or blocks:
        imports |= {"java.util.concurrent.CompletableFuture", "net.minecraft.core.HolderLookup"}
    if recipes or machine:
        imports |= {"net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider", "net.minecraft.advancements.Advancement",
                    "net.minecraft.data.recipes.RecipeProvider", "net.minecraft.data.worldgen.BootstrapContext",
                    "net.minecraft.world.item.crafting.Recipe"}
    if recipes:
        imports |= {"com.goodoldtimes.GoodOldTimes", "net.minecraft.core.registries.Registries",
                    "net.minecraft.data.recipes.RecipeCategory", "net.minecraft.resources.ResourceKey"}
        out += recipe_provider("Recipes")
        pad = "\t" * 5
        for row, recipe in recipes:
            result, category = cls + "." + item_constant(row), CATEGORIES[recipe.get("category", "misc")]
            if recipe["type"] == "smelting":
                imports |= {"net.minecraft.data.recipes.SimpleCookingRecipeBuilder", "net.minecraft.world.item.crafting.CookingBookCategory"}
                source = java(recipe["in"])
                if recipe["in"].startswith("#"):
                    source = "tag(%s)" % source
                else:
                    imports.add("net.minecraft.world.item.crafting.Ingredient")
                    source = "Ingredient.of(%s)" % source
                out.append(pad + "SimpleCookingRecipeBuilder.smelting(%s, RecipeCategory.MISC, CookingBookCategory.MISC," % source)
                out.append(pad + "\t\t\t\t%s, %s, %d)" % (result, number(recipe["xp"], "F"), recipe["ticks"]))
                first = recipe["in"]
            elif recipe["type"] == "shaped":
                out.append(pad + "shaped(RecipeCategory.%s, %s, %d)%s" % (category, result, recipe["count"],
                           "".join(".pattern(\"%s\")" % line for line in recipe["pattern"])))
                out += [pad + "\t\t.define('%s', %s)" % (letter, java(one)) for letter, one in recipe["key"].items()]
                first = next(iter(recipe["key"].values()))
            else:
                out.append(pad + "shapeless(RecipeCategory.%s, %s, %d)" % (category, result, recipe["count"]))
                out += [pad + "\t\t.requires(%s)" % java(one) for one in recipe["in"]]
                first = recipe["in"][0]
            out += [pad + "\t\t" + unlocked(recipe, first), pad + "\t\t.save(output, key(\"%s\"));" % recipe_id(row, recipe)]
        out += ["\t\t\t\t}", "\t\t\t};", "\t\t}", "", "\t\tprivate static ResourceKey<Recipe<?>> key(String id) {",
                "\t\t\treturn ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));", "\t\t}", ""] + name_method(table, "recipes")

    if machine:
        out += recipe_provider("MachineRecipes")
        for entry in machine:
            out.append("\t" * 5 + "TableRecipes.accept(output, registries, \"%s\", \"%s\"," % (entry["type"], entry["id"]))
            out.append("\t" * 7 + "%s);" % java_string(json.dumps(entry["recipe"], ensure_ascii=False)))
        out += ["\t\t\t\t}", "\t\t\t};", "\t\t}", ""] + name_method(table, "machine recipes")

    if blocks:
        imports.add("net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider")
        out += ["\tstatic final class Loot extends FabricBlockLootSubProvider {",
                "\t\tLoot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {",
                "\t\t\tsuper(output, registries);", "\t\t}", "", "\t\t@Override", "\t\tpublic void generate() {"]
        for row in blocks:
            block, drop = cls + "." + constants(row)[0], drop_of(row)
            if drop is None:
                out.append("\t\t\tdropSelf(%s);" % block)
            elif drop["max"] == 1:
                out.append("\t\t\tadd(%s, %s(%s, %s));" % (block, "createOreDrop" if drop["fortune"] else "createSingleItemTableWithSilkTouch",
                                                        block, java(drop["item"])))
            else:
                loot = "net.minecraft.world.level.storage.loot."
                imports |= {loot + "entries.LootItem", loot + "functions.SetItemCountFunction", loot + "providers.number.ints.ContextIntProviders"}
                calls = ["SetItemCountFunction.setCount(ContextIntProviders.%s)" % (
                    "exactly(%d)" % drop["min"] if drop["min"] == drop["max"] else "between(%d, %d)" % (drop["min"], drop["max"]))]
                if drop["fortune"]:
                    imports |= {loot + "functions.ApplyBonusCount", "net.minecraft.world.item.enchantment.Enchantments"}
                    calls.append("ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))")
                out.append("\t\t\tadd(%s, createSilkTouchDispatchTable(%s," % (block, block))
                out.append("\t\t\t\t\tapplyExplosionDecay(%s, LootItem.lootTableItem(%s)" % (block, java(drop["item"])))
                out += ["\t\t\t\t\t\t\t.apply(%s)" % call for call in calls]
                out[-1] += ")));"
        out += ["\t\t}", ""] + name_method(table, "loot")

    if models:
        imports |= {"net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider",
                    "net.minecraft.client.data.models.BlockModelGenerators", "net.minecraft.client.data.models.ItemModelGenerators"}
        out += ["\tstatic final class Models extends FabricModelProvider {", "\t\tModels(FabricPackOutput output) {", "\t\t\tsuper(output);",
                "\t\t}", "", "\t\t@Override", "\t\tpublic void generateBlockStateModels(BlockModelGenerators generators) {"]
        out += ["\t\t\tgenerators.createTrivialCube(%s.%s);" % (cls, constants(row)[0]) for row in models if row["kind"] == "block"]
        out += ["\t\t}", "", "\t\t@Override", "\t\tpublic void generateItemModels(ItemModelGenerators generators) {"]
        flat = [row for row in models if row["kind"] == "item"]
        if flat:
            imports.add("net.minecraft.client.data.models.model.ModelTemplates")
        out += ["\t\t\tgenerators.generateFlatItem(%s.%s, ModelTemplates.FLAT_ITEM);" % (cls, item_constant(row)) for row in flat]
        out += ["\t\t}", ""] + name_method(table, "models")
    while out[-1] == "":
        out.pop()
    return "\n".join(["package com.goodoldtimes.client.datagen;", ""] + import_lines(imports) + [
        "/** Data of %s: tags, recipes%s of the plain blocks and items of {@link %s}. */"
        % (table["label"], ", loot and models" if models else " and loot", cls),
        "final class %sData {" % cls] + out + ["}", ""])


def recipe_provider(name):
    """A recipe provider up to the first line of its buildRecipes()."""
    return ["\tstatic final class %s extends FabricRecipeProvider {" % name,
            "\t\t%s(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {" % name,
            "\t\t\tsuper(output, registries);", "\t\t}", "", "\t\t@Override",
            "\t\tprotected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,",
            "\t\t\t\tBootstrapContext<Advancement> advancements) {", "\t\t\treturn new RecipeProvider(recipes, advancements) {",
            "\t\t\t\t@Override", "\t\t\t\tpublic void buildRecipes() {"]


def name_method(table, kind):
    return ["\t\t@Override", "\t\tpublic String getName() {", "\t\t\treturn \"%s %s\";" % (table["label"], kind), "\t\t}", "\t}", ""]


def ingredients(recipe):
    if recipe["type"] == "shaped":
        return list(recipe["key"].values())
    return recipe["in"] if recipe["type"] == "shapeless" else [recipe["in"]]


def recipe_json(row, recipe):
    """The recipe file as the game writes it: defaults (one result, no experience, category misc) are left out."""
    def full(one):
        return one if one[0] == "#" or ":" in one else "%s:%s" % (NS, one)
    out = {"result": {"id": "%s:%s" % (NS, row["id"])}}
    if recipe["type"] == "smelting":
        out.update({"type": "minecraft:smelting", "cookingtime": recipe["ticks"], "ingredient": full(recipe["in"])})
        if recipe["xp"]:
            out["experience"] = recipe["xp"]
        return out
    if recipe.get("category", "misc") != "misc":
        out["category"] = recipe["category"]
    if recipe["count"] != 1:
        out["result"]["count"] = recipe["count"]
    if recipe["type"] == "shaped":
        out.update({"type": "minecraft:crafting_shaped", "pattern": recipe["pattern"],
                    "key": {letter: full(one) for letter, one in recipe["key"].items()}})
    else:
        out.update({"type": "minecraft:crafting_shapeless", "ingredients": [full(one) for one in recipe["in"]]})
    return out


def drop_json(drop):
    """The modifiers of the dropped item in the loot file, as the game writes them."""
    out = []
    if drop["max"] > 1:
        one = drop["min"] == drop["max"]
        out.append({"type": "minecraft:set_count", "count": drop["min"] if one else {"type": "minecraft:uniform", "min": drop["min"], "max": drop["max"]}})
    if drop["fortune"]:
        out.append({"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"})
    return out + [{"type": "minecraft:explosion_decay"}]


def java_string(text):
    return json.dumps(text, ensure_ascii=False)


def data_test(table):
    rows = table["rows"]
    blocks = [row for row in rows if row["kind"] == "block"]
    recipes = [(row, recipe) for row in rows for recipe in recipes_of(row)]
    tags = []
    for row in rows:
        kinds = ("item", "block") if row["kind"] == "block" else ("item",)
        tags += [(kind, tag, row["id"]) for tag in row.get("tags", []) for kind in kinds]
        tags += [("block", tag, row["id"]) for tag in row.get("block_tags", [])]
    out = []

    def source(name, doc, lines):
        out.extend(["\t/** %s */" % doc, "\tstatic Stream<Arguments> %s() {" % name, "\t\treturn Stream.of("])
        out.extend("\t\t\t\tArguments.of(%s)%s" % (line, "," if index < len(lines) - 1 else ");") for index, line in enumerate(lines))
        out.extend(["\t}", ""])

    def test(name, method, params, body):
        out.extend(["\t@ParameterizedTest", "\t@MethodSource(\"%s\")" % name, "\tvoid %s(%s) throws IOException {" % (method, params)])
        out.extend("\t\t" + line for line in body)
        out.extend(["\t}", ""])

    source("names", "Lang key, English name, Portuguese name.",
           ["\"%s.%s.%s\", %s, %s" % (row["kind"], NS, row["id"], java_string(row["en"]), java_string(row["pt"])) for row in rows]
           + ["\"%s\", %s, %s" % (key, java_string(value["en"]), java_string(value["pt"])) for key, value in tag_keys(table)])
    test("names", "bothLanguagesHaveTheName", "String key, String english, String portuguese", [
        "assertEquals(english, read(LANG.resolve(\"en_us.json\")).get(key).getAsString(), key);",
        "assertEquals(portuguese, read(LANG.resolve(\"pt_br.json\")).get(key).getAsString(), key);"])
    models = [row for row in rows if has_model(row)]
    if models:
        source("models", "Id, folder of its model, texture slot, parent.",
               ["\"%s\", %s" % (row["id"], "\"block\", \"all\", \"minecraft:block/cube_all\"" if row["kind"] == "block"
                                else "\"item\", \"layer0\", \"minecraft:item/generated\"") for row in models])
        test("models", "modelShowsItsOwnTexture", "String id, String folder, String slot, String parent", [
            "String path = NS + folder + \"/\" + id;",
            "JsonObject model = read(ASSETS.resolve(\"models/\" + folder + \"/\" + id + \".json\"));",
            "assertEquals(parent, model.get(\"parent\").getAsString(), id);",
            "assertEquals(path, model.getAsJsonObject(\"textures\").get(slot).getAsString(), id);",
            "assertEquals(path, read(ASSETS.resolve(\"items/\" + id + \".json\")).getAsJsonObject(\"model\").get(\"model\").getAsString(), id);"])
    if blocks:
        source("blocks", "Id, items its loot table names (the block first when Silk Touch matters), mining tool, lowest tier.",
               ["\"%s\", List.of(%s), \"%s\", \"%s\"" % (row["id"], ", ".join("NS + \"%s\"" % one for one in (
                   [row["id"]] + ([drop_of(row)["item"]] if drop_of(row) else []))), row["tool"].lower(), row["tier"].lower()) for row in blocks])
        test("blocks", "blockDropsAndIsMinedAsTheTableSays", "String id, List<String> drops, String tool, String tier", [
            "List<String> named = new ArrayList<>();",
            "itemNames(read(DATA.resolve(\"good-old-times/loot_table/blocks/\" + id + \".json\")), named);",
            "assertEquals(drops, named, id + \" loot\");",
            "for (String one : List.of(\"pickaxe\", \"axe\", \"shovel\", \"hoe\")) {",
            "\tassertEquals(one.equals(tool), tagged(\"minecraft/tags/block/mineable/\" + one, id), id + \" mineable/\" + one);",
            "}",
            "for (String one : List.of(\"stone\", \"iron\", \"diamond\")) {",
            "\tassertEquals(one.equals(tier), tagged(\"minecraft/tags/block/needs_\" + one + \"_tool\", id), id + \" needs_\" + one);",
            "}"])
    counted = [(row["id"], drop) for row in blocks for drop in [drop_of(row)] if drop and (drop["max"] > 1 or drop["fortune"])]
    if counted:
        source("drops", "Id, what its loot table does to the count of the dropped item.",
               ["\"%s\", %s" % (one, java_string(json.dumps(drop_json(drop)))) for one, drop in counted])
        test("drops", "dropHasTheCountOfTheTable", "String id, String json", [
            "JsonObject entry = read(DATA.resolve(\"good-old-times/loot_table/blocks/\" + id + \".json\")).getAsJsonArray(\"pools\").get(0)",
            "\t\t.getAsJsonObject().getAsJsonArray(\"entries\").get(0).getAsJsonObject();",
            "JsonObject dropped = entry.getAsJsonArray(\"children\").get(1).getAsJsonObject();",
            "assertEquals(JsonParser.parseString(json), dropped.get(\"modifier\"), id);"])
    if tags:
        source("tags", "Tag file, id it holds.",
               ["\"%s/tags/%s/%s\", \"%s\"" % (tag.split(":")[0], kind, tag.split(":")[1], one) for kind, tag, one in tags])
        test("tags", "tagHoldsTheId", "String tag, String id", ["assertTrue(tagged(tag, id), tag + \" without \" + id);"])
    if recipes:
        source("recipes", "Recipe id, the whole file.",
               ["\"%s\", %s" % (recipe_id(row, recipe), java_string(json.dumps(recipe_json(row, recipe), ensure_ascii=False))) for row, recipe in recipes])
        test("recipes", "recipeIsTheOneOfTheTable", "String id, String json", [
            "assertEquals(JsonParser.parseString(json), read(DATA.resolve(\"good-old-times/recipe/\" + id + \".json\")), id);"])
    machine = table.get("machine_recipes", [])
    if machine:
        source("machineRecipes", "Recipe type, recipe id.", ["\"%s\", \"%s\"" % (entry["type"], entry["id"]) for entry in machine])
        test("machineRecipes", "machineRecipeIsWritten", "String type, String id", [
            "assertEquals(NS + type, read(DATA.resolve(\"good-old-times/recipe/\" + type + \"/\" + id + \".json\")).get(\"type\").getAsString(), id);"])
    out += ["\tprivate static JsonObject read(Path file) throws IOException {",
            "\t\tassertTrue(Files.isRegularFile(file), \"missing \" + file);",
            "\t\treturn JsonParser.parseString(Files.readString(file)).getAsJsonObject();", "\t}"]
    if blocks or tags:
        out += ["", "\t/** Whether the generated tag holds the id; a tag with no file holds nothing. */",
                "\tprivate static boolean tagged(String tag, String id) throws IOException {",
                "\t\tPath file = DATA.resolve(tag + \".json\");",
                "\t\treturn Files.isRegularFile(file) && read(file).getAsJsonArray(\"values\").contains(new JsonPrimitive(NS + id));", "\t}"]
    if blocks:
        out += ["", "\t/** Every {@code name} under {@code json}, in file order. */",
                "\tprivate static void itemNames(JsonElement json, List<String> into) {",
                "\t\tif (json.isJsonArray()) {", "\t\t\tjson.getAsJsonArray().forEach(one -> itemNames(one, into));",
                "\t\t} else if (json.isJsonObject()) {", "\t\t\tjson.getAsJsonObject().entrySet().forEach(entry -> {",
                "\t\t\t\tif (entry.getKey().equals(\"name\")) {", "\t\t\t\t\tinto.add(entry.getValue().getAsString());",
                "\t\t\t\t} else {", "\t\t\t\t\titemNames(entry.getValue(), into);", "\t\t\t\t}", "\t\t\t});", "\t\t}", "\t}"]
    head = ["package com.goodoldtimes.%s;" % table["package"], "",
            "import static org.junit.jupiter.api.Assertions.assertEquals;", "import static org.junit.jupiter.api.Assertions.assertTrue;", "",
            "import java.io.IOException;", "import java.nio.file.Files;", "import java.nio.file.Path;"]
    head += ["import java.util.ArrayList;", "import java.util.List;"] if blocks else []
    head += ["import java.util.stream.Stream;", "",
             "import org.junit.jupiter.params.ParameterizedTest;", "import org.junit.jupiter.params.provider.Arguments;",
             "import org.junit.jupiter.params.provider.MethodSource;", ""]
    head += ["import com.google.gson.JsonElement;"] if blocks else []
    head += ["import com.google.gson.JsonObject;", "import com.google.gson.JsonParser;"]
    head += ["import com.google.gson.JsonPrimitive;"] if blocks or tags else []
    head += ["", "/**", " * Reads the data of %s written by {@code runDatagen} and the lang files as plain" % table["label"],
             " * files. No game class is loaded.", " */", "class %sDataTest {" % table["class"]]
    if blocks or tags or recipes or machine:
        head.append("\tprivate static final Path DATA = Path.of(\"src/main/generated/data\");")
    if models:
        head.append("\tprivate static final Path ASSETS = Path.of(\"src/main/generated/assets/good-old-times\");")
    head += ["\tprivate static final Path LANG = Path.of(\"src/main/resources/assets/good-old-times/lang\");",
             "\tprivate static final String NS = \"good-old-times:\";", ""]
    return "\n".join(head + out + ["}", ""])


JAVADOC = r"^\t/\*\*(?:(?!\*/)[\s\S])*\*/\n"
EMPTY_METHOD = re.compile(r"(?:%s)?^\t(?:public )?static void (\w+)\(([^()]*)\) \{\n\t\}\n" % JAVADOC, re.M)


def over_existing(path, text, old):
    """What to write where `old` is: `text` with the other empty static methods of `old` and the javadoc of its methods kept."""
    entry = "register" if "\tstatic void register(" in text else "addProviders"
    kept = []
    for match in EMPTY_METHOD.finditer(old):
        if match.group(1) in ("register", "addProviders"):
            continue
        if match.group(2):
            fail(path, "the empty method %s has parameters: their imports would be lost" % match.group(1))
        kept.append(match.group(0))
    javadoc = re.search(r"(%s)\t(?:public )?static void %s\(" % (JAVADOC, entry), old, re.M)
    before = "".join(one + "\n" for one in kept) + (javadoc.group(1) if javadoc else "")
    merged = text.replace("\tstatic void %s(" % entry, before + "\tstatic void %s(" % entry, 1)
    if merged == old:
        return merged
    rest = re.sub(r"/\*.*?\*/|//[^\n]*", "", old, flags=re.S)
    rest = EMPTY_METHOD.sub("", rest)
    if not re.fullmatch(r"\s*package [\w.]+;\s*(import [\w.]+;\s*)*(public )?final class (\w+) \{\s*private \3\(\) \{\s*\}\s*\}\s*", rest):
        fail(path, "already exists with other content (the generator writes it once)")
    return merged


# --- Lang and ids.md ----------------------------------------------------------------------------

def tag_keys(table):
    """(lang key, names) of each new tag: the item key when an item has the tag, the block key when a block has it."""
    out = []
    for tag, value in table.get("tag_names", {}).items():
        dotted = tag.replace(":", ".").replace("/", ".")
        if any(tag in row.get("tags", []) for row in table["rows"]):
            out.append(("tag.item." + dotted, value))
        if any(tag in block_tags(row) for row in table["rows"]):
            out.append(("tag.block." + dotted, value))
    return out


def lang_file(text, table, language, where):
    present = json.loads(text)
    entries = [("%s.%s.%s" % (row["kind"], NS, row["id"]), row[language]) for row in table["rows"]]
    entries += [(key, value[language]) for key, value in tag_keys(table)]
    added = []
    for key, value in entries:
        if key not in present:
            added.append("\t%s: %s" % (json.dumps(key), json.dumps(value, ensure_ascii=False)))
        elif present[key] != value:
            fail(where, "%s is already %s" % (key, json.dumps(present[key], ensure_ascii=False)))
    if not added:
        return text
    body, end = re.fullmatch(r"(.*\S)(\s*\}\s*)", text, re.S).groups()
    return body + ",\n" + ",\n".join(added) + end


def ids_file(text, table):
    head = "| Id | Tipo | Pacote | Execução |"
    added, lines = [], text.split("\n")
    for row in table["rows"]:
        for kind in ("bloco", "item") if row["kind"] == "block" else ("item",):
            start = "| `%s:%s` | %s |" % (NS, row["id"], kind)
            line = "%s `%s` | %s |" % (start, table["package"], row.get("run", table["run"]))
            present = [one for one in lines if one.startswith(start)]
            if present and present != [line]:
                fail(IDS, "another row has the id: %s" % present[0])
            if not present:
                added.append(line)
    if not added:
        return text
    if table["section"] not in lines:
        return text.rstrip("\n") + "\n\n" + "\n".join([table["section"], "", head, "|---|---|---|---|"] + added) + "\n"
    at = lines.index(table["section"]) + 1
    while at < len(lines) and lines[at] != head:
        if lines[at].startswith("#"):
            fail(IDS, "the section %s has no id table" % table["section"])
        at += 1
    if at == len(lines):
        fail(IDS, "the section %s has no id table" % table["section"])
    while at < len(lines) and lines[at].startswith("|"):
        at += 1
    return "\n".join(lines[:at] + added + lines[at:])


# --- Main ---------------------------------------------------------------------------------------

def restore(before, changed):
    """Puts the files back as they were after a failed write."""
    for path in changed:
        target = ROOT / path
        try:
            if before[path] is None:
                target.unlink(missing_ok=True)
            elif target.read_bytes() != before[path]:
                target.write_bytes(before[path])
        except OSError as error:
            print("gen-simple: could not restore %s: %s" % (path, error), file=sys.stderr)


def main(argv):
    global ROOT
    parser = argparse.ArgumentParser(prog="gen-simple.py", description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--root", type=Path, default=ROOT, metavar="<dir>", help="the tree to read and write (default: this repository)")
    parser.add_argument("--names-only", action="store_true", help="write only the names and the id rows, no Java file")
    parser.add_argument("table", type=Path, metavar="<table.json>")
    options = parser.parse_args(argv)
    ROOT = options.root
    try:
        table = json.loads(options.table.read_text(encoding="utf-8"))
        table, lists = expand(table)
        check(table, options.names_only, lists)
        cls, package = table["class"], table["package"]
        files = {} if options.names_only else {
            "%s/%s/%s.java" % (JAVA, package, cls): registration(table, lists),
            "%s/%sData.java" % (DATAGEN, cls): data_class(table),
            "%s/%s/%sDataTest.java" % (TEST, package, cls): data_test(table),
        }
        for path, text in files.items():
            target = ROOT / path
            if target.exists():
                files[path] = over_existing(path, text, target.read_text(encoding="utf-8"))
        for language, name in (("en", "en_us"), ("pt", "pt_br")):
            path = "%s/%s.json" % (LANG, name)
            files[path] = lang_file((ROOT / path).read_text(encoding="utf-8"), table, language, path)
        files[IDS] = ids_file((ROOT / IDS).read_text(encoding="utf-8"), table)
    except (TableError, OSError, ValueError) as error:
        print("gen-simple: nothing written. %s" % error, file=sys.stderr)
        return 1
    before = {path: (ROOT / path).read_bytes() if (ROOT / path).exists() else None for path in files}
    changed = [path for path, text in files.items() if before[path] != text.encode("utf-8")]
    try:
        for path in changed:
            (ROOT / path).parent.mkdir(parents=True, exist_ok=True)
            (ROOT / path).write_bytes(files[path].encode("utf-8"))
    except OSError as error:
        restore(before, changed)
        print("gen-simple: nothing written. %s" % error, file=sys.stderr)
        return 1
    for path in files:
        print("%s %s" % ("written  " if path in changed else "unchanged", path))
    if not options.names_only:
        print("By hand, when not there yet: `%s.register();` in the register() of the package's entry class, `%sData.addProviders(pack);` in the"
              " mod's data class, the textures, then runDatagen." % (cls, cls))
    if not options.names_only and any("sprite" in row or "sprites" in row for row in table["rows"]):
        print("Sprites: with the table in tools/tables/, run python3 -I tools/cut-sprites.py --reference <dir> (the check: the same with --check).")
    unnamed = sorted(all_tags(table) - set(table.get("tag_names", {})))
    if unnamed:
        print("Tags without a name in the table (right only when the game, Fabric or the lang files name them): %s" % ", ".join(unnamed))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
