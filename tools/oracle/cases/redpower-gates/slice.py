#!/usr/bin/env python3
"""The original gates, wires and their fake world: the scripts of the cases redpower-logic and redpower-wire cut them.
This one adds a light that Compare.java sets by hand.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import runpy
import sys
from pathlib import Path

runpy.run_path(str(Path(__file__).resolve().parents[1] / "redpower-wire/slice.py"), run_name="__main__")

out = Path(sys.argv[2])

world = out / "net/minecraft/world/World.java"
text = world.read_text()
old = "public int getRawBrightness(int x,int y,int z){return 15;}"
if text.count(old) != 1:
    sys.exit("slice.py: not once in World.java: " + old)
world.write_text(text.replace(old, "public int light;public int getRawBrightness(int x,int y,int z){return light;}"))
(out / "org/jspecify/annotations").mkdir(parents=True)
(out / "org/jspecify/annotations/Nullable.java").write_text(
    "package org.jspecify.annotations; import java.lang.annotation.*; @Target(ElementType.TYPE_USE) public @interface Nullable { }")
