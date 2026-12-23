"""Textures of IndustrialCraft 2's plain materials. The original sprites are used
(tools/tables/sprites/texa.json); what stays here is what other modules draw with.
"""

from textures import Canvas, grain, shade

# Width of the pile on each row, from the top row down (a heap, wider at the base).
PILE_ROWS = (2, 4, 6, 8, 10, 12, 12)


def _pile(color, seed, rows, bottom):
    """A heap of dust whose base sits on row `bottom`: a light rim on the upper-left
    slope, a dark one on the lower-right, grain all over, a dark outline."""
    c = Canvas()
    top = bottom - len(rows) + 1
    for i, width in enumerate(rows):
        y = top + i
        x0 = 8 - width // 2
        x1 = x0 + width - 1
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(color, grain(x, y, seed) * 14))
        c.set(x0, y, shade(color, 34))
        c.set(x1, y, shade(color, -40))
    c.hline(8 - rows[-1] // 2 + 1, 8 + rows[-1] // 2 - 1, bottom, shade(color, -34))
    # a few bright grains near the top
    c.set(8, top + 1, shade(color, 46))
    c.set(6, top + 3, shade(color, 40))
    c.set(9, top + 4, shade(color, 36))
    c.outline(shade(color, -90))
    return c


CELL_CAP = (150, 154, 162)

TEXTURES = {}
