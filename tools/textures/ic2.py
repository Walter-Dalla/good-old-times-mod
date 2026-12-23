"""Textures of IndustrialCraft 2's EU network: the storage screen, and the
surfaces other modules build on.

The cables, the storage blocks and the transformers are cut from the original
sheets (tools/tables/sprites/texb.json).
"""

from textures import Canvas, grain, shade
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

# ------------------------------------------------ IC2: materials

COPPER = (206, 118, 64)
GOLD = (236, 196, 62)
IRON = (178, 180, 186)
TIN = (168, 176, 190)
RUBBER = (46, 44, 48)
GLASS = (210, 234, 242)

# ------------------------------------------------ IC2: cables

# Cable id: (kind, conductor colour, insulation layers). Kinds: "bare" (the
# metal itself), "insulated" (a rubber coat, banded once per layer), "glass"
# (the glass fibre), "detector" and "splitter" (insulated, with a status mark).
CABLES = {
    "copper_cable": ("insulated", COPPER, 1),
    "uninsulated_copper_cable": ("bare", COPPER, 0),
    "gold_cable": ("bare", GOLD, 0),
    "insulated_gold_cable": ("insulated", GOLD, 1),
    "double_insulated_gold_cable": ("insulated", GOLD, 2),
    "hv_cable": ("bare", IRON, 0),
    "insulated_hv_cable": ("insulated", IRON, 1),
    "double_insulated_hv_cable": ("insulated", IRON, 2),
    "quad_insulated_hv_cable": ("insulated", IRON, 4),
    "glass_fibre_cable": ("glass", GLASS, 0),
    "ultra_low_current_cable": ("bare", TIN, 0),
    "eu_detector_cable": ("detector", IRON, 1),
    "eu_splitter_cable": ("splitter", IRON, 1),
}

# Status marks of the detector and splitter cables: (idle, lit).
DETECTOR_LAMP = ((92, 38, 30), (255, 92, 60))
SPLITTER_LAMP = ((58, 70, 30), (196, 244, 72))
MARK_FRAME = (22, 22, 24)

# Shade of each row of a twisted strand, period 4: the strands read as a twist.
STRAND_SHADES = (24, 8, -8, -26)


def bare_surface(metal, seed, twisted=True):
    """Bare metal: strands running left to right, twisted (the shade climbs one
    row every two columns) or straight; tiles in both directions."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            phase = (y + (x // 2 if twisted else 0)) % 4
            c.set(x, y, shade(metal, STRAND_SHADES[phase] + grain(x, y, seed) * 5))
    return c


def rubber_surface(conductor, layers, seed):
    """A rubber coat with a ridge every 8 rows, the ridge as many rows thick as
    the coat has layers (so double and quad insulation read thicker), and a thin
    stripe of the conductor's colour that tells the metals apart."""
    c = Canvas()
    for y in range(16):
        row = y % 8
        if row == 0:
            amount = 28
        elif row < layers:
            amount = 14
        elif row == layers:
            amount = -16
        else:
            amount = 0
        for x in range(16):
            c.set(x, y, shade(RUBBER, amount + grain(x, y, seed) * 5))
    stripe = shade(conductor, -40)
    for y in range(16):
        if y % 8 != layers:
            c.set(11, y, stripe)
    return c


def glass_surface(seed):
    """Glass fibre: pale, nearly white fibres along the cable, a bright core."""
    c = Canvas()
    for y in range(16):
        amount = {1: 22, 3: -20}.get(y % 4, 0)
        for x in range(16):
            c.set(x, y, shade(GLASS, amount + grain(x, y, seed) * 4))
    c.hline(0, 15, 7, (246, 252, 255))
    c.hline(0, 15, 8, (236, 248, 252))
    return c


def detector_mark(c, lit):
    """A square lamp in a dark frame, in the middle of the surface."""
    lamp = DETECTOR_LAMP[1 if lit else 0]
    for y in range(5, 11):
        c.hline(5, 10, y, MARK_FRAME)
    for y in range(6, 10):
        c.hline(6, 9, y, lamp)
    c.set(6, 6, shade(lamp, 70 if lit else 20))


def splitter_mark(c, lit):
    """Two lamps side by side in one dark frame, split by a gap."""
    lamp = SPLITTER_LAMP[1 if lit else 0]
    for y in range(5, 11):
        c.hline(3, 12, y, MARK_FRAME)
    for y in range(6, 10):
        c.hline(4, 6, y, lamp)
        c.hline(9, 11, y, lamp)
    c.set(4, 6, shade(lamp, 60 if lit else 20))
    c.set(9, 6, shade(lamp, 60 if lit else 20))


def cable_surface(cable_id, lit=False):
    kind, conductor, layers = CABLES[cable_id]
    seed = list(CABLES).index(cable_id) + 20
    if kind == "bare":
        return bare_surface(conductor, seed, twisted=cable_id != "ultra_low_current_cable")
    if kind == "glass":
        return glass_surface(seed)
    c = rubber_surface(conductor, layers, seed)
    if kind == "detector":
        detector_mark(c, lit)
    elif kind == "splitter":
        splitter_mark(c, lit)
    return c


# ------------------------------------------------ IC2: storage blocks and transformers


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
