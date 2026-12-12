"""Textures of IndustrialCraft 2's world resources: the rubber tree (wood, holes,
leaves, sapling), the sticky resin and its sheet, rubber, the treetap, and the
uranium ore and its drop.

Original art drawn here; the file names are the 1.2.5 ids, which the models of
Ic2ResourcesData reference.
"""

from textures import Canvas, grain, shade
from textures.core import _stone

# ------------------------------------------------ rubber wood

BARK = (112, 96, 74)
BARK_DARK = (78, 64, 48)
WOOD = (186, 158, 112)
RESIN = (222, 160, 46)


def _bark():
    """Greyish brown bark: vertical furrows of darker brown, grain all over."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(BARK, grain(x, y, 41) * 8))
    # furrows: each column x of the list runs down with a small sideways step
    for x0, y0, y1 in ((2, 0, 9), (3, 9, 15), (7, 2, 13), (11, 0, 6), (12, 6, 15), (14, 3, 11)):
        for y in range(y0, y1 + 1):
            c.set(x0, y, shade(BARK_DARK, grain(x0, y, 42) * 6))
    # a few light flecks on the ridges
    for x, y in ((5, 4), (9, 10), (0, 13), (13, 1), (5, 14)):
        c.set(x, y, shade(BARK, 22))
    return c


def rubber_wood():
    """The bark on the four sides of a trunk block with no hole."""
    return _bark()


def rubber_wood_top():
    """The cut end of the trunk: pale wood rings inside a ring of bark."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            # distance from the centre, squared, in half pixels
            dx = 2 * x - 15
            dy = 2 * y - 15
            d = max(abs(dx), abs(dy))
            if d >= 13:
                color = shade(BARK, grain(x, y, 43) * 8)
            elif d in (3, 7, 11):
                color = shade(WOOD, -34)
            else:
                color = shade(WOOD, grain(x, y, 44) * 6)
            c.set(x, y, color)
    c.set(7, 7, shade(WOOD, -50))
    c.set(8, 8, shade(WOOD, -50))
    return c


def _hole(fill, rim):
    """The bark with a round hole in the middle; `fill` paints its inside."""
    c = _bark()
    for y in range(5, 11):
        for x in range(6, 10):
            c.set(x, y, fill(x, y))
    for x in range(5, 11):
        for y in (6, 9):
            if x in (5, 10):
                c.set(x, y, fill(x, y))
    for x in range(6, 10):
        c.set(x, 4, rim)
        c.set(x, 11, shade(rim, -20))
    for y in range(6, 10):
        c.set(4, y, rim)
        c.set(11, y, shade(rim, -20))
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)):
        c.set(x, y, rim)
    return c


def rubber_wood_wet():
    """A hole full of amber resin, with a drop running down the bark below it."""
    def fill(x, y):
        if (x, y) in ((6, 5), (7, 5), (6, 6)):
            return shade(RESIN, 40)
        return shade(RESIN, grain(x, y, 45) * 10 - (y - 5) * 4)

    c = _hole(fill, (60, 46, 32))
    for y in (11, 12, 13):
        c.set(8, y, shade(RESIN, -10 * (y - 10)))
    return c


def rubber_wood_dry():
    """An empty hole: dark wood inside, a thin crust of dried resin at the bottom."""
    def fill(x, y):
        if y >= 9:
            return (126, 92, 40)
        return shade((44, 34, 24), grain(x, y, 46) * 5)

    return _hole(fill, (60, 46, 32))


# ------------------------------------------------ leaves and sapling

# The birch foliage colour of the game, drawn into the texture (the block takes no tint).
LEAF = (128, 167, 85)


