#!/usr/bin/env python3
"""Takes the two renderers of the wireless parts of WR-CBE RedPower 1.2.2 and what they draw through out of .reference/
into a throwaway folder, with a tesselator and an OpenGL that write down what is drawn, so that Compare.java can run them
beside WirelessPartGeometry. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
logic = (named / "RedPowerLogic-2.0pr5b2/eloraam/logic/RenderLogic.java").read_text()
wireless = named / "WR-CBE_RedPower-Client_1.2.2/codechicken/wirelessredstone/redpower"
wireless_core = named / "WR-CBE_Core-Client_1.2.2/codechicken/wirelessredstone/core"
minecraft = named / "minecraft-1.2.5-forge/net/minecraft"
chicken = named / "CodeChickenCore-Client_0.5.3/codechicken/core"

for name in ("RenderContext", "RenderCovers", "RenderCustomBlock", "MathLib", "Matrix3", "Quat", "Vector3", "TexVertex"):
    put(out, f"eloraam/core/{name}.java", (core / f"{name}.java").read_text())
for name in ("RenderRPWireless", "TileRPWirelessRenderer", "IIcosahedronRender", "RPInterface"):
    put(out, f"codechicken/wirelessredstone/redpower/{name}.java", (wireless / f"{name}.java").read_text())
put(out, "codechicken/wirelessredstone/core/RenderCommon.java", (wireless_core / "RenderCommon.java").read_text())
for name in ("Quat", "Vector3"):
    put(out, f"codechicken/core/{name}.java", (chicken / f"{name}.java").read_text())
ether = (wireless_core / "RedstoneEther.java").read_text()
put(out, "codechicken/wirelessredstone/core/RedstoneEther.java", "package codechicken.wirelessredstone.core;\npublic class RedstoneEther {\n"
    + block(ether, "public static float getRotation(") + "\n" + block(ether, "public static double getSineWave(") + "\n}\n")
put(out, "codechicken/wirelessredstone/core/ITileWireless.java",
    "package codechicken.wirelessredstone.core;\npublic interface ITileWireless { int getFreq(); }")
put(out, "eloraam/logic/RenderLogic.java", """package eloraam.logic;
import eloraam.core.RenderCovers; import net.minecraft.block.Block; import net.minecraft.block.entity.BlockEntity; import net.minecraft.world.WorldView;
public abstract class RenderLogic extends RenderCovers {
  public RenderLogic(Block bl) { super(bl); }
  public void renderCovers(WorldView iba, TileLogic tl) { }
""" + block(logic, "public TileLogic getTileEntity(") + block(logic, "public void setMatrixWorld(") + block(logic, "public void setMatrixInv(") + "\n}\n")
put(out, "eloraam/logic/TileLogic.java", """package eloraam.logic;
public class TileLogic extends net.minecraft.block.entity.BlockEntity { public int Rotation, Deadmap; public boolean Powered, Disabled; }""")
put(out, "codechicken/wirelessredstone/redpower/TileRPWireless.java", """package codechicken.wirelessredstone.redpower;
public abstract class TileRPWireless extends eloraam.logic.TileLogic implements codechicken.wirelessredstone.core.ITileWireless {
  public int currentfreq, spinoffset; public net.minecraft.world.World i = net.minecraft.world.World.ONLY; public int j, k, l;
  public int getFreq() { return currentfreq; }
}""")
# The bob of an item is asked of a new block entity, at 0, 0, 0 of the world the player is in.
for name in ("Transmitter", "Receiver", "Jammer"):
    text = (wireless / f"TileRP{name}.java").read_text()
    methods = "\n".join(block(text, head) for head in ("public Quat getOrientationBasis(", next(
        head for head in ("public eloraam.core.Vector3 getPearlOffset(", "public Vector3 getPearlOffset(") if head in text),
        "public Quat getPearlQuat(", "public float getPearlScale(", "public float getPearlRotation(", "public float getPearlLight("))
    put(out, f"codechicken/wirelessredstone/redpower/TileRP{name}.java", f"""package codechicken.wirelessredstone.redpower;
import codechicken.core.CoreUtils; import codechicken.wirelessredstone.core.RedstoneEther; import eloraam.core.MathLib; import eloraam.core.Quat;
import eloraam.core.Vector3;
public class TileRP{name} extends TileRPWireless implements IIcosahedronRender {{
  public int randfreqspeed;
{methods}
}}""")
put(out, "codechicken/core/CoreUtils.java", """package codechicken.core;
public class CoreUtils {
  public static float frame;
  public static net.minecraft.world.World getWorld() { return net.minecraft.world.World.ONLY; }
  public static float getRenderFrame() { return frame; }
}""")

put(out, "net/minecraft/client/render/vertex/Tesselator.java", """package net.minecraft.client.render.vertex;
import java.util.*;
public class Tesselator {
  /** The file, four corners (x, y, z, u, v), the colour, and whether the light of the directions was on when it was drawn. */
  public record Quad(String file, double[][] corners, float[] colour, boolean lit) { }
  public static final Tesselator INSTANCE = new Tesselator();
  public final List<Quad> quads = new ArrayList<>();
  private final List<Quad> waiting = new ArrayList<>();
  public String file = ""; private float[] colour; private final List<double[]> pending = new ArrayList<>();
  public void color(float r, float g, float b) { colour = new float[] {r, g, b}; }
  public void color(float r, float g, float b, float a) { throw new IllegalStateException(); }
  public void brightness(int b) { } public void normal(float x, float y, float z) { }
  public void begin() { }
  public void end() {
    if (!pending.isEmpty()) throw new IllegalStateException();
    for (Quad quad : waiting) quads.add(new Quad(quad.file(), quad.corners(), quad.colour(), org.lwjgl.opengl.GL11.lit));
    waiting.clear();
  }
  public void vertex(double x, double y, double z) { throw new IllegalStateException(); }
  public void vertex(double x, double y, double z, double u, double v) {
    pending.add(new double[] {x, y, z, u, v});
    if (pending.size() == 4) { waiting.add(new Quad(file, pending.toArray(new double[0][]), colour, false)); pending.clear(); }
  }
}""")
# Forge draws what waits before it changes the texture.
put(out, "forge/MinecraftForgeClient.java", """package forge;
import net.minecraft.client.render.vertex.Tesselator;
public class MinecraftForgeClient {
  public static void bindTexture(String f) { Tesselator.INSTANCE.end(); Tesselator.INSTANCE.file = f; }
  public static void unbindTexture() { Tesselator.INSTANCE.end(); Tesselator.INSTANCE.file = ""; }
}""")
put(out, "eloraam/core/RenderLib.java", "package eloraam.core;\nimport net.minecraft.client.render.vertex.Tesselator;\npublic class RenderLib {\n"
    + block((core / "RenderLib.java").read_text(), "public static void addVectWithUV(") + """
  public static void setRedPowerTexture() { throw new IllegalStateException(); }
  public static void setDefaultTexture() { forge.MinecraftForgeClient.unbindTexture(); }
}""")
put(out, "org/lwjgl/opengl/GL11.java", """package org.lwjgl.opengl;
import java.util.*;
public class GL11 {
  public static boolean lit = true;
  /** The matrix, by rows. */
  public static double[][] at = one(); private static final Deque<double[][]> kept = new ArrayDeque<>();
  private static double[][] one() { return new double[][] {{1, 0, 0, 0}, {0, 1, 0, 0}, {0, 0, 1, 0}, {0, 0, 0, 1}}; }
  private static void by(double[][] m) {
    double[][] made = new double[4][4];
    for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) for (int k = 0; k < 4; k++) made[i][j] += at[i][k] * m[k][j];
    at = made;
  }
  public static void glEnable(int what) { if (what == 2896) lit = true; }
  public static void glDisable(int what) { if (what == 2896) lit = false; }
  public static void glDepthMask(boolean on) { }
  public static void glPushMatrix() { kept.push(at); }
  public static void glPopMatrix() { at = kept.pop(); }
  public static void glTranslated(double x, double y, double z) { double[][] m = one(); m[0][3] = x; m[1][3] = y; m[2][3] = z; by(m); }
  public static void glScalef(float x, float y, float z) { double[][] m = one(); m[0][0] = x; m[1][1] = y; m[2][2] = z; by(m); }
  /** By a right-handed turn about one of the three axes. */
  public static void glRotatef(float degrees, float x, float y, float z) {
    if (x + y + z != 1) throw new IllegalStateException();
    int a = x == 1 ? 1 : y == 1 ? 2 : 0; int b = (a + 1) % 3;
    double cos = Math.cos(Math.toRadians(degrees)), sin = Math.sin(Math.toRadians(degrees));
    double[][] m = one(); m[a][a] = cos; m[b][b] = cos; m[a][b] = -sin; m[b][a] = sin; by(m);
  }
}""")
put(out, "net/minecraft/client/render/TextRenderer.java", """package net.minecraft.client.render;
import java.util.*;
public class TextRenderer {
  public record Line(String text, int x, int y, int colour, boolean lit, double[][] at) { }
  public static final List<Line> LINES = new ArrayList<>();
  public int getWidth(String text) { return text.length() * 6; }
  public void draw(String text, int x, int y, int colour) { LINES.add(new Line(text, x, y, colour, org.lwjgl.opengl.GL11.lit, org.lwjgl.opengl.GL11.at)); }
}""")
put(out, "net/minecraft/client/render/block/entity/BlockEntityRenderer.java", """package net.minecraft.client.render.block.entity;
public abstract class BlockEntityRenderer {
  public abstract void render(net.minecraft.block.entity.BlockEntity e, double x, double y, double z, float f);
  public net.minecraft.client.render.TextRenderer getTextRenderer() { return new net.minecraft.client.render.TextRenderer(); }
}""")
put(out, "eloraam/core/CoverLib.java",
    "package eloraam.core;\npublic class CoverLib { public static int[][] coverTextures = new int[1][6]; public static String[] coverTextureFiles = new String[1]; }")
put(out, "eloraam/core/CoverRenderer.java", """package eloraam.core;
public class CoverRenderer { CoverRenderer(RenderContext c) { } void render(int uc, short[] covs) { throw new IllegalStateException(); } }""")
put(out, "eloraam/core/RenderModel.java", """package eloraam.core;
public class RenderModel { public Vector3[] vertexList; public TexVertex[][] texList; public int[][][] groups; }""")
put(out, "net/minecraft/block/entity/BlockEntity.java", "package net.minecraft.block.entity;\npublic class BlockEntity { public int x, y, z;\n"
    + block((minecraft / "block/entity/BlockEntity.java").read_text(), "public double squaredDistanceTo(") + "\n}\n")
# The one condition under which the game of 1.2.5 draws a block entity.
text = (minecraft / "client/render/block/entity/BlockEntityRenderDispatcher.java").read_text()
start = text.index("blockEntity.squaredDistanceTo(")
put(out, "net/minecraft/client/render/block/entity/BlockEntityRenderDispatcher.java", """package net.minecraft.client.render.block.entity;
public class BlockEntityRenderDispatcher {
  public double cameraX, cameraY, cameraZ;
  public boolean draws(net.minecraft.block.entity.BlockEntity blockEntity) { return """ + text[start:text.index(") {", start)] + "; }\n}\n")
put(out, "net/minecraft/entity/Entity.java", "package net.minecraft.entity;\npublic class Entity { public double x, y, z; public float eyeHeight, height; }")
put(out, "net/minecraft/util/math/Vec3d.java", """package net.minecraft.util.math;
public class Vec3d { public double x, y, z; public static Vec3d of(double x, double y, double z) { throw new IllegalStateException(); }
  public static Vec3d fromPool(double x, double y, double z) { throw new IllegalStateException(); } }""")
put(out, "net/minecraft/block/Block.java", """package net.minecraft.block;
import net.minecraft.world.WorldView;
public class Block {
  public static Block[] BY_ID = new Block[1]; public static boolean[] IS_TRANSLUCENT = new boolean[1];
  /** Its number is the tile of the game's sheet: row 2, column 5. */
  public static final Block OBSIDIAN = new Block(); public int sprite = 37;
  /** The brightness of the place. */
  public static float light = 1;
  public float getAmbientOcclusionLight(WorldView w, int i, int j, int k) { return 1; }
  public int getLightColor(WorldView w, int i, int j, int k) { return 0; }
  public float getBrightness(WorldView w, int i, int j, int k) { return light; }
  public void resetShape() { }
}""")
put(out, "net/minecraft/world/WorldView.java", """package net.minecraft.world;
public interface WorldView { int getBlock(int i, int j, int k); net.minecraft.block.entity.BlockEntity getBlockEntity(int i, int j, int k); }""")
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
public class World {
  public static final World ONLY = new World(); public long time; public java.util.Random random = new java.util.Random(1);
  public long getTime() { return time; }
  public float getBrightness(int i, int j, int k) { return net.minecraft.block.Block.light; }
}""")
put(out, "net/minecraft/client/Minecraft.java", "package net.minecraft.client;\npublic class Minecraft { public static boolean isAmbientOcclusionEnabled() { return false; } }")
put(out, "net/minecraft/client/render/block/BlockRenderer.java",
    "package net.minecraft.client.render.block;\npublic class BlockRenderer { public int forcedSprite = -1; }")

# What a client is told of a part, the record that WirelessPartCore hands out: the rest of that class needs the game.
ours = (Path(__file__).resolve().parents[4] / "src/main/java/com/goodoldtimes/wirelessredstone/WirelessPartCore.java").read_text()
put(out, "com/goodoldtimes/wirelessredstone/WirelessPartCore.java",
    "package com.goodoldtimes.wirelessredstone;\npublic class WirelessPartCore {\n" + block(ours, "public record View(") + "\n}\n")

# Our shapes are seen only inside their package.
put(out, "com/goodoldtimes/client/wirelessredstone/Ours.java", """package com.goodoldtimes.client.wirelessredstone;
import java.util.*;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
public class Ours {
  /** Four corners (x, y, z, u, v) and the light. */
  public record Face(double[][] corners, float light) { }
  public static List<Face> plate(boolean on, boolean item, int face, int rotation) {
    return WirelessPartGeometry.plate(on, item).stream().map(side -> WirelessPartGeometry.turned(side, face, rotation))
        .peek(side -> looks(side.quad(), side.face())).map(side -> new Face(corners(side.quad()), side.light())).toList();
  }
  /** Sides of a plate that look another way than they say. */
  public static long wrongSides;
  /** A side of the plate says which way it looks: the game takes from it the light and what may hide it. */
  private static void looks(Quad quad, int face) {
    double[] a = corners(quad)[0], b = corners(quad)[1], c = corners(quad)[2];
    int axis = face < 2 ? 1 : face < 4 ? 2 : 0, i = (axis + 1) % 3, j = (axis + 2) % 3;
    double out = (b[i] - a[i]) * (c[j] - a[j]) - (b[j] - a[j]) * (c[i] - a[i]);
    if (Math.abs(a[axis] - b[axis]) + Math.abs(a[axis] - c[axis]) > 1e-9 || (out > 0) != ((face & 1) == 1)) wrongSides++;
  }
  public static List<Face> obsidianRod(int face, int rotation) { return faces(WirelessPartGeometry.Shape.OBSIDIAN_ROD.placed(face, rotation)); }
  public static List<Face> blazeRod(int face, int rotation) { return faces(WirelessPartGeometry.Shape.BLAZE_ROD.placed(face, rotation)); }
  public static List<Face> dishRods(int face, int rotation) { return faces(WirelessPartGeometry.Shape.DISH_RODS.placed(face, rotation)); }
  public static List<Face> dish(int face, int rotation) { return faces(WirelessPartGeometry.Shape.DISH.placed(face, rotation)); }
  public static List<Face> pearl(int type, float angle, double bob, int face, int rotation) {
    return faces(WirelessPartGeometry.pearl(type).stream().map(quad -> new Quad(onPearl(type, angle, bob, quad.a(), face, rotation),
        onPearl(type, angle, bob, quad.b(), face, rotation), onPearl(type, angle, bob, quad.c(), face, rotation), onPearl(type, angle, bob, quad.d(), face, rotation))).toList());
  }
  /** The angle, the bob and the light of the pearl. */
  public static double[] pearlNow(com.goodoldtimes.wirelessredstone.WirelessPartCore.View part, int jammerFrequency, float brightness, int x, int y, int z, long time, float partial) {
    var pearl = WirelessPartGeometry.pearlNow(part, jammerFrequency, brightness, x, y, z, time, partial);
    return new double[] {pearl.angle(), pearl.bob(), pearl.light()};
  }
  /** Whether the rod, the pearl and the numbers are drawn. */
  public static boolean[] seen(int type, double distance) {
    var seen = WirelessPartGeometry.seen(type, distance);
    return new boolean[] {seen.rod(), seen.pearl(), seen.numbers()};
  }
  public static double[] onNumber(boolean second, double right, double down, int face, int rotation) {
    Vertex at = WirelessPartGeometry.turned(WirelessPartGeometry.onNumber(second, right * WirelessPartGeometry.LETTER, down * WirelessPartGeometry.LETTER), face, rotation);
    return new double[] {at.x(), at.y(), at.z()};
  }
  private static Vertex onPearl(int type, float angle, double bob, Vertex corner, int face, int rotation) {
    return WirelessPartGeometry.turned(WirelessPartGeometry.onPearl(type, new WirelessPartGeometry.Pearl(angle, bob, 1), corner), face, rotation);
  }
  private static List<Face> faces(List<Quad> quads) {
    return quads.stream().map(quad -> new Face(corners(quad), 1)).toList();
  }
  private static double[][] corners(Quad quad) {
    return quad.vertices().stream().map(at -> new double[] {at.x(), at.y(), at.z(), at.u(), at.v()}).toArray(double[][]::new);
  }
}""")
