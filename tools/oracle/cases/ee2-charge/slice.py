#!/usr/bin/env python3
"""Cuts the charge of Equivalent Exchange 2 (the key, the tick, the uncharge) out of .reference/ into a throwaway
folder, with stubs of the game classes it names and of those ChargeRule names, so that Compare.java can run one
beside the other. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

out = Path(sys.argv[2])
source = Path(sys.argv[1]) / "EE2ClientV1.4.6.7/ee"


def cut(file, heads):
    text = (source / file).read_text()
    return "\n".join(block(text, head) for head in heads)


# ---------- the original ----------
put(out, "ee/ItemModEE.java", """package ee;
import net.minecraft.item.*; import net.minecraft.nbt.NbtCompound;
public abstract class ItemModEE extends Item {
  protected ItemModEE(int i) { }
""" + cut("ItemModEE.java", ["public short getShort(", "public void setShort(", "public boolean getBoolean(", "public void setBoolean("]) + "\n}\n")
put(out, "ee/ItemEECharged.java", """package ee;
import net.minecraft.entity.Entity; import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
public abstract class ItemEECharged extends ItemModEE {
  protected int weaponDamage; private int maxCharge;
""" + cut("ItemEECharged.java", [
    "protected ItemEECharged(", "public int getMaxCharge(", "public void doChargeTick(", "public void doUncharge(",
    "public int chargeLevel(", "public int chargeTicks(", "public int chargeGoal(", "public void tick(",
    "public boolean canActivate()", "public boolean canActivate2()",
    "public boolean isActivated(ItemStack", "public boolean isActivated2(ItemStack"]) + "\n}\n")
put(out, "ee/EEBase.java", """package ee;
import net.minecraft.entity.mob.player.PlayerEntity; import net.minecraft.item.ItemStack; import net.minecraft.world.World;
public class EEBase {
  private static boolean hasOffensiveArmor(PlayerEntity p) { return false; }
  private static int getPlayerToggleCooldown(PlayerEntity p) { return 0; }
  private static void setPlayerToggleCooldown(PlayerEntity p, int i) { }
  private static void updatePlayerArmorOffensive(PlayerEntity p, boolean b) { }
""" + cut("EEBase.java", ["public static void doCharge("]) + "\n}\n")
put(out, "ee/EEProxy.java", """package ee;
import net.minecraft.entity.mob.player.PlayerEntity;
public class EEProxy {
  public static String sound; public static float volume, pitch;
  public static void playSoundAtPlayer(String s, PlayerEntity p, float v, float f) { sound = s; volume = v; pitch = f; }
}""")

# ---------- what the original names of the game ----------
put(out, "net/minecraft/world/World.java", "package net.minecraft.world; public class World { }")
put(out, "net/minecraft/entity/Entity.java", "package net.minecraft.entity; public class Entity { }")
put(out, "net/minecraft/entity/mob/player/PlayerEntity.java", """package net.minecraft.entity.mob.player;
public class PlayerEntity extends net.minecraft.entity.Entity {
  public net.minecraft.item.ItemStack held; public boolean sneaking;
  public net.minecraft.item.ItemStack getItemInHand() { return held; }
  public boolean isSneaking() { return sneaking; }
}""")
put(out, "net/minecraft/item/Item.java", """package net.minecraft.item;
public class Item {
  protected int maxStackSize; private int maxDamage;
  public Item setMaxDamage(int d) { maxDamage = d; return this; }
  public int getMaxDamage() { return maxDamage; }
}""")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
public class ItemStack {
  public net.minecraft.nbt.NbtCompound nbt; private final Item item; private int damage;
  public ItemStack(Item item) { this.item = item; }
  public Item getItem() { return item; }
  public void setNbt(net.minecraft.nbt.NbtCompound n) { nbt = n; }
  public int getMaxDamage() { return item.getMaxDamage(); }
  public int getMetadata() { return damage; }
  public void setDamage(int d) { damage = d; }
}""")
put(out, "net/minecraft/nbt/NbtCompound.java", """package net.minecraft.nbt;
public class NbtCompound {
  private final java.util.Map<String, Object> values = new java.util.HashMap<>();
  public boolean contains(String k) { return values.containsKey(k); }
  public void putShort(String k, short v) { values.put(k, v); }
  public short getShort(String k) { return (Short) values.getOrDefault(k, (short) 0); }
  public void putBoolean(String k, boolean v) { values.put(k, v); }
  public boolean getBoolean(String k) { return (Boolean) values.getOrDefault(k, false); }
}""")

# ---------- what ChargeRule names ----------
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
put(out, "net/minecraft/core/component/DataComponentType.java",
    "package net.minecraft.core.component; public class DataComponentType<T> { }")
put(out, "net/minecraft/world/item/ItemStack.java", """package net.minecraft.world.item;
import net.minecraft.core.component.DataComponentType;
public class ItemStack {
  private final java.util.Map<DataComponentType<?>, Object> values = new java.util.HashMap<>();
  @SuppressWarnings("unchecked") public <T> T getOrDefault(DataComponentType<T> t, T d) { return (T) values.getOrDefault(t, d); }
  @SuppressWarnings("unchecked") public <T> T set(DataComponentType<T> t, T v) { return (T) values.put(t, v); }
  @SuppressWarnings("unchecked") public <T> T remove(DataComponentType<T> t) { return (T) values.remove(t); }
}""")
put(out, "com/goodoldtimes/ee2/Ee2Components.java", """package com.goodoldtimes.ee2;
import net.minecraft.core.component.DataComponentType;
public class Ee2Components {
  public static final DataComponentType<Integer> CHARGE = new DataComponentType<>(), CHARGE_GOAL = new DataComponentType<>(),
      CHARGE_TICKS = new DataComponentType<>();
}""")
