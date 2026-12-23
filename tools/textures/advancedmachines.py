"""Textures of the Advanced Machines addon: the screens of the rotary macerator,
the singularity compressor and the centrifuge extractor
(gui/container/<id>.png). The faces and the refined iron dust are the original
sprites (tools/tables/sprites/texfaces.json).

The screen coordinates are the slots of the addon's menus and the energy mark
and arrow of its screens: change them together.
"""

from textures.ic2_machines import ARROW_EMPTY, ARROW_FULL, BOLT_EMPTY, BOLT_FULL, bolt
from textures.ironchests import chest_screen, slot_frame

# ------------------------------------------------ screens

# Slots of the three menus, as (x, y) of the item.
INPUT_SLOT = (56, 17)
LOWER_SLOT = (56, 53)
SCREENS = {
    "rotary_macerator": {"slots": ((115, 25), (115, 46), (75, 17)), "arrow_x": 75},
    "singularity_compressor": {"slots": ((115, 35),), "arrow_x": 79},
    "centrifuge_extractor": {"slots": ((115, 17), (115, 35), (115, 53)), "arrow_x": 79},
}
UPGRADE_SLOTS = tuple((152, 6 + 18 * i) for i in range(4))
ENERGY_FRAME = (56, 36)  # the empty mark, 14 x 14
ENERGY_SPRITE = (176, 0)  # the full mark
ARROW_Y = 34
ARROW_SPRITE = (176, 14)  # the full arrow, 24 x 17


def arrow17(c, x, y, color):
    """An arrow pointing right in a 24 x 17 box: a shaft and a head."""
    for yy in range(6, 11):
        c.hline(x + 1, x + 15, y + yy, color)
    for i in range(8):
        c.vline(x + 15 + i, y + 1 + i, y + 15 - i, color)


def machine_screen(machine):
    spec = SCREENS[machine]
    c = chest_screen(0, 0, 176, 166)
    for x, y in (INPUT_SLOT, LOWER_SLOT, *spec["slots"], *UPGRADE_SLOTS):
        slot_frame(c, x, y)
    bolt(c, *ENERGY_FRAME, BOLT_EMPTY)
    bolt(c, *ENERGY_SPRITE, BOLT_FULL)
    arrow17(c, spec["arrow_x"], ARROW_Y, ARROW_EMPTY)
    arrow17(c, *ARROW_SPRITE, ARROW_FULL)
    return c


def screen_drawer(machine):
    def draw():
        return machine_screen(machine)

    draw.__name__ = f"screen_{machine}"
    return draw


TEXTURES = {f"gui/container/{_machine}.png": screen_drawer(_machine) for _machine in SCREENS}
