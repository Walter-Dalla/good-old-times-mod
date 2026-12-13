"""Textures of IndustrialCraft 2's terraformer: its faces (side and top, idle and
active; the column models written by Ic2TerraformerData read
block/terraformer_side.png, block/terraformer_top.png and their _active pair),
the blank blueprint and the six programmed ones.

Original art drawn here; the file names are the ids the models of
Ic2TerraformerData reference.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_machines import machine_casing, window

TERRAFORMER_SEED = 170
GRASS = (78, 142, 52)
SOIL = (122, 86, 52)
STONE = (112, 112, 116)
GLOBE_SEA = (52, 92, 170)
GLOBE_LAND = (84, 150, 62)
LIT = (150, 230, 120)


def terraformer_face(top, lit):
    """The advanced casing. The top: a small globe, land on sea, ringed in light
    green while it works; the side: a window that shows a cut of ground (grass,
    soil, stone), with a light green band over it while it works."""
    c = machine_casing("advanced", TERRAFORMER_SEED + (1 if top else 0))
    if top:
        ring = LIT if lit else shade(GLOBE_SEA, -40)
        fill_rect(c, 4, 5, 8, 6, ring)
        fill_rect(c, 5, 4, 6, 8, ring)
        fill_rect(c, 5, 5, 6, 6, GLOBE_SEA)
        for x, y in ((6, 5), (7, 5), (6, 6), (9, 7), (9, 8), (8, 8), (6, 9)):
            c.set(x, y, GLOBE_LAND)
        return c
    window(c, 4, 4, 11, 11)
    for y in range(4, 12):
        if y < 6:
            color = LIT if lit else shade(GRASS, -60)
        elif y < 7:
            color = GRASS
        elif y < 10:
            color = SOIL
        else:
            color = STONE
        for x in range(4, 12):
            c.set(x, y, shade(color, grain(x, y, TERRAFORMER_SEED) * 10))
    return c


def terraformer_face_drawer(top, lit):
    def draw():
        return terraformer_face(top, lit)

    draw.__name__ = f"terraformer_{'top' if top else 'side'}" + ("_active" if lit else "")
    return draw


PAPER = (58, 96, 178)
GRID = (120, 160, 230)
EDGE = (30, 52, 110)

# The mark each program draws in the middle of the sheet: (pixels, colour).
MARKS = {
    "cultivation": ([(7, 10), (7, 9), (7, 8), (7, 7), (6, 7), (5, 6), (8, 6), (9, 5), (6, 6), (8, 7)], (90, 200, 70)),
    "irrigation": ([(7, 5), (7, 6), (6, 7), (7, 7), (8, 7), (6, 8), (7, 8), (8, 8), (6, 9), (7, 9), (8, 9), (7, 10)], (110, 200, 255)),
    "chilling": ([(7, 5), (7, 6), (7, 7), (7, 8), (7, 9), (5, 7), (6, 7), (8, 7), (9, 7), (5, 5), (9, 5), (5, 9), (9, 9)], (240, 250, 255)),
    "desertification": ([(x, y) for y in (8, 9, 10) for x in range(4, 11) if x >= 4 + (10 - y)], (230, 210, 130)),
    "flatification": ([(x, 9) for x in range(4, 11)] + [(x, 10) for x in range(4, 11)], (140, 100, 60)),
    "mushroom": ([(6, 6), (7, 6), (8, 6), (5, 7), (6, 7), (7, 7), (8, 7), (9, 7), (7, 8), (7, 9), (7, 10)], (210, 50, 50)),
}


def blueprint(mark=None):
    """A blue sheet with a light grid and a dark edge; a programmed one carries
    its mark in the middle."""
    c = Canvas()
    for y in range(2, 14):
        for x in range(3, 13):
            color = GRID if (x % 3 == 0 or y % 3 == 0) else PAPER
            c.set(x, y, shade(color, grain(x, y, 61) * 6))
    if mark is not None:
        pixels, color = MARKS[mark]
        for x, y in pixels:
            c.set(x, y, color)
    c.outline(EDGE)
    return c


def blueprint_drawer(mark):
    def draw():
        return blueprint(mark)

    draw.__name__ = f"{mark}_blueprint"
    return draw


TEXTURES = {
    "item/terraformer_blueprint.png": blueprint,
}
for _mark in MARKS:
    TEXTURES[f"item/{_mark}_blueprint.png"] = blueprint_drawer(_mark)
for _face in ("side", "top"):
    TEXTURES[f"block/terraformer_{_face}.png"] = terraformer_face_drawer(_face == "top", False)
    TEXTURES[f"block/terraformer_{_face}_active.png"] = terraformer_face_drawer(_face == "top", True)
