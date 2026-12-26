#!/usr/bin/env python3
"""Takes the renderers of RedPower 2's tubes and of the items in them, and the context they draw through, out of .reference/
into a throwaway folder, with a tesselator that writes down each quad instead of drawing it, so that Compare.java can run
them beside TubeShape. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
machine = named / "RedPowerMachine-2.0pr5b2/eloraam/machine"

for name in ("RenderContext", "RenderCovers", "RenderCustomBlock", "MathLib", "Matrix3", "Quat", "Vector3", "TexVertex", "WorldCoord"):
    put(out, f"eloraam/core/{name}.java", (core / f"{name}.java").read_text())
for name in ("RenderTube", "RenderRedstoneTube", "TileTubeRenderer"):
    put(out, f"eloraam/machine/{name}.java", (machine / f"{name}.java").read_text())

put(out, "net/minecraft/client/render/vertex/Tesselator.java", """package net.minecraft.client.render.vertex;
import java.util.*;
public class Tesselator {
  /** The file and four corners: x, y, z, u, v; and the colour. */
  public record Quad(String file, double[][] corners, float[] colour) { }
  public static final Tesselator INSTANCE = new Tesselator();
  public final List<Quad> quads = new ArrayList<>();
  public String file = ""; private float[] colour; private final List<double[]> pending = new ArrayList<>();
  public void color(float r, float g, float b) { colour = new float[] {r, g, b}; }
  public void color(float r, float g, float b, float a) { throw new IllegalStateException(); }
  public void brightness(int b) { } public void normal(float x, float y, float z) { }
  public void begin() { } public void end() { }
  public void vertex(double x, double y, double z) { throw new IllegalStateException(); }
  public void vertex(double x, double y, double z, double u, double v) {
    pending.add(new double[] {x, y, z, u, v});
    if (pending.size() == 4) { quads.add(new Quad(file, pending.toArray(new double[0][]), colour)); pending.clear(); }
  }
}""")
put(out, "forge/MinecraftForgeClient.java", """package forge;
import net.minecraft.client.render.vertex.Tesselator;
public class MinecraftForgeClient {
  public static void bindTexture(String f) { Tesselator.INSTANCE.file = f; }
  public static void unbindTexture() { Tesselator.INSTANCE.file = ""; }
}""")
put(out, "eloraam/core/RenderLib.java", """package eloraam.core;
public class RenderLib { public static void setRedPowerTexture() { } public static void setDefaultTexture() { } }""")
put(out, "eloraam/core/CoverLib.java", """package eloraam.core;
public class CoverLib { public static int[][] coverTextures = new int[1][6]; public static String[] coverTextureFiles = new String[1]; }""")
put(out, "eloraam/core/CoverRenderer.java", """package eloraam.core;
public class CoverRenderer { CoverRenderer(RenderContext c) { } void render(int uc, short[] covs) { throw new IllegalStateException(); } }""")
put(out, "eloraam/core/CoreLib.java", """package eloraam.core;
public class CoreLib { public static Object getTileEntity(net.minecraft.world.WorldView w, int i, int j, int k, Class<?> c) { return w.getBlockEntity(i, j, k); } }""")
put(out, "eloraam/core/RenderModel.java", """package eloraam.core;
public class RenderModel { public Vector3[] vertexList; public TexVertex[][] texList; public int[][][] groups; }""")
put(out, "eloraam/core/TubeLib.java", """package eloraam.core;
public class TubeLib {
  public static int joined;
  public static int getConnections(net.minecraft.world.WorldView w, int i, int j, int k) { return joined; }
}""")
put(out, "eloraam/core/TubeItem.java", """package eloraam.core;
public class TubeItem { public short progress; public byte side, color; public boolean scheduled; public net.minecraft.item.ItemStack item; }""")
put(out, "eloraam/core/TubeFlow.java", """package eloraam.core;
public class TubeFlow { public java.util.LinkedList<TubeItem> contents = new java.util.LinkedList<>(); }""")
put(out, "eloraam/core/ITubeFlow.java", "package eloraam.core;\npublic interface ITubeFlow { TubeFlow getTubeFlow(); }")
put(out, "eloraam/machine/TileTube.java", """package eloraam.machine;
public class TileTube extends net.minecraft.block.entity.BlockEntity implements eloraam.core.ITubeFlow {
  public int CoverSides; public short[] Covers; public byte paintColor; public eloraam.core.TubeFlow flow = new eloraam.core.TubeFlow();
  public eloraam.core.TubeFlow getTubeFlow() { return flow; }
}""")
put(out, "eloraam/machine/TileRedstoneTube.java", """package eloraam.machine;
public class TileRedstoneTube extends TileTube { public short PowerState; public int wired; public int getConnectionMask() { return wired << 24; } }""")
put(out, "net/minecraft/block/entity/BlockEntity.java",
    "package net.minecraft.block.entity;\npublic class BlockEntity { public net.minecraft.world.World world; public int x, y, z; }")
put(out, "net/minecraft/block/Block.java", """package net.minecraft.block;
import net.minecraft.world.WorldView;
public class Block {
  public static Block[] BY_ID = new Block[1]; public static boolean[] IS_TRANSLUCENT = new boolean[1];
  public float getAmbientOcclusionLight(WorldView w, int i, int j, int k) { return 1; }
  public int getLightColor(WorldView w, int i, int j, int k) { return 0; }
  public float getBrightness(WorldView w, int i, int j, int k) { return 1; }
  public void resetShape() { }
}""")
put(out, "net/minecraft/world/WorldView.java", """package net.minecraft.world;
public interface WorldView { int getBlock(int i, int j, int k); net.minecraft.block.entity.BlockEntity getBlockEntity(int i, int j, int k); }""")
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
public class World implements WorldView {
  public net.minecraft.block.entity.BlockEntity tile;
  public int getBlock(int i, int j, int k) { return 0; }
  public net.minecraft.block.entity.BlockEntity getBlockEntity(int i, int j, int k) { return tile; }
  public int getLightColor(int i, int j, int k, int least) { return 0; }
}""")
put(out, "net/minecraft/client/Minecraft.java", "package net.minecraft.client;\npublic class Minecraft { public static boolean isAmbientOcclusionEnabled() { return false; } }")
put(out, "net/minecraft/client/render/block/BlockRenderer.java",
    "package net.minecraft.client.render.block;\npublic class BlockRenderer { public int forcedSprite = -1; }")
