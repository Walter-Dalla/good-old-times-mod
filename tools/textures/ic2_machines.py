"""Textures of IndustrialCraft 2's processing machines: the electric machine
screen, the iron furnace screen and one screen per machine outside the common
cycle. The machines' faces are the original tiles (tools/tables/sprites/texfaces.json);
the casing, the window, the lamp and the vented side here are what other modules
still draw their blocks with.

The screen coordinates are the ones of ElectricMachineMenu (slots) and
ElectricMachineScreen (gauge and arrow; IronFurnaceScreen draws its flame in
the gauge's place); the other machines' slots are SpecialMachineMenu's and
their gauges and texts SpecialMachineScreen's: change them together.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

# ------------------------------------------------ IC2: machine casing

STEEL = (164, 166, 170)
STEEL_FRAME = (78, 80, 86)
ADVANCED_PLATE = (104, 112, 124)  # the advanced machine casing: bluer, darker steel
ADVANCED_FRAME = (36, 40, 52)
DARK = (28, 28, 32)
LAMP = ((60, 40, 32), (255, 186, 64))  # idle, working: the amber lamp of the electric machines

CASINGS = {
    "steel": (STEEL, STEEL_FRAME),
    "advanced": (ADVANCED_PLATE, ADVANCED_FRAME),
}


def machine_casing(kind, seed):
    """A grained plate in a one-pixel frame, a light line inside its top and left
    and a rivet in each corner."""
    plate, frame = CASINGS[kind]
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(plate, grain(x, y, seed) * 6))
    c.hline(0, 15, 0, frame)
    c.hline(0, 15, 15, frame)
    c.vline(0, 0, 15, frame)
    c.vline(15, 0, 15, frame)
    c.hline(1, 14, 1, shade(plate, 28))
    c.vline(1, 1, 14, shade(plate, 28))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.set(x, y, shade(plate, -40))
    return c


def window(c, x0, y0, x1, y1):
    """A dark recessed opening: shadow on its top and left rim, light on the rest."""
    fill_rect(c, x0, y0, x1 - x0 + 1, y1 - y0 + 1, DARK)
    c.hline(x0 - 1, x1 + 1, y0 - 1, shade(STEEL_FRAME, -20))
    c.vline(x0 - 1, y0 - 1, y1 + 1, shade(STEEL_FRAME, -20))
    c.hline(x0, x1 + 1, y1 + 1, shade(STEEL, 40))
    c.vline(x1 + 1, y0, y1 + 1, shade(STEEL, 40))


def lamp(c, lit):
    """A two-pixel lamp in a dark socket at the bottom middle of the face."""
    for y in range(12, 15):
        c.hline(6, 9, y, DARK)
    c.hline(7, 8, 13, LAMP[1 if lit else 0])


def machine_side(c, kind, lit):
    """A vent of three slots over the lamp."""
    for y in (4, 6, 8):
        c.hline(4, 11, y, DARK)
        c.hline(4, 11, y + 1, shade(CASINGS[kind][0], 30))
    lamp(c, lit)


# ------------------------------------------------ IC2: electric machine screen

# 176 x 166 used at the top left of a 256 x 256 sheet. The slots are the ones
# of ElectricMachineMenu; the charge gauge and the arrow are the ones of
# ElectricMachineScreen (frame where the empty one is drawn, sprite where the
# filled one is read).
MACHINE_SCREEN = (176, 166)
INPUT_SLOT = (56, 17)
LOWER_SLOT = (56, 53)
OUTPUT_SLOT = (116, 35)
UPGRADE_SLOTS = tuple((152, 8 + 18 * i) for i in range(4))
CHARGE_FRAME = (56, 36, 14, 14)  # x, y, width, height of the empty gauge
CHARGE_SPRITE = (176, 0, 14, 14)  # the full gauge, drawn from the bottom up
ARROW_FRAME = (79, 34, 24, 16)  # the empty arrow
ARROW_SPRITE = (176, 14, 24, 16)  # the full arrow, drawn from the left
BOLT_EMPTY = (88, 88, 92)
BOLT_FULL = (255, 220, 60)
ARROW_EMPTY = (139, 139, 139)
ARROW_FULL = (255, 255, 255)


def bolt(c, x, y, color):
    """A lightning bolt in a 14 x 14 box."""
    pixels = (
        (8, 0), (9, 0), (7, 1), (8, 1), (6, 2), (7, 2), (5, 3), (6, 3), (4, 4), (5, 4),
        (4, 5), (5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (7, 6), (8, 6), (6, 7), (7, 7),
        (5, 8), (6, 8), (4, 9), (5, 9), (3, 10), (4, 10), (3, 11), (2, 12), (2, 13),
        (9, 4), (8, 7), (7, 8), (6, 9), (5, 10),
    )
    for dx, dy in pixels:
        c.set(x + dx, y + dy, color)


def arrow(c, x, y, color):
    """An arrow pointing right in a 24 x 16 box: a shaft and a head."""
    for yy in range(6, 10):
        c.hline(x + 1, x + 15, y + yy, color)
    for i in range(8):
        c.vline(x + 15 + i, y + 1 + i, y + 14 - i, color)


FLAME_EMPTY = (88, 88, 92)
FLAME_OUTER = (255, 132, 32)
FLAME_INNER = (255, 226, 96)


def flame(c, x, y, outer, inner):
    """A flame in a 14 x 14 box: wide at the bottom, three tongues at the top."""
    widths = (0, 1, 1, 2, 3, 4, 4, 5, 5, 6, 6, 6, 5, 4)
    for dy, half in enumerate(widths):
        if half == 0:
            continue
        c.hline(x + 7 - half, x + 6 + half, y + dy, outer)
    for dx in (3, 10):
        c.vline(x + dx, y + 4, y + 7, outer)
    if inner is not None:
        for dy in range(8, 13):
            c.hline(x + 5, x + 8, y + dy, inner)


def screen_base(upgrade_slots):
    """The panel, the input, lower and output slots, and the empty arrow and the full arrow."""
    width, height = MACHINE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in (INPUT_SLOT, LOWER_SLOT, *(UPGRADE_SLOTS if upgrade_slots else ())):
        slot_frame(c, x, y)
    ox, oy = OUTPUT_SLOT
    # the output slot is the larger furnace result frame
    fill_rect(c, ox - 5, oy - 5, 26, 26, (139, 139, 139))
    c.hline(ox - 5, ox + 20, oy - 5, SLOT_DARK)
    c.vline(ox - 5, oy - 5, oy + 20, SLOT_DARK)
    c.hline(ox - 4, ox + 20, oy + 20, SLOT_LIGHT)
    c.vline(ox + 20, oy - 4, oy + 20, SLOT_LIGHT)

    x, y, w, h = ARROW_FRAME
    sx, sy, sw, sh = ARROW_SPRITE
    assert sw <= w and sh <= h, "the full arrow is larger than its frame"
    arrow(c, x, y, ARROW_EMPTY)
    arrow(c, sx, sy, ARROW_FULL)
    return c


def machine_screen():
    """The electric machines: four upgrade slots and the charge gauge (a bolt)."""
    c = screen_base(upgrade_slots=True)
    x, y, w, h = CHARGE_FRAME
    sx, sy, sw, sh = CHARGE_SPRITE
    assert sw <= w and sh <= h, "the full gauge is larger than its frame"
    bolt(c, x, y, BOLT_EMPTY)
    bolt(c, sx, sy, BOLT_FULL)
    return c


def iron_furnace_screen():
    """The iron furnace: no upgrade slots, a flame in the gauge's place."""
    c = screen_base(upgrade_slots=False)
    x, y, w, h = CHARGE_FRAME
    sx, sy, sw, sh = CHARGE_SPRITE
    assert sw <= w and sh <= h, "the full flame is larger than its frame"
    flame(c, x, y, FLAME_EMPTY, None)
    flame(c, sx, sy, FLAME_OUTER, FLAME_INNER)
    return c


