#!/usr/bin/env python3
"""Cuts the needle of the triangulator of Wireless Redstone CBE out of .reference/ (its swing, where it wants to point
and the pixels it paints) into a throwaway folder, with stubs of the player and of the ether, so that Compare.java can
run it beside NeedleRule. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
addons = named / "WR-CBE_Addons-Client_1.2.2/codechicken/wirelessredstone/addons"
image = (addons / "TriangTexManager.java").read_text()
swing = (addons / "TriangFreqManager.java").read_text()
vector = (named / "CodeChickenCore-Client_0.5.3/codechicken/core/Vector3.java").read_text()

put(out, "Game.java", """import java.util.*;
class PlayerEntity { double x, z; float yaw; int dimension; }
class FreqChunkPosition { final int x, z; FreqChunkPosition(int x, int z) { this.x = x; this.z = z; } }
class WirelessTransmittingDevice { Vector3 position; PlayerEntity holder; int getDimension() { return 0; } Vector3 getPosition() { return position; } PlayerEntity getAttachedEntity() { return holder; } }
class Minecraft { PlayerEntity player = new PlayerEntity(); } class CoreUtils { static final Minecraft mc = new Minecraft(); static boolean isClient() { return false; } }
/** The ether around the needle: what transmits, the colour of the frequency, and whether it is on. */
class RedstoneEther { static final List<FreqChunkPosition> blocks = new ArrayList<>(); static final List<WirelessTransmittingDevice> devices = new ArrayList<>(); static int colour = -1; static boolean on = true;
  static List<FreqChunkPosition> getActiveTransmittersOnFreq(int freq, int dimension) { return blocks; } static List<WirelessTransmittingDevice> getTransmittingDevicesOnFreq(int freq) { return devices; }
  static boolean isFreqOn(int freq) { return on; } static boolean isPlayerJammed(PlayerEntity player) { return false; } static int getFreqColourId(int freq) { return colour; } }
class RedstoneEtherAddonManager { static float angle; static float getTriangAngle(int freq) { return angle; } static boolean isTriangOn(int freq) { return true; } static boolean isRemoteOn(PlayerEntity player, int freq) { return false; } }
class Vector3 { double x, y, z; Vector3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
""" + "\n".join(block(vector, head) for head in ["public Vector3 add(Vector3 ", "public Vector3 subtract(", "public Vector3 multiply(", "public double magSquared(", "public boolean isZero("]) + "\n}\n")
put(out, "TriangFreqManager.java", swing[swing.index("public class TriangFreqManager"):])
colours = image[image.index("private static final int[] pointercolours"):image.index("static {")]
put(out, "TriangTexManager.java", "class TriangTexManager { static byte[] imageData = new byte[1024];\n" + colours
    + block(image, "private static void writePointer(").replace("private static", "static") + "\n}\n")
