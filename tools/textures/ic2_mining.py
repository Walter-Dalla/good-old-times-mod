"""The two screens of IndustrialCraft 2's mining. The faces of the pump and the miner and the
mining pipe and tip are cut from the original sheets (tools/tables/sprites/texb.json).

The screen coordinates are the ones of PumpMenu (slots) and PumpScreen (energy
gauge, tank bar, level mark and glass), and of MinerMenu (slots) and MinerScreen
(energy gauge): change them together.
"""

from textures import fill_rect, shade
from textures.ic2_machines import (BOLT_EMPTY, BOLT_FULL, DARK, MACHINE_SCREEN, STEEL, bolt, lamp, machine_casing,
                                   machine_side, window)
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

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


# ------------------------------------------------ IC2: miner screen

MINER_CHARGE_SLOT = (81, 59)
MINER_SCANNER_SLOT = (117, 22)
MINER_PIPE_SLOT = (81, 22)
MINER_DRILL_SLOT = (45, 22)
MINER_ENERGY_FRAME = (81, 41, 14, 14)  # the empty gauge, between the pipe slot and the charge slot
MINER_ENERGY_SPRITE = (176, 0, 14, 14)  # the full gauge, drawn from the bottom up


def miner_screen():
    """The four slots of MinerMenu and the energy gauge (MinerScreen), and in the
    sheet the full gauge."""
    width, height = MACHINE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in (MINER_CHARGE_SLOT, MINER_SCANNER_SLOT, MINER_PIPE_SLOT, MINER_DRILL_SLOT):
        slot_frame(c, x, y)
    x, y, w, h = MINER_ENERGY_FRAME
    sx, sy, sw, sh = MINER_ENERGY_SPRITE
    assert sw <= w and sh <= h, "the full gauge is larger than its frame"
    assert y + h <= MINER_CHARGE_SLOT[1] - 1 and y >= MINER_PIPE_SLOT[1] + 18, "the gauge overlaps a slot"
    bolt(c, x, y, BOLT_EMPTY)
    bolt(c, sx, sy, BOLT_FULL)
    return c


TEXTURES = {
    "gui/container/ic2_pump.png": pump_screen,
    "gui/container/miner.png": miner_screen,
}
