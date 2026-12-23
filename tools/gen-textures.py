#!/usr/bin/env python3
"""Draws the project's textures from code and writes them as PNG.

Draws the textures that have no original sprite (new items of the port, states the original does not draw, the Portal Gun); the ones that have an original are cut by tools/cut-sprites.py.
A few that have an original are drawn too: it is animated, or a sheet of another layout. The lists in docs/modpack/texturas/ name them.
Python 3 standard library only (zlib + struct, no PIL).

Usage (from the repository root, or any folder):
    python3 -I tools/gen-textures.py          write every texture
    python3 -I tools/gen-textures.py --check  regenerate in memory; exit 1 if a
                                              committed file differs or is missing

The drawing lives in the package tools/textures/: shared helpers (Canvas, ...)
in its __init__.py, one module per area of the mod. To add a texture: write a
function that returns a Canvas in the module of its area (create the module if
the area has none) and list it in that module's TEXTURES under its path
relative to the textures folder. A path listed by two modules is an error.
"""

import argparse
import importlib
import pkgutil
import sys
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parent
ROOT = TOOLS_DIR.parent
TEXTURES_DIR = ROOT / "src/main/resources/assets/good-old-times/textures"

# `python3 -I` leaves the script's folder off sys.path; the package sits beside the script.
# No bytecode cache: nothing to ignore in tools/textures/.
sys.dont_write_bytecode = True
sys.path.insert(0, str(TOOLS_DIR))

import textures  # noqa: E402


def load_textures():
    """The TEXTURES of every module of the package, merged in module-name order.

    Returns (textures, duplicates): duplicates lists (path, first module, second module).
    """
    merged = {}
    owner = {}
    duplicates = []
    for info in sorted(pkgutil.iter_modules(textures.__path__), key=lambda m: m.name):
        module = importlib.import_module(f"textures.{info.name}")
        for relative, draw in getattr(module, "TEXTURES", {}).items():
            if relative in merged:
                duplicates.append((relative, owner[relative], info.name))
                continue
            merged[relative] = draw
            owner[relative] = info.name
    return merged, duplicates


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    args = parser.parse_args(argv)

    all_textures, duplicates = load_textures()
    if duplicates:
        for relative, first, second in duplicates:
            print(f"duplicate texture: {relative} in textures.{first} and textures.{second}", file=sys.stderr)
        return 2

    stale = []
    for relative, draw in all_textures.items():
        data = draw().to_png()
        path = TEXTURES_DIR / relative
        if args.check:
            if not path.is_file() or path.read_bytes() != data:
                stale.append(relative)
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.is_file() or path.read_bytes() != data:
            path.write_bytes(data)
            print(f"wrote {path.relative_to(ROOT)}")

    if args.check:
        for relative in stale:
            print(f"differs: {relative}", file=sys.stderr)
        if stale:
            print("run: python3 -I tools/gen-textures.py", file=sys.stderr)
            return 1
        print(f"textures OK: {len(all_textures)}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
