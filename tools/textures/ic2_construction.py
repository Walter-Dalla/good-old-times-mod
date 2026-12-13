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


TEXTURES = {
    "block/bronze_block.png": bronze_block,
    "block/uranium_block_side.png": uranium_block_side,
    "block/uranium_block_top.png": uranium_block_top,
}
