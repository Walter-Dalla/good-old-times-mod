#!/usr/bin/env python3
"""Cuts the transmutation of a mob by the projectile of the Philosopher's Stone out of .reference/ into a throwaway
folder, with stubs of the game classes it names, so that Compare.java can run it beside MobTransmuteRule. The class tree
of the mobs is read from the 1.2.5 game, and so is the random size a slime is born with. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import json
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named = Path(sys.argv[1])
out = Path(sys.argv[2])
ee = named / "EE2ClientV1.4.6.7/ee"
game = named / "minecraft-1.2.5-forge/net/minecraft/entity"
root = Path(__file__).resolve().parents[4]

essence = (ee / "EntityPhilosopherEssence.java").read_text()
base = (ee / "EEBase.java").read_text()
maps = (ee / "EEMaps.java").read_text()

# Every mob class of the game, with its real parent. A mob is born with its draws from World.random.
classes = {}
for file in sorted((game / "mob").rglob("*.java")):
    head = re.search(r"class (\w+) extends (\w+)", file.read_text())
    if head and file.stem == head.group(1):
        classes[file.stem] = head.group(2)
mobs = [name for name in classes if name != "MobEntity" and name != "PlayerEntity"]
mobs = [name for name in mobs if classes[name] in classes]
size = re.search(r"int (\w+) = (1 << this\.random\.nextInt\(3\));", block((game / "mob/monster/SlimeEntity.java").read_text(), "public SlimeEntity("))
if not size:
    sys.exit("slice.py: SlimeEntity is not born with a random size")
extra = {
    "SlimeEntity": ("setSize(%s);" % size.group(2).replace("this.random", "world.random"),
                    "public void setSize(int size) { detail = size; }"),
    "SheepEntity": ("", "public void setColor(int colour) { detail = colour; }"),
}
tree = []
for name in mobs:
    born, body = extra.get(name, ("", ""))
    tree.append("class %s extends %s { %s(World world) { super(world); %s } %s }" % (name, classes[name], name, born, body))
listed = ", ".join('Map.entry("%s", %s::new)' % (name, name) for name in mobs)


def value(field, meta="0"):
    """The value the original writes for an item or a block, or 0 when it writes none."""
    found = {}
    for given, written in re.findall(r"addEMC\(" + re.escape(field) + r"\.id, (?:(\w+), )?([^,;]+(?:\([^;]*)?)\);", maps):
        # A letter is the variable of a loop over every metadata.
        found[meta if given.isalpha() else given or "0"] = written
    if meta not in found:
        return "0"
    return re.sub(r"getEMC\(([\w.]+)\.id(?:, (\d+))?\)", lambda inner: "(" + value(inner.group(1), inner.group(2) or "0") + ")", found[meta])


fields = sorted(set(re.findall(r"getEMC\(((?:Block|Item)\.\w+)\.id\)", block(essence, "public void transmuteMob("))))
constants = {"Block": [], "Item": []}
values = []
for number, field in enumerate(fields, 1):
    kind, name = field.split(".")
    constants[kind].append("static final %s %s = new %s(%d);" % (kind, name, kind, number))
    values.append("case %d -> %s;" % (number, value(field)))

put(out, "ee/Original.java", """package ee;
import java.util.*; import java.util.function.Function;
/** The original's own rule, on mobs that only have a class. */
public class Original {
  public record Result(String mob, int detail, int price) { }
  /** Every mob class of the game that can be hit, by its name. */
  public static final SortedMap<String, Function<World, MobEntity>> MOBS = new TreeMap<>(Map.<String, Function<World, MobEntity>>ofEntries(""" + listed + """));
  World world; Random random = new Random(1); int price; boolean paid;
  /** What becomes of the mob; null when nothing does. Counts the price even when nobody pays it. */
  public static Result hit(String mob, boolean nether, boolean pays, int roll, int extra) {
    Original projectile = new Original(); World world = new World(nether, roll, extra);
    projectile.world = world; projectile.paid = pays;
    Entity target = MOBS.get(mob).apply(new World(false, 0, 0));
    projectile.transmuteMob(target);
    if (world.added == null) { if (target.removed) throw new IllegalStateException("the mob is lost"); return projectile.price == 0 ? null : new Result("", 0, projectile.price); }
    if (!target.removed) throw new IllegalStateException("both mobs are there");
    return new Result(world.added.getClass().getSimpleName(), ((MobEntity) world.added).detail, projectile.price); }
  boolean ConsumeGlowstone(int units, boolean message) { price = units; return paid; }
""" + block(essence, "public void transmuteMob(") + """
}
class EEProxy { static void playSound(String s, float x, float y, float z, float v, float p) { } }
class EEBase {
""" + block(base, "public static boolean isNeutralEntity(") + block(base, "public static boolean isHostileEntity(") + """
}
class EEMaps { static int getEMC(int id) { return switch (id) { """ + " ".join(values) + """ default -> throw new IllegalArgumentException(); }; } }
class Block { final int id; Block(int id) { this.id = id; } """ + " ".join(constants["Block"]) + """ }
class Item { final int id; Item(int id) { this.id = id; } """ + " ".join(constants["Item"]) + """ }
class Dimension { boolean yeetsWater; }
class World { final Dimension dimension = new Dimension(); Entity added; final Random random;
  /** The first draw is the roll; the next ones, of a colour or a size, are the extra roll within their bound. */
  World(boolean nether, int roll, int extra) { dimension.yeetsWater = nether;
    random = new Random() { @Override public int nextInt(int bound) { return bound == 100 ? roll : extra % bound; } }; }
  void addEntity(Entity e) { added = e; } void addParticle(String s, double x, double y, double z, double a, double b, double c) { } }
class Entity { double x, y, z; boolean removed; Entity(World world) { } void remove() { removed = true; } void setPosition(double x, double y, double z) { } }
class MobEntity extends Entity { int detail; MobEntity(World world) { super(world); } }
""" + "\n".join(tree) + "\n")

# ---------- what MobTransmuteRule names ----------
table = json.loads((root / "src/main/resources/data/good-old-times/ee2/emc.json").read_text())
ours = (root / "src/main/java/com/goodoldtimes/ee2/stone/MobTransmuteRule.java").read_text()
bases = sorted(set(re.findall(r'table\.base\("([^"]+)"\)', ours)))
put(out, "com/goodoldtimes/ee2/EmcTable.java", """package com.goodoldtimes.ee2;
/** The values the rule asks, from the shipped table, without its reader, which needs a library. */
public class EmcTable { public static EmcTable get() { return new EmcTable(); }
  public int base(String id) { return switch (id) { """
    + " ".join('case "%s" -> %d;' % (id, table.get(id, {"emc": 0})["emc"]) for id in bases)
    + " default -> throw new IllegalArgumentException(id); }; } }\n")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
put(out, "com/goodoldtimes/ee2/stone/MobTransmuteRule.java", ours)
