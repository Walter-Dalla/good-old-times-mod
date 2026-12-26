#!/usr/bin/env python3
"""Cuts the search of the computer's bus, the monitor and the disk drive of RedPower 2 out of .reference/ into a
throwaway folder, with stubs of the game (a world of cells, disks held in memory in place of files), so that
Compare.java can run them beside RedbusSearch, DisplayRule and DiskRule. Beside that folder, in "rules", it leaves our
monitor and our disk drive as text, for Faults.java to plant wrong ones. Nothing is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
here = Path(__file__).resolve()
sys.path.insert(0, str(here.parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
core = named / "RedPowerCore-2.0pr5b2/eloraam/core"
control = named / "RedPowerControl-2.0pr5b2/eloraam/control"


def change(text, *changes):
    for old, new, times in changes:
        if text.count(old) != times:
            sys.exit("slice.py: %d times and not %d: %s" % (text.count(old), times, old))
        text = text.replace(old, new)
    return text


def between(text, first, after):
    return text[text.index(first):text.index(after)]


# The search, whole.
for name in ("RedbusLib", "WirePathfinder", "IRedbusConnectable", "IWiring", "IConnectable"):
    put(out, "eloraam/core/%s.java" % name, (core / (name + ".java")).read_text())
coord = (core / "WorldCoord.java").read_text()
put(out, "eloraam/core/WorldCoord.java", "package eloraam.core;\npublic class WorldCoord {\n%s\n}\n" % "\n".join(
    [between(coord, "public int x;", "public WorldCoord(int")]
    + [block(coord, head) for head in ("public WorldCoord(int", "public WorldCoord coordStep(", "public void step(",
                                       "public int hashCode(", "public boolean equals(")]))
put(out, "eloraam/core/RedPowerLib.java", "package eloraam.core;\npublic class RedPowerLib {\n%s\n}\n"
    % block((core / "RedPowerLib.java").read_text(), "public static int getConDirMask("))
put(out, "eloraam/core/CoreLib.java", """package eloraam.core;
import net.minecraft.world.WorldView;
public class CoreLib {
  public static Object getTileEntity(WorldView w, WorldCoord c, Class cl) {
    Object t = w.at(c.x, c.y, c.z);
    return cl.isInstance(t) ? t : null;
  }
}
""")
put(out, "net/minecraft/world/WorldView.java",
    "package net.minecraft.world; public interface WorldView { Object at(int x, int y, int z); }\n")

# The monitor.
display = (control / "TileDisplay.java").read_text()
put(out, "eloraam/control/TileDisplay.java",
    "package eloraam.control;\nimport java.util.Arrays;\npublic class TileDisplay extends Tile {\n%s\n}\n" % "\n".join(
        [between(display, "public byte[] screen;", "public int rbGetAddr(")]
        + [block(display, head) for head in ("public int rbRead(", "public void rbWrite(", "public void pushKey(",
                                             "public void n_(", "private void runblitter(")]))

# The disk drive: its files are byte arrays, and the system disk is one too.
drive = "\n".join(
    [between((control / "TileDiskDrive.java").read_text(), "public int Rotation = 0;", "public int rbGetAddr(")]
    + [block((control / "TileDiskDrive.java").read_text(), head) for head in (
        "public int rbRead(", "public void rbWrite(", "private NbtCompound getDiskTags(", "private File startDisk(",
        "private void runCmd1(", "private void runCmd2(", "private void runCmd3(", "private void runCmd4(",
        "private void runCmd5(", "private void runDiskCmd(", "public void n_(")])
drive = change(drive, ('RedPowerControl.class.getResourceAsStream("/eloraam/control/redforth.img")', "File.system()", 1),
               ("e.printStackTrace();", "", 3), ("private ItemStack[] contents;", "public ItemStack[] contents;", 1))
put(out, "eloraam/control/TileDiskDrive.java", """package eloraam.control;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
public class TileDiskDrive extends Tile {
%s
}
""" % drive)
library = (core / "DiskLib.java").read_text()
put(out, "eloraam/control/DiskLib.java", """package eloraam.control;
public class DiskLib {
  static File getSaveDir(World w) { return null; }
%s
%s
}
""" % (block(library, "public static String generateSerialNumber("), block(library, "public static File getDiskFile(")))
put(out, "eloraam/control/World.java", "package eloraam.control;\n"
    "public class World { public java.util.Random random; public World(long seed) { random = new java.util.Random(seed); } }\n")
put(out, "eloraam/control/Tile.java", """package eloraam.control;
public class Tile {
  public World i;
  public boolean dirty;
  void dirtyBlock() { dirty = true; }
  void updateBlock() { dirty = true; }
}
""")
put(out, "eloraam/control/ItemDisk.java", "package eloraam.control; public class ItemDisk { }\n")
put(out, "eloraam/control/ItemStack.java", """package eloraam.control;
public class ItemStack {
  public NbtCompound nbt;
  final int kind;
  public ItemStack(int kind) { this.kind = kind; }
  int getMetadata() { return kind; }
  Object getItem() { return new ItemDisk(); }
  void setNbt(NbtCompound t) { nbt = t; }
}
""")
put(out, "eloraam/control/NbtCompound.java", """package eloraam.control;
public class NbtCompound {
  final java.util.Map<String, String> texts = new java.util.HashMap<>();
  public boolean contains(String key) { return texts.containsKey(key); }
  public String getString(String key) { return texts.getOrDefault(key, ""); }
  public void putString(String key, String text) { texts.put(key, text); }
}
""")
put(out, "eloraam/control/File.java", """package eloraam.control;
import java.io.IOException;
/** The files of the folder of the disks, by name. */
public class File {
  public static java.util.Map<String, byte[]> files = new java.util.HashMap<>();
  public static byte[] system = {};
  public static boolean broken;
  final String name;
  File(File folder, String name) { this.name = name; }
  boolean createNewFile() throws IOException {
    if (broken) throw new IOException();
    return files.putIfAbsent(name, new byte[0]) == null;
  }
  static java.io.InputStream system() { return new java.io.ByteArrayInputStream(system); }
}
""")
put(out, "eloraam/control/RandomAccessFile.java", """package eloraam.control;
import java.io.IOException;
public class RandomAccessFile {
  final File file;
  int at;
  RandomAccessFile(File file, String mode) throws IOException {
    if (File.broken || mode.equals("r") && !File.files.containsKey(file.name)) throw new IOException();
    this.file = file;
    File.files.putIfAbsent(file.name, new byte[0]);
  }
  void seek(long to) { at = (int) to; }
  int read(byte[] into) {
    byte[] all = File.files.get(file.name);
    if (at >= all.length) return -1;
    int n = Math.min(into.length, all.length - at);
    System.arraycopy(all, at, into, 0, n);
    return n;
  }
  void write(byte[] from) {
    byte[] all = File.files.get(file.name);
    all = java.util.Arrays.copyOf(all, Math.max(all.length, at + from.length));
    System.arraycopy(from, 0, all, at, from.length);
    File.files.put(file.name, all);
  }
  void close() throws IOException { }
}
""")

for name in ("DisplayRule", "DiskRule"):
    put(out.parent, "rules/%s.java" % name,
        (here.parents[4] / "src/main/java/com/goodoldtimes/redpower/control" / (name + ".java")).read_text())
