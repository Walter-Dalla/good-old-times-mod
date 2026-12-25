#!/usr/bin/env python3
"""The original gates and their fake world: the script of the case redpower-logic cuts them.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import runpy
from pathlib import Path

runpy.run_path(str(Path(__file__).resolve().parents[1] / "redpower-logic/build.py"), run_name="__main__")
