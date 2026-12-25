#!/usr/bin/env python3
"""The original's gates in the fake world of the case redpower-logic, whose script cuts them, with two things that
Compare.java sets by hand: the lit sides around a gate and the light at its block.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import runpy
import sys
from pathlib import Path

runpy.run_path(str(Path(__file__).resolve().parents[1] / "redpower-logic/build.py"), run_name="__main__")

out = Path(sys.argv[2])


def swap(path, old, new):
    file = out / path
    text = file.read_text()
    assert text.count(old) == 1, f"{path}: {old!r} is there {text.count(old)} times"
    file.write_text(text.replace(old, new))


swap("eloraam/core/RedPowerLib.java",
     "public static int getRotPowerState(WorldView iba, int i, int j, int k, int rcon, int rot, int ch) {",
     "public static int lit;\n   public static int getRotPowerState(WorldView iba, int i, int j, int k, int rcon, int rot, int ch) {\n"
     "      if (true) return lit & rcon;")
swap("net/minecraft/world/World.java", "public int getRawBrightness(int x,int y,int z){return 15;}",
     "public int light;public int getRawBrightness(int x,int y,int z){return light;}")
(out / "org/jspecify/annotations").mkdir(parents=True)
(out / "org/jspecify/annotations/Nullable.java").write_text(
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
