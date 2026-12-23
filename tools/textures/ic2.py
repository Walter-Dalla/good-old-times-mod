"""Textures of IndustrialCraft 2's EU network: the storage screen, and the
surfaces other modules build on.

The cables, the storage blocks and the transformers are cut from the original
sheets (tools/tables/sprites/texb.json).
"""

from textures import Canvas, grain, shade
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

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


# ------------------------------------------------ IC2: storage screen

# The screen of BatBox, MFE and MFSU: 176 x 166 used at the top left of a
# 256 x 256 sheet. The panel and the player inventory are the chest screen's
# with no chest slots (items from (8, 84), hotbar from (8, 142)); the screen
# class of the storage lane uses these coordinates, so change both together.
STORAGE_SCREEN = (176, 166)
STORAGE_SLOTS = ((56, 17), (56, 53))
CHARGE_INSIDE = (79, 34, 24, 16)  # x, y, width, height of the empty bar's inside
CHARGE_FILLED = (176, 14, 25, 16)  # the filled bar, blitted over the inside from the left
CHARGE_EMPTY = (44, 44, 48)
CHARGE_FULL = (88, 204, 255)


def charge_cells(c, x, y, w, h, color):
    """A bar of the colour: light top rows, dark bottom rows, a darker line
    every four columns between the cells."""
    for yy in range(h):
        amount = 40 if yy < 2 else 18 if yy < 5 else -30 if yy >= h - 2 else 0
        for xx in range(w):
            cell = -26 if xx % 4 == 3 else 0
            c.set(x + xx, y + yy, shade(color, amount + cell))


def storage_screen():
    width, height = STORAGE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in STORAGE_SLOTS:
        slot_frame(c, x, y)
    x, y, w, h = CHARGE_INSIDE
    c.hline(x - 1, x + w - 1, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + h - 1, SLOT_DARK)
    c.hline(x, x + w, y + h, SLOT_LIGHT)
    c.vline(x + w, y, y + h, SLOT_LIGHT)
    for yy in range(y, y + h):
        c.hline(x, x + w - 1, yy, CHARGE_EMPTY)
    for xx in range(x + 3, x + w, 4):
        c.vline(xx, y, y + h - 1, shade(CHARGE_EMPTY, -14))
    charge_cells(c, *CHARGE_FILLED, CHARGE_FULL)
    return c


TEXTURES = {
    "gui/container/eu_storage.png": storage_screen,
}
