"""IndustrialCraft 2's generators: nothing is drawn any more. The faces are the original tiles
(tools/tables/sprites/texfaces.json) and the five screens the original sheets
(tools/tables/sprites/guia.json). The flame gauge and the bar frame here are what
tools/textures/buildcraft.py still draws its engine screens with.
"""

from textures import fill_rect, grain, shade
from textures.ironchests import SLOT_DARK, SLOT_LIGHT

FIRE = ((255, 220, 90), (255, 140, 30), (196, 60, 20))
GAUGE = 14
BAR_EMPTY = (44, 44, 48)
GAUGE_EMPTY = (120, 120, 120)


def in_flame(x, y):
    """Whether the pixel (x, y) of a 14 x 14 gauge belongs to the flame."""
    half = (y + 1) * 6 // 14
    return y >= 1 and abs(x - 6.5) <= half and not (y < 6 and (x + y) % 5 == 0)


SHAPES = {"flame": in_flame}


def gauge_sprite(c, left, top, colours, shape):
    for y in range(GAUGE):
        band = colours[min(2, y * 3 // GAUGE)]
        for x in range(GAUGE):
            if SHAPES[shape](x, y):
                c.set(left + x, top + y, shade(band, grain(x, y, 5) * 6))


def gauge_empty(c, left, top, shape):
    for y in range(GAUGE):
        for x in range(GAUGE):
            if SHAPES[shape](x, y):
                c.set(left + x, top + y, shade(GAUGE_EMPTY, -24 if (x + y) % 2 else -14))


def bar_frame(c, x, y, w, h):
    """A sunken frame around the bar's inside, the empty bar in it."""
    c.hline(x - 1, x + w - 1, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + h - 1, SLOT_DARK)
    c.hline(x, x + w, y + h, SLOT_LIGHT)
    c.vline(x + w, y, y + h, SLOT_LIGHT)
    fill_rect(c, x, y, w, h, BAR_EMPTY)


TEXTURES = {}
