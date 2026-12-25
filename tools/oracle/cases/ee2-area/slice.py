#!/usr/bin/env python3
"""Cuts the area effects of the matter tools and of the catalysts, and the purchase of a reagent, out of .reference/
into a throwaway folder, with stubs of the game classes they name, so that Compare.java can run them beside AreaRule.
Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named = Path(sys.argv[1])
out = Path(sys.argv[2])
ee = named / "EE2ClientV1.4.6.7/ee"

IMPORTS = """package ee;
import net.minecraft.block.*; import net.minecraft.block.material.Material; import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.entity.mob.player.PlayerInventory; import net.minecraft.item.*; import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
"""
LIST = "private static Block[] blocksEffectiveAgainst"
MODES = ["public void doLongImpact(", "public void doWideImpact(", "public void doTallImpact("]
BREAK = ["public void scanBlockAndBreak(", "public boolean canBreak("]
PICKAXE = MODES + BREAK + ["public void doBreak(", "public boolean useOn(", "private boolean isOre(", "public void startSearch(",
                           "public void doBreakS(", "public boolean canMineBlock("]
SHOVEL = MODES + BREAK + ["public boolean useOn(", "public void startSearch(", "public void doBreakShovel(", "public void doBreakShovelAdd("]
HAMMER = BREAK + ["public void doMegaImpact(", "public boolean useOn("]
CUTS = {
    "ItemDarkPickaxe": PICKAXE, "ItemRedPickaxe": PICKAXE,
    "ItemDarkSpade": SHOVEL, "ItemRedSpade": SHOVEL,
    "ItemDarkHammer": HAMMER, "ItemRedHammer": HAMMER,
    "ItemDarkAxe": ["public void doBreak(", "public boolean useOn("], "ItemRedAxe": ["public void doBreak(", "public boolean useOn("],
    "ItemDarkShears": ["public void doBreak(", "public boolean useOn("], "ItemRedShears": ["public void doBreak(", "public boolean useOn("],
    "ItemRedKatar": ["public boolean onItemUseShears(", "public boolean onItemUseAxe("],
    "ItemRedMace": MODES + BREAK + ["public void doMegaImpact(", "public boolean canMineBlock(", "private boolean isOre(",
                                    "public void doPickaxeBreak(", "public void startSearchPick(", "public void startSearchShovel(",
                                    "public void doBreakPick(", "public void doBreakShovel(", "public void doBreakShovelAdd(",
                                    "public boolean onItemUseHammer(", "public boolean onItemUseShovel("],
    "ItemCatalystStone": ["public boolean useOn(", "public void breakBlock(", "public void doRelease("],
    "ItemHyperCatalyst": ["public boolean useOn(", "public void breakBlock(", "public void doBreak2("],
}

cut = ""
for name, heads in CUTS.items():
    text = (ee / (name + ".java")).read_text()
    parts = [block(text, LIST) + ";"] if LIST in text else []
    parts += [block(text, head) for head in heads]
    body = "\n".join(parts)
    # The original says to the log what the morning star refuses.
    body = re.sub(r"System\.out\.println\([^;]*\);", "", body)
    cut += body
    put(out, "ee/%s.java" % name, IMPORTS + "public class %s extends ItemEECharged {\n%s\n}\n" % (name, body))

base = (ee / "EEBase.java").read_text()
put(out, "ee/EEBase.java", IMPORTS + "public class EEBase {\n" + "\n".join(block(base, head) for head in [
    "public static void ConsumeReagent(", "public static boolean Consume(", "public static boolean consumeKleinStarPoint(",
    "public static boolean takeKleinStarPoints(", "public static boolean isKleinStar(", "public static double direction(",
    "public static double heading(", "public static double playerX(", "public static double playerY(",
    "public static double playerZ("]) + "\n}\n")

# ---------- stubs of the mod ----------
# The fuel is the only thing an item keeps; a purchase is written down in the world with what it gave.
put(out, "ee/ItemEECharged.java", IMPORTS + """public class ItemEECharged extends Item {
  public ItemEECharged() { super(5000); }
  int chargeLevel(ItemStack s) { return s.charge; }
  int getFuelRemaining(ItemStack s) { return s.fuel; }
  short getShort(ItemStack s, String key) { fuelOnly(key); return s.fuel; }
  void setShort(ItemStack s, String key, int i) { fuelOnly(key); s.fuel = (short) i; }
  private static void fuelOnly(String key) { if (!key.equals("fuelRemaining")) throw new IllegalStateException(key); }
  void ConsumeReagent(ItemStack s, PlayerEntity player, boolean flag) {
    player.world.trying();
    short before = s.fuel;
    EEBase.ConsumeReagent(s, player, flag);
    player.world.tried(s.fuel - before);
  }
  int getCooldown(ItemStack s) { return 0; }
  void initCooldown(ItemStack s) { }
  void cleanDroplist(ItemStack s) { }
  void addToDroplist(ItemStack s, ItemStack drop) { }
  void ejectDropList(World world, ItemStack s, double x, double y, double z) { }
}""")
put(out, "ee/ItemKleinStar.java", IMPORTS + """public class ItemKleinStar extends Item {
  ItemKleinStar(int id) { super(id); }
  int getKleinPoints(ItemStack s) { return s.points; }
  void setKleinPoints(ItemStack s, int i) { s.points = i; }
  void onUpdate(ItemStack s) { }
}""")
put(out, "ee/EEItem.java", IMPORTS + """public class EEItem {
  public static final Item aeternalisFuel = new Item(6001), mobiusFuel = new Item(6002), alchemicalCoal = new Item(6003);
  public static final Item kleinStar1 = new ItemKleinStar(6011), kleinStar2 = new ItemKleinStar(6012), kleinStar3 = new ItemKleinStar(6013),
    kleinStar4 = new ItemKleinStar(6014), kleinStar5 = new ItemKleinStar(6015), kleinStar6 = new ItemKleinStar(6016);
}""")
# The mod's own blocks are in no world of the comparison.
put(out, "ee/EEBlock.java", IMPORTS + "public class EEBlock { public static final Block eeStone = null, eePedestal = null, eeDevice = null, eeChest = null; }")
maps = (ee / "EEMaps.java").read_text()
ores = re.findall(r"Block\.([A-Z_]+)\.id", block(maps, "public static void InitOreBlocks("))
put(out, "ee/EEMaps.java", IMPORTS + """public class EEMaps {
  public static boolean isOreBlock(int id) { return java.util.List.of(%s).contains(id); }
  public static boolean isWood(int id) { return id == Block.LOG.id; }
  public static boolean isLeaf(int id) { return id == Block.LEAVES.id; }
}""" % ", ".join("Block.%s.id" % ore for ore in ores))
put(out, "ee/EEProxy.java", IMPORTS + """public class EEProxy {
  public static boolean isClient(World world) { return false; }
  public static void playSoundAtPlayer(String sound, PlayerEntity player, float volume, float pitch) { }
}""")

# ---------- stubs of the game ----------
# Every block the cuts name, with the id the game gives it; Compare.java says what else each block is.
source = (named / "minecraft-1.2.5-forge/net/minecraft/block/Block.java").read_text()
fields = []
# Wool gives its id in its own constructor.
own = {"WOOL": "35"}
for field in sorted(set(re.findall(r"\b(?:Plant)?Block\.([A-Z_]+)\b", cut + block(base, "public static void ConsumeReagent("))) | set(ores)):
    if field == "BY_ID":
        continue
    found = re.search(r"\b" + field + r" = (?:\([A-Za-z]+\))?\(?new [A-Za-z_]+\((\d+)", source)
    if not found and field not in own:
        sys.exit("slice.py: no id for Block." + field)
    fields.append("  public static final Block %s = of(%s);" % (field, found.group(1) if found else own[field]))
put(out, "net/minecraft/block/Block.java", """package net.minecraft.block;
import net.minecraft.block.material.Material; import net.minecraft.item.ItemStack; import net.minecraft.world.World;
public class Block {
  public static final Block[] BY_ID = new Block[256];
  public final int id;
  public Material material = new Material();
  public boolean cube = true, tileEntity;
  public float hardness = 1.0F;
  Block(int id) { this.id = id; }
  public static Block of(int id) { return BY_ID[id] == null ? BY_ID[id] = new Block(id) : BY_ID[id]; }
%s
  public boolean isCube() { return cube; }
  public boolean hasTileEntity(int meta) { return tileEntity; }
  public float getHardness(int meta) { return hardness; }
  public java.util.List<ItemStack> getBlockDropped(World w, int x, int y, int z, int meta, int fortune) { return java.util.List.of(); }
}
""" % "\n".join(fields))
put(out, "net/minecraft/block/PlantBlock.java", "package net.minecraft.block; public class PlantBlock extends Block { PlantBlock() { super(0); } }")
materials = sorted(set(re.findall(r"\bMaterial\.([A-Z_]+)\b", cut)))
put(out, "net/minecraft/block/material/Material.java", "package net.minecraft.block.material; public class Material {\n"
    + "\n".join("  public static final Material %s = new Material();" % material for material in materials) + "\n}\n")
put(out, "net/minecraft/item/Item.java", """package net.minecraft.item;
public class Item {
  public static final Item COAL = new Item(263), REDSTONE = new Item(331), GUNPOWDER = new Item(289), GLOWSTONE_DUST = new Item(348);
  public final int id; public Item(int id) { this.id = id; }
}""")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
import net.minecraft.block.Block;
public class ItemStack {
  public int id, size, meta, points, charge; public short fuel; private Item item;
  public ItemStack(Item item) { this(item, 1, 0); }
  public ItemStack(Item item, int size) { this(item, size, 0); }
  public ItemStack(Item item, int size, int meta) { this(item.id, size, meta); this.item = item; }
  public ItemStack(Block block) { this(block.id, 1, 0); }
  public ItemStack(Block block, int size) { this(block.id, size, 0); }
  public ItemStack(Block block, int size, int meta) { this(block.id, size, meta); }
  public ItemStack(int id, int size, int meta) { this.id = id; this.size = size; this.meta = meta; }
  public Item getItem() { return item; }
  public int getMetadata() { return meta; }
  public boolean matchesItem(ItemStack other) { return id == other.id && meta == other.meta; }
}""")
put(out, "net/minecraft/entity/mob/player/PlayerInventory.java", """package net.minecraft.entity.mob.player;
import net.minecraft.item.ItemStack;
public class PlayerInventory { public ItemStack[] items = new ItemStack[36]; public ItemStack getItem(int slot) { return items[slot]; } }""")
put(out, "net/minecraft/entity/mob/player/PlayerEntity.java", """package net.minecraft.entity.mob.player;
public class PlayerEntity {
  public net.minecraft.world.World world; public final PlayerInventory inventory = new PlayerInventory();
  public double x, y, z; public float yaw, pitch;
  public float getEyeHeight() { return 0.12F; }
  public void swingArm() { }
  public void addMessage(String message) { }
}""")
put(out, "net/minecraft/util/math/MathHelper.java", """package net.minecraft.util.math;
public class MathHelper {
  public static int floor(double d) { return (int) Math.floor(d); }
}""")
# What happens is written down in order. A cell's line waits for its charge, which some items take before the
# block goes and others after: it is over when the next block is read or the next purchase is tried.
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
import java.util.*;
import net.minecraft.block.Block; import net.minecraft.item.ItemStack;
public class World {
  public interface Start { int at(int x, int y, int z); }
  public enum Count { READS, CATALYST, NONE }
  public boolean isMultiplayer;
  public final Random random = new Random() { @Override public int nextInt(int bound) { return 1; } };
  public final List<String> log = new ArrayList<>();
  public final List<Integer> purchases = new ArrayList<>();
  public ItemStack tool;
  /** How visits are counted, and from which one. */
  public Count count = Count.NONE; public int visit = -1;
  public int taken;
  private final Map<Long, Integer> changed = new HashMap<>();
  private final Start start;
  private String pending; private boolean bought;
  public World(Start start) { this.start = start; }
  private static long key(int x, int y, int z) { return (x + 100000L) << 40 | (y + 100000L) << 20 | (z + 100000L); }
  public int at(int x, int y, int z) { Integer id = changed.get(key(x, y, z)); return id == null ? start.at(x, y, z) : id; }
  public void clear(int x, int y, int z) { changed.put(key(x, y, z), 0); taken++; }
  public void flush() { if (pending != null) { log.add(pending + " " + tool.fuel); pending = null; } }
  public int getBlock(int x, int y, int z) {
    flush();
    if (count == Count.READS || count == Count.CATALYST && !bought) visit++;
    bought = false;
    return at(x, y, z);
  }
  /** A purchase is about to be tried. A catalyst tries it before it reads the block, so it is what counts the visit. */
  public void trying() { flush(); if (count == Count.CATALYST) visit++; }
  public void tried(int units) {
    log.add("buy " + units);
    if (units != 0) purchases.add(visit);
    bought = count == Count.CATALYST && tool.fuel > 0;
  }
  public int getBlockMetadata(int x, int y, int z) { return 0; }
  public void setBlock(int x, int y, int z, int id) {
    if (id != 0) throw new IllegalStateException("not a removal");
    clear(x, y, z);
    pending = x + " " + y + " " + z;
  }
  public void addParticle(String s, double x, double y, double z, double a, double b, double c) { }
}""")
