"""Textures of IndustrialCraft 2's devices: the teleporter's faces (side and top,
idle and active; the column models written by Ic2DevicesData read
block/teleporter_side.png, block/teleporter_top.png and their _active pair) and
the frequency transmitter.

Original art drawn here; the file names are the ids the models of Ic2DevicesData
reference.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_machines import machine_casing, window

TELEPORTER_SEED = 150
PAD_IDLE = (40, 52, 90)
PAD_LIT = (110, 170, 255)
COIL = (196, 128, 60)


def teleporter_face(top, lit):
    """The advanced casing. The top: a round pad in a dark ring, glowing blue
    while charged; the side: two copper coils either side of a window that shows
    the same glow."""
    c = machine_casing("advanced", TELEPORTER_SEED + (1 if top else 0))
    glow = PAD_LIT if lit else PAD_IDLE
    if top:
        fill_rect(c, 4, 4, 8, 8, shade(glow, -30))
        fill_rect(c, 5, 3, 6, 10, shade(glow, -30))
        fill_rect(c, 3, 5, 10, 6, shade(glow, -30))
        fill_rect(c, 5, 5, 6, 6, glow)
        if lit:
            fill_rect(c, 7, 7, 2, 2, (230, 245, 255))
        return c
    window(c, 6, 4, 9, 11)
    fill_rect(c, 6, 4, 4, 8, glow)
    for x in (3, 12):
        for y in range(4, 12, 2):
            c.hline(x, x + 1, y, COIL)
            c.hline(x, x + 1, y + 1, shade(COIL, -40))
    return c


def teleporter_face_drawer(top, lit):
    def draw():
        return teleporter_face(top, lit)

    draw.__name__ = f"teleporter_{'top' if top else 'side'}" + ("_active" if lit else "")
    return draw

DARK = (34, 36, 42)
BODY = (70, 74, 84)
STEEL = (150, 156, 166)
SIGNAL = (80, 150, 255)
LED = (60, 200, 90)


def frequency_transmitter():
    """A small dark remote with a keypad, a green lamp and an antenna sending blue waves."""
    c = Canvas()
    for y in range(6, 15):
        for x in range(5, 11):
            c.set(x, y, shade(BODY, grain(x, y, 95) * 8))
    c.hline(5, 10, 6, shade(BODY, 30))
    c.set(9, 7, LED)
    for y in (9, 11, 13):
        c.set(6, y, STEEL)
        c.set(8, y, STEEL)
    c.vline(9, 2, 5, STEEL)
    c.outline(DARK)
    # the waves, drawn after the outline so they stay thin
    c.set(9, 0, SIGNAL)
    c.set(11, 1, SIGNAL)
    c.set(12, 2, SIGNAL)
    c.set(12, 3, SIGNAL)
    c.set(11, 4, SIGNAL)
    c.set(13, 0, shade(SIGNAL, -40))
    c.set(14, 1, shade(SIGNAL, -40))
    c.set(14, 2, shade(SIGNAL, -40))
    return c


TEXTURES = {
    "item/frequency_transmitter.png": frequency_transmitter,
}
for _face in ("side", "top"):
    TEXTURES[f"block/teleporter_{_face}.png"] = teleporter_face_drawer(_face == "top", False)
    TEXTURES[f"block/teleporter_{_face}_active.png"] = teleporter_face_drawer(_face == "top", True)

TESLA_SEED = 160
REDSTONE = (190, 30, 24)


def tesla_coil_face(top):
    """The plain casing. The top: a copper ring around a dark core with a red
    spark; the side: a tall copper winding between two redstone strips."""
    c = machine_casing("steel", TESLA_SEED + (1 if top else 0))
    if top:
        fill_rect(c, 4, 4, 8, 8, shade(COIL, -50))
        fill_rect(c, 5, 5, 6, 6, COIL)
        fill_rect(c, 6, 6, 4, 4, (30, 28, 30))
        fill_rect(c, 7, 7, 2, 2, REDSTONE)
        return c
    for y in range(3, 13):
        c.hline(6, 9, y, COIL if y % 2 else shade(COIL, -40))
    for x in (3, 12):
        c.vline(x, 4, 11, REDSTONE)
    return c


def tesla_coil_side():
    return tesla_coil_face(False)


def tesla_coil_top():
    return tesla_coil_face(True)


TEXTURES["block/tesla_coil_side.png"] = tesla_coil_side
TEXTURES["block/tesla_coil_top.png"] = tesla_coil_top

MAGNETIZER_SEED = 170
FENCE_IRON = (120, 124, 132)


def magnetizer_face(top):
    """The plain casing. The top: the square end of an iron pole held in a
    copper ring; the side: a red and blue horseshoe magnet over the casing."""
    c = machine_casing("steel", MAGNETIZER_SEED + (1 if top else 0))
    if top:
        fill_rect(c, 4, 4, 8, 8, COIL)
        fill_rect(c, 5, 5, 6, 6, shade(COIL, -50))
        fill_rect(c, 6, 6, 4, 4, FENCE_IRON)
        return c
    fill_rect(c, 4, 4, 2, 7, REDSTONE)
    fill_rect(c, 10, 4, 2, 7, (40, 70, 190))
    fill_rect(c, 4, 10, 8, 2, FENCE_IRON)
    fill_rect(c, 4, 3, 2, 1, (230, 230, 230))
    fill_rect(c, 10, 3, 2, 1, (230, 230, 230))
    return c


def magnetizer_side():
    return magnetizer_face(False)


def magnetizer_top():
    return magnetizer_face(True)


TEXTURES["block/magnetizer_side.png"] = magnetizer_side
TEXTURES["block/magnetizer_top.png"] = magnetizer_top

LUMINATOR_SEED = 180
LAMP_DARK = (150, 156, 160)
LAMP_LIT = (255, 246, 200)


def luminator_face(lit):
    """Frosted glass in a thin steel rim: grey and dull when dark, a warm white
    glow, brightest in the middle, when lit."""
    c = Canvas()
    base = LAMP_LIT if lit else LAMP_DARK
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            glow = edge * 3 if lit else 0
            c.set(x, y, shade(base, grain(x, y, LUMINATOR_SEED) * 4 + glow - 20))
    c.outline(shade(LAMP_DARK, -50))
    return c


def luminator():
    return luminator_face(False)


def luminator_lit():
    return luminator_face(True)


TEXTURES["block/luminator.png"] = luminator
TEXTURES["block/luminator_lit.png"] = luminator_lit
