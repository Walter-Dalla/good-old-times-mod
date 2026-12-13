"""Textures of IndustrialCraft 2's construction blocks: the metal blocks, the
reinforced stone, glass and door, the iron fence, the rubber sheet and the
scaffolds.

Original art drawn here; the file names are the block ids, which the models of
Ic2ConstructionData reference.
"""

from textures import Canvas, grain, shade


def _plate(base, light, dark, seed):
    """A metal plate: grain all over, a light bevel on the top and left edges, a
    dark one on the bottom and right."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(base, grain(x, y, seed) * 6))
    c.hline(0, 15, 0, light)
    c.vline(0, 0, 15, light)
    c.hline(1, 15, 15, dark)
    c.vline(15, 1, 15, dark)
    return c


# ------------------------------------------------ metal blocks

def bronze_block():
    """A bronze plate with four rivets near the corners and a cross of seams."""
    base = (196, 132, 70)
    c = _plate(base, (238, 186, 120), (112, 70, 34), 41)
    c.hline(1, 14, 7, shade(base, -34))
    c.hline(1, 14, 8, shade(base, 22))
    c.vline(7, 1, 14, shade(base, -34))
    c.vline(8, 1, 14, shade(base, 22))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.set(x, y, (246, 206, 150))
        c.set(x + 1, y + 1, (96, 58, 26))
    return c


URANIUM = (74, 128, 58)


def uranium_block_side():
    """The side: dark green metal in three horizontal bands, each with a glowing seam."""
    c = _plate(URANIUM, (130, 190, 100), (30, 60, 24), 42)
    for y in (5, 10):
        c.hline(1, 14, y, (28, 56, 22))
        c.hline(1, 14, y + 1, (150, 220, 120))
    return c


def uranium_block_top():
    """Top and bottom: the same metal with the trefoil of a radiation mark in the middle."""
    c = _plate(URANIUM, (130, 190, 100), (30, 60, 24), 43)
    mark = (196, 250, 150)
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        c.set(x, y, mark)
    for x in range(6, 10):
        c.set(x, 3, mark)
        c.set(x, 4, mark)
    for d in range(3):
        c.set(3 + d, 10 + d, mark)
        c.set(4 + d, 10 + d, mark)
        c.set(12 - d, 10 + d, mark)
        c.set(11 - d, 10 + d, mark)
    return c


# ------------------------------------------------ reinforced blocks

ALLOY = (120, 126, 140)
STONE = (126, 126, 126)


def _reinforced_stone_face(seed):
    """Stone with grain, crossed by a grid of alloy bars every five pixels."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(STONE, grain(x, y, seed) * 10))
    for v in (0, 5, 10, 15):
        c.hline(0, 15, v, shade(ALLOY, -10))
        c.vline(v, 0, 15, shade(ALLOY, -10))
    for v in (0, 5, 10, 15):
        for w in (0, 5, 10, 15):
            c.set(v, w, shade(ALLOY, 40))
    return c


def reinforced_stone():
    return _reinforced_stone_face(51)


def reinforced_glass():
    """Clear glass: a faint blue tint inside an alloy frame, with an alloy cross and
    a few light streaks."""
    c = Canvas()
    tint = (200, 220, 236, 56)
    for y in range(16):
        for x in range(16):
            c.set(x, y, tint)
    frame = shade(ALLOY, -6)
    c.hline(0, 15, 0, frame)
    c.hline(0, 15, 15, frame)
    c.vline(0, 0, 15, frame)
    c.vline(15, 0, 15, frame)
    c.hline(1, 14, 7, ALLOY)
    c.vline(7, 1, 14, ALLOY)
    for d in range(3):
        c.set(3 + d, 4 - d, (240, 248, 255, 150))
        c.set(10 + d, 12 - d, (240, 248, 255, 150))
    return c


def _door_half(top):
    """One half of the reinforced door: a plate of reinforced stone in an alloy frame;
    the top half has a small barred window, the bottom one the handle."""
    c = _reinforced_stone_face(52 if top else 53)
    frame = shade(ALLOY, -24)
    c.vline(0, 0, 15, frame)
    c.vline(15, 0, 15, frame)
    if top:
        c.hline(0, 15, 0, frame)
        for y in range(4, 10):
            c.hline(4, 11, y, (40, 44, 52))
        c.vline(7, 4, 9, ALLOY)
        c.vline(8, 4, 9, ALLOY)
    else:
        c.hline(0, 15, 15, frame)
        c.set(12, 2, (220, 224, 232))
        c.set(12, 3, (150, 154, 164))
    return c


def reinforced_door_top():
    return _door_half(True)


def reinforced_door_bottom():
    return _door_half(False)


