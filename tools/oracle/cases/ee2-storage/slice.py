#!/usr/bin/env python3
"""Cuts what the alchemical chest, the alchemy bag and the energy condenser of the pack's Equivalent Exchange 2 do to their own content out
of .reference/ into a throwaway folder, with stubs of the classes they name, so that Compare.java can run it beside
the rules of com.goodoldtimes.ee2.storage, which are copied there too. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named = Path(sys.argv[1])
out = Path(sys.argv[2])
root = Path(__file__).resolve().parents[4]


def swap(text, old, new):
    """Replaces a text that must be there exactly once."""
    assert text.count(old) == 1, old
    return text.replace(old, new)


for rule in ["StorageEffects", "RepairRule", "CondenseRule", "AttractRule"]:
    path = f"com/goodoldtimes/ee2/storage/{rule}.java"
    put(out, path, (root / "src/main/java" / path).read_text())

# The methods the chest and the bag both have.
SHARED = ["public void doRepair(", "public void doCondense(", "private boolean AnalyzeTier(", "private boolean roomFor(",
          "private ItemStack getProduct(", "public boolean PushStack(ItemStack", "public boolean PushStack(ItemEntity",
          "private void ConsumeMaterialBelowTier(", "private boolean isValidMaterial(", "private int emc(",
          "private void takeEMC(", "private void addEMC(", "private void PullItems("]
HEAD = """package ee;
import java.util.*; import net.minecraft.block.*; import net.minecraft.entity.*; import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.*; import net.minecraft.util.math.*; import net.minecraft.world.World;
"""

chest = (named / "EE2ClientV1.4.6.7/ee/TileAlchChest.java").read_text()
mark = swap(block(chest, "public void markDirty("), "super.markDirty();", "")
put(out, "ee/TileAlchChest.java", HEAD + """public class TileAlchChest extends Storage {
  public World world = ModLoader.getMinecraftInstance().world; public int x, y, z;
  boolean timeWarp, interdictionOn, attractionOn;
  public boolean attracts() { return attractionOn; }
  public void attract(PlayerEntity player) { doAttraction(); }
""" + mark + block(chest, "private void doAttraction(") + "\n".join(block(chest, head) for head in SHARED) + "\n}\n")

bag = (named / "EE2ClientV1.4.6.7/ee/AlchemyBagData.java").read_text()
put(out, "ee/AlchemyBagData.java", HEAD + """public class AlchemyBagData extends Storage {
  boolean voidOn, markForUpdate;
  public boolean attracts() { return voidOn; }
  public void attract(PlayerEntity player) { doAttraction(player); }
""" + block(bag, "public void markDirty(") + block(bag, "public void doAttraction(") + "\n".join(block(bag, head) for head in SHARED) + "\n}\n")

condenser = (named / "EE2ClientV1.4.6.7/ee/TileCondenser.java").read_text()
put(out, "ee/TileCondenser.java", HEAD + """/** Only its condensing is compared: it sums from slot 0, the target, and eats and fills from slot 1. */
public class TileCondenser extends Storage {
  public World world = ModLoader.getMinecraftInstance().world; public int x, y, z;
  public boolean attracts() { return false; }
  public void attract(PlayerEntity player) { }
  public void markDirty() { }
  public void doRepair() { }
""" + "\n".join(block(condenser, head) for head in SHARED if "doRepair" not in head) + "\n}\n")

base = (named / "EE2ClientV1.4.6.7/ee/EEBase.java").read_text()
put(out, "ee/EEBase.java", HEAD + "class EEBase {\n" + "\n".join(block(base, f"public static double player{axis}(") for axis in "XYZ") + "\n}\n")

box = (named / "minecraft-1.2.5-forge/net/minecraft/util/math/Box.java").read_text()
put(out, "net/minecraft/util/math/Box.java", """package net.minecraft.util.math;
public class Box { public double minX, minY, minZ, maxX, maxY, maxZ;
  public static Box fromPool(double a, double b, double c, double d, double e, double f) {
    Box box = new Box(); box.minX = a; box.minY = b; box.minZ = c; box.maxX = d; box.maxY = e; box.maxZ = f; return box; }
""" + block(box, "public boolean intersects(Box") + "\n}\n")

stubs = {
    "ee/Storage": """import java.util.*; import net.minecraft.entity.Entity; import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.item.*;
/** What the cut methods expect around them, in both owners. The array has only the visible slots. */
public abstract class Storage {
  public ItemStack[] items; public int eternalDensity, repairTimer; public boolean repairOn, condenseOn;
  public final List<Entity> grabbed = new ArrayList<>();
  public int getSize() { return items.length; }
  void GrabItems(Entity entity) { grabbed.add(entity); }
  public abstract boolean attracts();
  public abstract void attract(PlayerEntity player);
  public abstract void markDirty();
  public abstract void doRepair();
  public abstract void doCondense(ItemStack working);
  public abstract boolean PushStack(net.minecraft.entity.ItemEntity item);
}""",
    "ee/ItemEECharged": """public class ItemEECharged extends net.minecraft.item.Item { public ItemEECharged(int id) { super(id); }
  public void setBoolean(net.minecraft.item.ItemStack s, String key, boolean b) { s.active = b; }
  public int getInteger(net.minecraft.item.ItemStack s, String key) { return s.emc; }
  public void setInteger(net.minecraft.item.ItemStack s, String key, int emc) { s.emc = emc; } }""",
    "ee/ItemVoidRing": "public class ItemVoidRing extends ItemEECharged { public ItemVoidRing(int id) { super(id); } }",
    "ee/ItemEternalDensity": "public class ItemEternalDensity extends ItemEECharged { public ItemEternalDensity(int id) { super(id); } }",
    "ee/ItemAttractionRing": "public class ItemAttractionRing extends ItemEECharged { public ItemAttractionRing(int id) { super(id); } }",
    "ee/ItemKleinStar": "public class ItemKleinStar extends ItemEECharged { public ItemKleinStar(int id) { super(id); } }",
    "ee/EEItem": """import net.minecraft.item.Item;
public class EEItem { public static final Item darkMatter = new Item(1004), redMatter = new Item(1005), repairCharm = new Item(1006), watchOfTime = new Item(1007),
  eternalDensity = new ItemEternalDensity(1010), voidRing = new ItemVoidRing(1011), attractionRing = new ItemAttractionRing(1012); }""",
    "ee/EEBlock": "public class EEBlock { public static final net.minecraft.block.Block eeTorch = new net.minecraft.block.Block(200); }",
    "ee/EEMaps": """import java.util.HashMap;
public class EEMaps { public static final HashMap<Integer, Integer> values = new HashMap<>(); public static HashMap chargedItems = new HashMap();
  public static int getEMC(int id) { return values.getOrDefault(id, 0); }
  public static int getEMC(net.minecraft.item.ItemStack s) { return getEMC(s.id); } }""",
    "ee/EEProxy": "public class EEProxy { static boolean isClient(Object world) { return false; } }",
    "ee/EntityLootBall": """public class EntityLootBall extends net.minecraft.entity.Entity { void setBeingPulled(boolean pulled) { } }""",
    "ee/ModLoader": """public class ModLoader { public final net.minecraft.world.World world = new net.minecraft.world.World(); private static final ModLoader GAME = new ModLoader();
  public static ModLoader getMinecraftInstance() { return GAME; } }""",
    "net/minecraft/block/Block": """public class Block { public static final Block[] BY_ID = new Block[256]; public final int id;
  public Block(int id) { this.id = id; BY_ID[id] = this; } public boolean hasTileEntity(int metadata) { return true; } }""",
    "net/minecraft/block/BlockWithBlockEntity": "public class BlockWithBlockEntity extends Block { public BlockWithBlockEntity(int id) { super(id); } }",
    "net/minecraft/entity/Entity": """public class Entity { public double x, y, z, velocityX, velocityY, velocityZ; public boolean removed; public net.minecraft.util.math.Box shape;
  public void remove() { removed = true; } }""",
    "net/minecraft/entity/ItemEntity": "public class ItemEntity extends Entity { public net.minecraft.item.ItemStack item; }",
    "net/minecraft/entity/ExperienceOrbEntity": "public class ExperienceOrbEntity extends Entity { }",
    "net/minecraft/entity/mob/player/PlayerEntity": "public class PlayerEntity { public double x, y, z; }",
    "net/minecraft/item/Item": """public class Item { public static final Item IRON_INGOT = new Item(1001), GOLD_INGOT = new Item(1002), DIAMOND = new Item(1003);
  public final int id; public int max = 64; public boolean damageable; public Item(int id) { this.id = id; } }""",
    "net/minecraft/item/ItemStack": """public class ItemStack { public final Item item; public final int id; public int size, metadata, emc; public boolean active;
  public ItemStack(Item item, int size) { this.item = item; this.id = item.id; this.size = size; }
  public Item getItem() { return item; } public int getMetadata() { return metadata; } public void setDamage(int d) { metadata = d; }
  public boolean isDamageable() { return item.damageable; } public int getMaxSize() { return item.max; }
  public boolean matchesItem(ItemStack o) { return id == o.id && metadata == o.metadata; }
  public ItemStack copy() { ItemStack s = new ItemStack(item, size); s.metadata = metadata; s.emc = emc; s.active = active; return s; } }""",
    "net/minecraft/util/math/MathHelper": "public class MathHelper { public static int floor(double d) { return (int) Math.floor(d); } }",
    "net/minecraft/world/World": """import java.util.*; import net.minecraft.entity.Entity; import net.minecraft.util.math.Box;
public class World { public final List<Entity> entities = new ArrayList<>();
  public void notifyBlockChanged(int x, int y, int z) { }
  public List<Entity> getEntitiesOfType(Class<?> type, Box bounds) {
    return entities.stream().filter(e -> type.isInstance(e) && e.shape.intersects(bounds)).toList(); } }""",
}
for name, body in stubs.items():
    put(out, name + ".java", f"package {name.rpartition('/')[0].replace('/', '.')};\n{body}\n")
