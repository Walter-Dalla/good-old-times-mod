#!/usr/bin/env python3
"""Takes the wire renderers of RedPower 2, the one of the ribbon cable too, and the context they draw through out of .reference/ into a throwaway
folder, with a tesselator that writes down each quad instead of drawing it, so that Compare.java can run them beside
WireGeometry. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
wiring = named / "RedPowerWiring-2.0pr5b2/eloraam/wiring"

for name in ("RenderContext", "RenderCovers", "RenderCustomBlock", "MathLib", "Matrix3", "Quat", "Vector3", "TexVertex"):
    put(out, f"eloraam/core/{name}.java", (core / f"{name}.java").read_text())
put(out, "eloraam/wiring/RenderWiring.java", (wiring / "RenderWiring.java").read_text())
# The decompiler gave two variables of one method the same name: the second one, of the column items, takes another.
before, head, after = (wiring / "RenderRedwire.java").read_text().rpartition("float th;")
put(out, "eloraam/wiring/RenderRedwire.java", before + "float thick;" + re.sub(r"\bth\b", "thick", after))
put(out, "eloraam/control/RenderRibbon.java", (named / "RedPowerControl-2.0pr5b2/eloraam/control/RenderRibbon.java").read_text())
put(out, "eloraam/core/RedPowerLib.java", "package eloraam.core;\npublic class RedPowerLib {\n"
    + block((core / "RedPowerLib.java").read_text(), "public static int mapConToLocal(") + "\n}\n")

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
public class RenderLib {
  public static void setRedPowerTexture() { forge.MinecraftForgeClient.bindTexture("/eloraam/wiring/redpower1.png"); }
  public static void setDefaultTexture() { forge.MinecraftForgeClient.unbindTexture(); }
}""")
# A material is a number; the texture of its side s is material * 8 + s.
put(out, "eloraam/core/CoverLib.java", """package eloraam.core;
public class CoverLib {
  public static int[][] coverTextures = new int[32][6]; public static String[] coverTextureFiles = new String[32];
  static { for (int m = 0; m < 32; m++) { coverTextureFiles[m] = "cover"; for (int s = 0; s < 6; s++) coverTextures[m][s] = m * 8 + s; } }
}""")
put(out, "eloraam/core/CoverRenderer.java", """package eloraam.core;
public class CoverRenderer { CoverRenderer(RenderContext c) { } void render(int uc, short[] covs) { throw new IllegalStateException(); } }""")
put(out, "eloraam/core/CoreLib.java", """package eloraam.core;
public class CoreLib { public static Object getTileEntity(net.minecraft.world.WorldView w, int i, int j, int k, Class<?> c) { return w.getBlockEntity(i, j, k); } }""")
put(out, "eloraam/core/RenderModel.java", """package eloraam.core;
public class RenderModel { public Vector3[] vertexList; public TexVertex[][] texList; public int[][][] groups; }""")
put(out, "eloraam/core/TileCovered.java", """package eloraam.core;
public class TileCovered extends net.minecraft.block.entity.BlockEntity { public int CoverSides; public short[] Covers; }""")
put(out, "eloraam/wiring/TileWiring.java", """package eloraam.wiring;
public class TileWiring extends eloraam.core.TileCovered {
  public int ConSides, Metadata, joined, around; public short CenterPost;
  public void uncache0() { }
  public int getConnectionMask() { return joined; } public int getExtConnectionMask() { return around; }
}""")
for name in ("TileRedwire", "TileInsulatedWire"):
    put(out, f"eloraam/wiring/{name}.java", f"package eloraam.wiring;\npublic class {name} extends TileWiring {{ public short PowerState; }}")
put(out, "net/minecraft/block/entity/BlockEntity.java", "package net.minecraft.block.entity;\npublic class BlockEntity { }")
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
put(out, "net/minecraft/world/World.java", "package net.minecraft.world;\npublic interface World extends WorldView { }")
put(out, "net/minecraft/client/Minecraft.java", "package net.minecraft.client;\npublic class Minecraft { public static boolean isAmbientOcclusionEnabled() { return false; } }")
put(out, "net/minecraft/client/render/block/BlockRenderer.java",
    "package net.minecraft.client.render.block;\npublic class BlockRenderer { public int forcedSprite = -1; }")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
