#!/usr/bin/env python3
"""Cuts the tick of the condenser of the pack's Equivalent Exchange 2 out of .reference/ into a throwaway folder, with
stubs of the stacks and of the EMC table, so that Compare.java can run it beside CondenserRule. Of the tick, the lid
and the sounds are left out; what the gem and the ring do is only noted. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
ee = named / "EE2ClientV1.4.6.7/ee"
text = (ee / "TileCondenser.java").read_text()

tick = block(text, "public void tick()")
lid, work = tick.index("if (!this.initialized)"), tick.index("if (this.canCondense())")
assert lid < work
tick = tick[:lid] + tick[work:]

methods = [tick] + [block(text, head) for head in [
    "private boolean roomFor(", "public ItemStack target()", "public int getTargetValue(", "public boolean canCondense()",
    "public boolean isInventoryFull()", "public boolean receiveEnergy(", "public ItemStack extractItem(", "public int getCondenserProgressScaled(",
    "public boolean PushStack(ItemStack", "public int latentEnergy()"]]
put(out, "ee/TileCondenser.java", """package ee;
import net.minecraft.*;
public class TileCondenser {
  public ItemStack[] items = new ItemStack[92]; public int scaledEnergy, displayEnergy, currentItemProgress, eternalDensity;
  public boolean condenseOn, attractionOn; public String acted = "";
  void doCondense(ItemStack gem) { acted += "gem "; } void doAttraction() { acted += "band "; }
""" + "\n".join(methods) + "\n}\n")

emc = (ee / "EEMaps.java").read_text()
put(out, "ee/EEMaps.java", """package ee;
import java.util.*; import net.minecraft.*;
/** The table is ours; how a stack is valued is the original's. */
public class EEMaps { public static final Map<Integer, Integer> VALUES = new HashMap<>(); public static final Map<String, Integer> WITH_METADATA = new HashMap<>();
  public static int getEMC(int id) { return VALUES.getOrDefault(id, 0); }
  public static int getEMC(int id, int metadata) { return WITH_METADATA.getOrDefault(id + "#" + metadata, metadata == 0 ? getEMC(id) : 0); }
""" + block(emc, "public static int getEMC(ItemStack ist)") + "\n}\n")
put(out, "ee/ItemKleinStar.java", "package ee;\npublic class ItemKleinStar extends net.minecraft.Item { public ItemKleinStar(int id) { super(id, 1, 0); } }\n")
put(out, "ee/Orientations.java", "package ee;\npublic enum Orientations { YNeg, YPos, ZNeg, ZPos, XNeg, XPos, Unknown }\n")
put(out, "net/minecraft/Item.java", """package net.minecraft;
import java.util.*;
public class Item { public static final Map<Integer, Item> ALL = new HashMap<>(); public final int id, max, wear;
  public Item(int id, int max, int wear) { this.id = id; this.max = max; this.wear = wear; ALL.put(id, this); } }
""")
put(out, "net/minecraft/ItemStack.java", """package net.minecraft;
public class ItemStack { public int id, size, metadata;
  public ItemStack(int id, int size, int metadata) { this.id = id; this.size = size; this.metadata = metadata; }
  public Item getItem() { return Item.ALL.get(id); } public int getMetadata() { return metadata; } public int getMaxSize() { return getItem().max; }
  public boolean isDamageable() { return getItem().wear > 0; } public int getMaxDamage() { return getItem().wear; }
  public ItemStack copy() { return new ItemStack(id, size, metadata); }
  public boolean matchesItem(ItemStack o) { return id == o.id && metadata == o.metadata; }
  public String toString() { return id + "#" + metadata + "x" + size; } }
""")
