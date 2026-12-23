#!/usr/bin/env python3
"""Reads the bee tables out of the decompiled Forestry and writes them as JSON (ids and numbers only).

Usage (from the repository root, or any folder):
    python3 -I tools/extract/forestry-bees.py [--reference <dir>] <out.json>

<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder). When it is absent the script says so and exits 0.

Keys written: species, alleles, mutations, never_registered, hives, climate. Names and binomials of the
original are not written; the ids are the names of the code's own symbols. Any statement of a table method
that the parser does not know is an error, so nothing is lost in silence. Python 3 standard library only.
"""
import argparse
import json
import re
import sys
from pathlib import Path

DEFAULT_REFERENCE = Path(__file__).resolve().parent.parent.parent / ".reference/ftb-retro"
FORESTRY = "decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry"

parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with decompiled-named/")
parser.add_argument("out", type=Path, help="the JSON file to write")
options = parser.parse_args()
if not options.reference.is_dir():
    print(f"no reference at {options.reference}: nothing extracted")
    sys.exit(0)
src, out = options.reference / FORESTRY, options.out
read = lambda p: (src / p).read_text(encoding="utf-8")
snake = lambda s: re.sub(r"(?<=[a-z])(?=[A-Z0-9])", "_", s).lower()
key = lambda sym, prefix: snake(sym[len(prefix):])

# ---- alleles and species (Allele.java)
text = read("apiculture/genetics/Allele.java")
decls = re.findall(r"public static final (\w+) (\w+) = (new .*?);\n", text, re.S)
assert len(decls) == len(re.findall(r"public static final ", text)), "a declaration was not read"
shadow = {c for c in ("AlleleBoolean",) if re.search(r"^\s*boolean isDominant;", read(f"apiculture/genetics/{c}.java"), re.M)}
species, alleles = {}, {}


def stack(s):
    m = re.fullmatch(r"new ItemStack\((?:ForestryItem|Item)\.(\w+)(?:, (\d+)(?:, (\d+))?)?\)", s)
    assert m, s
    return {"item": snake(m[1]), "meta": int(m[3] or 0), "count": int(m[2] or 1)}


for _, sym, expr in decls:
    expr = re.sub(r"\s+", " ", expr)
    if sym.startswith("species"):
        m = re.match(r'new AlleleBeeSpecies\((\d+), (true|false), "[^"]*", "[^"]*", (\d+), (\d+)\)', expr)
        sp = {"old_id": int(m[1]), "dominant": m[2] == "true", "primary": int(m[3]), "secondary": int(m[4]), "products": [],
              "specialties": [], "temperature": "normal", "humidity": "normal", "jubilance": "default",
              "glint": False, "secret": False, "counted": True}
        rest = expr[m.end():]
        for name, arg in re.findall(r" ?\.(\w+)\(((?:[^()]|\((?:[^()]|\([^()]*\))*\))*)\)", rest):
            if name in ("addProduct", "addSpecialty"):
                item, chance = arg.rsplit(", ", 1)
                sp["products" if name == "addProduct" else "specialties"].append({**stack(item), "chance": int(chance)})
            elif name in ("setTemperature", "setHumidity"):
                sp[name[3:].lower()] = arg.split(".")[1].lower()
            elif name == "setJubilanceProvider":
                sp["jubilance"] = re.match(r"new Jubilance(\w+)\(", arg)[1].lower()
            else:
                sp[{"setHasEffect": "glint", "setIsSecret": "secret", "setIsNotCounted": "counted"}[name]] = name != "setIsNotCounted"
            rest = rest.replace(f".{name}({arg})", "", 1)
        assert not rest.strip(), (sym, rest)
        species[key(sym, "species")] = sp
        continue
    m = re.match(r"new (\w+)\((\d+)(?:, (.*))?\)$", expr)
    cls, old, args = m[1], int(m[2]), m[3] or ""
    if cls.startswith("AlleleEffect"):
        body = read(f"apiculture/genetics/{cls}.java")
        dom = re.search(r"super\(id, (true|false)\)", body)[1] == "true"
        throttle = re.search(r"getThrottle\(\) \{\s*return (\d+)", body)
        value = {"kind": snake(cls[12:]), "throttle": int(throttle[1]) if throttle else 0,
                 "combinable": re.search(r"isCombinable\(\) \{\s*return (\w+)", body)[1] == "true"}
    else:
        dom = args.endswith(", true")
        v = re.sub(r", (true|false)$", "", args) if cls != "AlleleBoolean" else args
        if cls == "AlleleBoolean":
            v, dom = args == "true", False  # only one argument: the value
        elif cls == "AlleleArea":
            v = [int(n) for n in re.findall(r"\d+", v)]
        elif cls == "AlleleTolerance":
            v = v.split(".")[1].lower()
        elif cls == "AlleleFlowers":
            v = snake(re.search(r"FlowerProvider(\w+)", v)[1])
        else:
            v = float(v.rstrip("F"))
        value = v
    alleles[snake(sym)] = {"old_id": old, "dominant": dom, "value": value}

