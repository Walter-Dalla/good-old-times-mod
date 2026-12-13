"""Textures of the Advanced Machines addon: the faces of the rotary macerator,
the singularity compressor and the centrifuge extractor, their three screens and
the refined iron dust.

Original art drawn here. The faces use the IC2 machine casing, darkened, with a
coloured band along the bottom that lights up while the machine works; the
file names are the registry ids, which the models and screens of the addon
reference (block/<id>_front.png, _front_active, _side, _side_active;
gui/container/<id>.png; item/refined_iron_dust.png).

The screen coordinates are the slots of the addon's menus and the energy mark
and arrow of its screens: change them together.
"""

from textures import fill_rect, shade
from textures.ic2_machines import (
    ARROW_EMPTY,
    ARROW_FULL,
    BOLT_EMPTY,
    BOLT_FULL,
    DARK,
    STEEL,
    bolt,
    machine_casing,
    window,
)
from textures.ic2_materials import PILE_ROWS, _pile
from textures.ironchests import chest_screen, slot_frame

# ------------------------------------------------ faces

# Machine id: (band colour, seed).
MACHINES = {
    "rotary_macerator": ((220, 84, 48), 130),
    "singularity_compressor": ((72, 124, 232), 132),
    "centrifuge_extractor": ((72, 196, 112), 134),
}


def casing(seed):
    """The advanced machine casing of the IC2 machines, a step darker."""
    c = machine_casing("advanced", seed)
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(c.get(x, y), -22))
    return c


def band(c, color, lit):
    """The coloured band near the bottom: dim while idle, bright and lit working."""
    body = color if lit else shade(color, -78)
    c.hline(3, 12, 12, shade(body, 24 if lit else 0))
    c.hline(3, 12, 13, shade(body, -20))
    c.hline(3, 12, 14, DARK)


def rotary_front(c, color, lit):
    """A rotor of four blades in a round window; working, the blades are on the
    other diagonal and the hub glows."""
    window(c, 3, 3, 12, 10)
    blade = (190, 192, 198)
    if lit:
        arms = ((5, 4), (6, 5), (10, 4), (9, 5), (5, 9), (6, 8), (10, 9), (9, 8))
    else:
        arms = ((7, 4), (7, 5), (8, 4), (8, 5), (7, 8), (7, 9), (8, 8), (8, 9), (4, 6), (5, 6), (4, 7), (5, 7), (10, 6), (11, 6), (10, 7), (11, 7))
    for x, y in arms:
        c.set(x, y, blade)
    fill_rect(c, 7, 6, 2, 2, shade(color, 30) if lit else (110, 112, 120))
    if lit:
        c.hline(3, 12, 10, shade(color, -40))


def compressor_front(c, color, lit):
    """A pressure plate over a dark pit; working, the plate is down and the pit glows."""
    window(c, 3, 3, 12, 10)
    c.vline(3, 3, 10, (120, 122, 128))
    c.vline(12, 3, 10, (120, 122, 128))
    y = 7 if lit else 4
    fill_rect(c, 4, y, 8, 2, (204, 206, 212))
    c.hline(4, 11, y + 2, (120, 122, 130))
    if lit:
        c.hline(5, 10, 10, shade(color, 30))
    else:
        c.hline(5, 10, 9, shade(color, -80))


def centrifuge_front(c, color, lit):
    """A drum with a band of slits in a window; working, the slits glow."""
    window(c, 3, 3, 12, 10)
    for y in range(4, 10):
        c.hline(4, 11, y, (96, 100, 110))
    c.hline(4, 11, 4, (150, 154, 164))
    for x in (5, 7, 9, 11):
        c.vline(x, 5, 8, shade(color, 40) if lit else DARK)
    c.hline(4, 11, 9, (70, 72, 80))


FRONTS = {
    "rotary_macerator": rotary_front,
    "singularity_compressor": compressor_front,
    "centrifuge_extractor": centrifuge_front,
}


def machine_face(machine, front, lit):
    color, seed = MACHINES[machine]
    c = casing(seed + (1 if front else 0))
    if front:
        FRONTS[machine](c, color, lit)
    else:
        for y in (4, 6, 8):
            c.hline(4, 11, y, DARK)
            c.hline(4, 11, y + 1, shade(STEEL, -40))
        if lit:
            c.hline(5, 10, 10, shade(color, 20))
    band(c, color, lit)
    return c


def face_drawer(machine, front, lit):
    def draw():
        return machine_face(machine, front, lit)

    draw.__name__ = f"{machine}_{'front' if front else 'side'}{'_active' if lit else ''}"
    return draw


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


# ------------------------------------------------ the dust

REFINED_IRON_DUST = ((188, 196, 214), 40)  # lighter and bluer than iron dust


def refined_iron_dust():
    color, seed = REFINED_IRON_DUST
    return _pile(color, seed, PILE_ROWS, 12)


TEXTURES = {}
for _machine in MACHINES:
    for _face in ("front", "side"):
        TEXTURES[f"block/{_machine}_{_face}.png"] = face_drawer(_machine, _face == "front", False)
        TEXTURES[f"block/{_machine}_{_face}_active.png"] = face_drawer(_machine, _face == "front", True)
    TEXTURES[f"gui/container/{_machine}.png"] = screen_drawer(_machine)
TEXTURES["item/refined_iron_dust.png"] = refined_iron_dust
