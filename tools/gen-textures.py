#!/usr/bin/env python3
"""Draws the project's textures from code and writes them as PNG.

Every texture listed here is art drawn for this project, pixel by pixel. The
textures taken from the original mods are imported by
tools/import-original-textures.py instead. Python 3 standard library only (zlib + struct, no PIL).

Usage (from the repository root, or any folder):
    python3 -I tools/gen-textures.py          write every texture
    python3 -I tools/gen-textures.py --check  regenerate in memory; exit 1 if a
                                              committed file differs or is missing

To add a texture: write a function that returns a Canvas and list it in
TEXTURES under its path relative to the textures folder.
"""

import argparse
import struct
import sys
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TEXTURES_DIR = ROOT / "src/main/resources/assets/good-old-times/textures"

TRANSPARENT = (0, 0, 0, 0)


class Canvas:
    """A width x height RGBA image, transparent at start."""

    def __init__(self, width=16, height=16):
        self.width = width
        self.height = height
        self.pixels = [[TRANSPARENT] * width for _ in range(height)]

    def set(self, x, y, color):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.pixels[y][x] = rgba(color)

    def get(self, x, y):
        return self.pixels[y][x]

    def hline(self, x0, x1, y, color):
        for x in range(x0, x1 + 1):
            self.set(x, y, color)

    def vline(self, x, y0, y1, color):
        for y in range(y0, y1 + 1):
            self.set(x, y, color)

    def outline(self, color):
        """Paints every transparent pixel that touches a filled one (4-neighbourhood)."""
        border = []
        for y in range(self.height):
            for x in range(self.width):
                if self.pixels[y][x][3]:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < self.width and 0 <= ny < self.height and self.pixels[ny][nx][3]:
                        border.append((x, y))
                        break
        for x, y in border:
            self.set(x, y, color)

    def to_png(self):
        raw = bytearray()
        for row in self.pixels:
            raw.append(0)  # filter type: none
            for r, g, b, a in row:
                raw += bytes((r, g, b, a))
        header = struct.pack(">IIBBBBB", self.width, self.height, 8, 6, 0, 0, 0)
        return (
            b"\x89PNG\r\n\x1a\n"
            + _chunk(b"IHDR", header)
            + _chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + _chunk(b"IEND", b"")
        )


def rgba(color):
    return tuple(color) if len(color) == 4 else (*color, 255)


def _chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)


# ---------------------------------------------------------------- textures


def silver_ingot():
    """A pale grey ingot seen from the front and above: a sloped top face over a
    rectangular body, light edge on the top-left, dark edge on the bottom-right."""
    light_edge = (246, 248, 250)
    top_face = (222, 226, 231)
    body = (192, 197, 204)
    shade = (158, 163, 172)
    dark_edge = (104, 108, 118)
    outline = (60, 62, 70)

    c = Canvas()
    # top face, widening downwards
    c.hline(5, 10, 4, light_edge)
    c.hline(4, 11, 5, top_face)
    c.hline(3, 12, 6, top_face)
    c.set(4, 5, light_edge)
    c.set(3, 6, light_edge)
    # front of the body
    for y in range(7, 11):
        c.hline(2, 13, y, body)
    c.hline(2, 13, 7, light_edge)  # the ridge between top and front
    c.vline(2, 7, 10, light_edge)
    c.hline(3, 12, 10, shade)
    c.vline(12, 8, 10, shade)
    c.vline(13, 7, 11, dark_edge)
    c.hline(2, 13, 11, dark_edge)
    # a small glint on the top face
    c.set(6, 5, light_edge)
    c.set(7, 5, light_edge)
    c.outline(outline)
    return c


# The Iron Chests textures (chest skins, screens, upgrade icons) are not drawn
# here: they are the original mod's, imported by tools/import-original-textures.py.
TEXTURES = {
    "item/silver_ingot.png": silver_ingot,
}


# ---------------------------------------------------------------- main


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    args = parser.parse_args(argv)

    stale = []
    for relative, draw in TEXTURES.items():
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
        print(f"textures OK: {len(TEXTURES)}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