def rubber_leaves():
    """Birch-green leaves with gaps, light and dark leaflets mixed."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            g = grain(x, y, 47)
            h = grain(y, x, 48)
            if g == -1 and h == -1:
                continue  # a gap in the foliage
            if g == 1 and h != -1:
                c.set(x, y, shade(LEAF, 24))
            elif h == 1:
                c.set(x, y, shade(LEAF, -26))
            else:
                c.set(x, y, LEAF)
    return c


def rubber_sapling():
    """A thin brown stem with two pairs of birch-green leaves."""
    c = Canvas()
    stem = (104, 82, 56)
    c.vline(7, 6, 15, stem)
    c.vline(8, 9, 15, shade(stem, -18))
    leaf = LEAF
    for x, y in ((4, 5), (5, 5), (5, 4), (6, 6), (3, 6), (4, 6), (5, 6)):
        c.set(x, y, leaf)
    for x, y in ((9, 7), (10, 7), (10, 6), (11, 6), (9, 8), (10, 8), (11, 7), (12, 7)):
        c.set(x, y, shade(leaf, -14))
    for x, y in ((6, 2), (7, 2), (7, 1), (8, 2), (6, 3), (7, 3), (8, 3), (7, 4), (8, 4), (7, 5)):
        c.set(x, y, shade(leaf, 16 if y < 3 else 0))
    c.set(5, 5, shade(leaf, 26))
    c.set(10, 7, shade(leaf, 10))
    return c


# ------------------------------------------------ sticky resin

def sticky_resin():
    """A drop of amber resin: a rounded blob, a bright highlight, a dark lower rim."""
    c = Canvas()
    rows = {4: (7, 8), 5: (6, 9), 6: (5, 10), 7: (4, 11), 8: (4, 11), 9: (4, 11), 10: (4, 11), 11: (5, 10), 12: (6, 9)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(RESIN, grain(x, y, 49) * 6 - max(0, y - 8) * 8))
    c.set(7, 3, RESIN)
    c.set(6, 6, (252, 232, 170))
    c.set(6, 7, (246, 210, 120))
    c.set(7, 6, (246, 210, 120))
    c.hline(6, 9, 12, shade(RESIN, -70))
    c.outline((96, 58, 12))
    return c


def resin_sheet():
    """The top of the sheet: a smear of amber resin, glossy streaks, darker pools."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(RESIN, grain(x, y, 50) * 10 - 12))
    for x, y in ((2, 3), (3, 3), (4, 4), (9, 2), (10, 2), (12, 9), (13, 9), (5, 11), (6, 11), (7, 12)):
        c.set(x, y, (250, 220, 140))
    for x, y in ((7, 6), (8, 6), (7, 7), (8, 7), (2, 13), (13, 4), (11, 13), (12, 13)):
        c.set(x, y, shade(RESIN, -58))
    return c


def rubber():
    """A dark grey ball of rubber with a dull highlight."""
    c = Canvas()
    body = (54, 54, 58)
    for y in range(4, 13):
        half = (4, 5, 6, 6, 6, 6, 6, 5, 4)[y - 4]
        for x in range(8 - half, 8 + half):
            c.set(x, y, shade(body, grain(x, y, 51) * 5 - max(0, y - 8) * 5))
    c.hline(6, 8, 5, (104, 104, 110))
    c.set(5, 6, (92, 92, 98))
    c.outline((22, 22, 26))
    return c


def treetap():
    """A wooden spout held like a tool: a short plank handle and a tapered spout with a drop."""
    c = Canvas()
    wood = (164, 124, 74)
    dark = (102, 74, 40)
    # handle, diagonal from the lower left
    for i in range(6):
        c.set(2 + i, 13 - i, wood)
        c.set(3 + i, 13 - i, shade(wood, -20))
    # body of the tap
    for y in range(4, 9):
        c.hline(7, 12, y, shade(wood, grain(7, y, 52) * 6))
    c.hline(7, 12, 4, shade(wood, 26))
    c.hline(7, 12, 8, dark)
    # spout, pointing right
    c.hline(12, 14, 6, shade(wood, 10))
    c.hline(12, 14, 7, dark)
    # a drop of resin under the spout
    c.set(14, 9, RESIN)
    c.set(14, 10, shade(RESIN, -30))
    c.outline((58, 40, 20))
    return c


# ------------------------------------------------ uranium

URANIUM = (92, 196, 72)
URANIUM_SPECKS = ((4, 3), (11, 4), (6, 9), (12, 11), (3, 13))


def uranium_ore():
    """The core's stone with lumps of green uranium, each with a bright core and a dark rim."""
    c = _stone()
    for cx, cy in URANIUM_SPECKS:
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1)):
            c.set(cx + dx, cy + dy, shade(URANIUM, grain(cx + dx, cy + dy, 53) * 12))
        c.set(cx, cy, (190, 246, 160))
        c.set(cx + 2, cy + 1, (40, 84, 34))
        c.set(cx + 1, cy + 2, (40, 84, 34))
    return c


def uranium_drop():
    """A rough green lump of uranium, lighter on the upper left, a dark outline."""
    c = Canvas()
    rows = {4: (6, 9), 5: (5, 10), 6: (4, 11), 7: (4, 12), 8: (3, 12), 9: (4, 12), 10: (4, 11), 11: (5, 10), 12: (7, 9)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(URANIUM, grain(x, y, 54) * 12 - (x + y - 12) * 4))
    for x, y in ((6, 5), (5, 6), (6, 6), (7, 5)):
        c.set(x, y, (190, 246, 160))
    c.outline((30, 64, 26))
    return c


TEXTURES = {
    "block/rubber_wood.png": rubber_wood,
    "block/rubber_wood_top.png": rubber_wood_top,
    "block/rubber_wood_wet.png": rubber_wood_wet,
    "block/rubber_wood_dry.png": rubber_wood_dry,
    "block/rubber_leaves.png": rubber_leaves,
    "block/rubber_sapling.png": rubber_sapling,
    "item/sticky_resin.png": sticky_resin,
    "block/resin_sheet.png": resin_sheet,
    "item/rubber.png": rubber,
    "item/treetap.png": treetap,
    "block/uranium_ore.png": uranium_ore,
    "item/uranium_drop.png": uranium_drop,
}
