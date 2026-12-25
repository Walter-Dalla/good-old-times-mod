#!/usr/bin/env python3
"""Takes the gate renderers of RedPower 2, the context and the models they draw through out of .reference/ into a
throwaway folder, with a tesselator that writes down each quad instead of drawing it, so that Compare.java can run them
beside GateGeometry and GatePointer. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import json
import re
import sys
import zipfile
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve()
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
logic = named / "RedPowerLogic-2.0pr5b2/eloraam/logic"
models = Path(__file__).resolve().parents[4] / "src/main/resources/assets/good-old-times/redpower/gate_models.json"


def swap(text, old, new):
    assert text.count(old) == 1, f"{old!r} is there {text.count(old)} times"
    return text.replace(old, new)


for name in ("RenderContext", "RenderCovers", "RenderCustomBlock", "RenderLib", "MathLib", "Matrix3", "Quat", "Vector3", "TexVertex",
             "WorldCoord", "PowerLib"):
    put(out, f"eloraam/core/{name}.java", (core / f"{name}.java").read_text())
model = swap((core / "RenderModel.java").read_text(), "RedPowerCore.class.getResourceAsStream(name)", "Files.open(name)")
# The decompiler lost what these lists hold.
for old, new in (("ArrayList vtl =", "ArrayList<TexVertex[]> vtl ="), ("ArrayList vertex;", "ArrayList<Vector3> vertex;"),
                 ("ArrayList grcnt;", "ArrayList<Integer> grcnt;")):
    model = swap(model, old, new)
put(out, "eloraam/core/RenderModel.java", model)
for name in ("RenderLogic", "RenderLogicPointer", "RenderLogicStorage", "RenderLogicArray", "RenderLogicAdv", "TilePointerRenderer"):
    put(out, f"eloraam/logic/{name}.java", (logic / f"{name}.java").read_text())
# The decompiler gave two variables of one method the same name.
simple = (logic / "RenderLogicSimple.java").read_text()
second = re.findall(r"            byte eps;.*?(?=         case 7:)", simple, re.S)
assert len(second) == 1
put(out, "eloraam/logic/RenderLogicSimple.java", swap(simple, second[0], re.sub(r"\beps\b", "torches", second[0])))

# The two models of the original, as files, and ours as lines: G <model> <group>, then its faces; I <gate> <groups>.
with zipfile.ZipFile(named.parent / "original/mods/RedPowerLogic-2.0pr5b2.zip") as archive:
    for name in ("arraycells", "busxcvr"):
        put(out, f"eloraam/logic/{name}.obj", archive.read(f"eloraam/logic/{name}.obj").decode("ascii"))
lines = []
for name, groups in json.loads(models.read_text()).items():
    for group, faces in groups.items():
        lines.append(f"I {group} {' '.join(faces)}" if name == "items" else f"G {name} {group}")
        lines += [] if name == "items" else [" ".join(str(n) for corner in face for n in corner) for face in faces]
put(out, "ours.txt", "\n".join(lines) + "\n")
put(out, "eloraam/core/Files.java", f"""package eloraam.core;
import java.io.*;
public class Files {{
  static final String FOLDER = {json.dumps(str(out))};
  public static InputStream open(String name) {{ try {{ return new FileInputStream(FOLDER + name); }} catch (IOException e) {{ throw new UncheckedIOException(e); }} }}
}}""")

library = (core / "RedPowerLib.java").read_text()
put(out, "eloraam/core/RedPowerLib.java", "package eloraam.core;\npublic class RedPowerLib {\n" + "\n".join(
    block(library, f"public static int {head}(") for head in ("mapLocalToCon", "mapRotToLocal", "mapRotToCon", "getConDirMask")) + "\n}\n")
put(out, "eloraam/core/CoreLib.java", """package eloraam.core;
public class CoreLib {
  public static Object getTileEntity(net.minecraft.world.WorldView w, int i, int j, int k, Class c) {
    Object t = w.getBlockEntity(i, j, k); return c.isInstance(t) ? t : null; }
  public static Object getTileEntity(net.minecraft.world.WorldView w, WorldCoord at, Class c) { return getTileEntity(w, at.x, at.y, at.z, c); }
}""")
put(out, "eloraam/core/CoverRenderer.java", """package eloraam.core;
public class CoverRenderer { CoverRenderer(RenderContext c) { } void render(int uc, short[] covs) { throw new IllegalStateException(); } }""")
put(out, "eloraam/core/CoverLib.java", """package eloraam.core;
public class CoverLib { public static int[][] coverTextures = new int[1][6]; public static String[] coverTextureFiles = new String[1]; }""")

put(out, "net/minecraft/client/render/vertex/Tesselator.java", """package net.minecraft.client.render.vertex;
import java.util.*;
public class Tesselator {
  /** The file and four corners: x, y, z, u, v; and the colour. */
  public record Quad(String file, double[][] corners, float[] colour) { }
  public static final Tesselator INSTANCE = new Tesselator();
  public final List<Quad> quads = new ArrayList<>();
  public String file = ""; private float[] colour = {1, 1, 1}; private final List<double[]> pending = new ArrayList<>();
  public void color(float r, float g, float b) { colour = new float[] {r, g, b}; }
  public void color(float r, float g, float b, float a) { throw new IllegalStateException(); }
  public void brightness(int b) { } public void normal(float x, float y, float z) { }
  public void begin() { colour = new float[] {1, 1, 1}; } public void end() { }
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
put(out, "org/lwjgl/opengl/GL11.java", "package org.lwjgl.opengl;\npublic class GL11 { public static void glDisable(int a) { } public static void glEnable(int a) { } }")
put(out, "net/minecraft/client/render/block/entity/BlockEntityRenderer.java", """package net.minecraft.client.render.block.entity;
public abstract class BlockEntityRenderer { protected void bindTexture(String f) { }
  public abstract void render(net.minecraft.block.entity.BlockEntity e, double x, double y, double z, float f); }""")
put(out, "net/minecraft/client/render/block/BlockRenderer.java", "package net.minecraft.client.render.block;\npublic class BlockRenderer { public int forcedSprite = -1; }")
put(out, "net/minecraft/client/Minecraft.java", "package net.minecraft.client;\npublic class Minecraft { public static boolean isAmbientOcclusionEnabled() { return false; } }")
put(out, "net/minecraft/block/entity/BlockEntity.java", """package net.minecraft.block.entity;
public class BlockEntity { public int x, y, z, j, k, l; public net.minecraft.world.World world, i; }""")
put(out, "net/minecraft/block/Block.java", """package net.minecraft.block;
import net.minecraft.world.WorldView;
public class Block {
  public int id, sprite; public static Block[] BY_ID = new Block[1]; public static boolean[] IS_TRANSLUCENT = new boolean[1];
  public Block(int s) { sprite = s; }
  public static final Block COBBLESTONE = new Block(16), LEVER = new Block(96);
  public float getAmbientOcclusionLight(WorldView w, int i, int j, int k) { return 1; }
  public int getLightColor(WorldView w, int i, int j, int k) { return 0; }
  public float getBrightness(WorldView w, int i, int j, int k) { return 1; }
  public void resetShape() { }
}""")
put(out, "net/minecraft/world/WorldView.java", """package net.minecraft.world;
public interface WorldView { int getBlock(int i, int j, int k); net.minecraft.block.entity.BlockEntity getBlockEntity(int i, int j, int k); }""")
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
import java.util.*;
public class World implements WorldView {
  public long time; public final Map<List<Integer>, net.minecraft.block.entity.BlockEntity> tiles = new HashMap<>(); public double[] dust;
  public long getTime() { return time; } public int getBlock(int i, int j, int k) { return 0; }
  public int getLightColor(int i, int j, int k, int l) { return 0; }
  public net.minecraft.block.entity.BlockEntity getBlockEntity(int i, int j, int k) { return tiles.get(List.of(i, j, k)); }
  public void addParticle(String n, double x, double y, double z, double a, double b, double c) {
    if (!n.equals("reddust") || dust != null || a != 0 || b != 0 || c != 0) throw new IllegalStateException();
    dust = new double[] {x, y, z}; }
}""")

put(out, "eloraam/logic/TileLogic.java", """package eloraam.logic;
public class TileLogic extends net.minecraft.block.entity.BlockEntity {
  public int SubId, PowerState, Deadmap, Rotation, Cover = 255; public boolean Powered, Disabled, Active;
  public int getExtendedMetadata() { return SubId; } }""")
put(out, "eloraam/logic/TileLogicArray.java", "package eloraam.logic; import eloraam.core.*;\npublic class TileLogicArray extends TileLogic { public short PowerVal1, PowerVal2;\n"
    + block((logic / "TileLogicArray.java").read_text(), "public int getTopwireMask(") + "\n}\n")
put(out, "eloraam/logic/TileLogicStorage.java", """package eloraam.logic;
public class TileLogicStorage extends TileLogic { public LogicStorageCounter counter = new LogicStorageCounter();
  public Object getLogicStorage(Class c) { return counter; }
  public static class LogicStorageCounter { public int Count, CountMax; } }""")
put(out, "eloraam/logic/TileLogicAdv.java", """package eloraam.logic;
public class TileLogicAdv extends TileLogic { public LogicAdvXcvr bus = new LogicAdvXcvr();
  public Object getLogicStorage(Class c) { return bus; }
  public static class LogicAdvXcvr { public int State1, State2; } }""")
pointer = (logic / "TileLogicPointer.java").read_text()
put(out, "eloraam/logic/TileLogicPointer.java", "package eloraam.logic; import eloraam.core.*;\npublic class TileLogicPointer extends TileLogic { public long interval, timestart;\n"
    + block(pointer, "public float getPointerDirection(") + "\n" + block(pointer, "public Vector3 getPointerOrigin(") + "\n}\n")
masks = (logic / "TileLogicSimple.java").read_text()
put(out, "eloraam/logic/Masks.java", "package eloraam.logic;\npublic class Masks {\n" + "\n".join(
    f"  public static final int[] {name} = {{{re.search(rf'int.. {name} = new int..{{([^}}]+)}}', masks)[1]}}};"
    for name in ("toDead", "toDeadNot", "toDeadBuf")) + "\n}\n")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
