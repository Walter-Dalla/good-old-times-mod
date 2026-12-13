"""Textures of IndustrialCraft 2's crops: the crop sticks (single and double),
one image per plant species and size growing on them, and the items of the area.

Original art drawn here. A plant image is the sticks with the plant drawn over
them: the plant grows taller with its size, and the ripe stage shows what it
gives. The block file names are `block/crop/<species>_<size>.png`, the species
name in lower case with spaces as underscores; Ic2CropsData builds the same
names from the species list of the game.

The crop-matron's faces are block/cropmatron_front.png and block/cropmatron_side.png
(the model Ic2CropsData writes). Its screen coordinates are the ones of CropmatronMenu (slots) and
CropmatronScreen (energy gauge): change them together.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_machines import (BOLT_EMPTY, BOLT_FULL, MACHINE_SCREEN, bolt, lamp, machine_casing, machine_side,
                                   window)
from textures.ic2_materials import CELL_CAP
from textures.ironchests import SLOT_FILL, chest_screen, slot_frame, slot_positions

STICK = (150, 112, 64)
STICK_DARK = (98, 70, 36)

# ------------------------------------------------ sticks


def _sticks(double=False):
    """Two upright sticks pushed into the ground, tied by a cord; the double stick has crossbars."""
    c = Canvas()
    for x in (4, 11):
        for y in range(4, 16):
            c.set(x, y, shade(STICK, grain(x, y, 61) * 8))
            c.set(x + 1, y, shade(STICK_DARK, grain(x + 1, y, 62) * 6))
        c.set(x, 3, shade(STICK, 24))
        c.set(x + 1, 3, STICK)
    if double:
        for y in (6, 11):
            for x in range(3, 14):
                if x not in (4, 5, 11, 12):
                    c.set(x, y, shade(STICK, grain(x, y, 63) * 8 - (8 if y == 11 else 0)))
            c.set(3, y, STICK_DARK)
            c.set(13, y, STICK_DARK)
    # the cord tying each stick
    for x in (4, 11):
        c.set(x, 8, (214, 204, 168))
        c.set(x + 1, 8, (176, 166, 132))
    return c


def stick():
    return _sticks(False)


def double_stick():
    return _sticks(True)


def crop_item():
    """Two sticks lying crossed, as held in the hand."""
    c = Canvas()
    for i in range(11):
        c.set(3 + i, 13 - i, shade(STICK, grain(i, 0, 64) * 8))
        c.set(4 + i, 13 - i, STICK_DARK)
        c.set(2 + i, 3 + i, shade(STICK, grain(i, 1, 65) * 8 + 10))
        c.set(2 + i, 4 + i, STICK_DARK)
    c.set(7, 8, (214, 204, 168))
    c.set(8, 8, (214, 204, 168))
    c.outline((60, 42, 20))
    return c


def crop_seed():
    """A small cloth bag tied at the neck, a few seeds spilling at its foot."""
    c = Canvas()
    cloth = (200, 178, 128)
    rows = {6: (6, 9), 7: (5, 10), 8: (4, 11), 9: (4, 11), 10: (4, 11), 11: (4, 11), 12: (5, 10), 13: (6, 9)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(cloth, grain(x, y, 66) * 8 - max(0, x - 8) * 6))
    c.hline(6, 9, 4, shade(cloth, -10))
    c.hline(7, 8, 3, shade(cloth, 10))
    c.hline(6, 9, 5, (120, 70, 40))
    for x, y in ((11, 14), (13, 13), (12, 14)):
        c.set(x, y, (150, 120, 50))
    c.outline((86, 64, 34))
    return c


# ------------------------------------------------ care items


def fertilizer():
    """A heap of dark, crumbly fertilizer with pale grains of bone in it."""
    c = Canvas()
    earth = (92, 70, 48)
    rows = {7: (6, 9), 8: (5, 10), 9: (4, 11), 10: (3, 12), 11: (3, 12), 12: (2, 13), 13: (2, 13)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(earth, grain(x, y, 67) * 14 - (y - 7) * 3))
    for x, y in ((6, 9), (9, 8), (4, 12), (11, 11), (8, 12), (7, 10)):
        c.set(x, y, (226, 222, 200))
    c.outline((48, 36, 24))
    return c


def hydration_cell():
    """A cell of clear blue water with green drops in it, a metal cap and bottom."""
    c = Canvas()
    water = (64, 140, 230)
    for y in range(4, 13):
        c.hline(5, 10, y, shade(water, grain(5, y, 68) * 6))
    c.vline(6, 5, 11, shade(water, 60))
    c.vline(10, 4, 12, shade(water, -40))
    for x, y in ((8, 6), (7, 9), (9, 11)):
        c.set(x, y, (110, 210, 90))
    c.hline(6, 9, 2, CELL_CAP)
    c.hline(5, 10, 3, shade(CELL_CAP, -20))
    c.hline(5, 10, 13, shade(CELL_CAP, -30))
    c.outline((50, 54, 62))
    return c


def weed_ex():
    """A spray can: a grey can with a green label band and a red nozzle."""
    c = Canvas()
    tin = (170, 176, 186)
    for y in range(5, 15):
        c.hline(5, 10, y, shade(tin, grain(5, y, 69) * 4 + (3 - abs(y - 9))))
    for y in range(8, 12):
        c.hline(5, 10, y, shade((70, 150, 60), grain(7, y, 70) * 6))
    c.set(7, 9, (230, 230, 230))
    c.set(8, 10, (230, 230, 230))
    c.hline(6, 9, 4, shade(tin, -30))
    c.vline(7, 2, 3, (190, 40, 40))
    c.set(8, 2, (190, 40, 40))
    c.set(9, 2, (230, 120, 120))
    c.vline(10, 5, 14, shade(tin, -40))
    c.outline((48, 52, 58))
    return c


def grin_powder():
    """A small pile of pale violet powder with darker specks."""
    c = Canvas()
    powder = (196, 150, 210)
    rows = {8: (7, 8), 9: (6, 9), 10: (5, 10), 11: (4, 11), 12: (3, 12), 13: (3, 12)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(powder, grain(x, y, 71) * 14 - (y - 8) * 4))
    for x, y in ((6, 11), (9, 10), (10, 12), (5, 13)):
        c.set(x, y, (120, 60, 140))
    c.outline((90, 50, 100))
    return c


# ------------------------------------------------ crop products


def terra_wart():
    """A knobbly blue wart, lighter on top, with a pale sheen."""
    c = Canvas()
    blue = (70, 120, 200)
    for cx, cy, r in ((7, 9, 3), (10, 8, 2), (5, 11, 2), (9, 11, 2)):
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    c.set(x, y, shade(blue, grain(x, y, 72) * 12 - (y - 8) * 6))
    for x, y in ((6, 7), (7, 7), (10, 7)):
        c.set(x, y, (170, 210, 250))
    c.outline((30, 50, 100))
    return c


def coffee_beans():
    """Three dark brown beans, each split by a pale groove."""
    c = Canvas()
    bean = (104, 62, 34)
    for cx, cy in ((5, 6), (10, 8), (6, 11)):
        for y in range(cy - 2, cy + 3):
            for x in range(cx - 1, cx + 2):
                c.set(x, y, shade(bean, grain(x, y, 73) * 10 - (y - cy) * 6))
        c.set(cx - 2, cy, shade(bean, -10))
        c.set(cx + 2, cy, shade(bean, -20))
        c.vline(cx, cy - 1, cy + 1, (180, 140, 100))
    c.outline((48, 28, 14))
    return c


def hops():
    """A pale green hop cone of overlapping scales on a short stem."""
    c = Canvas()
    green = (150, 196, 92)
    rows = {4: (7, 8), 5: (6, 9), 6: (5, 10), 7: (5, 10), 8: (5, 10), 9: (5, 10), 10: (6, 9), 11: (6, 9), 12: (7, 8)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            scale = (x + y) % 3 == 0
            c.set(x, y, shade(green, (-26 if scale else 0) + grain(x, y, 74) * 8))
    c.vline(8, 1, 3, (90, 120, 50))
    c.set(9, 2, (110, 150, 60))
    c.outline((60, 90, 36))
    return c


# ------------------------------------------------ plants

# Each species: (name in the game, largest size, style, stem colour, leaf colour, ripe colour).
SPECIES = (
    ("Weed", 3, "weed", (62, 92, 34), (80, 118, 40), (96, 132, 44)),
    ("Wheat", 7, "grain", (110, 150, 54), (132, 176, 66), (214, 184, 82)),
    ("Pumpkin", 4, "stem", (92, 138, 48), (112, 160, 58), (222, 132, 30)),
    ("Melon", 4, "stem", (92, 138, 48), (112, 160, 58), (98, 162, 40)),
    ("Dandelion", 4, "flower", (82, 136, 46), (100, 156, 54), (246, 222, 48)),
    ("Rose", 4, "flower", (82, 136, 46), (100, 156, 54), (210, 38, 36)),
    ("Blackthorn", 4, "flower", (70, 104, 46), (84, 120, 52), (40, 34, 44)),
    ("Tulip", 4, "flower", (82, 136, 46), (100, 156, 54), (150, 72, 196)),
    ("Cyazint", 4, "flower", (82, 136, 46), (100, 156, 54), (56, 150, 214)),
    ("Venomilia", 5, "flower", (90, 120, 56), (110, 140, 64), (176, 60, 210)),
    ("Reed", 3, "reed", (132, 186, 92), (150, 204, 104), (170, 214, 120)),
    ("Stickreed", 4, "reed", (132, 186, 92), (150, 204, 104), (224, 162, 52)),
    ("Cocoa", 4, "stem", (96, 120, 52), (118, 146, 60), (128, 80, 42)),
    ("Ferru", 4, "leafy", (96, 100, 96), (138, 142, 140), (206, 196, 186)),
    ("Aurelia", 4, "leafy", (120, 110, 60), (196, 168, 62), (250, 222, 80)),
    ("Redwheat", 7, "grain", (128, 104, 70), (150, 118, 80), (206, 42, 30)),
    ("Nether Wart", 3, "wart", (130, 32, 34), (160, 40, 42), (196, 54, 58)),
    ("Terra Wart", 3, "wart", (40, 82, 140), (54, 108, 176), (90, 150, 220)),
    ("Coffee", 5, "leafy", (90, 110, 56), (64, 120, 46), (168, 48, 34)),
    ("Hops", 7, "grain", (86, 132, 48), (104, 158, 56), (174, 208, 96)),
    # the plants of today's game (ids 20 to 27)
    ("Carrot", 3, "root", (70, 130, 40), (92, 160, 52), (236, 128, 28)),
    ("Potato", 4, "root", (76, 128, 46), (98, 154, 56), (204, 164, 92)),
    ("Beetroot", 4, "root", (120, 60, 60), (88, 144, 52), (164, 34, 52)),
    ("Sweet Berry", 4, "bush", (70, 96, 44), (52, 104, 56), (200, 30, 40)),
    ("Glow Berry", 3, "bush", (84, 112, 46), (76, 128, 56), (250, 196, 70)),
    ("Bamboo", 3, "reed", (92, 150, 40), (110, 172, 52), (124, 186, 60)),
    ("Torchflower", 3, "bloom", (74, 120, 50), (92, 140, 58), (236, 120, 32)),
    ("Pitcher Plant", 5, "bloom", (66, 116, 86), (86, 146, 110), (70, 160, 196)),
)


def file_name(name, size):
    """The texture path of a species at a size, as Ic2CropsData names it."""
    return f"block/crop/{name.lower().replace(' ', '_')}_{size}.png"


def _height(size, largest):
    """Rows the plant reaches above the ground: a sprout at size 1, nearly the whole image when ripe."""
    return 3 + (11 * size) // largest


def _stalk(c, x, top, stem, leaf, seed):
    """One upright stalk from the ground to `top`, a leaf every few rows on alternating sides."""
    for y in range(top, 16):
        c.set(x, y, shade(stem, grain(x, y, seed) * 8))
    side = -1
    for y in range(15 - 2, top, -3):
        c.set(x + side, y, shade(leaf, grain(x, y, seed + 1) * 10))
        c.set(x + 2 * side, y - 1, shade(leaf, 12))
        side = -side


def _blob(c, cx, cy, radius, color, seed):
    for y in range(cy - radius, cy + radius + 1):
        for x in range(cx - radius, cx + radius + 1):
            if (x - cx) ** 2 + (y - cy) ** 2 <= radius * radius + radius:
                c.set(x, y, shade(color, grain(x, y, seed) * 10 - (y - cy) * 6))


def _plant(name, size, largest, style, stem, leaf, ripe):
    c = _sticks(False)
    top = 16 - _height(size, largest)
    is_ripe = size == largest
    seed = 70 + len(name)
    if style == "weed":
        # a ragged tuft that spreads sideways as it grows
        for i, x in enumerate((2, 4, 6, 7, 9, 11, 13)):
            reach = top + (i % 3) * 2
            for y in range(reach, 16):
                c.set(x + (y % 2), y, shade(stem if i % 2 else leaf, grain(x, y, seed) * 10))
        for x in range(1, 15, 3):
            c.set(x, top + 1, shade(ripe, 10))
    elif style == "grain":
        for x in (3, 6, 9, 12):
            _stalk(c, x, top + (x % 3), stem, leaf, seed)
            if size >= largest - 1:
                head = ripe if is_ripe else shade(leaf, 20)
                for y in range(top + (x % 3) - 1, top + (x % 3) + 3):
                    c.set(x, y, shade(head, grain(x, y, seed + 2) * 12))
                    c.set(x + 1, y + 1, shade(head, -20))
    elif style == "stem":
        for x in (5, 10):
            _stalk(c, x, top, stem, leaf, seed)
        for x in range(3, 13):
            c.set(x, top + 1, shade(leaf, grain(x, top, seed) * 10))
        if is_ripe:
            _blob(c, 8, 12, 3, ripe, seed + 3)
            if name == "Melon":
                for y in range(9, 16):
                    c.set(7, y, shade(ripe, -40))
                    c.set(9, y, shade(ripe, -40))
        elif size == largest - 1:
            _blob(c, 8, 13, 1, shade(ripe, 30), seed + 3)
    elif style == "flower":
        for x in (6, 9):
            _stalk(c, x, top + 1, stem, leaf, seed)
        if size >= largest - 1:
            bloom = ripe if size >= 4 else shade(leaf, 20)
            cx = 8
            for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1), (-1, -1), (1, 1), (1, -1), (-1, 1)):
                c.set(cx + dx, top + 1 + dy, shade(bloom, grain(dx, dy, seed) * 12))
            c.set(cx, top + 1, (248, 232, 120) if size >= 4 else shade(leaf, 30))
            if size == 5:
                # the poisonous stage: a second flower and pale spots
                for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
                    c.set(4 + dx, top + 5 + dy, bloom)
                c.set(4, top + 5, (230, 230, 230))
    elif style == "reed":
        for x in (4, 7, 10, 12):
            for y in range(top + (x % 2), 16):
                c.set(x, y, shade(stem if y % 4 else shade(leaf, -30), grain(x, y, seed) * 8))
        if is_ripe and name == "Stickreed":
            for x, y in ((7, top + 3), (10, top + 5), (4, top + 6)):
                c.set(x + 1, y, ripe)
                c.set(x + 1, y + 1, shade(ripe, -30))
    elif style == "leafy":
        _stalk(c, 8, top, stem, stem, seed)
        width = 1 + (6 * size) // largest
        for y in range(top, 15, 2):
            for x in range(8 - width, 8 + width + 1):
                if grain(x, y, seed + 4) != -1:
                    c.set(x, y, shade(leaf, grain(x, y, seed + 5) * 12))
        if is_ripe:
            for x, y in ((5, top + 2), (10, top + 3), (7, top + 5), (11, top + 7), (4, top + 6)):
                c.set(x, y, ripe)
                c.set(x, y + 1, shade(ripe, -40))
    elif style == "wart":
        for x in (5, 8, 11):
            for y in range(top + 2, 16):
                c.set(x, y, shade(stem, grain(x, y, seed) * 8))
            _blob(c, x, top + 1, 1 if size < largest else 2, ripe if size > 1 else leaf, seed + 6)
    elif style == "root":
        # a tuft of leaves; the top of the root shows at the ground as it swells
        for x in (4, 7, 9, 12):
            for y in range(top + (x % 3), 15):
                c.set(x, y, shade(stem, grain(x, y, seed) * 8))
            c.set(x - 1, top + (x % 3) + 1, shade(leaf, grain(x, top, seed + 1) * 10))
            c.set(x + 1, top + (x % 3) + 2, shade(leaf, 10))
        if size >= largest - 1:
            radius = 2 if is_ripe else 1
            for x in (5, 10):
                _blob(c, x, 15 - radius + 1, radius, ripe if is_ripe else shade(ripe, 40), seed + 7)
    elif style == "bush":
        # a round bush that fills out; berries from the size before the largest
        width = 2 + (5 * size) // largest
        for y in range(top, 16):
            for x in range(8 - width, 8 + width):
                if grain(x, y, seed + 4) != -1:
                    c.set(x, y, shade(leaf if (x + y) % 3 else stem, grain(x, y, seed + 5) * 12))
        if size >= largest - 1:
            berry = ripe if is_ripe else shade(ripe, -50)
            for x, y in ((6, top + 2), (10, top + 3), (8, top + 5), (5, top + 6), (11, top + 7)):
                if y < 16:
                    c.set(x, y, berry)
                    c.set(x, min(y + 1, 15), shade(berry, -40))
    elif style == "bloom":
        # a single tall flower that opens only at its largest size
        for x in (7, 9):
            _stalk(c, x, top + 1, stem, leaf, seed)
        cx = 8
        if is_ripe:
            for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1), (-1, -1), (1, 1), (1, -1), (-1, 1), (0, -2), (-2, 0), (2, 0)):
                c.set(cx + dx, top + 1 + dy, shade(ripe, grain(dx, dy, seed) * 12))
            c.set(cx, top + 1, shade(ripe, 50))
        elif size >= largest - 1:
            for dy in (0, 1):
                c.set(cx, top + 1 + dy, shade(ripe, -30))
                c.set(cx - 1, top + 2 + dy, shade(leaf, 20))
    return c


# ------------------------------------------------ crop-matron faces

CROPMATRON_SEED = 150
SPROUT = (70, 160, 60)
NOZZLE = (150, 152, 158)
DROP = (90, 150, 235)


def cropmatron_front():
    """The steel casing with a window onto a sprout under a spray nozzle that
    drips water, and the lamp below."""
    c = machine_casing("steel", CROPMATRON_SEED)
    window(c, 4, 3, 11, 10)
    c.hline(6, 9, 3, NOZZLE)
    c.hline(7, 8, 4, shade(NOZZLE, -30))
    for x, y in ((7, 6), (9, 5), (6, 7)):
        c.set(x, y, DROP)
    c.vline(8, 7, 10, shade(SPROUT, -30))
    for x, y in ((6, 8), (7, 8), (9, 7), (10, 7), (7, 9), (9, 9)):
        c.set(x, y, shade(SPROUT, grain(x, y, CROPMATRON_SEED) * 12))
    c.hline(4, 11, 10, (98, 70, 36))
    lamp(c, False)
    return c


def cropmatron_side():
    """The steel casing with the vent of the electric machines."""
    c = machine_casing("steel", CROPMATRON_SEED + 1)
    machine_side(c, "steel", False)
    return c


# ------------------------------------------------ crop-matron screen

# 176 x 166 used at the top left of a 256 x 256 sheet.
CROPMATRON_FIRST_SLOT = (62, 20)  # the fertilizer column's top slot
CROPMATRON_COLUMN_STEP = 36
CROPMATRON_ROW_STEP = 18
CROPMATRON_ENERGY_FRAME = (26, 38, 14, 14)  # the empty gauge, left of the slots
CROPMATRON_ENERGY_SPRITE = (176, 0, 14, 14)  # the full gauge, drawn from the bottom up
GHOST = shade(SLOT_FILL, -26)


def _ghost(c, x, y, item):
    """The outline of `item` greyed into the slot at (x, y): which item the column takes."""
    icon = item()
    for dy in range(16):
        for dx in range(16):
            if icon.get(dx, dy)[3]:
                c.set(x + dx, y + dy, GHOST)


def cropmatron_screen():
    """Three columns of three slots (fertilizer, hydration cells, weed-ex), the
    top slot of each with its item greyed in; the energy gauge; and in the sheet
    the full gauge."""
    width, height = MACHINE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    x0, y0 = CROPMATRON_FIRST_SLOT
    for column, item in enumerate((fertilizer, hydration_cell, weed_ex)):
        x = x0 + column * CROPMATRON_COLUMN_STEP
        for row in range(3):
            slot_frame(c, x, y0 + row * CROPMATRON_ROW_STEP)
        _ghost(c, x, y0, item)

    x, y, w, h = CROPMATRON_ENERGY_FRAME
    sx, sy, sw, sh = CROPMATRON_ENERGY_SPRITE
    assert sw <= w and sh <= h, "the full gauge is larger than its frame"
    bolt(c, x, y, BOLT_EMPTY)
    bolt(c, sx, sy, BOLT_FULL)
    return c


# ------------------------------------------------ cropnalyzer

CROPNALYZER_SEED = 152
CROPNALYZER_INPUT = (8, 7)  # the seed bag going in
CROPNALYZER_OUTPUT = (41, 7)  # the scanned bag
CROPNALYZER_ENERGY = (152, 7)  # the battery
CROPNALYZER_HOTBAR = (8, 142)  # the first hotbar slot; nothing else of the inventory shows
CROPNALYZER_DISPLAY = (5, 31, 166, 106)  # x, y, width, height of the dark panel the scan lines are written on
DISPLAY_FILL = (24, 40, 26)
DISPLAY_RIM = (12, 20, 12)
PANEL_LIGHT_RIM = (90, 110, 92)


def cropnalyzer():
    """A hand-held box with a slot at the top, a dark screen showing a sprout and two buttons."""
    c = Canvas()
    body = (176, 168, 120)
    for y in range(3, 15):
        for x in range(3, 13):
            c.set(x, y, shade(body, grain(x, y, CROPNALYZER_SEED) * 8 - max(0, x - 9) * 8))
    c.hline(6, 9, 3, (60, 56, 40))
    fill_rect(c, 4, 5, 8, 6, DISPLAY_FILL)
    c.vline(8, 7, 9, (70, 160, 60))
    c.set(7, 7, (110, 200, 80))
    c.set(9, 6, (110, 200, 80))
    c.set(7, 6, (110, 200, 80))
    fill_rect(c, 4, 12, 2, 2, (200, 60, 50))
    fill_rect(c, 7, 12, 2, 2, (60, 160, 60))
    fill_rect(c, 10, 12, 2, 2, (60, 110, 200))
    c.outline((50, 46, 30))
    return c


def cropnalyzer_screen():
    """The bag slot in, an arrow, the bag slot out, the battery slot; the dark
    display for the scan lines; and the hotbar only."""
    width, height = MACHINE_SCREEN
    positions = slot_positions(0, 0, width, height)
    assert positions[27] == CROPNALYZER_HOTBAR, "the chest screen's hotbar moved"
    c = chest_screen(0, 0, width, height)
    x, y, w, h = CROPNALYZER_DISPLAY
    # the display covers the three inventory rows the chest screen drew
    assert all(y <= sy - 1 and sy + 17 <= y + h for _, sy in positions[:27]), "the display leaves an inventory row"
    fill_rect(c, x, y, w, h, DISPLAY_FILL)
    c.hline(x, x + w - 1, y, DISPLAY_RIM)
    c.vline(x, y, y + h - 1, DISPLAY_RIM)
    c.hline(x + 1, x + w - 1, y + h - 1, PANEL_LIGHT_RIM)
    c.vline(x + w - 1, y + 1, y + h - 1, PANEL_LIGHT_RIM)
    for slot in (CROPNALYZER_INPUT, CROPNALYZER_OUTPUT, CROPNALYZER_ENERGY):
        slot_frame(c, *slot)
    # arrow from the input to the output
    ax = CROPNALYZER_INPUT[0] + 19
    ay = CROPNALYZER_INPUT[1] + 7
    arrow = (110, 110, 110)
    for i in range(10):
        c.set(ax + i, ay, arrow)
        c.set(ax + i, ay + 1, arrow)
    for i in range(4):
        c.vline(ax + 9 + i, ay - 3 + i, ay + 4 - i, arrow)
    _ghost(c, *CROPNALYZER_INPUT, crop_seed)
    return c


def _plant_textures():
    textures = {}
    for name, largest, style, stem, leaf, ripe in SPECIES:
        for size in range(1, largest + 1):
            textures[file_name(name, size)] = (
                lambda n=name, s=size, l=largest, st=style, a=stem, b=leaf, r=ripe: _plant(n, s, l, st, a, b, r))
    return textures


TEXTURES = {
    "block/crop/stick.png": stick,
    "block/crop/double_stick.png": double_stick,
    "item/crop.png": crop_item,
    "item/crop_seed.png": crop_seed,
    "item/fertilizer.png": fertilizer,
    "item/hydration_cell.png": hydration_cell,
    "item/weed_ex.png": weed_ex,
    "item/grin_powder.png": grin_powder,
    "item/terra_wart.png": terra_wart,
    "item/coffee_beans.png": coffee_beans,
    "item/hops.png": hops,
    "gui/container/cropmatron.png": cropmatron_screen,
    "item/cropnalyzer.png": cropnalyzer,
    "gui/container/cropnalyzer.png": cropnalyzer_screen,
    "block/cropmatron_front.png": cropmatron_front,
    "block/cropmatron_side.png": cropmatron_side,
    **_plant_textures(),
}
