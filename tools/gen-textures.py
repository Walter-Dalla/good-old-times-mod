#!/usr/bin/env python3
"""Draws the project's textures from code and writes them as PNG.

Every texture is original art drawn here, pixel by pixel; nothing is read from
the original mods. Python 3 standard library only (zlib + struct, no PIL).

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


# ------------------------------------------------ Iron Chests: materials

# Colours of each chest material: plate (the panels), frame (edges and bands),
# lock. "copper" is only the source of two upgrades (the game's copper chest).
MATERIALS = {
    "iron": {"plate": (168, 168, 168), "frame": (88, 88, 92), "lock": (210, 210, 214)},
    "gold": {"plate": (232, 190, 58), "frame": (148, 104, 22), "lock": (255, 236, 140)},
    "diamond": {"plate": (98, 219, 212), "frame": (26, 120, 118), "lock": (210, 255, 250)},
    "silver": {"plate": (212, 216, 226), "frame": (122, 128, 140), "lock": (246, 248, 252)},
    "crystal": {"plate": (205, 236, 255, 80), "frame": (172, 206, 228), "lock": (236, 248, 255)},
    "copper": {"plate": (206, 112, 72), "frame": (128, 60, 36), "lock": (240, 170, 130)},
}


# ------------------------------------------------ Iron Chests: chest skins

# The skin is laid out for the game's single-chest model (ChestModel, 64 x 64,
# the size of the game's own entity/chest/normal.png). Each box unwraps the
# usual way from its texture offset (u, v) with width w, height h, depth d:
# DOWN face at (u+d, v), UP face at (u+d+w, v), both w x d; then the row at
# v+d holds WEST, NORTH, EAST, SOUTH, each h tall. The model is upright, the
# front (lock side) is SOUTH.
CHEST_SKIN_SIZE = 64
CHEST_BOXES = {
    # name: (u, v, w, h, d)
    "lid": (0, 0, 14, 5, 14),
    "bottom": (0, 19, 14, 10, 14),
    "lock": (0, 0, 2, 4, 1),
}


def box_faces(u, v, w, h, d):
    """Face rectangles (x, y, width, height) of a box, keyed by direction."""
    return {
        "down": (u + d, v, w, d),
        "up": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "east": (u + d + w, v + d, d, h),
        "south": (u + d + w + d, v + d, w, h),
    }


def fill_rect(c, x, y, w, h, color):
    for yy in range(y, y + h):
        c.hline(x, x + w - 1, yy, color)


def framed_face(c, rect, plate, frame, seed, grained=True):
    """A plate with a one-pixel frame on every edge; a light inner line under
    the top and left edges, a darker one over the bottom and right edges."""
    x, y, w, h = rect
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            amount = grain(xx, yy, seed) * 6 if grained else 0
            c.set(xx, yy, shade(plate, amount))
    if w > 2 and h > 2:
        c.hline(x + 1, x + w - 2, y + 1, shade(plate, 24))
        c.vline(x + 1, y + 1, y + h - 2, shade(plate, 24))
        c.hline(x + 1, x + w - 2, y + h - 2, shade(plate, -22))
        c.vline(x + w - 2, y + 1, y + h - 2, shade(plate, -22))
    c.hline(x, x + w - 1, y, frame)
    c.hline(x, x + w - 1, y + h - 1, frame)
    c.vline(x, y, y + h - 1, frame)
    c.vline(x + w - 1, y, y + h - 1, frame)


def interior_face(c, rect, plate, frame):
    """The inside of the chest (floor of the bottom, underside of the lid):
    the plate colour in shadow, framed."""
    x, y, w, h = rect
    fill_rect(c, x, y, w, h, shade(plate, -70))
    c.hline(x, x + w - 1, y, frame)
    c.hline(x, x + w - 1, y + h - 1, frame)
    c.vline(x, y, y + h - 1, frame)
    c.vline(x + w - 1, y, y + h - 1, frame)


def chest_skin(material):
    colors = MATERIALS[material]
    plate, frame, lock = colors["plate"], colors["frame"], colors["lock"]
    grained = material != "crystal"
    c = Canvas(CHEST_SKIN_SIZE, CHEST_SKIN_SIZE)
    for seed, box in enumerate(("lid", "bottom")):
        faces = box_faces(*CHEST_BOXES[box])
        for name, rect in faces.items():
            inside = (box == "lid" and name == "down") or (box == "bottom" and name == "up")
            if inside:
                interior_face(c, rect, plate, frame)
            else:
                framed_face(c, rect, plate, frame, seed, grained)
    # the lock: light metal, dark rim on its front, a keyhole
    lock_faces = box_faces(*CHEST_BOXES["lock"])
    for rect in lock_faces.values():
        fill_rect(c, *rect, lock)
    fx, fy, fw, fh = lock_faces["south"]
    fill_rect(c, fx, fy, fw, fh, shade(lock, -30))
    c.hline(fx, fx + fw - 1, fy, shade(lock, 20))
    c.set(fx, fy + 2, (40, 40, 44))
    c.set(fx + 1, fy + 2, (40, 40, 44))
    return c


def chest_skin_drawer(material):
    def draw():
        return chest_skin(material)

    draw.__name__ = f"chest_skin_{material}"
    return draw


# ------------------------------------------------ Iron Chests: screens

# Mirror of com.goodoldtimes.ironchests.ChestVariant and ChestLayout: the Java
# enum is the source; change both together.
# texture: (columns, rows, screen width, screen height)
CHEST_SCREENS = {
    "iron_chest": (9, 6, 184, 202),
    "gold_chest": (9, 9, 184, 256),
    "diamond_chest": (12, 9, 238, 256),  # also the crystal chest's screen
    "silver_chest": (9, 8, 184, 238),
}
SLOT_PITCH = 18
CHEST_LEFT = 12
CHEST_TOP = 8
PLAYER_INVENTORY_WIDTH = 9 * SLOT_PITCH
SCREEN_CANVAS = 256

PANEL = (198, 198, 198)
PANEL_LIGHT = (255, 255, 255)
PANEL_DARK = (85, 85, 85)
PANEL_EDGE = (0, 0, 0)
SLOT_FILL = (139, 139, 139)
SLOT_DARK = (55, 55, 55)
SLOT_LIGHT = (255, 255, 255)


def slot_positions(columns, rows, width, height):
    """Top-left item corner of every slot, as ChestLayout computes it."""
    positions = []
    for i in range(columns * rows):
        positions.append((CHEST_LEFT + (i % columns) * SLOT_PITCH, CHEST_TOP + (i // columns) * SLOT_PITCH))
    left = (width - PLAYER_INVENTORY_WIDTH) // 2 + 1
    for row in range(3):
        y = height - (4 - row) * SLOT_PITCH - 10
        positions += [(left + col * SLOT_PITCH, y) for col in range(9)]
    positions += [(left + col * SLOT_PITCH, height - 24) for col in range(9)]
    return positions


def slot_frame(c, x, y):
    """The 18 x 18 frame around an item at (x, y): dark top-left, light bottom-right."""
    fill_rect(c, x - 1, y - 1, 18, 18, SLOT_FILL)
    c.hline(x - 1, x + 15, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + 15, SLOT_DARK)
    c.hline(x, x + 16, y + 16, SLOT_LIGHT)
    c.vline(x + 16, y, y + 16, SLOT_LIGHT)


def chest_screen(columns, rows, width, height):
    c = Canvas(SCREEN_CANVAS, SCREEN_CANVAS)
    # panel with rounded corners: black outline, white bevel top-left, dark bevel bottom-right
    fill_rect(c, 1, 1, width - 2, height - 2, PANEL)
    c.hline(2, width - 3, 0, PANEL_EDGE)
    c.hline(2, width - 3, height - 1, PANEL_EDGE)
    c.vline(0, 2, height - 3, PANEL_EDGE)
    c.vline(width - 1, 2, height - 3, PANEL_EDGE)
    for corner in ((1, 1), (width - 2, 1), (1, height - 2), (width - 2, height - 2)):
        c.set(*corner, PANEL_EDGE)
    c.hline(2, width - 4, 1, PANEL_LIGHT)
    c.hline(2, width - 4, 2, PANEL_LIGHT)
    c.vline(1, 2, height - 4, PANEL_LIGHT)
    c.vline(2, 2, height - 4, PANEL_LIGHT)
    c.hline(3, width - 3, height - 2, PANEL_DARK)
    c.hline(3, width - 3, height - 3, PANEL_DARK)
    c.vline(width - 2, 3, height - 3, PANEL_DARK)
    c.vline(width - 3, 3, height - 3, PANEL_DARK)
    c.set(width - 3, 2, PANEL)
    c.set(2, height - 3, PANEL)
    for x, y in slot_positions(columns, rows, width, height):
        slot_frame(c, x, y)
    return c


def chest_screen_drawer(name):
    def draw():
        return chest_screen(*CHEST_SCREENS[name])

    draw.__name__ = f"chest_screen_{name}"
    return draw


# ------------------------------------------------ Iron Chests: upgrade items

# upgrade id: (source material, target material)
CHEST_UPGRADES = {
    "iron_to_gold_chest_upgrade": ("iron", "gold"),
    "gold_to_diamond_chest_upgrade": ("gold", "diamond"),
    "copper_to_silver_chest_upgrade": ("copper", "silver"),
    "silver_to_gold_chest_upgrade": ("silver", "gold"),
    "copper_to_iron_chest_upgrade": ("copper", "iron"),
    "diamond_to_crystal_chest_upgrade": ("diamond", "crystal"),
}


def upgrade_plate(source, target):
    """A square plate with cut corners, split on the diagonal: the source
    material on the top-left half, the target on the bottom-right half."""
    src = MATERIALS[source]
    dst = MATERIALS[target]
    c = Canvas()
    for y in range(3, 13):
        for x in range(3, 13):
            if (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
                continue
            color = src["plate"] if x + y < 15 else dst["plate"]
            if len(color) == 4:  # the crystal half stays visible in the inventory
                color = (*color[:3], 200)
            c.set(x, y, color)
    # the seam on the diagonal, and a light edge top-left, dark edge bottom-right per half
    for x in range(4, 12):
        c.set(x, 15 - x, dst["frame"])
    c.hline(4, 11, 3, shade(src["plate"][:3], 30))
    c.vline(3, 4, 11, shade(src["plate"][:3], 30))
    c.hline(4, 11, 12, dst["frame"])
    c.vline(12, 4, 11, dst["frame"])
    # two rivets
    c.set(5, 5, src["frame"])
    c.set(10, 10, dst["frame"])
    c.outline((40, 40, 44))
    return c


def upgrade_drawer(name):
    def draw():
        return upgrade_plate(*CHEST_UPGRADES[name])

    draw.__name__ = f"upgrade_{name}"
    return draw


TEXTURES = {
    "item/silver_ingot.png": silver_ingot,
}
for _material in ("iron", "gold", "diamond", "silver", "crystal"):
    TEXTURES[f"entity/chest/{_material}.png"] = chest_skin_drawer(_material)
for _screen in CHEST_SCREENS:
    TEXTURES[f"gui/container/{_screen}.png"] = chest_screen_drawer(_screen)
for _upgrade in CHEST_UPGRADES:
    TEXTURES[f"item/{_upgrade}.png"] = upgrade_drawer(_upgrade)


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
