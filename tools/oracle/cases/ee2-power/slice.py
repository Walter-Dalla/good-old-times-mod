#!/usr/bin/env python3
"""Cuts the drop list of the items of power of Equivalent Exchange 2 (what adds to it, joins it and drops it as a
loot ball) out of .reference/ into a throwaway folder, with stubs of the game classes it names, so that Compare.java
can run it beside DropListRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

out = Path(sys.argv[2])
text = (Path(sys.argv[1]) / "EE2ClientV1.4.6.7/ee/ItemEECharged.java").read_text()

put(out, "ItemEECharged.java", """import java.util.*;
class ItemEECharged extends Item {
  static ItemStack dropped;
  private static void dropItemInWorld(World w, ItemStack ball, double x, double y, double z) { dropped = ball; }
""" + "\n".join(block(text, head) for head in [
    "public void ejectDropList(", "public ItemStack[] getDroplist(", "public void addToDroplist(",
    "private ArrayList sortArrayList(", "public void cleanDroplist("]) + "\n}\n")
put(out, "Game.java", """import java.util.*;
class World { }
class Item { int id; }
class EEItem { static Item lootBall = new Item(); }
class ItemStack {
  static final int[] MAX = {64, 64, 16, 1, 64};
  int id, size, metadata; NbtCompound nbt;
  ItemStack(Item item) { this(item.id, 1, 0); }
  ItemStack(int id, int size, int metadata) { this.id = id; this.size = size; this.metadata = metadata; }
  int getMetadata() { return metadata; }
  int getMaxSize() { return MAX[id]; }
  boolean matchesItem(ItemStack other) { return id == other.id && metadata == other.metadata; }
  void setNbt(NbtCompound nbt) { this.nbt = nbt; }
  ItemStack copy() { ItemStack made = new ItemStack(id, size, metadata); made.nbt = nbt; return made; }
  void writeNbt(NbtCompound to) { to.put("stack", copy()); }
  static ItemStack fromNbt(NbtCompound from) { return from.contains("stack") ? ((ItemStack) from.get("stack")).copy() : null; }
}
class NbtCompound {
  private final Map<String, Object> values = new HashMap<>();
  boolean contains(String key) { return values.containsKey(key); }
  Object get(String key) { return values.get(key); }
  void put(String key, Object value) { values.put(key, value); }
  NbtList getList(String key) { return (NbtList) values.get(key); }
}
class NbtList {
  private final List<NbtCompound> values = new ArrayList<>();
  int size() { return values.size(); }
  NbtCompound get(int i) { return values.get(i); }
  void addElement(NbtCompound value) { values.add(value); }
}
""")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
