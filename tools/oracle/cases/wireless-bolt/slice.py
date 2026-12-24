#!/usr/bin/env python3
"""Cuts the lightning of Wireless Redstone CBE, its vectors and the 1.2.5 trace of a line through the blocks out of
.reference/ into a throwaway folder, with stubs of the world and of its blocks, so that Compare.java can run them
beside BoltRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
game = named / "minecraft-1.2.5-forge/net/minecraft"
chicken = named / "CodeChickenCore-Client_0.5.3/codechicken/core"


def cut(path, heads):
    text = path.read_text()
    return "\n".join(block(text, head) for head in heads)


vector = (chicken / "Vector3.java").read_text()
for head in ["public static Vector3 " + name + "(" for name in ["fromEntity", "fromEntityCenter", "fromTileEntity", "fromTileEntityCenter"]]:
    vector = vector.replace(block(vector, head), "")
put(out, "Vector3.java", "import java.math.*;\n" + vector[vector.index("public class Vector3"):])
quat = (chicken / "Quat.java").read_text()
put(out, "Quat.java", "import java.util.*;\n" + quat[quat.index("public class Quat"):])

put(out, "Game.java", """
enum HitResult__Type { BLOCK } class HitResult { final int x, y, z; final HitResult__Type type = HitResult__Type.BLOCK; HitResult(int x, int y, int z, byte face, Vec3d at) { this.x = x; this.y = y; this.z = z; } }
class Entity { } class MathHelper { static int floor(double d) { int i = (int)d; return d < i ? i - 1 : i; } static float sqrt(double d) { return (float)Math.sqrt(d); } }
class Vec3d { double x, y, z; Vec3d(double a, double b, double c) { x = a; y = b; z = c; } static Vec3d fromPool(double a, double b, double c) { return new Vec3d(a, b, c); }
  Vec3d add(double a, double b, double c) { return fromPool(x + a, y + b, z + c); }
""" + cut(game / "util/math/Vec3d.java", ["public double distanceTo(", "public Vec3d intermediateWithX(", "public Vec3d intermediateWithY(", "public Vec3d intermediateWithZ("]) + """ }
interface ISpecialResistance { float getSpecialExplosionResistance(World world, int x, int y, int z, double a, double b, double c, Entity entity); }
/** Stone, obsidian, a slab and something small, by number. */
class Block { final double minX, minY, minZ, maxX, maxY, maxZ; final float blastResistance; static final Block[] BY_ID = new Block[5];
  Block(int id, float resistance, double... box) { BY_ID[id] = this; blastResistance = resistance * 5; minX = box[0]; minY = box[1]; minZ = box[2]; maxX = box[3]; maxY = box[4]; maxZ = box[5]; }
  static { new Block(1, 6, 0, 0, 0, 1, 1, 1); new Block(2, 1200, 0, 0, 0, 1, 1, 1); new Block(3, 6, 0, 0, 0, 1, 0.5, 1); new Block(4, 0.3F, 0.2, 0, 0.2, 0.8, 0.6, 0.8); }
  Object getCollisionShape(World world, int x, int y, int z) { return this; } boolean canRayTrace(int metadata, boolean liquids) { return true; } void updateShape(World world, int x, int y, int z) { }
""" + cut(game / "block/Block.java", ["public float getBlastResistance(", "public HitResult rayTrace(", "private boolean containsX(", "private boolean containsY(", "private boolean containsZ("]) + """ }
/** A world whose block at a place comes from the place and a number of its own; density is the share of cells with one. */
class World { long salt; int density; boolean hasCreature; int getBlockMetadata(int x, int y, int z) { return 0; }
  int getBlock(int x, int y, int z) { long h = (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L) ^ salt; h = (h ^ (h >>> 17)) * 0x9E3779B97F4A7C15L; h ^= h >>> 29;
    int share = (int)Math.floorMod(h, 100L); return share >= density ? 0 : Math.floorMod(h >>> 40, 20L) == 0 ? 2 : share % 4 == 0 ? 3 : share % 4 == 1 ? 4 : 1; }
  java.util.List<Entity> getEntities(Entity except, Box box) { return hasCreature ? new java.util.ArrayList<>(java.util.List.of(new Entity())) : new java.util.ArrayList<>(); }
""" + cut(game / "world/World.java", ["public HitResult rayTrace(Vec3d from, Vec3d to) {", "public HitResult rayTrace(Vec3d from, Vec3d to, boolean allowLiquids, boolean ignore"]) + """ }
class Box { static Box of(double... box) { return new Box(); } void set(Box box) { } Box grown(double x, double y, double z) { return this; } }
class CoreUtils { static boolean isClient() { return false; } }
class CorePacketHandler { static void sendWirelessBolt(WirelessBolt bolt) { } }
""")

bolt = named / "WR-CBE_Core-Client_1.2.2/codechicken/wirelessredstone/core/WirelessBolt.java"
text = bolt.read_text()
fields = text[text.index("ArrayList segments"):text.index("public WirelessBolt(World world, Vector3 jammervec")]
body = fields.replace("BlockCoord target;", "") + cut(bolt, [
    "public WirelessBolt(World world, Vector3 jammervec", "public void fractal(", "public void defaultFractal(", "private float rayTraceResistance(",
    "private void calculateCollisionAndDiffs(", "public void finalizeBolt(", "private void bbTestEntityDamage(", "public void onUpdate(",
    "public class BoltPoint", "public class Segment {", "public class SegmentLightSorter", "public class SegmentSorter"])
# The decompiler's raw types.
body = body.replace("ArrayList segments", "ArrayList<WirelessBolt.Segment> segments").replace("ArrayList oldsegments", "ArrayList<WirelessBolt.Segment> oldsegments")
body = body.replace("Sorter implements Comparator {", "Sorter implements Comparator<WirelessBolt.Segment> {").replace("new ArrayList()", "new ArrayList<>()")
put(out, "WirelessBolt.java", "import java.util.*;\npublic class WirelessBolt {\n" + body + """
  /** What the last tick did: how many segments could hurt, and whether the target was jammed or freed. */
  int hurting; boolean arrived;
  private void vecBBDamageSegment(Vector3 start, Vector3 end, ArrayList near) { hurting++; }
  private void jamTile() { arrived = true; }
  boolean hits() { return canhittarget; }
}
""")
