#!/usr/bin/env python3
"""Cuts the ether of Wireless Redstone CBE out of .reference/ into a throwaway folder, with stubs of the world and of
the tiles, so that Compare.java can run it beside Ether. Nothing of it is kept.
Two copies: `asis` is the original; `corrected` is the original with one queue per frequency instead of one per
dimension, devices in that queue too, and a check of the chunk that survives a change made while it runs.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
core = named / "WR-CBE_Core-Client_1.2.2/codechicken/wirelessredstone/core"
coord = block((named / "CodeChickenCore-Client_0.5.3/codechicken/core/BlockCoord.java").read_text(), "public int compareTo(BlockCoord o)")
ether = (core / "RedstoneEther.java").read_text()
frequency = (core / "RedstoneEtherFrequency.java").read_text()

# What Compare.java drives: the two copies and our Ether.
put(out, "wether/Side.java", """package wether;
public interface Side {
  /** The world around the ether: who hears it, and which block stands where. */
  interface Around { void receiver(Place at, boolean on); void frequency(int frequency, boolean on); void freed(Place at); /** 0 when no block is there. */ int tuned(Place at); }
  record Place(int dimension, int x, int y, int z) { }
  void transmitter(int frequency, Place at, boolean on); void removeTransmitter(int frequency, Place at);
  void receiver(int frequency, Place at); void removeReceiver(int frequency, Place at);
  void device(String key, int frequency, int dimension); void stopDevice(String key);
  void verify(int dimension, int chunkX, int chunkZ); void jam(int frequency, Place at); void unjam(Place at);
  void name(int frequency, String name); void colour(int frequency, int colour); int findByName(String name);
  boolean isOn(int frequency); String state(int frequency); void reload();
}
""")

methods = "\n".join(block(ether, head) for head in [
    "public static void verifyChunkTransmitters(", "public static void loadTransmitter(", "public static boolean isFreqOn(",
    "public static BlockEntity getTile(", "public static void setTransmitter(", "public static void remTransmitter(",
    "public static void addReceiver(", "public static void remReceiver(", "public static boolean isNodeInAOEofJammer(",
    "public static int pythagorasPow2(BlockCoord node1", "public static void jamNodeSometime(", "public static void jamNode(World world, BlockCoord",
    "public static void jamNode(World world, int x", "public static void unjamTile(", "public static int getRandomTimeout(",
    "public static int getFreqColourId(", "public static void setFreqColour(", "public static String getFreqName(", "public static void setFreqName(",
    "public static int getFreqByName(", "public static void updateReceivingDevices(", "public static void addTransmittingDevice(",
    "public static void removeTransmittingDevice(", "public static void addReceivingDevice("])

STUBS = """package PACKAGE;
import java.util.*; import java.util.Map.Entry; import wether.Side; import wether.Side.Place;
class BlockCoord implements Comparable<BlockCoord> { final int a, b, c, x, y, z; BlockCoord(int a, int b, int c) { x = this.a = a; y = this.b = b; z = this.c = c; }
""" + coord + """ }
class BlockEntity { } class CoreUtils { static int getDimension(World w) { return w.dimension; } static boolean isClient() { return false; } }
class Quiet { static void println(String line) { } }
class World { final int dimension; final Side.Around around; final Random random = new Random(1); World(int dimension, Side.Around around) { this.dimension = dimension; this.around = around; }
  BlockEntity getBlockEntity(int x, int y, int z) { Place at = new Place(dimension, x, y, z); return around.tuned(at) == 0 ? null : new Tile(around, at); } }
interface ITileReceiver { void setActive(boolean on); } interface ITileWireless { int getFreq(); void unjamTile(); }
class Tile extends BlockEntity implements ITileReceiver, ITileWireless { final Side.Around around; final Place at; Tile(Side.Around around, Place at) { this.around = around; this.at = at; }
  public void setActive(boolean on) { around.receiver(at, on); } public int getFreq() { return around.tuned(at); } public void unjamTile() { around.freed(at); } }
interface WirelessReceivingDevice { void updateDevice(int freq, boolean on); }
class WirelessTransmittingDevice { final String key; final int freq, dimension; /** Tuned again, or stopped. */ boolean isLeft; WirelessTransmittingDevice(String key, int freq, int dimension) { this.key = key; this.freq = freq; this.dimension = dimension; }
  int getFreq() { return freq; } int getDimension() { return dimension; } }
