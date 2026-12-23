#!/usr/bin/env python3
"""Cuts the armour step of the pack's Forge out of .reference/ into a throwaway folder, with stubs of the game
classes it names, so that Compare.java can run it beside ArmorRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

out = Path(sys.argv[2])
text = (Path(sys.argv[1]) / "minecraft-1.2.5-forge/forge/ArmorProperties.java").read_text()
fields = text[text.index("public int Priority"):text.index("private static final boolean DEBUG")]
heads = ["public ArmorProperties(", "public static int ApplyArmor(", "private static void StandardizeList(",
         "public int compareTo(", "public ArmorProperties copy("]

body = "\n".join(block(text, h) for h in heads)
# On some suits the original never ends (two or more pieces of a priority above another one, the last of them
# just past its limit): its loop gets a count, so that the comparison can leave those suits out.
loop = "for (int x = 0; x < armor.length; x++) {"
assert body.count(loop) == 1
body = body.replace(loop, "int steps = 0;\n" + loop + ' if (++steps > 1000) throw new Endless();')

put(out, "forge/ArmorProperties.java", """package forge;
import java.util.*; import net.minecraft.entity.damage.DamageSource; import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.item.*;
public class ArmorProperties implements Comparable<ArmorProperties> {
  public static class Endless extends RuntimeException { }
""" + fields + body + "\n}\n")
put(out, "forge/ISpecialArmor.java", """package forge;
import net.minecraft.entity.damage.DamageSource; import net.minecraft.entity.mob.MobEntity; import net.minecraft.item.ItemStack;
public interface ISpecialArmor {
  ArmorProperties getProperties(MobEntity e, ItemStack s, DamageSource d, double damage, int slot);
  void damageArmor(MobEntity e, ItemStack s, DamageSource d, int damage, int slot);
}""")
put(out, "net/minecraft/entity/damage/DamageSource.java",
    "package net.minecraft.entity.damage; public class DamageSource { public boolean bypassesArmor() { return false; } }")
put(out, "net/minecraft/entity/mob/MobEntity.java", "package net.minecraft.entity.mob; public class MobEntity { public int residualDamage; }")
put(out, "net/minecraft/entity/mob/player/PlayerEntity.java",
    "package net.minecraft.entity.mob.player; public class PlayerEntity extends net.minecraft.entity.mob.MobEntity { }")
put(out, "net/minecraft/item/Item.java", "package net.minecraft.item; public class Item { }")
put(out, "net/minecraft/item/ArmorItem.java",
    "package net.minecraft.item; public class ArmorItem extends Item { public int protection; public int getMaxDamage() { return 0; } }")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
import net.minecraft.entity.mob.MobEntity; import net.minecraft.entity.mob.player.PlayerEntity;
public class ItemStack {
  public int size = 1; private final Item item;
  public ItemStack(Item item) { this.item = item; }
  public Item getItem() { return item; }
  public int getMetadata() { return 0; }
  public void takeDamageAndBreak(int damage, MobEntity e) { }
  public void onRemoved(PlayerEntity p) { }
}""")
