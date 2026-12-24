#!/usr/bin/env python3
"""Cuts the clocks of the jammers of Wireless Redstone CBE out of .reference/ into a throwaway folder, with stubs of the
world, the tiles and the creatures, so that Compare.java can run them beside JamRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
ether = (named / "WR-CBE_Core-Client_1.2.2/codechicken/wirelessredstone/core/RedstoneEther.java").read_text()
coord = block((named / "CodeChickenCore-Client_0.5.3/codechicken/core/BlockCoord.java").read_text(), "public int compareTo(BlockCoord o)")

# The times and the range, with the defaults of the configuration, which are also those of the modpack.
constants = ether[ether.index("public static final int jammerrange ="):ether.index("public static ItemStack[] coloursetters")]
methods = "\n".join(block(ether, head) for head in [
    "private static void updateJammedNodes(", "private static void randomJamTest(", "private static void updateJammedEntities(",
    "private static void entityJamTest(", "public static boolean isPlayerJammed(", "public static boolean isNodeInAOEofJammer(",
    "public static int pythagorasPow2(BlockCoord node1", "public static double pythagorasPow2(BlockCoord node,",
    "public static BlockCoord getClosestJammer(BlockCoord", "public static BlockCoord getClosestJammer(Vector3",
    "public static void jamNodeSometime(", "public static void jamEntitySometime(", "public static void jamNode(World world, BlockCoord",
    "public static void jamNodesInAOEOfJammer(", "public static void unjamTile(", "public static void setTransmitter(", "public static int getRandomTimeout("])
methods = methods.replace("private static", "static")

put(out, "Original.java", """import java.util.*; import java.util.Map.Entry;
class BlockCoord implements Comparable<BlockCoord> { final int a, b, c, x, y, z; BlockCoord(int a, int b, int c) { x = this.a = a; y = this.b = b; z = this.c = c; }
""" + coord + """ }
class Vector3 { final double x, y, z; Vector3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; } static Vector3 fromEntity(Entity e) { return new Vector3(e.x, e.y, e.z); } }
class Entity { double x, y, z; boolean removed; World world; } class MobEntity extends Entity { } class PlayerEntity extends MobEntity { }
record Box(double x0, double y0, double z0, double x1, double y1, double z1) { static Box of(double a, double b, double c, double d, double e, double f) { return new Box(a, b, c, d, e, f); }
  boolean holds(Entity e) { return e.x > x0 && e.x < x1 && e.y > y0 && e.y < y1 && e.z > z0 && e.z < z1; } }
interface ITileWireless { void unjamTile(); }
interface ITileJammer { void jamTile(ITileWireless target); void jamEntity(Entity target); }
class CoreUtils { static int getDimension(World world) { return 0; } }
/** The world: the target, a block that is in the ether or not or a creature, and what the last tick did. */
class World { Random random; long time; BlockCoord node; MobEntity creature; boolean inEther = true; String event = "NONE";
  long getTime() { return time; }
  List<Entity> getEntities(Entity except, Box box) { return creature != null && box.holds(creature) ? List.of(creature) : List.of(); } }
/** The frequency: only number 1 has something, the target. */
class RedstoneEtherFrequency { static World world; final boolean hasTarget; RedstoneEtherFrequency(boolean hasTarget) { this.hasTarget = hasTarget; }
  TreeMap<BlockCoord, Boolean> getTransmitters(int dimension) { TreeMap<BlockCoord, Boolean> map = new TreeMap<>(); if (hasTarget && world.node != null && world.inEther) map.put(world.node, true); return map; }
  TreeSet<BlockCoord> getReceivers(int dimension) { return NONE; } static final TreeSet<BlockCoord> NONE = new TreeSet<>();
  void remTransmitter(World w, BlockCoord node, int dimension) { world.inEther = false; } void remReceiver(World w, BlockCoord node, int dimension) { }
  void setTransmitter(World w, BlockCoord node, int dimension, boolean on) { } }
class SaveManager { static SaveManager config() { return new SaveManager(); } SaveManager getTag(String name) { return this; } SaveManager setComment(String text) { return this; } int getIntValue(int value) { return value; } }
class RedstoneEther {
  static final Map<Integer, RedstoneEther> ethers = new HashMap<>(Map.of(0, new RedstoneEther())); static final RedstoneEtherFrequency[] freqarray = new RedstoneEtherFrequency[5001];
  static { Arrays.fill(freqarray, new RedstoneEtherFrequency(false)); freqarray[1] = new RedstoneEtherFrequency(true); }
  static final HashMap jammedentities = new HashMap(); final TreeSet<BlockCoord> jammerset = new TreeSet<>(); final TreeMap<BlockCoord, Integer> jammednodes = new TreeMap<>();
  static Object getTile(World world, BlockCoord at) {
    if (at == world.node || world.node != null && at.compareTo(world.node) == 0) return (ITileWireless)() -> { world.event = "FREE"; world.inEther = true; };
    return new ITileJammer() { public void jamTile(ITileWireless target) { world.event = "BOLT"; } public void jamEntity(Entity target) { world.event = "BOLT"; } }; }
  static void jamEntity(MobEntity entity, boolean jam) { if (jam) jammedentities.put(entity, getRandomTimeout(entity.world.random)); else entity.world.event = "FREE"; }
  static void tick(World world) { updateJammedNodes(world); randomJamTest(world); updateJammedEntities(world); entityJamTest(world); }
""" + constants + methods.replace("for (BlockCoord node : transmittermap.keySet())", "for (BlockCoord node : ((TreeMap<BlockCoord, Boolean>)transmittermap).keySet())") + "\n}\n")
