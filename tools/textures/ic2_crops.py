"""Textures of IndustrialCraft 2's crops drawn here: the plants of today's game
that 1.95b did not know, one image per species and size. The sticks, the original
plants, the items and the two screens are the original sprites
(tools/tables/sprites/texb.json, guib.json).

A plant image is the original sticks (read from block/crop/stick.png) with the
plant drawn over them: the plant grows taller with its size, and the ripe stage
shows what it gives. The block file names are `block/crop/<species>_<size>.png`,
the species name in lower case with spaces as underscores; Ic2CropsData builds
the same names from the species list of the game.
"""

import importlib.util
from pathlib import Path

from textures import Canvas, grain, shade

# ------------------------------------------------ sticks

# The crop sticks every plant grows on: the tile cut from the original sheet, as committed, so that
# tools/cut-sprites.py runs before this module when the tile changes.
STICK_PNG = Path(__file__).resolve().parents[2] / "src/main/resources/assets/good-old-times/textures/block/crop/stick.png"


def _png_decoder():
    """decode() of tools/cut-sprites.py, whose hyphenated name no import statement takes."""
    spec = importlib.util.spec_from_file_location("cut_sprites", Path(__file__).resolve().parents[1] / "cut-sprites.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.decode


def _sticks():
    """A canvas holding the cut sticks, for a plant to be drawn over."""
    width, height, rows = _png_decoder()(STICK_PNG.read_bytes(), STICK_PNG.name)
    c = Canvas(width, height)
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            if pixel[3]:
                c.set(x, y, pixel)
    return c


# ------------------------------------------------ plants

# Each species: (name in the game, largest size, style, stem colour, leaf colour, ripe colour).
SPECIES = (
    ("Carrot", 3, "root", (70, 130, 40), (92, 160, 52), (236, 128, 28)),
    ("Potato", 4, "root", (76, 128, 46), (98, 154, 56), (204, 164, 92)),
    ("Beetroot", 4, "root", (120, 60, 60), (88, 144, 52), (164, 34, 52)),
    ("Sweet Berry", 4, "bush", (70, 96, 44), (52, 104, 56), (200, 30, 40)),
    ("Glow Berry", 3, "bush", (84, 112, 46), (76, 128, 56), (250, 196, 70)),
    ("Bamboo", 3, "reed", (92, 150, 40), (110, 172, 52), (124, 186, 60)),
    ("Torchflower", 3, "bloom", (74, 120, 50), (92, 140, 58), (236, 120, 32)),
    ("Pitcher Plant", 5, "bloom", (66, 116, 86), (86, 146, 110), (70, 160, 196)),
)


def file_name(name, size):
    """The texture path of a species at a size, as Ic2CropsData names it."""
    return f"block/crop/{name.lower().replace(' ', '_')}_{size}.png"


def _height(size, largest):
    """Rows the plant reaches above the ground: a sprout at size 1, nearly the whole image when ripe."""
    return 3 + (11 * size) // largest


def _stalk(c, x, top, stem, leaf, seed):
    """One upright stalk from the ground to `top`, a leaf every few rows on alternating sides."""
    for y in range(top, 16):
        c.set(x, y, shade(stem, grain(x, y, seed) * 8))
    side = -1
    for y in range(15 - 2, top, -3):
        c.set(x + side, y, shade(leaf, grain(x, y, seed + 1) * 10))
        c.set(x + 2 * side, y - 1, shade(leaf, 12))
        side = -side


def _blob(c, cx, cy, radius, color, seed):
    for y in range(cy - radius, cy + radius + 1):
        for x in range(cx - radius, cx + radius + 1):
            if (x - cx) ** 2 + (y - cy) ** 2 <= radius * radius + radius:
                c.set(x, y, shade(color, grain(x, y, seed) * 10 - (y - cy) * 6))


def _plant(name, size, largest, style, stem, leaf, ripe):
    c = _sticks()
    top = 16 - _height(size, largest)
    is_ripe = size == largest
    seed = 70 + len(name)
    if style == "reed":
        for x in (4, 7, 10, 12):
            for y in range(top + (x % 2), 16):
                c.set(x, y, shade(stem if y % 4 else shade(leaf, -30), grain(x, y, seed) * 8))
    elif style == "root":
        # a tuft of leaves; the top of the root shows at the ground as it swells
        for x in (4, 7, 9, 12):
            for y in range(top + (x % 3), 15):
                c.set(x, y, shade(stem, grain(x, y, seed) * 8))
            c.set(x - 1, top + (x % 3) + 1, shade(leaf, grain(x, top, seed + 1) * 10))
            c.set(x + 1, top + (x % 3) + 2, shade(leaf, 10))
        if size >= largest - 1:
            radius = 2 if is_ripe else 1
            for x in (5, 10):
                _blob(c, x, 15 - radius + 1, radius, ripe if is_ripe else shade(ripe, 40), seed + 7)
    elif style == "bush":
        # a round bush that fills out; berries from the size before the largest
        width = 2 + (5 * size) // largest
        for y in range(top, 16):
            for x in range(8 - width, 8 + width):
                if grain(x, y, seed + 4) != -1:
                    c.set(x, y, shade(leaf if (x + y) % 3 else stem, grain(x, y, seed + 5) * 12))
        if size >= largest - 1:
            berry = ripe if is_ripe else shade(ripe, -50)
            for x, y in ((6, top + 2), (10, top + 3), (8, top + 5), (5, top + 6), (11, top + 7)):
                if y < 16:
                    c.set(x, y, berry)
                    c.set(x, min(y + 1, 15), shade(berry, -40))
    elif style == "bloom":
        # a single tall flower that opens only at its largest size
        for x in (7, 9):
            _stalk(c, x, top + 1, stem, leaf, seed)
        cx = 8
        if is_ripe:
            for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1), (-1, -1), (1, 1), (1, -1), (-1, 1), (0, -2), (-2, 0), (2, 0)):
                c.set(cx + dx, top + 1 + dy, shade(ripe, grain(dx, dy, seed) * 12))
            c.set(cx, top + 1, shade(ripe, 50))
        elif size >= largest - 1:
            for dy in (0, 1):
                c.set(cx, top + 1 + dy, shade(ripe, -30))
                c.set(cx - 1, top + 2 + dy, shade(leaf, 20))
    return c


def _plant_textures():
    textures = {}
    for name, largest, style, stem, leaf, ripe in SPECIES:
        for size in range(1, largest + 1):
            textures[file_name(name, size)] = (
                lambda n=name, s=size, l=largest, st=style, a=stem, b=leaf, r=ripe: _plant(n, s, l, st, a, b, r))
    return textures


TEXTURES = _plant_textures()
