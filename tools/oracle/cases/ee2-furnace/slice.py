#!/usr/bin/env python3
"""Cuts the tick of the two matter furnaces of the pack's Equivalent Exchange 2 out of .reference/ into a throwaway
folder, with stubs of the stacks and the world, so that Compare.java can run them beside FurnaceRule. Three defects of
the original are mended in the cut, where our rule differs on purpose; Known.mended switches the mends off, so that
Compare.java also shows each defect as it was. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
ee = named / "EE2ClientV1.4.6.7/ee"


def swap(text, old, new):
    """Replaces a text that must be there exactly once."""
    assert text.count(old) == 1, (text.count(old), old)
    return text.replace(old, new)


tile = (ee / "TileEE.java").read_text()
pace = "\n".join(block(tile, head) for head in ["public float getWOFTReciprocal(float f)", "public float getWOFTReciprocal(String"])
base = block((ee / "EEBase.java").read_text(), "public static int getMachineFactor()")


def furnace(name, size, first):
    text = (ee / f"{name}.java").read_text()
    tick = block(text, "public void tick()")
    # A full stack kept its item and lost its metadata on the way to the chest.
    tick = swap(tick, "new ItemStack(this.items[x].getItem(), this.items[x].size)", "Known.whole(this.items[x])")
    # One remainder took the place of a whole stack.
    tick = swap(tick, "this.items[0].getItem().hasRecipeRemainder()", "Known.last(this.items[0])")
    smelt = swap(block(text, "public void smeltItem()"), "this.items[1].getItem().hasRecipeRemainder()", "Known.last(this.items[1])")
    can = block(text, "private boolean canSmelt()")
    # The input was spent on an output slot that held another product.
    can = swap(can, f"if (this.items[{first}].size < this.getMaxStackSize()",
               f"if (!Known.other(this.items[{first}], itemstack) && this.items[{first}].size < this.getMaxStackSize()")
    can = swap(can, f"return this.items[{first}].size < itemstack.getMaxSize();",
               f"return !Known.other(this.items[{first}], itemstack) && this.items[{first}].size < itemstack.getMaxSize();")
    methods = [tick, can, smelt] + [block(text, head) for head in [
        "public int getItemBurnTime(", "public boolean isBurning()", "public boolean receiveEnergy(", "public int getCookProgressScaled(",
        "public int getBurnTimeRemainingScaled("]]
    methods = [method.replace("ModLoader.addAllFuel", "ModLoader.fuel") for method in methods]
    put(out, f"ee/{name}.java", """package ee;
