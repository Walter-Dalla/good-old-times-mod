#!/usr/bin/env python3
"""Cuts the tubes of RedPower 2 (the search, the joined sides, the flow, the tube itself and the filling of an inventory)
out of .reference/ into a throwaway folder, over small stubs of the game, so that Compare.java can run them beside
TubeRouter and TubeFlow. Nothing is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
machine = named / "RedPowerMachine-2.0pr5b2/eloraam/machine"


def cut(text, *heads):
    """The text without the methods or classes of these heads, each of which must be there once."""
    for head in heads:
        if text.count(head) != 1:
            sys.exit("slice.py: not once: " + head)
        text = text.replace(block(text, head), "")
    return text


def methods(path, *heads):
    text = path.read_text()
    for head in heads:
        if text.count(head) != 1:
            sys.exit("slice.py: not once in %s: %s" % (path.name, head))
    return "\n".join(block(text, head) for head in heads)


def change(text, *changes):
    for old, new in changes:
        if text.count(old) != 1:
            sys.exit("slice.py: not once: " + old)
        text = text.replace(old, new)
    return text


# ---- the original ----
for name in ("ITubeConnectable", "ITubeFlow", "WorldCoord"):
    put(out, "eloraam/core/%s.java" % name, (core / (name + ".java")).read_text())
put(out, "eloraam/core/TubeLib.java",
    cut((core / "TubeLib.java").read_text(), "public static class InRouteFinder extends TubeLib.RouteFinder "))
# The decompiled lists lost what they hold; the loops over them do not compile without it.
put(out, "eloraam/core/TubeFlow.java",
    change(cut((core / "TubeFlow.java").read_text(), "public void readFromNBT(", "public void writeToNBT("),
           ("LinkedList contents = new LinkedList()", "LinkedList<TubeItem> contents = new LinkedList<>()"),
           ("ArrayList tir = new ArrayList()", "ArrayList<TubeItem> tir = new ArrayList<>()")))
put(out, "eloraam/core/TubeItem.java",
    cut((core / "TubeItem.java").read_text(), "public void readFromNBT(", "public void writeToNBT(", "public static TubeItem newFromNBT(",
        "public void readFromPacket(", "public void writeToPacket(", "public static TubeItem newFromPacket("))
put(out, "eloraam/core/MachineLib.java", """package eloraam.core;
import forge.ISidedInventory;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
public class MachineLib {
%s
}
""" % methods(core / "MachineLib.java", "public static Inventory getInventory(", "public static boolean addToInventoryCore(World ",
              "public static boolean addToInventoryCore(Inventory ", "public static boolean addToInventory(",
              "public static boolean canAddToInventory(", "public static void ejectItem("))
put(out, "eloraam/core/CoreLib.java", """package eloraam.core;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.*;
public class CoreLib {
%s
public static void dropItem(World world, int i, int j, int k, ItemStack ist) { world.dropped.add(ist); }
}
""" % methods(core / "CoreLib.java", "public static Object getTileEntity(WorldView iba, int i,",
              "public static Object getTileEntity(WorldView iba, WorldCoord wc,"))
tube = (machine / "TileTube.java").read_text()
fields = tube[tube.index("TubeFlow flow = new TubeFlow() {"):tube.index("public int getTubeConnectableSides()")]
put(out, "eloraam/machine/TileTube.java", """package eloraam.machine;
import eloraam.core.*;
import eloraam.core.TubeFlow.TubeScheduleContext;
import net.minecraft.block.entity.BlockEntity;
public class TileTube extends TileCovered implements ITubeFlow {
%s
%s
}
""" % (fields, methods(machine / "TileTube.java", "public int getTubeConnectableSides(", "public int getTubeConClass(",
                       "public boolean canRouteItems(", "public boolean tubeItemEnter(", "public boolean tubeItemCanEnter(",
                       "public int tubeWeight(", "public void addTubeItem(", "public TubeFlow getTubeFlow(", "public void n_(")))
put(out, "eloraam/machine/TileRestrictTube.java", "package eloraam.machine; public class TileRestrictTube extends TileTube {\n%s\n}\n"
    % methods(machine / "TileRestrictTube.java", "public int tubeWeight("))

# ---- the game ----
for name in ("NbtCompound", "NbtList"):
    put(out, "net/minecraft/nbt/%s.java" % name, "package net.minecraft.nbt; public class %s { }" % name)
put(out, "net/minecraft/item/Item.java", "package net.minecraft.item; public class Item { }")
put(out, "eloraam/core/TileCovered.java", """package eloraam.core;
/** The original names of its world and place are those of the game then: i, j, k, l. */
public class TileCovered extends net.minecraft.block.entity.BlockEntity {
public net.minecraft.world.World i; public int j, k, l, CoverSides; public short[] Covers = new short[29];
public void place(net.minecraft.world.World w, int x, int y, int z) { super.place(w, x, y, z); i = w; j = x; k = y; l = z; }
public void dirtyBlock() { } protected void sendItemUpdate() { }
}""")
put(out, "eloraam/core/CoreProxy.java", """package eloraam.core; public class CoreProxy {
public static boolean isClient(net.minecraft.world.World w) { return false; } public static boolean isServer() { return true; } }""")
put(out, "net/minecraft/world/WorldView.java", """package net.minecraft.world;
public interface WorldView { net.minecraft.block.entity.BlockEntity getBlockEntity(int x, int y, int z); }""")
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
import java.util.*;
import net.minecraft.block.entity.BlockEntity;
public class World implements WorldView {
public final Map<List<Integer>, BlockEntity> cells = new LinkedHashMap<>();
public final List<net.minecraft.entity.ItemEntity> thrown = new ArrayList<>(); public final List<net.minecraft.item.ItemStack> dropped = new ArrayList<>();
public BlockEntity getBlockEntity(int x, int y, int z) { return cells.get(List.of(x, y, z)); }
public void put(int x, int y, int z, BlockEntity te) { cells.put(List.of(x, y, z), te); te.place(this, x, y, z); }
public boolean addEntity(net.minecraft.entity.ItemEntity e) { return thrown.add(e); }
}""")
put(out, "net/minecraft/block/entity/BlockEntity.java", """package net.minecraft.block.entity;
public class BlockEntity { public net.minecraft.world.World world; public int x, y, z;
public void place(net.minecraft.world.World w, int x, int y, int z) { world = w; this.x = x; this.y = y; this.z = z; } }""")
put(out, "net/minecraft/block/entity/ChestBlockEntity.java", """package net.minecraft.block.entity;
/** Large chests are the world's business, not the rule's: none is ever placed. */
public abstract class ChestBlockEntity extends BlockEntity implements net.minecraft.inventory.Inventory { }""")
put(out, "net/minecraft/inventory/Inventory.java", """package net.minecraft.inventory;
import net.minecraft.item.ItemStack;
public interface Inventory { int getSize(); ItemStack getItem(int n); void setItem(int n, ItemStack s); int getMaxStackSize(); }""")
put(out, "net/minecraft/inventory/DoubleInventory.java", """package net.minecraft.inventory;
import net.minecraft.item.ItemStack;
public class DoubleInventory implements Inventory { public DoubleInventory(String n, Inventory a, Inventory b) { throw new AssertionError("large chest"); }
public int getSize() { return 0; } public ItemStack getItem(int n) { return null; } public void setItem(int n, ItemStack s) { } public int getMaxStackSize() { return 0; } }""")
put(out, "forge/ISidedInventory.java", """package forge;
public interface ISidedInventory extends net.minecraft.inventory.Inventory { int getStartInventorySide(int i); int getSizeInventorySide(int i); }""")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
public class ItemStack { public static final int MAX = 64; public final int id; public int size;
public ItemStack(int id, int size) { this.id = id; this.size = size; }
public boolean matchesItem(ItemStack o) { return id == o.id; } public int getMaxSize() { return MAX; }
public ItemStack split(int n) { size -= n; return new ItemStack(id, n); } public ItemStack copy() { return new ItemStack(id, size); }
public String toString() { return size + "x" + id; } }""")
put(out, "net/minecraft/entity/ItemEntity.java", """package net.minecraft.entity;
public class ItemEntity { public final double x, y, z; public final net.minecraft.item.ItemStack item; public double velocityX, velocityY, velocityZ; public int pickUpDelay;
public ItemEntity(net.minecraft.world.World w, double x, double y, double z, net.minecraft.item.ItemStack s) { this.x = x; this.y = y; this.z = z; item = s; }
public String toString() { return item + "@" + x + "," + y + "," + z + "^" + velocityX + "," + velocityY + "," + velocityZ; } }""")