# ------------------------------------------------ IC2: screens of the other machines

# The slots of SpecialMachineMenu.Kind, as (x, y) of the item; outputs get the
# same plain frame (the induction furnace's two outputs sit side by side).
INDUCTION_SLOTS = ((47, 17), (63, 17), (56, 53), (113, 35), (131, 35))
FABRICATOR_SLOTS = ((114, 54), (114, 18))
# The fabricator's texts of SpecialMachineScreen (FABRICATOR_TEXT_X = 16, from
# y 20 to about 64) sit on the plain panel left of the slots: nothing is drawn there.
ELECTROLYZER_SLOTS = ((53, 35), (112, 35))
CANNER_SLOTS = ((69, 17), (30, 45), (119, 35), (69, 53))
# SpecialMachineScreen: the canner's gauge (CANNER_CHARGE_X/Y, the bolt sprite of
# CHARGE_SPRITE) and its progress bar (CANNER_BAR_*), empty here and full in the sheet.
CANNER_CHARGE_FRAME = (31, 27, 14, 14)
CANNER_BAR_FRAME = (74, 36, 34, 13)
CANNER_BAR_SPRITE = (176, 30, 34, 13)
BAR_EMPTY = (139, 139, 139)
BAR_FULL = (196, 128, 64)
# The heat text of SpecialMachineScreen (HEAT_X, HEAT_Y = 10, 36) sits on the
# plain panel left of the inputs: nothing is drawn there.


