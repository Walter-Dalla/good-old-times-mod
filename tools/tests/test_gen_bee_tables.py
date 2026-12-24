#!/usr/bin/env python3
"""Self-test of tools/gen-bee-tables.py.

Usage (from any folder):
    python3 -I tools/tests/test_gen_bee_tables.py

Renders a tiny table held here and compares the Java text by equality, then plants one unknown thing at a
time and expects an error. Needs no reference. Exit 0 = every case passed, 1 = a case failed.
"""

import copy
import importlib.util
import sys
from pathlib import Path

sys.dont_write_bytecode = True  # importing the tool leaves no cache folder in the repository
TOOL = Path(__file__).resolve().parent.parent / "gen-bee-tables.py"
spec = importlib.util.spec_from_file_location("gen_bee_tables", TOOL)
tool = importlib.util.module_from_spec(spec)
spec.loader.exec_module(tool)

GENOME = {"speed": "speed_slow", "lifespan": "lifespan_short", "fertility": "fertility_low", "temperature_tolerance": "tolerance_up_1",
          "nocturnal": "bool_true", "humidity_tolerance": "tolerance_none", "tolerant_flyer": "bool_false",
          "cave_dwelling": "bool_false", "flower_provider": "flowers_snow", "flowering": "flowering_slow",
          "territory": "territory_default", "effect": "effect_none"}
BLOCK = {"mod": "ee", "block": "ee_stone", "meta": 8}

FIXTURE = {
    "species": {
        "one": {"old_id": 0, "dominant": True, "primary": 255, "secondary": 16777215,
                "products": [{"item": "bee_comb", "meta": 14, "count": 2, "chance": 30}, {"item": "egg", "meta": 0, "count": 1, "chance": 5}],
                "specialties": [], "temperature": "icy", "humidity": "damp", "jubilance": "default", "glint": False, "secret": False,
                "counted": True, "genome": GENOME},
        "two": {"old_id": 1, "dominant": False, "primary": 0, "secondary": 1, "products": [],
                "specialties": [{"item": "ash", "meta": 0, "count": 1, "chance": 9}], "temperature": "hot", "humidity": "arid",
                "jubilance": "block_below", "jubilance_block": BLOCK, "glint": True, "secret": True, "counted": False, "genome": GENOME},
    },
    "alleles": {
        "bool_true": {"old_id": 1, "dominant": False, "value": True},
        "speed_slow": {"old_id": 2, "dominant": True, "value": 0.8},
        "lifespan_short": {"old_id": 3, "dominant": True, "value": 30.0},
        "tolerance_none": {"old_id": 4, "dominant": False, "value": "none"},
        "tolerance_up_1": {"old_id": 5, "dominant": True, "value": "up_1"},
        "flowers_snow": {"old_id": 6, "dominant": True, "value": "vanilla"},
        "flowering_slow": {"old_id": 7, "dominant": False, "value": 30.0},
        "territory_default": {"old_id": 8, "dominant": False, "value": [9, 3, 9]},
        "effect_none": {"old_id": 9, "dominant": True, "value": {"kind": "none", "throttle": 0, "combinable": False}},
        "effect_creeper": {"old_id": 10, "dominant": True, "value": {"kind": "creeper", "throttle": 20, "combinable": True}},
    },
    "mutations": [
        {"id": "two_a", "a": "one", "b": "one", "result": "two", "chance": 8, "biomes": ["hell", "desert"], "secret": True,
         "from_to_day_month": [[6, 4], [15, 4]]},
        {"id": "two_b", "a": "one", "b": "two", "result": "two", "chance": 100, "biomes": [], "secret": False, "emc": 10,
         "block_below": BLOCK, "relay": 2, "relay_charge": 800},
    ],
    "never_registered": [{"id": "one_a", "a": "two", "b": "two", "result": "one", "chance": 90, "biomes": [], "secret": False}],
    "hives": {"snow": [{"species": "one", "chance": 80, "genes": {}}, {"species": "two", "chance": 4, "genes": {"nocturnal": "bool_false"}}]},
    "climate": {"hell": {"temperature": "hellish", "humidity": "arid"}},
}

