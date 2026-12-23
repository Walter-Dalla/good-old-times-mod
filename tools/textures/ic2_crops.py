"""Textures of IndustrialCraft 2's crops drawn here: the plants of today's game
that 1.95b did not know, one image per species and size, and the two screens of
the area. The sticks, the original plants and the items are cut from the original
sheets (tools/tables/sprites/texb.json).

A plant image is the original sticks (read from block/crop/stick.png) with the
plant drawn over them: the plant grows taller with its size, and the ripe stage
shows what it gives. The block file names are `block/crop/<species>_<size>.png`,
the species name in lower case with spaces as underscores; Ic2CropsData builds
the same names from the species list of the game.

The screen coordinates are the ones of CropmatronMenu (slots) and CropmatronScreen
(energy gauge): change them together.
"""

import importlib.util
from pathlib import Path

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_machines import (BOLT_EMPTY, BOLT_FULL, MACHINE_SCREEN, bolt, lamp, machine_casing, machine_side,
                                   window)
from textures.ic2_materials import CELL_CAP
from textures.ironchests import SLOT_FILL, chest_screen, slot_frame, slot_positions

# ------------------------------------------------ sticks

# The crop sticks every plant grows on: the tile cut from the original sheet, as committed, so that
# tools/cut-sprites.py runs before this module when the tile changes.
STICK_PNG = Path(__file__).resolve().parents[2] / "src/main/resources/assets/good-old-times/textures/block/crop/stick.png"


def _png_decoder():
    """decode() of tools/cut-sprites.py, whose hyphenated name no import statement takes."""
    spec = importlib.util.spec_from_file_location("cut_sprites", Path(__file__).resolve().parents[1] / "cut-sprites.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.decode


def _sticks():
    """A canvas holding the cut sticks, for a plant to be drawn over."""
    width, height, rows = _png_decoder()(STICK_PNG.read_bytes(), STICK_PNG.name)
    c = Canvas(width, height)
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            if pixel[3]:
                c.set(x, y, pixel)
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


# ------------------------------------------------ the items the two screens grey into their slots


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


# ------------------------------------------------ plants

# Each species: (name in the game, largest size, style, stem colour, leaf colour, ripe colour).
SPECIES = (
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
    c = _sticks()
    top = 16 - _height(size, largest)
    is_ripe = size == largest
    seed = 70 + len(name)
    if style == "reed":
        for x in (4, 7, 10, 12):
            for y in range(top + (x % 2), 16):
                c.set(x, y, shade(stem if y % 4 else shade(leaf, -30), grain(x, y, seed) * 8))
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

CROPNALYZER_INPUT = (8, 7)  # the seed bag going in
CROPNALYZER_OUTPUT = (41, 7)  # the scanned bag
CROPNALYZER_ENERGY = (152, 7)  # the battery
CROPNALYZER_HOTBAR = (8, 142)  # the first hotbar slot; nothing else of the inventory shows
CROPNALYZER_DISPLAY = (5, 31, 166, 106)  # x, y, width, height of the dark panel the scan lines are written on
DISPLAY_FILL = (24, 40, 26)
DISPLAY_RIM = (12, 20, 12)
PANEL_LIGHT_RIM = (90, 110, 92)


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
    "gui/container/cropmatron.png": cropmatron_screen,
    "gui/container/cropnalyzer.png": cropnalyzer_screen,
    **_plant_textures(),
}
