#!/usr/bin/env python3
"""Cuts the comparison of two stacks, the pattern helpers, the output and the buffer of RedPower 2's machines, the item
detector and the regulator out of .reference/ into a throwaway folder, with stubs of the classes they name, so that
Compare.java can run them beside the rules of com.goodoldtimes.redpower.machine. Beside that folder, in "rules", it
leaves our detector and our regulator as text, for Faults.java to plant wrong ones. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
here = Path(__file__).resolve()
sys.path.insert(0, str(here.parents[2]))
from oracle import block, put

named = Path(sys.argv[1])
out = Path(sys.argv[2])
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
machine = named / "RedPowerMachine-2.0pr5b2/eloraam/machine"
HEAD = """import java.util.*; import net.minecraft.block.entity.BlockEntity; import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory; import net.minecraft.item.ItemStack; import net.minecraft.world.World;
"""


def swap(text, old, new):
    """Replaces a text that must be there."""
    assert old in text, old
    return text.replace(old, new)


lib = (core / "MachineLib.java").read_text()
methods = ["public static boolean addToInventoryCore(World", "public static boolean addToInventoryCore(Inventory",
           "public static boolean addToInventory(", "public static void ejectItem(", "public static boolean handleItem(World world, TubeItem",
           "public static int compareItem(", "public static MachineLib.FilterMap makeFilterMap(ItemStack[] ist)",
           "public static MachineLib.FilterMap makeFilterMap(ItemStack[] ist, int st, int ln)",
           "public static int[] genMatchCounts(", "public static int decMatchCount(", "public static boolean isMatchEmpty(",
           "public static void decMatchCounts(", "public static int matchAnyStack(", "public static ItemStack collectOneStack(",
           "public static class FilterMap"]
cut = "\n".join(block(lib, head) for head in methods)
# The type parameters the decompiler lost.
cut = swap(cut, "ArrayList arl", "ArrayList<Integer> arl")
cut = swap(cut, "(ArrayList)", "(ArrayList<Integer>)")
cut = swap(cut, "new Comparator()", "new Comparator<ItemStack>()")
put(out, "eloraam/core/MachineLib.java", "package eloraam.core;\nimport forge.ISidedInventory;\n" + HEAD + """public class MachineLib {
  /** A double chest is the world's matter, not the rule's. */
  public static Inventory getInventory(World world, WorldCoord wc) { return (Inventory) CoreLib.getTileEntity(world, wc, Inventory.class); }
""" + cut + "\n}\n")

tubes = (core / "TubeLib.java").read_text()
put(out, "eloraam/core/TubeLib.java", "package eloraam.core;\n" + HEAD + """public class TubeLib {
  static int findRoute(World world, WorldCoord src, TubeItem item, int sides, int state) { return world.route ? 0 : -1; }
""" + block(tubes, "public static boolean addToTubeRoute(World world, TubeItem") + "\n}\n")

queue = (core / "TubeBuffer.java").read_text()
heads = ["public boolean isEmpty(", "public TubeItem getLast(", "public void add(", "public void addNew(", "public void addNewColor(",
         "public void addAll(", "public void addBounce(", "public void pop(", "public int size("]
put(out, "eloraam/core/TubeBuffer.java", "package eloraam.core;\n" + HEAD + """public class TubeBuffer {
  public LinkedList buffer = null; public boolean plugged = false;
""" + swap("\n".join(block(queue, head) for head in heads), "Collection col", "Collection<ItemStack> col") + "\n}\n")

breaker = (machine / "TileBreaker.java").read_text()
put(out, "eloraam/machine/Drained.java", "package eloraam.machine;\nimport eloraam.core.*;\n" + """/** The buffer of the block breaker and its clock; who takes a stack is answered by a subclass. */
public abstract class Drained {
  public final TubeBuffer buffer = new TubeBuffer(); public boolean Powered, Active = true; public int scheduled;
  protected abstract boolean handleItem(TubeItem ti);
  void scheduleTick(int ticks) { scheduled = ticks; }
  void updateBlock() { }
""" + block(breaker, "public void drainBuffer(") + block(breaker, "public void onTileTick(") + "\n}\n")

# The detector and the regulator, whole but for their slots, their screen and their save. Who takes a stack is answered by a subclass.
TILE = """  public final TubeBuffer buffer = new TubeBuffer(); public boolean Powered, Active, Delay; public int Rotation, scheduled = -1;
  protected FilterMap %s;
  protected abstract boolean handleItem(TubeItem ti);
  void scheduleTick(int ticks) { scheduled = ticks; }
  void updateBlock() { } void updateBlockChange() { } void dirtyBlock() { }
"""
IMPORTS = """package eloraam.machine;
import eloraam.core.*; import eloraam.core.MachineLib.FilterMap; import forge.ISidedInventory; import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack; import net.minecraft.world.World;
"""
detect = (machine / "TileItemDetect.java").read_text()
put(out, "eloraam/machine/Detected.java", IMPORTS + "public abstract class Detected {\n" + TILE % "filterMap = null" + """
  public int count; public byte mode; public ItemStack[] contents = new ItemStack[9];
""" + swap("\n".join(block(detect, head) for head in ("void regenFilterMap(", "public boolean tubeItemEnter(", "public void drainBuffer(",
                                                      "public void n_(", "public void onTileTick(")), "super.n_();", "").replace("this.i)", "null)") + "\n}\n")
regulator = (machine / "TileRegulator.java").read_text()
cut = "\n".join(block(regulator, head) for head in (
    "void regenFilterMap(", "public boolean tubeItemEnter(", "public boolean tubeItemCanEnter(", "public void drainBuffer(",
    "private int[] scanInput(", "private int inCount(", "private int[] scanOutput(", "private void handleTransfer(", "public void onTileTick(",
    "public int getSize(", "public ItemStack getItem(", "public ItemStack removeItem(", "public void setItem(", "public int getMaxStackSize(",
    "public void markDirty("))
cut = swap(swap(cut, "super.j();", ""), "new WorldCoord(this)", "new WorldCoord(0, 0, 0)")
put(out, "eloraam/machine/Regulated.java", IMPORTS + "public abstract class Regulated implements Inventory {\n" + TILE % "inputMap = null, outputMap = null" + """
  public byte mode; public int color; public ItemStack[] contents = new ItemStack[27]; public World i;
""" + cut + "\n}\n")

coord = (core / "WorldCoord.java").read_text()
put(out, "eloraam/core/WorldCoord.java", """package eloraam.core;
public class WorldCoord { public int x, y, z;
  public WorldCoord(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
  public WorldCoord copy() { return new WorldCoord(x, y, z); }
""" + block(coord, "public void step(int dir)") + "\n}\n")

stubs = {
    "eloraam/core/CoreProxy": "public class CoreProxy { public static boolean isClient(net.minecraft.world.World world) { return false; } }",
    "eloraam/core/CoreLib": """public class CoreLib { public static Object getTileEntity(net.minecraft.world.World world, WorldCoord wc, Class type) {
  Object there = world.at(wc.x, wc.y, wc.z); return type.isInstance(there) ? there : null; } }""",
    "eloraam/core/ITubeConnectable": "public interface ITubeConnectable { boolean tubeItemEnter(int side, int state, TubeItem item); }",
    "eloraam/core/TubeItem": """public class TubeItem { public byte mode = 1, side, color; public final net.minecraft.item.ItemStack item;
  public TubeItem(int side, net.minecraft.item.ItemStack item) { this.side = (byte) side; this.item = item; } }""",
    "forge/ISidedInventory": """public interface ISidedInventory extends net.minecraft.inventory.Inventory {
  int getStartInventorySide(int side); int getSizeInventorySide(int side); }""",
    "net/minecraft/block/entity/BlockEntity": "public class BlockEntity { }",
    "net/minecraft/entity/ItemEntity": """public class ItemEntity { public final double x, y, z; public double velocityX, velocityY, velocityZ; public int pickUpDelay;
  public final net.minecraft.item.ItemStack item;
  public ItemEntity(net.minecraft.world.World world, double x, double y, double z, net.minecraft.item.ItemStack item) {
    this.x = x; this.y = y; this.z = z; this.item = item; } }""",
    "net/minecraft/inventory/Inventory": """import net.minecraft.item.ItemStack;
public interface Inventory { int getSize(); ItemStack getItem(int slot); void setItem(int slot, ItemStack item); int getMaxStackSize();
  ItemStack removeItem(int slot, int amount); }""",
    "net/minecraft/item/Item": """public class Item { public final int id, largest, stack; public final boolean subtypes;
  public Item(int id, int largest, boolean subtypes, int stack) { this.id = id; this.largest = largest; this.subtypes = subtypes; this.stack = stack; }
  public boolean hasCustomData() { return subtypes; } }""",
    # The original never reads the extra data of a stack here: Compare puts it in to show what is lost.
    "net/minecraft/item/ItemStack": """public class ItemStack { public final Item item; public final int id, metadata; public final String data; public int size;
  public ItemStack(Item item, int size, int metadata, String data) { this.item = item; this.id = item.id; this.size = size; this.metadata = metadata; this.data = data; }
  public Item getItem() { return item; } public int getMetadata() { return metadata; } public int getMaxDamage() { return item.largest; }
  public int getMaxSize() { return item.stack; } public boolean matchesItem(ItemStack o) { return id == o.id && metadata == o.metadata; }
  public ItemStack copy() { return new ItemStack(item, size, metadata, data); }
  public ItemStack split(int amount) { size -= amount; return new ItemStack(item, amount, metadata, data); } }""",
    "net/minecraft/world/World": """import net.minecraft.block.entity.BlockEntity; import net.minecraft.entity.ItemEntity;
/** One cell with something in it, the one in front of the machine; every other cell has nothing. */
public class World { public int frontX, frontY, frontZ; public BlockEntity front; public boolean route, solid; public ItemEntity thrown;
  private boolean isFront(int x, int y, int z) { return x == frontX && y == frontY && z == frontZ; }
  public Object at(int x, int y, int z) { return isFront(x, y, z) ? front : null; }
  public boolean isBlockSolidOnSide(int x, int y, int z, int side) { return isFront(x, y, z) && solid; }
  public void addEntity(ItemEntity entity) { thrown = entity; } }""",
}
for name, body in stubs.items():
    put(out, name + ".java", f"package {name.rpartition('/')[0].replace('/', '.')};\n{body}\n")

for name in ("RegulatorRule", "DetectorRule"):
    put(out.parent, "rules/" + name + ".java", (here.parents[4] / "src/main/java/com/goodoldtimes/redpower/machine" / (name + ".java")).read_text())
