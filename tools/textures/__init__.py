"""Drawing helpers shared by the texture modules of tools/gen-textures.py.

Each module of this package draws the textures of one area of the mod and
exposes them in a TEXTURES dict: path relative to the textures folder ->
function that returns a Canvas. gen-textures.py merges the dicts of every
module, in module-name order.
"""

import struct
import zlib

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


def shade(color, amount):
    """The colour with every channel moved by amount (clamped); alpha kept."""
    r, g, b, a = rgba(color)
    return (_clamp(r + amount), _clamp(g + amount), _clamp(b + amount), a)


def _clamp(value):
    return max(0, min(255, value))


def grain(x, y, seed):
    """A fixed pseudo-random value in -1..1 per pixel, so the metal is not a flat fill."""
    h = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h >> 16) % 3) - 1


def fill_rect(c, x, y, w, h, color):
    for yy in range(y, y + h):
        c.hline(x, x + w - 1, yy, color)