import net.minecraft.*;
public class %s extends Original {
  public %s() { items = new ItemStack[%d]; }
""" % (name, name, size) + "\n".join(methods) + "\n}\n")


furnace("TileDMFurnace", 19, 10)
furnace("TileRMFurnace", 27, 14)

put(out, "ee/Original.java", """package ee;
import java.util.*; import net.minecraft.*;
/** What the cut methods expect around them, in both furnaces. */
public abstract class Original {
  public ItemStack[] items; public int furnaceBurnTime, currentItemBurnTime, furnaceCookTime; public float woftFactor = 1.0F;
  public boolean dirty; public final World world = new World(); int x, y, z;
  public Random chest; public int chestOdds = 4; public final List<String> pushed = new ArrayList<>();
  boolean clientFail() { return false; } void markDirty() { dirty = true; } int getMaxStackSize() { return 64; }
  boolean tryDropInChest(ItemStack stack) { boolean goes = chest.nextInt(chestOdds) == 0; if (goes) pushed.add(stack.toString()); return goes; }
  public abstract void tick(); public abstract boolean receiveEnergy(int f, byte i, boolean b);
  public abstract int getCookProgressScaled(int i); public abstract int getBurnTimeRemainingScaled(int i);
""" + pace + "\n}\n")
put(out, "ee/EEBase.java", """package ee;
import net.minecraft.*;
public class EEBase { static int machineFactor = 16; public static float factor = 1.0F;
  static float getPedestalFactor(World w) { return factor; } static float getPlayerWatchFactor() { return 1.0F; }
  static boolean isKleinStar(int id) { return id == 1021; }
  static boolean takeKleinStarPoints(ItemStack s, int i, World w) { if (s.emc < i) return false; s.emc -= i; return true; }
""" + base + "\n}\n")
put(out, "ee/Known.java", """package ee;
import net.minecraft.*;
/** The three mended defects, and how often each mend was used. */
public class Known { public static boolean mended = true; public static int metadata, remainders, products;
  static ItemStack whole(ItemStack s) { if (s.metadata != 0) metadata++; return mended ? s.copy() : new ItemStack(s.getItem(), s.size); }
  static boolean last(ItemStack s) { if (!s.getItem().hasRecipeRemainder()) return false; if (s.size > 1) remainders++; return !mended || s.size == 1; }
  static boolean other(ItemStack output, ItemStack product) { if (output.matchesItem(product)) return false; products++; return mended; } }
""")
put(out, "ee/Rest.java", """package ee;
import net.minecraft.*;
class EEItem { static final Item alchemicalCoal = new Item(1001, 64), mobiusFuel = new Item(1002, 64), aeternalisFuel = new Item(1003, 64); }
class EEMaps { static boolean isOreBlock(int id) { return id == 14 || id == 15; } }
class EEProxy { static boolean isClient(World w) { return false; } }
/** As the pack's own, which knows no fuel. */
class ModLoader { static int fuel(int id, int metadata) { return 0; } }
""")
put(out, "net/minecraft/Item.java", """package net.minecraft;
import java.util.*;
/** The lava bucket stacks here, to show what the original did to a stack with a remainder. */
public class Item { public static final Map<Integer, Item> ALL = new HashMap<>(); public final int id, max; public Item remainder;
  public static final Item STICK = new Item(280, 64), COAL = new Item(263, 64), LAVA_BUCKET = new Item(327, 16);
  public Item(int id, int max) { this.id = id; this.max = max; ALL.put(id, this); }
  public boolean hasRecipeRemainder() { return remainder != null; } public Item getRecipeRemainder() { return remainder; } }
""")
put(out, "net/minecraft/ItemStack.java", """package net.minecraft;
public class ItemStack { public int id, size, metadata, emc;
  public ItemStack(Item item, int size, int metadata) { id = item.id; this.size = size; this.metadata = metadata; }
  public ItemStack(Item item, int size) { this(item, size, 0); } public ItemStack(Item item) { this(item, 1, 0); }
  public Item getItem() { return Item.ALL.get(id); } public int getMetadata() { return metadata; } public int getMaxSize() { return getItem().max; }
  public ItemStack copy() { ItemStack s = new ItemStack(getItem(), size, metadata); s.emc = emc; return s; }
  public boolean matchesItem(ItemStack o) { return id == o.id && metadata == o.metadata; }
  public String toString() { return id + "#" + metadata + "x" + size + (emc > 0 ? "(" + emc + ")" : ""); } }
""")
put(out, "net/minecraft/World.java", """package net.minecraft;
import java.util.Random;
public class World { public Random random; public boolean isMultiplayer; public int updates; public void notifyBlockChanged(int x, int y, int z) { updates++; } }
""")
put(out, "net/minecraft/Block.java", """package net.minecraft;
public class Block { public final int id; public final Material material; Block(int id, Material m) { this.id = id; material = m; }
  public static final Block[] BY_ID = new Block[256]; static { for (int i = 0; i < 256; i++) BY_ID[i] = new Block(i, i == 5 || i == 17 ? Material.WOOD : Material.STONE); }
  public static final Block SAPLING = BY_ID[6], LOG = BY_ID[17]; }
""")
put(out, "net/minecraft/Material.java", "package net.minecraft;\npublic class Material { public static final Material WOOD = new Material(), STONE = new Material(); }\n")
put(out, "net/minecraft/SmeltingManager.java", """package net.minecraft;
import java.util.*;
public class SmeltingManager { static final SmeltingManager ALL = new SmeltingManager(); public static final Map<String, ItemStack> RESULTS = new HashMap<>();
  public static SmeltingManager getInstance() { return ALL; } public ItemStack getSmeltingResult(ItemStack s) { return RESULTS.get(s.id + "#" + s.metadata); } }
""")
