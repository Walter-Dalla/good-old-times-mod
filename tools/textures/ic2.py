"""The surfaces of IndustrialCraft 2 other modules build on: casing, lamp and charge bar.

The cables, the storage blocks, the transformers and the storage screen are the
original sprites (tools/tables/sprites/texb.json, guib.json).
"""

from textures import Canvas, grain, shade

# ------------------------------------------------ casing and lamp, used by other modules


def metal_casing(plate, frame, seed, heavy):
    """A grained metal plate in a frame; the heavy casing adds an inner frame
    and a bolt in every corner."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(plate, grain(x, y, seed) * 6))
    _frame(c, frame, shade(plate, 26))
    if heavy:
        inner = shade(frame, 24)
        c.hline(3, 12, 3, inner)
        c.hline(3, 12, 12, inner)
        c.vline(3, 3, 12, inner)
        c.vline(12, 3, 12, inner)
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(x, y, shade(plate, 50))
            c.set(x + (1 if x < 8 else -1), y + (1 if y < 8 else -1), frame)
    else:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(x, y, shade(plate, 44))
    return c


def _frame(c, frame, light):
    """A one-pixel frame on the edges, a light line inside its top and left."""
    c.hline(0, 15, 0, frame)
    c.hline(0, 15, 15, frame)
    c.vline(0, 0, 15, frame)
    c.vline(15, 0, 15, frame)
    c.hline(1, 14, 1, light)
    c.vline(1, 1, 14, light)


def indicator(c, lamp):
    """A two-pixel lamp in a dark socket at the bottom middle of the face."""
    for y in range(12, 15):
        c.hline(6, 9, y, (20, 20, 22))
    c.hline(7, 8, 13, lamp)


# ------------------------------------------------ charge bar, used by other modules


def charge_cells(c, x, y, w, h, color):
    """A bar of the colour: light top rows, dark bottom rows, a darker line
    every four columns between the cells."""
    for yy in range(h):
        amount = 40 if yy < 2 else 18 if yy < 5 else -30 if yy >= h - 2 else 0
        for xx in range(w):
            cell = -26 if xx % 4 == 3 else 0
            c.set(x + xx, y + yy, shade(color, amount + cell))


TEXTURES = {}
