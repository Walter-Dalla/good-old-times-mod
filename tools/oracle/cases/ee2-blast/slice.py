#!/usr/bin/env python3
"""Cuts the nova and the combustion of the pack's Equivalent Exchange 2 out of .reference/ into a throwaway folder,
with stubs of the world, the blocks and the entities, so that Compare.java can run them beside BlastRule. Nothing of it
is kept. Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
ee = named / "EE2ClientV1.4.6.7/ee"
game = named / "minecraft-1.2.5-forge/net/minecraft"

for name in ["ExplosionNova", "Combustion"]:
    text = (ee / f"{name}.java").read_text()
    body = text[text.index(f"public class {name} {{"):]
    put(out, f"ee/{name}.java", "package ee;\nimport java.util.*; import net.minecraft.*;\n" + body)

base = (ee / "EEBase.java").read_text()
put(out, "ee/EEBase.java", "package ee;\nimport net.minecraft.*;\nclass EEBase {\n"
    + "\n".join(block(base, f"public static double player{axis}(") for axis in "XYZ") + "\n}\n")
put(out, "ee/EntityLootBall.java", """package ee;
import net.minecraft.*;
public class EntityLootBall extends Entity { public final ItemStack[] items;
  EntityLootBall(World world, double x, double y, double z, ItemStack[] items) { this.x = x; this.y = y; this.z = z; this.items = items; } }
""")

helper = (game / "util/math/MathHelper.java").read_text()
put(out, "net/minecraft/MathHelper.java", "package net.minecraft;\npublic class MathHelper {\n"
    + block(helper, "public static final float sqrt(double x)") + block(helper, "public static int floor(double x)") + "\n}\n")
position = (game / "util/math/BlockPos.java").read_text()
put(out, "net/minecraft/BlockPos.java", "package net.minecraft;\npublic class BlockPos { public final int x, y, z;\n"
    + "\n".join(block(position, head) for head in ["public BlockPos(int x", "public boolean equals(", "public int hashCode()"]) + "\n}\n")
entity = (game / "entity/Entity.java").read_text()
put(out, "net/minecraft/Entity.java", """package net.minecraft;
public class Entity { public double x, y, z, velocityX, velocityY, velocityZ, exposure; public int damage; public Box shape = new Box(this);
  public void takeDamage(DamageSource source, int amount) { damage += amount; }
""" + block(entity, "public double distanceTo(double x") + "\n}\n")

stubs = {
    "Box": "public record Box(Entity entity) { public static Box fromPool(double a, double b, double c, double d, double e, double f) { return null; } }",
    "Vec3d": "public record Vec3d(double x, double y, double z) { public static Vec3d fromPool(double x, double y, double z) { return new Vec3d(x, y, z); } }",
    "DamageSource": "public enum DamageSource { EXPLOSION_SCALED }",
    "PlayerEntity": "public class PlayerEntity extends Entity { }",
    "Item": "public record Item(int id, int max) { }",
    "ItemStack": """public class ItemStack { public final Item item; public int size; public ItemStack(Item item, int size) { this.item = item; this.size = size; }
  public ItemStack copy() { return new ItemStack(item, size); } public int getMaxSize() { return item.max(); }
  public boolean matchesItem(ItemStack o) { return item.equals(o.item); } public String toString() { return item.id() + "x" + size; } }""",
    "Block": """public class Block { public static final Block[] BY_ID = new Block[64]; public static final boolean[] IS_SOLID_RENDER = new boolean[64];
  public static Block FIRE; public final int id; public final float declared; public java.util.function.Supplier<java.util.List<ItemStack>> drops;
  public Block(int id, float declared) { this.id = id; this.declared = declared; BY_ID[id] = this; }
  public float getBlastResistance(Entity e) { return declared; } public void onExploded(World w, int x, int y, int z) { }
  public java.util.ArrayList<ItemStack> getBlockDropped(World w, int x, int y, int z, int metadata, int fortune) { return new java.util.ArrayList<>(w.drop(id)); } }""",
    "World": """public abstract class World { public java.util.Random random; public java.util.List<Entity> near = new java.util.ArrayList<>(); public Entity added;
  public final java.util.List<BlockPos> cleared = new java.util.ArrayList<>();
  public abstract int getBlock(int x, int y, int z); public abstract java.util.List<ItemStack> drop(int id);
  public int getBlockMetadata(int x, int y, int z) { return 0; }
  public void setBlock(int x, int y, int z, int id) { cleared.add(new BlockPos(x, y, z)); }
  public java.util.List<Entity> getEntities(Entity except, Box box) { return near.stream().filter(e -> e != except).toList(); }
  public float getBlockDensity(Vec3d from, Box box) { return (float) box.entity().exposure; }
  public void playSound(double x, double y, double z, String name, float volume, float pitch) { }
  public void addParticle(String name, double x, double y, double z, double a, double b, double c) { }
  public void addEntity(Entity e) { added = e; } }""",
}
for name, text in stubs.items():
    put(out, f"net/minecraft/{name}.java", f"package net.minecraft;\n{text}\n")
put(out, "ee/ISpecialResistance.java", """package ee;
import net.minecraft.*;
interface ISpecialResistance { float getSpecialExplosionResistance(World w, int x, int y, int z, double a, double b, double c, Entity e); }
""")
put(out, "ee/SpecialBlock.java", """package ee;
import net.minecraft.*;
/** A block that has another resistance in place. */
public class SpecialBlock extends Block implements ISpecialResistance { public final float inPlace;
  public SpecialBlock(int id, float declared, float inPlace) { super(id, declared); this.inPlace = inPlace; }
  public float getSpecialExplosionResistance(World w, int x, int y, int z, double a, double b, double c, Entity e) { return inPlace; } }
""")