put(out, "net/minecraft/client/render/block/entity/BlockEntityRenderer.java", """package net.minecraft.client.render.block.entity;
public abstract class BlockEntityRenderer {
  public abstract void render(net.minecraft.block.entity.BlockEntity e, double x, double y, double z, float t);
  protected void bindTexture(String f) { net.minecraft.client.render.vertex.Tesselator.INSTANCE.file = f; }
}""")
put(out, "net/minecraft/item/ItemStack.java", "package net.minecraft.item;\npublic class ItemStack { public int id; }")
put(out, "net/minecraft/entity/ItemEntity.java", """package net.minecraft.entity;
public class ItemEntity {
  public net.minecraft.world.World world; public net.minecraft.item.ItemStack item; public float bobOffset, eyeHeight = 0.125F;
  public ItemEntity(net.minecraft.world.World w) { } public void setPosition(double x, double y, double z) { }
}""")
put(out, "net/minecraft/client/render/entity/ItemRenderer.java", """package net.minecraft.client.render.entity;
/** Writes down where each item is drawn. */
public class ItemRenderer {
  public final java.util.List<double[]> places = new java.util.ArrayList<>();
  public void render(net.minecraft.entity.ItemEntity e, double x, double y, double z, float yaw, float t) { places.add(new double[] {x, y, z}); }
}""")
put(out, "net/minecraft/client/render/entity/EntityRenderDispatcher.java", """package net.minecraft.client.render.entity;
public class EntityRenderDispatcher {
  public static final EntityRenderDispatcher INSTANCE = new EntityRenderDispatcher(); private final ItemRenderer items = new ItemRenderer();
  public Object getRenderer(Class<?> c) { return items; }
}""")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
