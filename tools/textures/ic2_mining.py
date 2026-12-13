"""Textures of IndustrialCraft 2's mining: the pump's faces (front and side, idle and
working; the models written by Ic2MiningData read block/ic2_pump_front.png,
block/ic2_pump_side.png and their _active pair) and its screen.

The screen coordinates are the ones of PumpMenu (slots) and PumpScreen (energy
gauge, tank bar, level mark and glass): change them together.
"""

from textures import fill_rect, shade
from textures.ic2_machines import (BOLT_EMPTY, BOLT_FULL, DARK, MACHINE_SCREEN, STEEL, bolt, lamp, machine_casing,
                                   machine_side, window)
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

# ------------------------------------------------ IC2: pump faces

PUMP_SEED = 140
PIPE = (96, 98, 104)
PIPE_LIGHT = (150, 152, 158)
WATER_LIT = (64, 120, 230)


def pump_face(front, lit):
    """The steel casing. The front: a window onto a vertical intake pipe that
    fills with water while the pump charges, and the lamp; the side: the vent of
    the electric machines."""
    c = machine_casing("steel", PUMP_SEED + (1 if front else 0))
    if not front:
        machine_side(c, "steel", lit)
        return c
    window(c, 4, 3, 11, 10)
    fill_rect(c, 6, 3, 4, 8, PIPE)
    c.vline(6, 3, 10, PIPE_LIGHT)
    if lit:
        fill_rect(c, 7, 5, 2, 6, WATER_LIT)
    else:
        fill_rect(c, 7, 5, 2, 6, DARK)
    # the flange where the pipe meets the casing
    c.hline(5, 10, 11, shade(STEEL, -30))
    lamp(c, lit)
    return c


def pump_face_drawer(front, lit):
    def draw():
        return pump_face(front, lit)

    draw.__name__ = f"pump_{'front' if front else 'side'}" + ("_active" if lit else "")
    return draw


# ------------------------------------------------ IC2: pump screen

# 176 x 166 used at the top left of a 256 x 256 sheet.
CONTAINER_SLOT = (62, 17)
CHARGE_SLOT = (62, 53)
ENERGY_FRAME = (62, 36, 14, 14)  # the empty gauge, between the two slots
ENERGY_SPRITE = (176, 0, 14, 14)  # the full gauge, drawn from the bottom up
TANK_FRAME = (98, 19, 13, 47)  # the tank's recess; the glass covers it whole
BAR_FRAME = (99, 25, 12, 41)  # where the bar rises
BAR_SPRITE = (176, 14, 12, 41)  # the full bar, drawn from the bottom up
MARK_SPRITE = (176, 55, 12, 5)  # the level mark riding the bar's top
GLASS_SPRITE = (188, 14, 13, 47)  # drawn over the tank last
TANK_DARK = (34, 38, 46)
WATER = (52, 92, 196)
FOAM = (196, 222, 255)
SCALE = (70, 70, 76)
GLINT = (255, 255, 255, 72)


def pump_screen():
    """The two slots, the energy gauge, the empty tank, and in the sheet the full
    gauge, the bar, the level mark and the glass."""
    width, height = MACHINE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in (CONTAINER_SLOT, CHARGE_SLOT):
        slot_frame(c, x, y)

    x, y, w, h = ENERGY_FRAME
    sx, sy, sw, sh = ENERGY_SPRITE
    assert sw <= w and sh <= h, "the full gauge is larger than its frame"
    bolt(c, x, y, BOLT_EMPTY)
    bolt(c, sx, sy, BOLT_FULL)

    # the empty tank: a dark recess, shadow on its top and left rim, light on the rest
    x, y, w, h = TANK_FRAME
    bx, by, bw, bh = BAR_FRAME
    assert x < bx and bx + bw <= x + w and y < by and by + bh <= y + h, "the bar leaves the tank"
    fill_rect(c, x, y, w, h, TANK_DARK)
    c.hline(x - 1, x + w - 1, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + h - 1, SLOT_DARK)
    c.hline(x - 1, x + w, y + h, SLOT_LIGHT)
    c.vline(x + w, y - 1, y + h, SLOT_LIGHT)

    # the full bar: water, lighter toward the top
    sx, sy, sw, sh = BAR_SPRITE
    assert (sw, sh) == (bw, bh), "the full bar differs from its frame"
    for dy in range(sh):
        c.hline(sx, sx + sw - 1, sy + dy, shade(WATER, 24 - dy // 2))

    # the level mark: a band of foam on the water's top
    sx, sy, sw, sh = MARK_SPRITE
    assert sy >= BAR_SPRITE[1] + BAR_SPRITE[3], "the mark overlaps the bar in the sheet"
    for dy in range(sh):
        c.hline(sx, sx + sw - 1, sy + dy, FOAM if dy >= sh - 2 else (0, 0, 0, 0))

    # the glass: a glint down its left side and a scale on its right, clear elsewhere
    sx, sy, sw, sh = GLASS_SPRITE
    assert (sw, sh) == (w, h), "the glass differs from the tank"
    assert sx >= BAR_SPRITE[0] + BAR_SPRITE[2], "the glass overlaps the bar in the sheet"
    c.vline(sx + 2, sy + 2, sy + sh - 3, GLINT)
    for dy in range(by - y, sh, 8):
        c.hline(sx + sw - 4, sx + sw - 2, sy + dy, SCALE)
    return c


TEXTURES = {
    "gui/container/ic2_pump.png": pump_screen,
}
for _face in ("front", "side"):
    TEXTURES[f"block/ic2_pump_{_face}.png"] = pump_face_drawer(_face == "front", False)
    TEXTURES[f"block/ic2_pump_{_face}_active.png"] = pump_face_drawer(_face == "front", True)
