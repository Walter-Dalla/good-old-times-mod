#!/usr/bin/env python3
"""Contact sheet: our drawn texture next to the proposed original tile, to look at the proposals.

Usage (from the repository root, or any folder):
    python3 -I tools/propose-sprites/contact.py <f.json> <out.png> [--status SURE|DOUBT] [--skip <regex>]
                                                [--only <regex>] [--reference <dir>]

<f.json> is what propose.py wrote with --out; --status is SURE when absent; --skip and --only filter by texture path.
<dir> holds original/mods/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main
checkout's folder). When it is absent the script says so and exits 0. Python 3 standard library only.

Prints the order (row by row). Looking is for finding a wrong link, never for picking an index.
"""
import argparse
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.dont_write_bytecode = True
from catalog import ROOT, reference_missing, reference_option  # noqa: E402
from propose import Archive  # noqa: E402

COLS, Z = 12, 4


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("proposals", help="the file propose.py wrote with --out")
    parser.add_argument("sheet", help="the PNG to write")
    parser.add_argument("--status", choices=("SURE", "DOUBT"), default="SURE")
    parser.add_argument("--skip", default="^$", metavar="regex")
    parser.add_argument("--only", default="", metavar="regex")
    reference_option(parser)
    args = parser.parse_args(argv)
    if reference_missing(args.reference):
        return 0
    arch = Archive(args.reference)
    with open(args.proposals, encoding="utf-8") as f:
        groups = json.load(f)
    rows = [r for g in groups.values() for r in g if r["row"] and r["row"][2] != "whole" and r["row"][0] in arch.zips]
    rows = [r for r in rows if r["status"] == args.status and not re.search(args.skip, r["path"]) and re.search(args.only, r["path"])]
    if not rows:
        print("no row passes the filters: no sheet written")
        return 0
    cell = 16 * Z
    w, h = COLS * (2 * cell + 12), ((len(rows) + COLS - 1) // COLS) * (cell + 8)
    img = [[(90, 90, 110, 255)] * w for _ in range(h)]
    for n, r in enumerate(rows):
        x0, y0 = n % COLS * (2 * cell + 12) + 4, n // COLS * (cell + 8) + 4
        with open(f"{ROOT}/src/main/resources/assets/good-old-times/textures/{r['path']}", "rb") as f:
            mine = arch.cut["decode"](f.read(), r["path"])[2]
        orig = arch.pixels(r["row"][1], r["row"][2])
        for k, p in enumerate((mine, orig)):
            for y in range(16):
                for x in range(16):
                    c = p[y * len(p) // 16 if len(p) <= 16 else y][x * len(p[0]) // 16] if p else (255, 0, 255, 255)
                    if c[3] < 40:
                        c = (40, 40, 50, 255) if k else (60, 60, 75, 255)
                    for dy in range(Z):
                        for dx in range(Z):
                            img[y0 + y * Z + dy][x0 + k * (cell + 1) + x * Z + dx] = (*c[:3], 255)
    with open(args.sheet, "wb") as f:
        f.write(arch.cut["encode"](img))
    for i in range(0, len(rows), COLS):
        print(i // COLS + 1, " ".join(f"{r['path'].split('/')[-1][:-4]}={r['row'][2]}" for r in rows[i:i + COLS]))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
