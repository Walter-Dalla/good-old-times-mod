#!/usr/bin/env python3
"""Cuts the processor of RedPower 2's computer out of .reference/ into a throwaway folder, so that Compare.java can run
it beside CpuCore. The world, the bus and the memory modules are stand-ins; Original gives the fields as numbers, in
the order of Compare.FIELDS, and notes every address an instruction asks for.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
source = (named / "RedPowerControl-2.0pr5b2/eloraam/control/TileCPU.java").read_text()


def change(text, old, new):
    if text.count(old) != 1:
        sys.exit("slice.py: not once in TileCPU.java: " + old)
    return text.replace(old, new)


def between(first, last):
    for mark in (first, last):
        if source.count(mark) != 1:
            sys.exit("slice.py: not once in TileCPU.java: " + mark)
    return source[source.index(first):source.index(last)]


pieces = [between("public int Rotation = 0;", "public TileCPU() {")]
pieces += [block(source, head) for head in (
    "public TileCPU() {", "public void coldBootCPU() {", "public void warmBootCPU() {", "public void haltCPU() {",
    "public int rbRead(int reg) {", "public void rbWrite(int reg, int dat) {", "public void n_() {")]
# Memory, readers, flags, stacks, operations and the switch, whole.
pieces.append(between("protected int readOnlyMem(int addr) {", "public byte[] getFramePacket() {"))
body = "\n".join(pieces)
body = change(body, 'RedPowerControl.class.getResourceAsStream("/eloraam/control/rpcboot.bin")',
              "new java.io.ByteArrayInputStream(image)")
# The world says which modules are there.
body = change(body, "this.refreshBackplane();", "")
body = change(body, "public int readMem(int addr) {", "public int readMem(int addr) { this.asked(addr);")
body = change(body, "public void writeMem(int addr, int val) {", "public void writeMem(int addr, int val) { this.asked(addr);")
body = body.replace("private ", "").replace("protected ", "")
put(out, "eloraam/control/TileCPU.java", """package eloraam.control;
import eloraam.core.*;
import java.io.*;
import net.minecraft.block.Block;
public class TileCPU extends TileExtended implements IRedbusConnectable {
static byte[] image = new byte[0];
void asked(int addr) {}
%s
}
""" % body)

put(out, "net/minecraft/block/Block.java",
    "package net.minecraft.block; public class Block { public int id; public static final Block FIRE = new Block(); static { FIRE.id = 51; } }")
put(out, "net/minecraft/world/World.java", """package net.minecraft.world;
public class World {
public final java.util.Random random = new java.util.Random(1);
public Outside outside;
public interface Outside { eloraam.core.IRedbusConnectable find(int addr); void fire(); }
public boolean isAir(int x, int y, int z) { return true; }
public void playSound(double x, double y, double z, String name, float volume, float pitch) {}
public void setBlock(int x, int y, int z, int id) { if (y != 65 || id != 51) throw new IllegalStateException("not fire above"); outside.fire(); }
}
""")
put(out, "eloraam/core/TileExtended.java",
    "package eloraam.core; public class TileExtended { public net.minecraft.world.World i; public int j, k = 64, l; }")
put(out, "eloraam/core/WorldCoord.java", "package eloraam.core; public class WorldCoord { public WorldCoord(TileExtended t) {} }")
put(out, "eloraam/core/IRedbusConnectable.java",
    "package eloraam.core; public interface IRedbusConnectable { int rbRead(int reg); void rbWrite(int reg, int dat); }")
put(out, "eloraam/core/RedbusLib.java", """package eloraam.core;
public class RedbusLib { public static IRedbusConnectable getAddr(net.minecraft.world.World w, WorldCoord c, int addr) { return w.outside.find(addr); } }
""")
put(out, "eloraam/control/TileBackplane.java", """package eloraam.control;
public class TileBackplane {
final byte[] memory;
TileBackplane(byte[] memory) { this.memory = memory; }
public int readBackplane(int addr) { return memory[addr] & 255; }
public void writeBackplane(int addr, int val) { memory[addr] = (byte) val; }
}
""")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
put(out, "eloraam/control/Original.java", """package eloraam.control;
import eloraam.core.IRedbusConnectable;
public class Original extends TileCPU {
/** The addresses asked for by the last run, as given. */
public final int[] asked = new int[4096];
public int askedCount;
private final byte[][] banks;
public Original(byte[][] banks) { this.banks = banks; this.i = new net.minecraft.world.World(); }
@Override void asked(int addr) { if (askedCount < asked.length) asked[askedCount++] = addr; }
public void modules(int present) { for (int n = 0; n < 7; n++) backplane[n] = (present >> n & 1) == 0 ? null : new TileBackplane(banks[n]); }
/** How many instructions ran since it was set to 0. */
public int ran;
@Override public void executeInsn() { ran++; super.executeInsn(); }
public void addresses(int disk, int console) { byte0 = disk; byte1 = console; }
public static void image(byte[] bytes) { image = bytes; }
private static int n(boolean b) { return b ? 1 : 0; }
public int[] fields() {
return new int[] {regA, regB, regX, regY, regSP, regR, regI, regD, regPC, n(flagC), n(flagZ), n(flagID), n(flagD), n(flagBRK),
n(flagO), n(flagN), n(flagE), n(flagM), n(flagX), addrBRK, addrPOR, mmuRBB, n(mmuEnRB), mmuRBA, mmuRBW, n(mmuEnRBW), sliceCycles,
n(rbTimeout), n(waiTimeout), n(rbCache != null)};
}
public void fields(int[] f, IRedbusConnectable device) {
regA = f[0]; regB = f[1]; regX = f[2]; regY = f[3]; regSP = f[4]; regR = f[5]; regI = f[6]; regD = f[7]; regPC = f[8];
flagC = f[9] > 0; flagZ = f[10] > 0; flagID = f[11] > 0; flagD = f[12] > 0; flagBRK = f[13] > 0; flagO = f[14] > 0; flagN = f[15] > 0;
flagE = f[16] > 0; flagM = f[17] > 0; flagX = f[18] > 0; addrBRK = f[19]; addrPOR = f[20]; mmuRBB = f[21]; mmuEnRB = f[22] > 0;
mmuRBA = f[23]; mmuRBW = f[24]; mmuEnRBW = f[25] > 0; sliceCycles = f[26]; rbTimeout = f[27] > 0; waiTimeout = f[28] > 0;
rbCache = f[29] > 0 ? device : null;
}
}
""")
