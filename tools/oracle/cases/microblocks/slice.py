#!/usr/bin/env python3
"""Cuts the pure methods of the original CoverLib out of .reference/ into a throwaway folder, with stubs of
the game classes they name, so that Compare.java can run them beside Micro. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

src, out = Path(sys.argv[1]) / "RedPowerCore-2.0pr5b2", Path(sys.argv[2])
text = (src / "eloraam/core/CoverLib.java").read_text()

heads = ["public static int damageToCoverData(", "public static int damageToCoverValue(", "public static int coverValueToDamage(",
         "public static int cornerToCoverMask(", "public static int coverToCornerMask(", "public static int coverToStripMask(",
         "public static int stripToCornerMask(", "public static int stripToCoverMask(", "public static float getThickness(",
         "public static int getThicknessQuanta(", "public static boolean checkPlacement(", "private static int extractCoverSide(",
         "private static void stepDir(", "private static boolean isClickOutside(", "public static HitResult getPlacement(",
         "private static class PlacementValidator "]
body = "\n".join(block(text, h) for h in heads)
put(out, "eloraam/core/CoverLib.java", """package eloraam.core;
import net.minecraft.block.Block; import net.minecraft.item.ItemStack; import net.minecraft.world.*;
public class CoverLib {
  public static Block blockCoverPlate = new Block(999);
  public static Integer getMaterial(ItemStack s) { return s.id < 900 ? s.id : null; }
  public static int getHardness(int n) { return n % 3; }
  public static ItemStack getItemStack(int n) { return new ItemStack(n, 1, 0); }
  public static java.util.function.BiPredicate<HitResult, Integer> can;
  private static boolean canAddCover(World w, HitResult m, int item) { return can.test(m, item); }
""" + body + "\n}\n")
put(out, "eloraam/core/CoverRecipe.java", (src / "eloraam/core/CoverRecipe.java").read_text().replace("private ItemStack findResult", "public ItemStack findResult"))
put(out, "eloraam/base/ItemHandsaw.java", "package eloraam.base; public class ItemHandsaw extends net.minecraft.item.Item { public int s; public ItemHandsaw(int s){this.s=s;} public int getSharpness(){return s;} }")
put(out, "net/minecraft/item/Item.java", "package net.minecraft.item; public class Item { }")
put(out, "net/minecraft/item/ItemStack.java", """package net.minecraft.item;
public class ItemStack { public int id, size, md; public Item item = new Item();
 public ItemStack(int id,int n,int md){this.id=id;size=n;this.md=md;} public ItemStack(net.minecraft.block.Block b,int n,int md){this(b.id,n,md);}
 public int getMetadata(){return md;} public Item getItem(){return item;} public ItemStack copy(){return new ItemStack(id,size,md);} }""")
put(out, "net/minecraft/block/Block.java", "package net.minecraft.block; public class Block { public int id; public Block(int i){id=i;} }")
put(out, "net/minecraft/crafting/recipe/Recipe.java", "package net.minecraft.crafting.recipe; public interface Recipe { }")
put(out, "net/minecraft/inventory/CraftingInventory.java", """package net.minecraft.inventory; import net.minecraft.item.ItemStack;
public class CraftingInventory { public ItemStack[] g = new ItemStack[9]; public ItemStack getItem(int c,int r){return g[c+r*3];} }""")
put(out, "net/minecraft/world/World.java", "package net.minecraft.world; public class World { }")
put(out, "net/minecraft/util/math/Vec3d.java", "package net.minecraft.util.math; public class Vec3d { public double x,y,z; public Vec3d(double a,double b,double c){x=a;y=b;z=c;} }")
put(out, "net/minecraft/world/HitResult.java", """package net.minecraft.world; import net.minecraft.util.math.Vec3d;
public class HitResult { public int x,y,z,face,subHit=-1; public Vec3d facePos;
 public HitResult(int x,int y,int z,int f,Vec3d p){this.x=x;this.y=y;this.z=z;face=f;facePos=p;} }""")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
