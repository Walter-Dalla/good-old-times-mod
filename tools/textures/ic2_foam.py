"""Textures of IndustrialCraft 2's construction foam: the soft foam, the
hardened wall in its 16 colours, the pellet, the sprayer and the CF pack.

Original art drawn here; the file names are the ids (the wall's one per colour,
construction_foam_wall_<colour>), which the models of Ic2FoamData reference.
"""

from textures import Canvas, grain, shade

# The 16 colours of the wall, by the game's dye names.
WALL_COLORS = {
    "white": (226, 228, 228),
    "orange": (224, 120, 40),
    "magenta": (180, 72, 172),
    "light_blue": (96, 160, 214),
    "yellow": (230, 198, 56),
    "lime": (120, 190, 44),
    "pink": (226, 140, 166),
    "gray": (78, 82, 86),
    "light_gray": (152, 152, 146),
    "cyan": (38, 136, 144),
    "purple": (118, 54, 162),
    "blue": (54, 64, 152),
    "brown": (110, 74, 44),
    "green": (82, 104, 40),
    "red": (156, 46, 40),
    "black": (30, 30, 34),
}


def _bubbles(c, color, seed, step):
    """Round pores: a dark pixel with a light one above it, on a loose grid shifted by the seed."""
    for y in range(1, 16, step):
        for x in range((y * seed) % step, 16, step):
            c.set(x, y, shade(color, -36))
            c.set(x, y - 1, shade(color, 22))


def construction_foam():
    """Soft foam: pale grey, grainy, with many small pores."""
    base = (206, 206, 198)
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(base, grain(x, y, 61) * 10))
    _bubbles(c, base, 3, 4)
    return c


def _wall(color):
    """Hardened foam: the colour with a fine grain, a few sealed pores and a faint edge."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(color, grain(x, y, 62) * 7))
    _bubbles(c, color, 5, 7)
    c.hline(0, 15, 0, shade(color, 14))
    c.vline(0, 0, 15, shade(color, 14))
    c.hline(0, 15, 15, shade(color, -20))
    c.vline(15, 0, 15, shade(color, -20))
    return c


TEXTURES = {
    "block/construction_foam.png": construction_foam,
}
for _name, _color in WALL_COLORS.items():
    TEXTURES[f"block/construction_foam_wall_{_name}.png"] = (lambda color: lambda: _wall(color))(_color)
