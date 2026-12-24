#!/usr/bin/env python3
"""Self-test of the "tiles" and "layers" rows of tools/cut-sprites.py: tiles stacked or composited in one PNG.

Usage (from any folder):
    python3 -I tools/tests/test_cut_sprites.py [case...]      (no argument: every case)

Each case works on a throwaway folder: a 256 x 256 sheet whose tiles have one colour each, and tables
written by the case. Nothing of the original mods is read. The other rows are covered by
tools/tests/test_gen_simple.py (sprite_rows). Exit 0 = every case passed, 1 = a case failed,
2 = unknown case name.
"""

import importlib.util
import json
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent.parent
CUTTER = REPO / "tools/cut-sprites.py"
SHEET = ("zz_mod", "sheet.png")
PATH = "item/zz_lit.png"


class Failure(Exception):
    pass


def same(what, expected, actual):
    if expected != actual:
        raise Failure("%s: expected %r, got %r" % (what, expected, actual))


def load_cutter():
    sys.dont_write_bytecode = True
    spec = importlib.util.spec_from_file_location("cut_sprites", CUTTER)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def colour(tile):
    return (tile, 255 - tile, 7, 255)


def sources(cutter, folder):
    """Sources over a loose mod folder with one sheet: tile n is a 16 x 16 square of colour(n)."""
    sheet = folder / "original/mods" / SHEET[0] / SHEET[1]
    sheet.parent.mkdir(parents=True)
    sheet.write_bytes(cutter.encode([[colour(y // 16 * 16 + x // 16) for x in range(256)] for y in range(256)]))
    return cutter.Sources(folder)


def added(cutter, folder, table):
    """The rows add_tables reads from one file of sprites/, or its error."""
    file = folder / "tables/sprites/zz.json"
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(table), encoding="utf-8")
    rows = {}
    try:
        cutter.add_tables(rows, folder / "tables")
    except ValueError as error:
        return str(error)
    return rows


def strip_row(cutter, folder):
    """A "tiles" row keeps its order, beside a "tile" and a "whole" row of the same file."""
    source = list(SHEET)
    rows = added(cutter, folder, {PATH: {"from": source, "tiles": [79, 78, 79]}, "item/zz_a.png": {"from": source, "tile": 3},
                                  "item/zz_b.png": {"from": source, "whole": True}})
    same("the rows", {PATH: (*SHEET, (79, 78, 79)), "item/zz_a.png": (*SHEET, 3), "item/zz_b.png": (*SHEET, "whole")}, rows)
    same("a file with only a strip", {PATH: (*cutter.IC2_ITEMS, (78, 79))}, added(cutter, folder, {PATH: {"from": "IC2_ITEMS", "tiles": [78, 79]}}))


def strip_pixels(cutter, folder):
    """The tiles are stacked top to bottom, 16 wide and 16 x n tall; a single tile is still 16 x 16."""
    read = sources(cutter, folder)
    width, height, rows = cutter.decode(read.sprite(*SHEET, (79, 5, 78)), "strip")
    same("size", (16, 48), (width, height))
    same("pixels", [[colour(tile)] * 16 for tile in (79, 5, 78) for _ in range(16)], rows)
    width, height, rows = cutter.decode(read.sprite(*SHEET, 5), "tile")
    same("one tile", (16, 16, [[colour(5)] * 16] * 16), (width, height, rows))


def refused(cutter, folder):
    """A bad "tiles" row stops the tool with the path in the message."""
    good = {"from": "IC2_ITEMS", "tiles": [78, 79]}
    for path, sprite, message in (
            (PATH, {**good, "tiles": []}, "tiles must be a list of two tiles or more"),
            (PATH, {**good, "tiles": [78]}, "tiles must be a list of two tiles or more"),
            (PATH, {**good, "tiles": 78}, "tiles must be a list of two tiles or more"),
            (PATH, {**good, "tiles": [78, 256]}, "tile goes from 0 to 255"),
            (PATH, {**good, "tiles": [78, "79"]}, "field 'tile' must be"),
            (PATH, {**good, "whole": True}, "unknown field"),
            (PATH, {"tiles": [78, 79]}, "missing field 'from'"),
            (PATH, {**good, "from": "ZZ_NONE"}, "unknown source ZZ_NONE"),
            ("../zz.png", good, 'bad texture path "../zz.png"')):
        error = added(cutter, folder, {path: sprite})
        if not isinstance(error, str) or message not in error or path not in error:
            raise Failure("%s %r: expected an error with %r, got %r" % (path, sprite, message, error))


def wireless_sources(cutter, folder):
    """The two Wireless Redstone item sheets are named sources."""
    for name, sheet in (("WR_CORE_ITEMS", "core/wireless1.png"), ("WR_ADDONS_ITEMS", "addons/addons1.png")):
        rows = added(cutter, folder, {PATH: {"from": name, "tile": 2}})
        same(name, (getattr(cutter, name)[0], "codechicken/wirelessredstone/" + sheet, 2), rows[PATH])


def layers_row(cutter, folder):
    """A "layers" row draws its tiles over each other, later on top; a transparent pixel shows what is below."""
    table = {PATH: {"from": "IC2_ITEMS", "layers": [5, 4]}}
    spec = added(cutter, folder, table)[PATH]
    same("the row", (*cutter.IC2_ITEMS, (5, 4)), spec)
    same("its kind", True, isinstance(spec[2], cutter.Layers))
    sheet = folder / "original/mods" / SHEET[0] / SHEET[1]
    sheet.parent.mkdir(parents=True)
    clear = (0, 0, 0, 0)
    # Tile 0 is opaque, tile 1 covers its left half, tile 2 is half transparent.
    row = [colour(0)] * 16 + [colour(1)] * 8 + [clear] * 8 + [(1, 2, 3, 128)] * 16 + [clear] * 208
    sheet.write_bytes(cutter.encode([row] * 16 + [[clear] * 256] * 240))
    read = cutter.Sources(folder)
    rows = cutter.decode(read.sprite(*SHEET, cutter.Layers((0, 1))), "layers")[2]
    same("pixels", [[colour(1)] * 8 + [colour(0)] * 8] * 16, rows)
    try:
        read.sprite(*SHEET, cutter.Layers((0, 2)))
        raise Failure("a half transparent layer was accepted")
    except ValueError:
        pass
    error = added(cutter, folder, {PATH: {"from": "IC2_ITEMS", "layers": [5]}})
    same("one layer", True, "layers must be a list of two tiles or more" in str(error))


CASES = {case.__name__: case for case in (strip_row, strip_pixels, refused, wireless_sources, layers_row)}


def main(names):
    unknown = [name for name in names if name not in CASES]
    if unknown:
        print("unknown case %s; the cases are %s" % (", ".join(unknown), ", ".join(CASES)), file=sys.stderr)
        return 2
    cutter = load_cutter()
    failed = 0
    for name in names or CASES:
        with tempfile.TemporaryDirectory() as folder:
            try:
                CASES[name](cutter, Path(folder))
                print("ok   %s" % name)
            except Failure as failure:
                failed += 1
                print("FAIL %s: %s" % (name, failure))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