# ---- templates and mutations (SpeciesTemplates.java)
text = read("apiculture/genetics/SpeciesTemplates.java")
bodies = dict(re.findall(r"public static IAllele\[\] (get\w*Template)\(\) \{(.*?)\n   \}", text, re.S))


def template(name):
    genes = {}
    for line in filter(None, map(str.strip, bodies[name].splitlines())):
        if m := re.fullmatch(r"IAllele\[\] alleles = (get\w+)\(\);", line):
            genes = template(m[1])
        elif m := re.fullmatch(r"alleles\[EnumChromosome\.(\w+)\.ordinal\(\)\] = Allele\.(\w+);", line):
            genes[m[1].lower()] = key(m[2], "species") if m[1] == "SPECIES" else snake(m[2])
        else:
            assert re.fullmatch(r"IAllele\[\] alleles = new IAllele\[[\w.()]+\];|return alleles;", line), line
    return genes


full = {n: template(n) for n in bodies}
registered = re.findall(r"speciesTemplates\.add\((get\w+)\(\)\)", text)
for n in registered:
    species[full[n]["species"]]["genome"] = {k: v for k, v in full[n].items() if k != "species"}

# ---- what the EE plugin demands (PluginEE.java): a block under the apiary and, for a mutation, a relay beside it
ee = read("plugins/PluginEE.java")
num = lambda s: re.sub(r"\D", "", s)
blocks = {m[0]: {"mod": "ee", "block": snake(m[1]), "meta": int(m[2])}
          for m in re.findall(r'this\.(\w+) = new ItemStack\(\(Block\)Class\.forName\("[\w.]+"\)\.getField\("(\w+)"\)\.get\(null\), 1, (\d+)\);', ee)}
relays = {n: int(num(cls)) for n, cls in re.findall(r'this\.(\w+) = Class\.forName\("ee\.TileRelay(\d+)"\);', ee)}
assert len(blocks) == ee.count("= new ItemStack(") and len(relays) == ee.count('Class.forName("ee.TileRelay'), "an EE block or relay was not read"
providers = dict(re.findall(r"IJubilanceProvider (\w+) = new JubilanceReqRes\(this\.(\w+)\);", ee))
assert len(providers) == ee.count("new Jubilance"), "a jubilance provider was not read"
overrides = re.findall(r"\(\(AlleleBeeSpecies\)BeeManager\.alleleList\[(\d+)\]\)\.jubilanceProvider = (\w+);", ee)
assert len(overrides) == ee.count(".jubilanceProvider ="), "a jubilance override was not read"
by_old_id = {s["old_id"]: s for s in species.values()}
for old, provider in overrides:
    by_old_id[int(old)].update(jubilance="block_below", jubilance_block=blocks[providers[provider]])
# the charge the relay must hold, and loses, is emc times this factor
factors = {int(n) for n in re.findall(r"this\.emcRequired \* (\d+)", read("apiculture/genetics/MutationEMC.java"))}
assert len(factors) == 1, factors
FACTOR = factors.pop()