def reinforced_door_item():
    """The door held: a narrow upright slab with its window and handle."""
    c = Canvas()
    for y in range(1, 15):
        for x in range(4, 12):
            c.set(x, y, shade(STONE, grain(x, y, 54) * 10))
    for y in (1, 7, 14):
        c.hline(4, 11, y, shade(ALLOY, -10))
    c.vline(4, 1, 14, shade(ALLOY, -10))
    c.vline(11, 1, 14, shade(ALLOY, -10))
    c.hline(6, 9, 3, (40, 44, 52))
    c.hline(6, 9, 4, (40, 44, 52))
    c.set(10, 9, (220, 224, 232))
    c.outline((40, 42, 48))
    return c


# ------------------------------------------------ iron fence

def iron_fence():
    """Dark wrought iron with vertical streaks: the fence models cut the post and the
    rails out of it."""
    base = (104, 106, 112)
    c = Canvas()
    for y in range(16):
        for x in range(16):
            streak = 10 if x % 4 == 1 else (-12 if x % 4 == 3 else 0)
            c.set(x, y, shade(base, streak + grain(x, y, 61) * 6))
    for y in (0, 15):
        c.hline(0, 15, y, shade(base, -30))
    return c


# ------------------------------------------------ rubber sheet

def rubber_sheet():
    """Black rubber with a faint woven grain and a lighter stitched border."""
    base = (40, 40, 44)
    c = Canvas()
    for y in range(16):
        for x in range(16):
            weave = 6 if (x + y) % 4 == 0 else 0
            c.set(x, y, shade(base, weave + grain(x, y, 71) * 5))
    for v in range(1, 15, 2):
        c.set(v, 1, (88, 88, 94))
        c.set(v, 14, (88, 88, 94))
        c.set(1, v, (88, 88, 94))
        c.set(14, v, (88, 88, 94))
    return c


# ------------------------------------------------ scaffolds

WOOD = (156, 120, 72)
IRON = (150, 154, 162)


def _beam(c, x0, y0, x1, y1, color, seed):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(color, grain(x, y, seed) * 8))


def _scaffold_side(color, seed, braces):
    """An open frame: two posts at the edges, a beam top and bottom, a diagonal brace
    (two when reinforced); the gaps stay transparent."""
    c = Canvas()
    _beam(c, 0, 0, 1, 15, color, seed)
    _beam(c, 14, 0, 15, 15, color, seed)
    _beam(c, 0, 0, 15, 1, color, seed)
    _beam(c, 0, 14, 15, 15, color, seed)
    for d in range(2, 14):
        c.set(d, 15 - d, shade(color, -12))
        c.set(d + 1, 15 - d, shade(color, -12))
        if braces == 2:
            c.set(d, d, shade(color, 14))
            c.set(d + 1, d, shade(color, 14))
    c.hline(0, 15, 1, shade(color, -30))
    c.hline(0, 15, 14, shade(color, 24))
    return c


def _scaffold_top(color, seed):
    """The deck: boards side by side with dark seams between them."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(color, grain(x, y, seed) * 8))
    for x in (3, 7, 11, 15):
        c.vline(x, 0, 15, shade(color, -36))
    return c


def scaffold_side():
    return _scaffold_side(WOOD, 81, 1)


def scaffold_reinforced():
    return _scaffold_side(WOOD, 81, 2)


def scaffold_top():
    return _scaffold_top(WOOD, 82)


def iron_scaffold_side():
    return _scaffold_side(IRON, 83, 1)


def iron_scaffold_reinforced():
    return _scaffold_side(IRON, 83, 2)


def iron_scaffold_top():
    return _scaffold_top(IRON, 84)


TEXTURES = {
    "block/scaffold_side.png": scaffold_side,
    "block/scaffold_reinforced.png": scaffold_reinforced,
    "block/scaffold_top.png": scaffold_top,
    "block/iron_scaffold_side.png": iron_scaffold_side,
    "block/iron_scaffold_reinforced.png": iron_scaffold_reinforced,
    "block/iron_scaffold_top.png": iron_scaffold_top,
    "block/rubber_sheet.png": rubber_sheet,
    "block/iron_fence.png": iron_fence,
    "block/bronze_block.png": bronze_block,
    "block/uranium_block_side.png": uranium_block_side,
    "block/uranium_block_top.png": uranium_block_top,
    "block/reinforced_stone.png": reinforced_stone,
    "block/reinforced_glass.png": reinforced_glass,
    "block/reinforced_door_top.png": reinforced_door_top,
    "block/reinforced_door_bottom.png": reinforced_door_bottom,
    "item/reinforced_door.png": reinforced_door_item,
}