EXPECTED = """
	/** The species by id. */
	public static final Map<String, Species> SPECIES = table(
			species(new Species("one", true, 0x0000FF, 0xFFFFFF, "icy", "damp",
					List.of(new Product("good-old-times:wheaten_comb", 2, 30), new Product("minecraft:egg", 1, 5)),
					List.of(),
					false, false, true, "default",
					template("speed_slow", "lifespan_short", "fertility_low", "tolerance_up_1", "bool_true", "tolerance_none",
							"bool_false", "bool_false", "flowers_snow", "flowering_slow", "territory_default", "effect_none"), null)),
			species(new Species("two", false, 0x000000, 0x000001, "hot", "arid",
					List.of(),
					List.of(new Product("good-old-times:ash", 1, 9)),
					true, true, false, "block_below",
					template("speed_slow", "lifespan_short", "fertility_low", "tolerance_up_1", "bool_true", "tolerance_none",
							"bool_false", "bool_false", "flowers_snow", "flowering_slow", "territory_default", "effect_none"), new Ee2Block("ee_stone", 8))));

	/** Every allele but the species, by id. */
	public static final Map<String, Allele> ALLELES = table(
			allele("bool_true", false, true),
			allele("speed_slow", true, 0.8F),
			allele("lifespan_short", true, 30),
			allele("tolerance_none", false, new Tolerance(Direction.NONE, 0)),
			allele("tolerance_up_1", true, new Tolerance(Direction.UP, 1)),
			allele("flowers_snow", true, "vanilla"),
			allele("flowering_slow", false, 30),
			allele("territory_default", false, new Territory(9, 3, 9)),
			allele("effect_none", true, new Effect("none", 0, false)),
			allele("effect_creeper", true, new Effect("creeper", 20, true)));

	/** The mutations, those that cannot happen included. */
	public static final List<Mutation> MUTATIONS = List.of(
			new Mutation("two_a", "one", "one", "two", 8, List.of("hell", "desert"), new int[] {6, 4, 15, 4}, true, true, null),
			new Mutation("two_b", "one", "two", "two", 100, List.of(), new int[] {}, false, false, new Ee2Requirement(10, new Ee2Block("ee_stone", 8), 2, 800)),
			new Mutation("one_a", "two", "two", "one", 90, List.of(), new int[] {}, false, false, null));

	/** What each hive may drop, by hive, in the order of the original. */
	public static final Map<String, List<HiveDrop>> HIVES = table(
			Map.entry("snow", List.of(
					new HiveDrop("one", 80, Map.of()),
					new HiveDrop("two", 4, Map.of("nocturnal", "bool_false")))));

	/** The biomes of 1.2.5 by their names of then. */
	public static final Map<String, Climate> CLIMATE = table(
			Map.entry("hell", new Climate("hellish", "arid")));
"""


# what is planted: the path to a dictionary of the fixture, the key set in it, the value
WRONG = {
    "unknown table": ((), "extra", {}),
    "unknown key of a species": (("species", "one"), "extra", 1),
    "unknown gene": (("species", "one", "genome"), "humidity", "bool_true"),
    "unknown item": (("species", "one"), "products", [{"item": "bee_comb", "meta": 15, "count": 1, "chance": 1}]),
    "unknown jubilance": (("species", "one"), "jubilance", "none"),
    "unknown key of an allele": (("alleles", "bool_true"), "extra", 1),
    "unknown kind of allele": (("alleles",), "colour_red", {"old_id": 10, "dominant": False, "value": 1}),
    "unknown tolerance": (("alleles", "tolerance_none"), "value", "sideways_1"),
    "lifespan that is not whole": (("alleles", "lifespan_short"), "value", 30.5),
    "unknown key of an effect": (("alleles", "effect_none", "value"), "extra", 1),
    "unknown key of a mutation": (("mutations", 0), "extra", 1),
    "half an EE2 requirement": (("mutations", 0), "emc", 1),
    "unknown gene of a hive drop": (("hives", "snow", 0, "genes"), "species", "two"),
    "unknown key of a climate": (("climate", "hell"), "extra", 1),
}


def main():
    failed = 0

    def report(name, passed, detail=""):
        nonlocal failed
        failed += not passed
        print("%s %s%s" % ("ok  " if passed else "FAIL", name, detail))

    actual, difference = tool.tables(FIXTURE), ""
    if actual != EXPECTED:
        pairs = zip((actual + "\n<end>").splitlines(), (EXPECTED + "\n<end>").splitlines())
        difference = next((":\n  wrote    %r\n  expected %r" % pair for pair in pairs if pair[0] != pair[1]), "")
    report("the five tables", actual == EXPECTED, difference)

    text = tool.render(FIXTURE)
    report("the header and the end of the file", text.startswith("// generated by tools/gen-bee-tables.py; do not edit\npackage ")
           and EXPECTED in text and text.endswith("\n}\n"))

    for name, (path, key, value) in WRONG.items():
        data = copy.deepcopy(FIXTURE)
        place = data
        for step in path:
            place = place[step]
        place[key] = value
        try:
            tool.render(data)
            report(name, False, ": accepted")
        except tool.TableError:
            report(name, True)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