mutations, dead = [], []
pattern = re.compile(r"(\w+) = new (Mutation\w*)\(\s*Allele\.(\w+),\s*Allele\.(\w+),\s*(?:SpeciesTemplates\.)?(get\w+)\(\),\s*(\d+)(.*?);\n", re.S)
for file in ("apiculture/genetics/SpeciesTemplates.java", "plugins/PluginEE.java"):
    body = read(file)
    found = list(pattern.finditer(body))
    assert len(found) == len(re.findall(r"= new Mutation", body)), file
    for m in found:
        rest = m[7]
        row = {"id": snake(m[1]), "a": key(m[3], "species"), "b": key(m[4], "species"), "result": full[m[5]]["species"],
               "chance": int(m[6]), "biomes": [b.lower() for b in re.findall(r"restrictBiome\(Biome\.(\w+)", rest)],
               "secret": "setIsSecret" in rest}
        if m[2] == "MutationTimeLimited":
            row["from_to_day_month"] = [[int(a), int(b)] for a, b in re.findall(r"DayMonth\((\d+), (\d+)\)", rest)]
        if m[2] == "MutationEMC":
            e = re.match(r",\s*this\.(\w+),\s*this\.(\w+),\s*this\.(\w+),\s*(\d+)\s*\)", rest)
            assert e and e[3].startswith(e[2].removesuffix("Class")), rest
            row.update(emc=int(e[4]), block_below=blocks[e[1]], relay=relays[e[2]], relay_charge=int(e[4]) * FACTOR)
        before = body[:m.start()]
        is_dead = file.endswith("Templates.java") and "if (!ClimateHelper.isValidEnvironment())" in before
        (dead if is_dead else mutations).append(row)

# ---- hive drops and climates (ConfigureApiculture.java)
text = read("config/ConfigureApiculture.java")
text = re.sub(r"if \(ClimateHelper\.isValidEnvironment\(\)\) \{(.*?)\} else \{.*?\n      \}", r"\1", text, flags=re.S)
hives = {}
for name, tpl, chance in re.findall(r"(\w+)Drops\.add\(new HiveDrop\(SpeciesTemplates\.(get\w+)\(\), (\d+)\)\)", text):
    default = {"species": full[tpl]["species"], **species[full[tpl]["species"]]["genome"]}
    hives.setdefault(name, []).append({"species": full[tpl]["species"], "chance": int(chance),
                                       "genes": {k: v for k, v in full[tpl].items() if v != default[k]}})
climate = {}
for axis, level, biome in re.findall(r"Enum(Temperature|Humidity)\.(\w+)BiomeIds\.add\(Biome\.(\w+)\.id\)", text):
    climate.setdefault(biome.lower(), {})[axis.lower()] = level

result = {"species": species, "alleles": alleles, "mutations": mutations, "never_registered": dead, "hives": hives, "climate": climate}
out.write_text(json.dumps(result, indent=1) + "\n", encoding="utf-8")

# ---- report
used = {g for s in species.values() for g in s["genome"].values()} | {g for h in hives.values() for d in h for g in d["genes"].values()}
start = {d["species"] for h in hives.values() for d in h} | {"steadfast"}
reach = set(start)
while True:
    new = {m["result"] for m in mutations if m["a"] in reach and m["b"] in reach} - reach
    if not new:
        break
    reach |= new
print("species", len(species), "counted", sum(s["counted"] for s in species.values()), "shown in creative", sorted(n for n, s in species.items() if not s["secret"]))
print("templates", len(full), "registered", len(registered), "branches/bases", sorted(set(full) - set(registered)))
print("value alleles", len(alleles), "used by some template", len(used), "never used", sorted(set(alleles) - used))
print("effects", sum(k.startswith("effect") for k in alleles), "boolean class shadows dominance:", shadow)
print("mutations live", len(mutations), "never registered", len(dead), "with biome", sum(bool(m["biomes"]) for m in mutations),
      "with date", sum("from_to_day_month" in m for m in mutations), "with EMC", sum("emc" in m for m in mutations))
print("hives", {k: [(d["species"], d["chance"]) for d in v] for k, v in hives.items()})
print("wild or dungeon", sorted(start), "reachable", len(reach), "unreachable", sorted(set(species) - reach))
print("reachable only with a date or EMC:", end=" ")
r2 = set(start)
while new := {m["result"] for m in mutations if m["a"] in r2 and m["b"] in r2 and not ({"emc", "from_to_day_month"} & set(m))} - r2:
    r2 |= new
print(sorted(reach - r2))
pairs = {}
for m in mutations:
    pairs.setdefault(tuple(sorted((m["a"], m["b"]))), []).append((m["result"], m["chance"]))
print("pairs with two results", {k: v for k, v in pairs.items() if len(v) > 1})
print("biomes with climate", len(climate), "bytes of the json", out.stat().st_size)