def special_screen(slots):
    """The panel and a plain frame per machine slot."""
    width, height = MACHINE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in slots:
        slot_frame(c, x, y)
    return c


def gauge_and_arrow(c, charge_frame, charge_sprite, arrow_frame, arrow_sprite):
    """The bolt gauge and the arrow of the electric machine screen, empty in the
    frame, full in the sheet."""
    x, y, w, h = charge_frame
    sx, sy, sw, sh = charge_sprite
    assert sw <= w and sh <= h, "the full gauge is larger than its frame"
    bolt(c, x, y, BOLT_EMPTY)
    bolt(c, sx, sy, BOLT_FULL)
    x, y, w, h = arrow_frame
    sx, sy, sw, sh = arrow_sprite
    assert sw <= w and sh <= h, "the full arrow is larger than its frame"
    arrow(c, x, y, ARROW_EMPTY)
    arrow(c, sx, sy, ARROW_FULL)


def induction_furnace_screen():
    """Two inputs, the lower slot, two outputs, the gauge and the arrow at the
    electric machines' places."""
    c = special_screen(INDUCTION_SLOTS)
    gauge_and_arrow(c, CHARGE_FRAME, CHARGE_SPRITE, ARROW_FRAME, ARROW_SPRITE)
    return c


def bar(c, x, y, w, h, color):
    """A progress bar: a filled box with a one-pixel darker rim."""
    fill_rect(c, x, y, w, h, color)
    rim = shade(color, -50)
    c.hline(x, x + w - 1, y, rim)
    c.hline(x, x + w - 1, y + h - 1, rim)
    c.vline(x, y, y + h - 1, rim)
    c.vline(x + w - 1, y, y + h - 1, rim)


def canning_machine_screen():
    """The food, lower, output and can slots, a gauge above the lower slot and a
    bar from the food to the output."""
    c = special_screen(CANNER_SLOTS)
    x, y, w, h = CANNER_CHARGE_FRAME
    sx, sy, sw, sh = CHARGE_SPRITE
    assert sw <= w and sh <= h, "the full gauge is larger than its frame"
    bolt(c, x, y, BOLT_EMPTY)
    bolt(c, sx, sy, BOLT_FULL)
    x, y, w, h = CANNER_BAR_FRAME
    sx, sy, sw, sh = CANNER_BAR_SPRITE
    assert (sw, sh) == (w, h), "the full bar differs from its frame"
    assert sy >= ARROW_SPRITE[1] + ARROW_SPRITE[3], "the bar overlaps the arrow in the sheet"
    bar(c, x, y, w, h, BAR_EMPTY)
    bar(c, sx, sy, sw, sh, BAR_FULL)
    return c


def electrolyzer_screen():
    """The water cell and electrolyzed cell slots, the arrow between them (the EU
    held toward the next cell)."""
    c = special_screen(ELECTROLYZER_SLOTS)
    x, y, w, h = ARROW_FRAME
    sx, sy, sw, sh = ARROW_SPRITE
    assert sw <= w and sh <= h, "the full arrow is larger than its frame"
    arrow(c, x, y, ARROW_EMPTY)
    arrow(c, sx, sy, ARROW_FULL)
    return c


def mass_fabricator_screen():
    """The scrap slot below the output, the texts on the left."""
    return special_screen(FABRICATOR_SLOTS)


TEXTURES = {
    "gui/container/electric_machine.png": machine_screen,
    "gui/container/iron_furnace.png": iron_furnace_screen,
    "gui/container/induction_furnace.png": induction_furnace_screen,
    "gui/container/canning_machine.png": canning_machine_screen,
    "gui/container/electrolyzer.png": electrolyzer_screen,
    "gui/container/mass_fabricator.png": mass_fabricator_screen,
}
