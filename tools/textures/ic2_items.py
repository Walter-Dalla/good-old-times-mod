"""Textures of IndustrialCraft 2's batteries: the RE battery, the energy and
lapotron crystals and the single-use battery.

Original art drawn here; the file names are the item ids, which the models of
Ic2ItemsData reference. One texture per item, whatever its charge.
"""

from textures import Canvas, fill_rect, grain, shade


def _cell_body(c, x0, x1, y0, y1, color, seed):
    """An upright cylinder: grain all over, a light left edge, a dark right edge."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(color, grain(x, y, seed) * 10))
        c.set(x0, y, shade(color, 36))
        c.set(x0 + 1, y, shade(color, 18))
        c.set(x1, y, shade(color, -40))


def re_battery():
    """A tin cell with a copper terminal on top and a red stripe of redstone."""
    c = Canvas()
    tin = (172, 180, 192)
    _cell_body(c, 5, 10, 3, 14, tin, 41)
    # copper terminal
    fill_rect(c, 7, 1, 2, 2, (204, 120, 66))
    c.set(7, 1, (236, 160, 104))
    # top cap
    c.hline(5, 10, 3, shade(tin, 40))
    # redstone stripe
    for y in range(7, 11):
        c.hline(6, 9, y, shade((178, 24, 20), grain(6, y, 42) * 12))
    c.hline(6, 9, 7, (226, 60, 50))
    # bottom cap
    c.hline(5, 10, 14, shade(tin, -50))
    c.outline((36, 38, 44))
    return c


def _crystal(light, body, dark, seed):
    """A cut gem standing on its point: a wide crown, facets, a bright glint."""
    c = Canvas()
    rows = ((6, 9), (4, 11), (3, 12), (3, 12), (4, 11), (5, 10), (6, 9), (7, 8))
    rows = ((5, 10),) + rows + ((7, 8),)
    for i, (x0, x1) in enumerate(rows):
        y = 2 + i
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(body, grain(x, y, seed) * 12))
        c.set(x0, y, light if i < 4 else body)
        c.set(x1, y, dark)
    # crown facets
    c.hline(5, 10, 2, light)
    c.hline(4, 11, 4, shade(body, 24))
    for y in range(5, 11):
        c.set(8, y, shade(dark, 20))
    # glint
    c.set(6, 5, (255, 255, 255))
    c.set(5, 6, shade(light, 30))
    c.outline(shade(dark, -50))
    return c


def energy_crystal():
    """A red crystal of packed redstone."""
    return _crystal((255, 140, 130), (200, 30, 30), (110, 10, 14), 43)


def lapotron_crystal():
    """A deep blue crystal, lapis around a red core."""
    c = _crystal((130, 160, 255), (34, 64, 190), (14, 28, 96), 44)
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        c.set(x, y, (220, 40, 36))
    return c


def single_use_battery():
    """A short dark cell with a copper wire on top: coal and redstone, used once."""
    c = Canvas()
    body = (70, 66, 62)
    _cell_body(c, 5, 10, 6, 14, body, 45)
    c.hline(5, 10, 6, shade(body, 34))
    c.hline(6, 9, 10, (178, 24, 20))
    c.hline(5, 10, 14, shade(body, -40))
    # copper wire
    c.vline(8, 2, 5, (204, 120, 66))
    c.set(7, 2, (236, 160, 104))
    c.set(9, 3, (150, 84, 44))
    c.outline((28, 26, 24))
    return c


TEXTURES = {
    "item/re_battery.png": re_battery,
    "item/energy_crystal.png": energy_crystal,
    "item/lapotron_crystal.png": lapotron_crystal,
    "item/single_use_battery.png": single_use_battery,
}
