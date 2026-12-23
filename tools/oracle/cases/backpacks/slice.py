#!/usr/bin/env python3
"""Cuts the backpack rules of the pack's Forestry out of .reference/ into a throwaway folder, with stubs of the
classes they name, so that Compare.java can run them beside BackpackRule and ResupplyRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

forestry = Path(sys.argv[1]) / "forestry-client-A-1.4.4.5-FTB/forestry"
out = Path(sys.argv[2])


def swap(text, old, new):
    """Replaces a text that must be there exactly once."""
    assert text.count(old) == 1, old
    return text.replace(old, new)


for path in ["PickupHandler.java", "storage/ResupplyHandler.java", "storage/BackpackMode.java"]:
    put(out, "forestry/" + path, (forestry / path).read_text())

text = (forestry / "storage/ItemBackpack.java").read_text()
bag = "\n".join(block(text, head) for head in [
    "public ItemStack startUsing(", "public boolean onItemUseFirst(", "private void tryChestTransfer(",
    "private void tryChestReceive(", "public BackpackMode getMode(", "public ItemStack[] getBackpacksInInventory(",
    "public ItemStack tryStowing("])
# The decompiler lost the element type.
bag = swap(bag, "ArrayList bags = new ArrayList();", "ArrayList<ItemStack> bags = new ArrayList<>();")
inventory = "\n".join(block(text[text.index("class BackpackInventory "):], head) for head in [
    "public ItemStack removeItem(", "public void setItem(", "public ItemStack getItem(", "public int getSize("])
put(out, "forestry/storage/ItemBackpack.java", """package forestry.storage;
import forestry.*; import forestry.apiculture.MachineApiaristChest; import forestry.config.ForestryItem; import forestry.utils.Utils;
import java.util.*; import net.minecraft.block.entity.*; import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.inventory.Inventory; import net.minecraft.item.ItemStack; import net.minecraft.world.*;
public class ItemBackpack {
  public final int kind, slots; public final Set<Integer> valid;
  public ItemBackpack(int kind, int slots, Set<Integer> valid) { this.kind = kind; this.slots = slots; this.valid = valid; }
  public int getBackpackSize() { return slots; }
  public boolean isValidItem(ItemStack stack) { return valid.contains(stack.id); }
  public boolean isBackpack(ItemStack stack) { return stack != null && stack.getItem() != null && stack.getItem().kind == kind; }
  public void openGui(PlayerEntity player, ItemStack stack) { }
  protected HitResult getPlayerTarget(World world, PlayerEntity player, boolean flag) { return new HitResult(); }
""" + bag + """
  /** Works on a copy of the contents, as the original does with the saved data: only save() keeps a change. */
  public static class BackpackInventory implements Inventory {
    private final ItemStack parent; private final ItemStack[] inventoryStacks;
    public BackpackInventory(int slots, ItemStack parent) { this.parent = parent; inventoryStacks = copy(parent.contents); }
    private static ItemStack[] copy(ItemStack[] from) {
      return Arrays.stream(from).map(s -> s == null ? null : s.copy()).toArray(ItemStack[]::new);
    }
    void save() { parent.contents = copy(inventoryStacks); }
    void onGuiClosed(PlayerEntity player) { save(); }
""" + inventory + "\n  }\n}\n")

stubs = {
    "forge/IPickupHandler": "public interface IPickupHandler { }",
    "forestry/Proxy": "public class Proxy { public static boolean isMultiplayerWorld() { return false; } }",
    "forestry/TileMachine": "public class TileMachine extends net.minecraft.block.entity.Chests { public Object machine; public TileMachine(int n) { super(n); } }",
    "forestry/apiculture/MachineApiaristChest": "public class MachineApiaristChest { }",
    "forestry/apiculture/ContainerApiaristInventory": "public class ContainerApiaristInventory { }",
    "forestry/apiculture/ItemBeeGE": "public class ItemBeeGE { public static int bee; public static boolean isBee(net.minecraft.item.ItemStack s) { return s.id == bee; } }",
    "forestry/config/AchievementManager": "public class AchievementManager { public static void itemPickup(Object player, Object stack) { } }",
    "forestry/config/ForestryItem": "public class ForestryItem { public static Object minerBackpack, diggerBackpack, foresterBackpack, hunterBackpack, adventurerBackpack, builderBackpack, apiaristBackpack; }",
    "forestry/storage/ContainerBackpack": "public class ContainerBackpack { }",
    # A double chest is one inventory here; which half comes first is the caller's.
    "forestry/utils/Utils": "import net.minecraft.inventory.Inventory; public class Utils { public static Inventory getChest(Inventory chest) { return chest; } }",
    "net/minecraft/block/entity/BlockEntity": "public class BlockEntity { }",
    "net/minecraft/block/entity/Chests": """import net.minecraft.item.ItemStack;
/** Any block with an inventory. */
public class Chests extends BlockEntity implements net.minecraft.inventory.Inventory {
  public final ItemStack[] items; public Chests(int n) { items = new ItemStack[n]; }
  public int getSize() { return items.length; } public ItemStack getItem(int i) { return items[i]; }
  public void setItem(int i, ItemStack s) { items[i] = s; }
  public ItemStack removeItem(int i, int n) {
    ItemStack s = items[i]; if (s == null) return null;
    if (s.size <= n) items[i] = null; else s.size -= n;
    return s;
  }
}""",
    "net/minecraft/block/entity/ChestBlockEntity": "public class ChestBlockEntity extends Chests { public ChestBlockEntity(int n) { super(n); } }",
    "net/minecraft/entity/ItemEntity": "public class ItemEntity { public net.minecraft.item.ItemStack item; }",
    "net/minecraft/entity/mob/player/PlayerEntity": """public class PlayerEntity { public final PlayerInventory inventory = new PlayerInventory(); public Object menu;
  public boolean isSneaking() { return true; } }""",
    "net/minecraft/entity/mob/player/PlayerInventory": """import net.minecraft.item.ItemStack;
public class PlayerInventory { public ItemStack[] items = new ItemStack[36], armor = new ItemStack[4];
  public int getSize() { return 40; } public ItemStack getItem(int i) { return i < 36 ? items[i] : armor[i - 36]; } }""",
    "net/minecraft/inventory/Inventory": """import net.minecraft.item.ItemStack;
public interface Inventory { int getSize(); ItemStack getItem(int i); void setItem(int i, ItemStack s); ItemStack removeItem(int i, int n); }""",
    "net/minecraft/item/ItemStack": """public class ItemStack {
  public int id, size, max, damage; public forestry.storage.ItemBackpack item; public ItemStack[] contents;
  public ItemStack(int id, int size, int max) { this.id = id; this.size = size; this.max = max; }
  public forestry.storage.ItemBackpack getItem() { return item; }
  public int getMetadata() { return damage; } public void setDamage(int d) { damage = d; } public int getMaxSize() { return max; }
  public boolean matchesItem(ItemStack o) { return id == o.id && damage == o.damage; }
  public ItemStack copy() { return new ItemStack(id, size, max); }
  public ItemStack split(int n) { size -= n; return new ItemStack(id, n, max); }
}""",
    "net/minecraft/world/World": "public class World { public net.minecraft.block.entity.BlockEntity target; public net.minecraft.block.entity.BlockEntity getBlockEntity(int x, int y, int z) { return target; } }",
    "net/minecraft/world/HitResult": "public class HitResult { public int x, y, z; public HitResult__Type type = HitResult__Type.BLOCK; }",
    "net/minecraft/world/HitResult__Type": "public enum HitResult__Type { BLOCK }",
}
for name, body in stubs.items():
    put(out, name + ".java", f"package {name.rpartition('/')[0].replace('/', '.')};\n{body}\n")
