#!/usr/bin/env python3
"""Cuts the ways the items of power of Equivalent Exchange 2 buy and spend fuel out of .reference/ (area tools, divining
rod, swords and katar, shears, stones) into a throwaway folder, with stubs of the game classes they name, so that
Compare.java can run them beside FuelMeter. What a purchase gives is Compare's; its price list is not compared here.
Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

out = Path(sys.argv[2])
source = Path(sys.argv[1]) / "EE2ClientV1.4.6.7/ee"


def read(file):
    return (source / file).read_text()


def item(name, base, body):
    put(out, name + ".java", "class " + name + " extends " + base + " {\n" + body + "\n}\n")


store, charged = read("ItemModEE.java"), read("ItemEECharged.java")
item("ItemEECharged", "Object", """  int charge;
  int chargeLevel(ItemStack stack) { return charge; }
  void ConsumeReagent(ItemStack stack, PlayerEntity player, boolean flag) {
    int bought = player.purchase.getAsInt();
    if (bought != 0) { setShort(stack, "fuelRemaining", getShort(stack, "fuelRemaining") + bought); }
  }
""" + "\n".join([block(store, "public short getShort("), block(store, "public void setShort("),
                 block(charged, "public void setFuelRemaining("), block(charged, "public int getFuelRemaining(")]))

for name in "ItemDarkSword", "ItemRedSword", "ItemRedKatar":
    item(name + "Release", "ItemEECharged", block(read(name + ".java"), "public boolean ConsumeReagent(int i,"))
for name in "ItemBodyStone", "ItemSoulStone", "ItemLifeStone":
    item(name, "ItemEECharged", block(read(name + ".java"), "public boolean burnFuel("))

# The shearing up to where the levels paid begin to act.
for name in "ItemDarkShears", "ItemRedShears", "ItemRedKatar":
    text = block(read(name + ".java"), "public void doShear(")
    head, end = "{", "if (shearCharge > 0) {"
    body = text[text.index(head) + 1:text.index(end)].replace("int shearCharge = 0;", "", 1)
    item(name + "Shear", "ItemEECharged", "int shear(ItemStack itemstack, PlayerEntity player) { int shearCharge = 0;"
         + body + "} return shearCharge; }")

# The purchase before a cell, from its condition to its end.
for name in "ItemDarkHammer", "ItemCatalystStone":
    item(name + "Cell", "ItemEECharged", "void cell(ItemStack stack, PlayerEntity player, int yx, int xx, int zx) { boolean msgOnce = true;"
         + block(read(name + ".java"), "if (this.getFuelRemaining(stack) < 1) {") + "}")

rod = read("ItemDiviningRod.java")
spend = "this.setFuelRemaining(ist, "
start = rod.index(spend, rod.index("public void doDivining("))
item("ItemDiviningRod", "ItemEECharged", block(rod, "public int getMode(") + block(rod, "public boolean useOn(")
     + "void doDivining(ItemStack ist, PlayerEntity pl, int m, int i, int j, int k, int l) {" + rod[start:rod.index(";", start) + 1] + "}")

put(out, "Game.java", """import java.util.*;
class World { }
class EEProxy { static boolean isClient(World world) { return false; } }
class PlayerEntity { java.util.function.IntSupplier purchase; }
class ItemStack {
  NbtCompound nbt;
  void setNbt(NbtCompound nbt) { this.nbt = nbt; }
  int getMetadata() { return 0; }
}
class NbtCompound {
  private final Map<String, Short> values = new HashMap<>();
  boolean contains(String key) { return values.containsKey(key); }
  short getShort(String key) { return values.get(key); }
  void putShort(String key, short value) { values.put(key, value); }
}
""")
