#!/usr/bin/env python3
"""Cuts the project table of RedPower 2 (refill, last use, shift-craft) and the 1.2.5 crafting slot out of
.reference/ into a throwaway folder, with stubs of the game classes they name, so that Compare.java can run them
beside BenchRefillRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
redpower = named / "RedPowerCore-2.0pr5b2/eloraam"
game = named / "minecraft-1.2.5-forge/net/minecraft"


def cut(path, heads):
    text = path.read_text()
    return "\n".join(block(text, head) for head in heads)


put(out, "eloraam/core/CoreLib.java", "package eloraam.core; import net.minecraft.item.ItemStack; public class CoreLib {\n"
    + cut(redpower / "core/CoreLib.java", ["public static int compareItemStack("]) + "\n}\n")
put(out, "eloraam/base/SlotCraftRefill.java", (redpower / "base/SlotCraftRefill.java").read_text())
put(out, "eloraam/base/InventorySubCraft.java", (redpower / "base/InventorySubCraft.java").read_text())
put(out, "eloraam/base/TileAdvBench.java", """package eloraam.base; import net.minecraft.item.ItemStack;
public class TileAdvBench implements net.minecraft.inventory.Inventory { public ItemStack[] contents = new ItemStack[27];
  public int getSize() { return 27; } void markDirty() { }
  public ItemStack getItem(int slot) { return contents[slot]; }
""" + cut(redpower / "base/TileAdvBench.java", ["public ItemStack removeItem(int slot, int amount)", "public void setItem(", "public int getMaxStackSize("]) + "\n}\n")
# The table's own slots are built by hand: the constructor of the original only sets their positions on the screen.
put(out, "eloraam/base/ContainerAdvBench.java", """package eloraam.base;
import eloraam.core.CoreLib; import net.minecraft.crafting.CraftingManager; import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.inventory.*; import net.minecraft.inventory.menu.InventoryMenu; import net.minecraft.inventory.slot.InventorySlot; import net.minecraft.item.ItemStack;
public class ContainerAdvBench extends InventoryMenu {
  public SlotCraftRefill slotCraft; public InventorySubCraft craftMatrix; public Inventory craftResult = new ResultInventory();
  public ContainerAdvBench(PlayerEntity player, TileAdvBench table) {
    craftMatrix = new InventorySubCraft(this, table);
    slotCraft = new SlotCraftRefill(player, craftMatrix, craftResult, table, this, 0, 0, 0);
    for (int i = 0; i < 28; i++) slots.add(null);
    for (int i = 0; i < 36; i++) slots.add(new InventorySlot(new ResultInventory(), 0, 0, 0));
    onContentsChanged(craftMatrix);
  }
  public void shiftCraft() { mergeCrafting(slotCraft, 28, 64); }
""" + cut(redpower / "base/ContainerAdvBench.java", ["public void onContentsChanged(", "protected boolean canFit(", "protected void fitItem(", "protected void mergeCrafting("]) + "\n}\n")

put(out, "net/minecraft/inventory/slot/CraftingResultSlot.java", """package net.minecraft.inventory.slot;
import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.inventory.Inventory; import net.minecraft.item.*;
import cpw.mods.fml.client.FMLClientHandler; import forge.ForgeHooks;
public class CraftingResultSlot extends InventorySlot {
  private final Inventory craftingInventory; private final PlayerEntity player; public int crafts;
  public CraftingResultSlot(PlayerEntity player, Inventory matrix, Inventory result, int slot, int x, int y) { super(result, slot, x, y); this.player = player; craftingInventory = matrix; }
  void checkAchievements(ItemStack item) { crafts++; }
""" + cut(game / "inventory/slot/CraftingResultSlot.java", ["public void onItemRemoved("]) + "\n}\n")
put(out, "net/minecraft/inventory/slot/InventorySlot.java", """package net.minecraft.inventory.slot; import net.minecraft.inventory.Inventory; import net.minecraft.item.ItemStack;
public class InventorySlot { final Inventory inventory; final int slot;
  public InventorySlot(Inventory inventory, int slot, int x, int y) { this.inventory = inventory; this.slot = slot; }
  public ItemStack getItem() { return inventory.getItem(slot); } public void setItem(ItemStack item) { inventory.setItem(slot, item); }
  public void markDirty() { } public void onItemRemoved(ItemStack item) { } }""")
put(out, "net/minecraft/inventory/menu/InventoryMenu.java", """package net.minecraft.inventory.menu; import net.minecraft.inventory.Inventory;
public abstract class InventoryMenu { public java.util.List<Object> slots = new java.util.ArrayList<>(); public abstract void onContentsChanged(Inventory inventory); }""")
put(out, "net/minecraft/inventory/Inventory.java", """package net.minecraft.inventory; import net.minecraft.item.ItemStack;
public interface Inventory { int getSize(); ItemStack getItem(int slot); void setItem(int slot, ItemStack item); ItemStack removeItem(int slot, int amount); }""")
put(out, "net/minecraft/inventory/ResultInventory.java", """package net.minecraft.inventory; import net.minecraft.item.ItemStack;
public class ResultInventory implements Inventory { ItemStack held; public int getSize() { return 1; } public ItemStack getItem(int slot) { return held; }
  public void setItem(int slot, ItemStack item) { held = item; } public ItemStack removeItem(int slot, int amount) { throw new UnsupportedOperationException(); } }""")
put(out, "net/minecraft/inventory/CraftingInventory.java", """package net.minecraft.inventory;
public abstract class CraftingInventory implements Inventory { public CraftingInventory(net.minecraft.inventory.menu.InventoryMenu menu, int width, int height) { } }""")
# What the grid makes is a function of what lies in each cell, never of how much: Compare sets it.
put(out, "net/minecraft/crafting/CraftingManager.java", """package net.minecraft.crafting; import net.minecraft.inventory.Inventory; import net.minecraft.item.ItemStack;
public class CraftingManager { public static java.util.function.Function<Inventory, ItemStack> recipes; private static final CraftingManager ONE = new CraftingManager();
  public static CraftingManager getInstance() { return ONE; } public ItemStack getResult(Inventory grid) { return recipes.apply(grid); } }""")
put(out, "net/minecraft/entity/mob/player/PlayerEntity.java", """package net.minecraft.entity.mob.player; import net.minecraft.item.ItemStack;
public class PlayerEntity { public boolean full; public final Bag inventory = new Bag(); public class Bag { public boolean addItem(ItemStack item) { return !full; } } public void dropItem(ItemStack item) { } }""")
put(out, "cpw/mods/fml/client/FMLClientHandler.java", """package cpw.mods.fml.client;
public class FMLClientHandler { public static FMLClientHandler instance() { return new FMLClientHandler(); } public void onItemCrafted(Object... of) { } }""")
put(out, "forge/ForgeHooks.java", "package forge; public class ForgeHooks { public static void onTakenFromCrafting(Object... of) { } }")
put(out, "net/minecraft/item/Item.java", """package net.minecraft.item;
public class Item { public static final Item[] BY_ID = new Item[32]; public final int id, stack, maxDamage; public final boolean kinds; final Item remainder;
  public Item(int id, int stack, int maxDamage, boolean kinds, Item remainder) { this.id = id; this.stack = stack; this.maxDamage = maxDamage; this.kinds = kinds; this.remainder = remainder; BY_ID[id] = this; }
  public boolean hasCustomData() { return kinds; } public int getMaxDamage() { return maxDamage; } public int getMaxStackSize() { return stack; }
  public Item getRecipeRemainder() { return remainder; } public boolean hasRecipeRemainder() { return remainder != null; } public boolean insertable(ItemStack stack) { return true; } }""")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
public class ItemStack { public final int id; public int size; public final int metadata;
  public ItemStack(int id, int size, int metadata) { this.id = id; this.size = size; this.metadata = metadata; } public ItemStack(Item item) { this(item.id, 1, 0); }
  public Item getItem() { return Item.BY_ID[id]; } public int getMetadata() { return metadata; } public ItemStack copy() { return new ItemStack(id, size, metadata); }
  public ItemStack split(int amount) { size -= amount; return new ItemStack(id, amount, metadata); }
""" + cut(game / "item/ItemStack.java", ["public int getMaxSize(", "public boolean isStackable(", "public boolean isDamageable(", "public boolean isDamaged("]) + "\n}\n")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
