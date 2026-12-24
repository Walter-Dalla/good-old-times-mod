#!/usr/bin/env python3
"""Cuts the use on a block of the Philosopher's Stone (area, walk, exchange, trees) out of .reference/ into a
throwaway folder, with stubs of the game classes it names, so that Compare.java can run it beside StoneAreaRule and
StoneExchangeRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

out = Path(sys.argv[2])
named = Path(sys.argv[1])
stone = (named / "EE2ClientV1.4.6.7/ee/ItemPhilosopherStone.java").read_text()
game = named / "minecraft-1.2.5-forge/net/minecraft/block"

put(out, "ee/ItemPhilosopherStone.java", """package ee;
import net.minecraft.block.*; import net.minecraft.block.material.Material; import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.ItemStack; import net.minecraft.world.World;
public class ItemPhilosopherStone {
  public int mode, charge;
  int cooldown(ItemStack s) { return 0; }
  void setCooldown(ItemStack s, int i) { }
  int getMode(ItemStack s) { return mode; }
  int chargeLevel(ItemStack s) { return charge; }
""" + "\n".join(block(stone, head) for head in [
    "public void doTransmute(", "public boolean useOn(", "private void doTreeTransmute(", "private void doTreeSearch("]) + "\n}\n")
put(out, "ee/EEProxy.java", """package ee;
public class EEProxy {
  public static boolean isClient(net.minecraft.world.World w) { return false; }
  public static void playSoundAtPlayer(String s, net.minecraft.entity.mob.player.PlayerEntity p, float v, float f) { }
}""")

# The blocks the original names, with the ids the game gives them.
fields = sorted(set(re.findall(r"\b(?:Plant)?Block\.([A-Z_]+)\.id", stone)))
source = (game / "Block.java").read_text()
ids = []
for field in fields:
    found = re.search(r"\b" + field + r" = (?:\([A-Za-z]+\))?\(?new [A-Za-z_]+\((\d+)", source)
    if not found:
        sys.exit("slice.py: no id for Block." + field)
    ids.append("  public static final Block %s = new Block(%s);" % (field, found.group(1)))
put(out, "net/minecraft/block/Block.java",
    "package net.minecraft.block;\npublic class Block {\n  public final int id; Block(int id) { this.id = id; }\n" + "\n".join(ids) + "\n}\n")
put(out, "net/minecraft/block/PlantBlock.java", "package net.minecraft.block; public class PlantBlock extends Block { PlantBlock() { super(0); } }")
put(out, "net/minecraft/block/material/Material.java", "package net.minecraft.block.material; public class Material { }")
put(out, "net/minecraft/item/ItemStack.java", "package net.minecraft.item; public class ItemStack { }")
put(out, "net/minecraft/entity/mob/player/PlayerEntity.java", """package net.minecraft.entity.mob.player;
public class PlayerEntity { public boolean sneaking; public boolean isSneaking() { return sneaking; } public void swingArm() { } }""")
# A block is id * 16 + metadata; every change and every smoke is written down in order.
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
import java.util.*;
public class World {
  public interface Start { int at(int x, int y, int z); }
  public static class Dimension { public boolean yeetsWater; }
  public final Dimension dimension = new Dimension();
  public final Random random = new Random() { @Override public int nextInt(int bound) { return 0; } };
  public final List<String> log = new ArrayList<>();
  private final Map<List<Integer>, Integer> changed = new HashMap<>();
  private final Start start;
  public World(Start start) { this.start = start; }
  public int code(int x, int y, int z) { Integer c = changed.get(List.of(x, y, z)); return c == null ? start.at(x, y, z) : c; }
  public void put(int x, int y, int z, int code) { changed.put(List.of(x, y, z), code); log.add(x + " " + y + " " + z + " = " + (code >> 4) + ":" + (code & 15)); }
  public int getBlock(int x, int y, int z) { return code(x, y, z) >> 4; }
  public int getBlockMetadata(int x, int y, int z) { return code(x, y, z) & 15; }
  public net.minecraft.block.material.Material getMaterial(int x, int y, int z) { return null; }
  public boolean setBlock(int x, int y, int z, int id) { put(x, y, z, id << 4); return true; }
  public boolean setBlockWithMetadata(int x, int y, int z, int id, int meta) { put(x, y, z, id << 4 | meta); return true; }
  public boolean setBlockWithMetadataQuietly(int x, int y, int z, int id, int meta) { put(x, y, z, id << 4 | meta); return true; }
  public void setBlockMetadata(int x, int y, int z, int meta) { put(x, y, z, getBlock(x, y, z) << 4 | meta); }
  public void addParticle(String s, double x, double y, double z, double a, double b, double c) { log.add(s + " " + (int) x + " " + (int) y + " " + (int) z); }
}""")

# ---------- what StoneExchangeRule names ----------
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
