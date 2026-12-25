#!/usr/bin/env python3
"""The original's relays stand among its collectors: the script of the case ee2-collector cuts both.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import runpy
from pathlib import Path

runpy.run_path(str(Path(__file__).resolve().parents[1] / "ee2-collector/slice.py"), run_name="__main__")
