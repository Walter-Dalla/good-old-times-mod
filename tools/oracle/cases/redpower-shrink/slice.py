#!/usr/bin/env python3
"""Takes the cover renderer of RedPower 2 and the box of a part out of .reference/ into a throwaway folder, with a
render context that writes down what is drawn instead of drawing it, so that Compare.java can run them beside
MicroGeometry. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

core, out = Path(sys.argv[1]) / "RedPowerCore-2.0pr5b2/eloraam/core", Path(sys.argv[2])

put(out, "eloraam/core/CoverRenderer.java", (core / "CoverRenderer.java").read_text())
# A material is a number; the texture of its side s is material * 8 + s.
put(out, "eloraam/core/CoverLib.java", """package eloraam.core;
public class CoverLib {
  public static int[][] coverTextures = new int[256][6]; public static String[] coverTextureFiles = new String[256];
  static { for (int m = 0; m < 256; m++) for (int s = 0; s < 6; s++) coverTextures[m][s] = m * 8 + s; }
  public static boolean[] transparency = new boolean[256];
  public static boolean isTransparent(int n) { return transparency[n]; }
""" + block((core / "CoverLib.java").read_text(), "public static float getThickness(") + "\n}\n")
put(out, "eloraam/core/BlockMultipart.java", """package eloraam.core;
public class BlockMultipart { public float[] shape; public void setShape(float a, float b, float c, float d, float e, float f) { shape = new float[] {a, b, c, d, e, f}; } }""")
put(out, "eloraam/core/TileCoverable.java", "package eloraam.core;\npublic class TileCoverable { public int cover; int getCover(int part) { return cover; }\n"
    + block((core / "TileCoverable.java").read_text(), "public void setPartBounds(") + "\n}\n")
put(out, "eloraam/core/Vector3.java", """package eloraam.core;
public class Vector3 { public double x, y, z; void set(double a, double b, double c) { x = a; y = b; z = c; } }""")
put(out, "eloraam/core/RenderContext.java", """package eloraam.core;
import java.util.*;
public class RenderContext {
  /** Box, faces and texture of each side of one draw. */
  public record Draw(double[] box, int faces, int[] tex) { }
  public final List<Draw> draws = new ArrayList<>();
  public final Vector3 boxSize1 = new Vector3(), boxSize2 = new Vector3();
  private double[] bounds; private int[] tex;
  public void setSize(double a, double b, double c, double d, double e, double f) { boxSize1.set(a, b, c); boxSize2.set(d, e, f); }
  public void calcBoundsGlobal() { bounds = new double[] {boxSize1.x, boxSize1.y, boxSize1.z, boxSize2.x, boxSize2.y, boxSize2.z}; }
  public void setTex(int[] t) { tex = t.clone(); }
  public void setTex(int a, int b, int c, int d, int e, int f) { tex = new int[] {a, b, c, d, e, f}; }
  public void renderGlobFaces(int faces) { if ((faces & 63) != 0) draws.add(new Draw(bounds, faces & 63, tex)); }
  public void setOrientation(int down, int rot) { if (down != 0 || rot != 0) throw new IllegalStateException(); }
  public void setLocalLights(float... l) { } public void setTexFlags(int f) { } public void setTexFile(String f) { } public void setTexFiles(String... f) { } public void clearTexFiles() { }
}""")
put(out, "org/jspecify/annotations/Nullable.java",
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
