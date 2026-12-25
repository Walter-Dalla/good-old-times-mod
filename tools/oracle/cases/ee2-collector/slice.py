#!/usr/bin/env python3
"""Cuts the three collectors and the three relays of the pack's Equivalent Exchange 2 out of .reference/ into a
throwaway folder, with stubs of the classes they name, so that Compare.java can run them beside CollectorRule and
RelayRule. net/Net.java, the machines side by side, goes with them: the case ee2-relay uses this script too. Nothing
of the original is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
here = Path(__file__).resolve().parent
sys.path.insert(0, str(here.parents[1]))
from oracle import block, put

out = Path(sys.argv[2])
ee = Path(sys.argv[1]) / "EE2ClientV1.4.6.7/ee"
HEAD = """package ee;
import java.util.HashMap; import net.minecraft.block.Block; import net.minecraft.block.entity.*;
import net.minecraft.entity.ItemEntity; import net.minecraft.item.*; import net.minecraft.world.World;
"""


def cut(name, heads):
    text = (ee / f"{name}.java").read_text()
    return "\n".join(block(text, head) for head in heads)


def machine(name, base, heads):
    """One machine with its own array; the other fields, equal in the three levels, are in the base class."""
    size = re.search(r"private ItemStack\[\] items = new ItemStack\[(\d+)\];", (ee / f"{name}.java").read_text()).group(1)
    put(out, f"ee/{name}.java", HEAD + f"public class {name} extends {base} {{ public {name}() {{ super({size}); }}\n"
        + cut(name, heads) + "\n}\n")


POWER = ["public boolean receiveEnergy(", "public boolean sendEnergy(", "public void sendAllPackets(", "public boolean passEnergy(",
         "public int relayBonus(", "public void tick()", "public int getLightValue("]
for name in ["TileCollector", "TileCollector2", "TileCollector3"]:
    machine(name, "Collector", POWER + [
        "public int getMaxStackSize(", "public int getSunProgressScaled(", "public boolean canUpgrade(", "public int getRealSunStatus(",
        "public int getSunStatus(", "private int getKleinPoints(", "private int getSunTimeScaled(", "private int getKleinProgressScaled(",
        "public int getFactoredProduction(", "public int getProduction(", "public boolean isUsingPower(", "private int getFuelDifference(",
        "private int getFuelLevel(", "private ItemStack getNextFuel(", "private boolean canCollect(", "public void uptierFuel("])
for name in ["TileRelay", "TileRelay2", "TileRelay3"]:
    machine(name, "Relay", POWER + [
        "public int getCookProgressScaled(", "public int getBurnTimeRemainingScaled(", "public int latentEnergy(",
        "private boolean passAllPackets(", "private float getRelayOutput(", "private int relayMaximum(", "private int scaledMaximum(",
        "public int getRelayProductivity(", "private int getRelayEnergyScaled(", "private int getKleinChargingScaled(",
        "private int getKleinDrainingScaled(", "private boolean canDestroy(", "public void destroyItem(", "private int getCorrectValue("])

put(out, "ee/IEEPowerNet.java", (ee / "IEEPowerNet.java").read_text())
put(out, "ee/TileEE.java", HEAD + "public class TileEE extends BlockEntity {\n" + cut("TileEE", [
    "public float getWOFTReciprocal(float", "public float getWOFTReciprocal(String", "public static boolean putInChest(",
    "public boolean tryDropInChest(", "private boolean isChest(", "public boolean clientFail("]) + "\n}\n")
put(out, "ee/EEBase.java", HEAD + """public class EEBase { /** The factor of the pedestals; the watches give none here. */
  public static float factor = 1; static float getPedestalFactor(World world) { return factor; } static float getPlayerWatchFactor() { return 1; }
  static int getMachineFactor() { return 16; }
""" + cut("EEBase", ["public static boolean canIncreaseKleinStarPoints(", "public static boolean isKleinStar(", "public static int getKleinLevel(",
                     "public static boolean addKleinStarPoints(ItemStack ist, int i, World", "public static boolean takeKleinStarPoints("]) + "\n}\n")
put(out, "ee/ItemKleinStar.java", HEAD + "public class ItemKleinStar extends Item { public ItemKleinStar(int id) { super(id, 1, 1001); }\n"
    + "int getInteger(ItemStack s, String key) { return s.points; } void setInteger(ItemStack s, String key, int points) { s.points = points; }\n"
    + cut("ItemKleinStar", ["public void onUpdate(", "public int getMaxPoints(", "public int getKleinPoints(", "public void setKleinPoints("])
    + "\n}\n")
put(out, "ee/EEMaps.java", HEAD + "public class EEMaps { public static HashMap alchemicalValues = new HashMap(), fuelItemRegistry = new HashMap();\n"
    + cut("EEMaps", ["public static int getEMC(ItemStack", "public static int getEMC(int i)", "public static int getEMC(int i, int j)",
                     "public static boolean isFuel(ItemStack", "public static boolean isFuel(int", "public static void addFuelItem(int i)",
                     "public static void addFuelItem(int i, int k)", "public static void InitFuelItems("]) + "\n}\n")

stubs = {
    "ee/Collector": """import net.minecraft.item.ItemStack;
public abstract class Collector extends TileEE implements IEEPowerNet { public ItemStack[] items;
  public int currentSunStatus = 1, collectorSunTime, accumulate, currentFuelProgress, kleinProgressScaled, sunTimeScaled, kleinPoints;
  float woftFactor = 1; public boolean isUsingPower; Collector(int size) { items = new ItemStack[size]; }
  public abstract void tick(); public abstract int getLightValue(); }""",
    "ee/Relay": """import net.minecraft.item.ItemStack;
public abstract class Relay extends TileEE implements IEEPowerNet { public ItemStack[] items; int in, klein;
  public int scaledEnergy, accumulate, arrayCounter, burnTimeRemainingScaled, cookProgressScaled, kleinDrainingScaled, kleinChargingScaled,
      relayEnergyScaled, kleinDrainPoints, kleinChargePoints;
  float woftFactor = 1; boolean isSending; Relay(int size) { items = new ItemStack[size]; klein = size - 1; }
  public abstract void tick(); public abstract int getLightValue(); }""",
    "ee/TileAlchChest": "public class TileAlchChest extends net.minecraft.block.entity.ChestBlockEntity { public TileAlchChest(int size) { super(size); } }",
    "ee/EEProxy": "class EEProxy { static boolean isClient(Object world) { return false; } }",
    "ee/EEItem": """import net.minecraft.item.Item;
public class EEItem { public static final Item alchemicalCoal = new Item(1001), mobiusFuel = new Item(1002), aeternalisFuel = new Item(1003), darkMatter = new Item(1004),
  kleinStar1 = new ItemKleinStar(1011), kleinStar2 = new ItemKleinStar(1012), kleinStar3 = new ItemKleinStar(1013), kleinStar4 = new ItemKleinStar(1014),
  kleinStar5 = new ItemKleinStar(1015), kleinStar6 = new ItemKleinStar(1016); }""",
    "net/minecraft/block/Block": "public class Block { public final int id; Block(int id) { this.id = id; new net.minecraft.item.Item(id); } public static final Block GLOWSTONE = new Block(89); }",
    "net/minecraft/block/entity/BlockEntity": "public class BlockEntity { public int x, y, z; public net.minecraft.world.World world; }",
    "net/minecraft/block/entity/ChestBlockEntity": """import net.minecraft.item.ItemStack;
public class ChestBlockEntity extends BlockEntity { public final ItemStack[] items; public ChestBlockEntity(int size) { items = new ItemStack[size]; }
  public int getSize() { return items.length; } public ItemStack getItem(int i) { return items[i]; } public void setItem(int i, ItemStack s) { items[i] = s; } }""",
    "net/minecraft/entity/ItemEntity": """import net.minecraft.item.ItemStack;
public class ItemEntity { public final ItemStack item; public int pickUpDelay;
  public ItemEntity(net.minecraft.world.World world, double x, double y, double z, ItemStack item) { this.item = item; } }""",
    "net/minecraft/item/Item": """public class Item { static final Item[] BY_ID = new Item[2000]; public final int id, max, maxDamage; private Item remainder;
  public Item leaves(Item remainder) { this.remainder = remainder; return this; }
  public Item(int id) { this(id, 64, 0); } public Item(int id, int max, int maxDamage) { this.id = id; this.max = max; this.maxDamage = maxDamage; BY_ID[id] = this; }
  public boolean hasRecipeRemainder() { return remainder != null; } public Item getRecipeRemainder() { return remainder; }
  public static final Item COAL = new Item(263), REDSTONE = new Item(331), GUNPOWDER = new Item(289), GLOWSTONE_DUST = new Item(348),
      BLAZE_POWDER = new Item(377), BLAZE_ROD = new Item(369); }""",
    "net/minecraft/item/ItemStack": """public class ItemStack { public final int id; public int size, metadata, points;
  public ItemStack(int id, int size, int metadata) { this.id = id; this.size = size; this.metadata = metadata; }
  public ItemStack(Item item, int size) { this(item.id, size, 0); } public ItemStack(Item item) { this(item, 1); }
  public Item getItem() { return Item.BY_ID[id]; } public int getMetadata() { return metadata; } public void setDamage(int d) { metadata = d; }
  public int getMaxSize() { return getItem().max; } public int getMaxDamage() { return getItem().maxDamage; } public boolean isDamageable() { return getMaxDamage() > 0; }
  public boolean matchesItem(ItemStack o) { return id == o.id && metadata == o.metadata; }
  public ItemStack copy() { ItemStack s = new ItemStack(id, size, metadata); s.points = points; return s; } }""",
    "net/minecraft/world/World": """import java.util.*; import net.minecraft.block.entity.BlockEntity; import net.minecraft.entity.ItemEntity;
public class World { public static class Dimension { public boolean yeetsWater; } public final Dimension dimension = new Dimension(); public boolean isMultiplayer;
  public int light; public final Map<List<Integer>, BlockEntity> blockEntities = new HashMap<>(); public final List<ItemEntity> entities = new ArrayList<>();
  public BlockEntity getBlockEntity(int x, int y, int z) { return blockEntities.get(List.of(x, y, z)); }
  public int getRawBrightness(int x, int y, int z) { return light; }
  public void addEntity(ItemEntity entity) { entities.add(entity); } public void notifyBlockChanged(int x, int y, int z) { } }""",
}
for name, body in stubs.items():
    put(out, name + ".java", f"package {name.rpartition('/')[0].replace('/', '.')};\n{body}\n")
put(out, "Net.java", (here / "net/Net.java").read_text())