class Properties { void removeProperty(String key) { } void setProperty(String key, Object value) { } }
class SaveManager { static final Properties freqProp = new Properties(); static boolean isLoading() { return true; } static SaveManager getInstance(int dimension) { return null; } void saveFreq(int freq, int count, Map map) { } }
class RedstoneEther { static final int jammerrangePow2 = 100, jammertimeout = 1200, jammerrandom = 400, jammerblockwait = 200;
  static RedstoneEtherFrequency[] freqarray; static HashMap ethers; static HashSet receivingdevices; TreeSet<BlockCoord> jammerset = new TreeSet<>(); TreeMap jammednodes = new TreeMap();
""" + methods + """ }
"""

SIDE = """package PACKAGE;
import java.util.*; import wether.Side; import wether.Side.Place;
public class Original implements Side {
  private final World[] worlds; private final int[] used; private final Map<String, WirelessTransmittingDevice> devices = new HashMap<>(); private boolean verifying;
  public Original(Side.Around around, int[] used) { worlds = new World[] {new World(0, around), new World(1, around)}; this.used = used; start(); listen(); }
  private void start() {
    RedstoneEther.freqarray = new RedstoneEtherFrequency[5001]; RedstoneEther.ethers = new HashMap(); RedstoneEther.receivingdevices = new HashSet(); devices.clear();
    // The frequencies the comparison never uses are one empty object: 5000 new ones for each sequence take most of its time.
    Arrays.fill(RedstoneEther.freqarray, 1, 5001, fresh(1)); for (int freq : used) RedstoneEther.freqarray[freq] = fresh(freq);
    for (World world : worlds) RedstoneEther.ethers.put(world.dimension, new RedstoneEther());
  }
  private void listen() { RedstoneEther.addReceivingDevice(worlds[0].around::frequency); }
  private RedstoneEtherFrequency fresh(int freq) { RedstoneEtherFrequency f = new RedstoneEtherFrequency(freq); for (World world : worlds) f.addEther(world); return f; }
  private World at(Place p) { return worlds[p.dimension()]; }
  public void transmitter(int f, Place p, boolean on) { RedstoneEther.setTransmitter(at(p), p.x(), p.y(), p.z(), f, on); }
  public void removeTransmitter(int f, Place p) { RedstoneEther.remTransmitter(at(p), p.x(), p.y(), p.z(), f); }
  public void receiver(int f, Place p) { RedstoneEther.addReceiver(at(p), p.x(), p.y(), p.z(), f); }
  public void removeReceiver(int f, Place p) { RedstoneEther.remReceiver(at(p), p.x(), p.y(), p.z(), f); }
  public void device(String key, int f, int dimension) {
    WirelessTransmittingDevice d = new WirelessTransmittingDevice(key, f, dimension), left = devices.put(key, d);
    if (left != null) left.isLeft = true;
    if (left != null) RedstoneEther.removeTransmittingDevice(left);
    // Unless a receiver told by that has tuned the device again.
    if (!d.isLeft) RedstoneEther.addTransmittingDevice(d);
  }
  public void stopDevice(String key) { WirelessTransmittingDevice d = devices.remove(key); if (d != null) d.isLeft = true; if (d != null) RedstoneEther.removeTransmittingDevice(d); }
  // Called with z and x: the original's own caller gives x and z, and looks at the mirrored chunk, which we do not keep.
  public void verify(int dimension, int chunkX, int chunkZ) { verifying = true; try { RedstoneEther.verifyChunkTransmitters(worlds[dimension], chunkZ, chunkX); } finally { verifying = false; } }
  public void jam(int f, Place p) { RedstoneEther.jamNode(at(p), p.x(), p.y(), p.z(), f); }
  public void unjam(Place p) { RedstoneEther.unjamTile(at(p), p.x(), p.y(), p.z()); }
  public void name(int f, String name) { RedstoneEther.setFreqName(f, name); }
  public void colour(int f, int colour) { RedstoneEther.setFreqColour(f, colour); }
  public int findByName(String name) { return RedstoneEther.getFreqByName(name); }
  public boolean isOn(int f) { return RedstoneEther.isFreqOn(f); }
  public String state(int f) {
    RedstoneEtherFrequency q = RedstoneEther.freqarray[f]; StringBuilder text = new StringBuilder(q.isOn() ? "on" : "off").append(" emitters");
    for (World w : worlds) for (Object e : q.getTransmitters(w.dimension).entrySet()) { BlockCoord n = (BlockCoord)((Map.Entry)e).getKey(); text.append(' ').append(place(w, n)).append(((Map.Entry)e).getValue()); }
    text.append(" receivers"); for (World w : worlds) for (Object n : q.getReceivers(w.dimension)) text.append(' ').append(place(w, (BlockCoord)n));
    text.append(" devices"); for (Object d : q.getTransmittingDevices()) text.append(' ').append(((WirelessTransmittingDevice)d).key);
    return text.append(" name ").append(q.getName()).append(" colour ").append(q.getColourId()).toString();
  }
  private static String place(World w, BlockCoord n) { return w.dimension + "," + n.x + "," + n.y + "," + n.z + ";"; }
  /** A new start of the game: only the emitters that are on, the names and the colours were saved. Nobody listens to the frequencies yet. */
  public void reload() {
    RedstoneEtherFrequency[] old = RedstoneEther.freqarray; start();
    for (int f : used) {
      RedstoneEther.setFreqName(f, old[f].getName()); RedstoneEther.setFreqColour(f, old[f].getColourId());
      for (World w : worlds) for (Object e : old[f].getTransmitters(w.dimension).entrySet()) if ((Boolean)((Map.Entry)e).getValue()) { BlockCoord n = (BlockCoord)((Map.Entry)e).getKey(); RedstoneEther.loadTransmitter(w.dimension, n.x, n.y, n.z, f); }
    }
    listen();
  }
  /** Whether the receivers of the frequency are being told, and its changes wait. */
  public boolean isTelling(int f) { return f != 0 && RedstoneEther.freqarray[f].useTemporarySet; }
  public boolean isVerifying() { return verifying; }
  public boolean hasReceivers(int f, int dimension) { return !RedstoneEther.freqarray[f].getReceivers(dimension).isEmpty(); }
  /** Whether a change still waits after the call: its dimension's queue was already emptied. */
  public boolean isStuck() { for (int f : used) for (World w : worlds) if (RedstoneEther.freqarray[f].isWaiting(w.dimension)) return true; return false; }
}
"""


def swap(text, old, new):
    if text.count(old) != 1:
        raise SystemExit("slice: not once in the original: " + old)
    return text.replace(old, new)


# The decompiler's raw types, a private field to look at, and the original's lines to the console.
body = frequency[frequency.index("public class RedstoneEtherFrequency"):].replace("System.out.println", "Quiet.println")
body = swap(body, "private boolean useTemporarySet", "public boolean useTemporarySet")
body = swap(body, "private HashMap nodetrackers", "private HashMap<Integer, RedstoneEtherFrequency.DimensionalNodeTracker> nodetrackers")
body = swap(body, "private HashMap activeDimensions", "private HashMap<Integer, Integer> activeDimensions")
body = swap(body, "public TreeMap transmittermap", "public TreeMap<BlockCoord, Boolean> transmittermap")
body = swap(body, "public TreeSet receiverset", "public TreeSet<BlockCoord> receiverset")
body = swap(body, "for (Entry entry : this.activeDimensions", "for (Entry<Integer, Integer> entry : this.activeDimensions")
body = swap(body, block(body, "public void putActiveTransmittersInList("), "")
body = body[:body.rindex("}")] + "  boolean isWaiting(int dimension) { return !this.nodetrackers.get(dimension).temporarySet.isEmpty(); }\n}\n"

fixed = swap(body, block(body, "public void updateAllReceivers() {"), """public void updateAllReceivers() {
  RedstoneEther.updateReceivingDevices(this.freq, this.powered);
  this.useTemporarySet = true;
  for (DimensionalNodeTracker tracker : this.nodetrackers.values()) for (BlockCoord node : tracker.receiverset) this.updateReceiver(tracker.world, node, this.powered);
  this.useTemporarySet = false;
  while (!this.order.isEmpty()) this.order.removeFirst().run();
}
private final LinkedList<Runnable> order = new LinkedList<>();
private void runFirst(int dimension) {
  DimensionalNodeTracker tracker = this.nodetrackers.get(dimension); DelayedModification mod = (DelayedModification)tracker.temporarySet.removeFirst();
  switch (mod.function) {
    case 0 -> this.remReceiver(tracker.world, mod.coord, dimension);
    case 1 -> this.addReceiver(tracker.world, mod.coord, dimension);
    case 2 -> this.remTransmitter(tracker.world, mod.coord, dimension);
    default -> this.setTransmitter(tracker.world, mod.coord, dimension, (mod.function & 1) != 0);
  }
}""")
fixed, queued = re.subn(r"(\.add\(new RedstoneEtherFrequency\.DelayedModification\([^;]*;)", r"\1 this.order.add(() -> this.runFirst(dimension));", fixed)
if queued != 4:
    raise SystemExit("slice: the original queues in %d places, not 4" % queued)
# A device that was tuned again while its entry waited does not enter.
for name, still in [("addTransmittingDevice", "if (!device.isLeft) "), ("removeTransmittingDevice", "")]:
    head = "public void " + name + "(WirelessTransmittingDevice device) {"
    fixed = swap(fixed, head, head + " if (this.useTemporarySet) { this.order.add(() -> { " + still + "this." + name + "(device); }); return; }")
fixed = swap(fixed, block(fixed, "public void verifyChunkTransmitters("), """public void verifyChunkTransmitters(World world, int chunkz, int chunkx) {
  int dimension = CoreUtils.getDimension(world); TreeMap<BlockCoord, Boolean> map = this.nodetrackers.get(dimension).transmittermap;
  for (BlockCoord node : new ArrayList<>(map.keySet())) {
    if (map.containsKey(node) && node.a >> 4 == chunkx && node.c >> 4 == chunkz && !(RedstoneEther.getTile(world, node) instanceof ITileWireless tile && tile.getFreq() == this.freq)) this.remTransmitter(world, node, dimension);
  }
}""")

for package, text in (("asis", body), ("corrected", fixed)):
    put(out, package + "/Stubs.java", STUBS.replace("PACKAGE", package))
    put(out, package + "/Original.java", SIDE.replace("PACKAGE", package))
    put(out, package + "/RedstoneEtherFrequency.java", "package " + package + ";\nimport java.util.*; import java.util.Map.Entry;\n" + text)
