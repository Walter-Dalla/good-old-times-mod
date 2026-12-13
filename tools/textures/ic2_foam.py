"""Textures of IndustrialCraft 2's construction foam: the soft foam, the
hardened wall in its 16 colours, the pellet, the sprayer and the CF pack.

Original art drawn here; the file names are the ids (the wall's one per colour,
construction_foam_wall_<colour>), which the models of Ic2FoamData reference.
"""

from textures import Canvas, grain, shade
from textures.ic2 import cable_surface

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


def cf_pellet():
    """A round grey pellet with a light top left and a dark rim."""
    base = (196, 196, 188)
    c = Canvas()
    for y in range(4, 12):
        for x in range(4, 12):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 14:
                c.set(x, y, shade(base, grain(x, y, 63) * 8 - (x + y - 14) * 4))
    c.set(6, 6, (236, 236, 230))
    c.set(6, 7, (228, 228, 222))
    c.outline((88, 88, 84))
    return c


def cf_sprayer():
    """A grey stone can held diagonally, a nozzle at the top right and a trigger below."""
    body = (128, 128, 124)
    c = Canvas()
    for i in range(9):
        for w in range(-2, 3):
            x, y = 3 + i + w, 13 - i + w
            if abs(w) == 2:
                c.set(x, y, shade(body, -40))
            else:
                c.set(x, y, shade(body, grain(x, y, 64) * 10 + w * 10))
    c.set(12, 3, (60, 60, 58))
    c.set(13, 2, (60, 60, 58))
    c.set(14, 1, (232, 232, 224))
    c.set(5, 14, (96, 72, 40))
    c.set(4, 15, (96, 72, 40))
    return c


def cf_pack():
    """A backpack: a grey tank body with two pale foam tanks on the sides and straps on top."""
    body = (120, 122, 118)
    c = Canvas()
    for y in range(3, 15):
        for x in range(4, 12):
            c.set(x, y, shade(body, grain(x, y, 65) * 8))
    for x0 in (2, 12):
        for y in range(5, 14):
            for x in range(x0, x0 + 2):
                c.set(x, y, shade((214, 214, 204), grain(x, y, 66) * 8 - (y - 9)))
    c.hline(5, 10, 2, (70, 54, 34))
    c.vline(5, 1, 2, (70, 54, 34))
    c.vline(10, 1, 2, (70, 54, 34))
    c.hline(6, 9, 8, (200, 200, 192))
    c.outline((48, 48, 46))
    return c


PAINTABLE_CABLES = (
    "copper_cable",
    "insulated_gold_cable",
    "double_insulated_gold_cable",
    "insulated_hv_cable",
    "double_insulated_hv_cable",
    "quad_insulated_hv_cable",
    "glass_fibre_cable",
)
# The colours a painter gives a cable: black takes the paint off.
CABLE_PAINTS = [name for name in WALL_COLORS if name != "black"]


def _paint_mark(c, color, cx, cy):
    """A small cross of the paint with a light centre, edged in dark rubber."""
    for dx, dy in ((0, -2), (-2, 0), (2, 0), (0, 2), (-1, -1), (1, -1), (-1, 1), (1, 1)):
        c.set(cx + dx, cy + dy, (20, 20, 22))
    for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
        c.set(cx + dx, cy + dy, shade(color, -10))
    c.set(cx, cy, shade(color, 40))


def painted_cable(cable_id, paint):
    """The cable's own surface with two marks of its paint, as 1.2.5 marked a coloured cable."""
    c = cable_surface(cable_id)
    color = WALL_COLORS[paint]
    _paint_mark(c, color, 4, 4)
    _paint_mark(c, color, 12, 12)
    return c


TEXTURES = {
    "block/construction_foam.png": construction_foam,
    "item/cf_pellet.png": cf_pellet,
    "item/cf_sprayer.png": cf_sprayer,
    "item/cf_pack.png": cf_pack,
}
for _name, _color in WALL_COLORS.items():
    TEXTURES[f"block/construction_foam_wall_{_name}.png"] = (lambda color: lambda: _wall(color))(_color)
for _cable in PAINTABLE_CABLES:
    for _paint in CABLE_PAINTS:
        TEXTURES[f"block/{_cable}_{_paint}.png"] = (lambda cable, paint: lambda: painted_cable(cable, paint))(_cable, _paint)

# The painters' ids by today's dye name: the 1.2.5 names ("cloud" is light blue, the greys
# "light grey" and "dark grey").
PAINTER_IDS = {
    "black": "black_painter",
    "red": "red_painter",
    "green": "green_painter",
    "brown": "brown_painter",
    "blue": "blue_painter",
    "purple": "purple_painter",
    "cyan": "cyan_painter",
    "light_gray": "light_grey_painter",
    "gray": "dark_grey_painter",
    "pink": "pink_painter",
    "lime": "lime_painter",
    "yellow": "yellow_painter",
    "light_blue": "cloud_painter",
    "magenta": "magenta_painter",
    "orange": "orange_painter",
    "white": "white_painter",
}
BLANK_HEAD = (232, 230, 222)


def painter(head):
    """A brush held diagonally: an iron handle from the bottom left, a wool head at the top right
    soaked in the paint (pale, grainy wool on the blank painter)."""
    iron = (170, 172, 178)
    c = Canvas()
    for i in range(8):
        x, y = 2 + i, 13 - i
        c.set(x, y, shade(iron, 26))
        c.set(x + 1, y, shade(iron, -22))
    c.set(9, 6, (70, 70, 74))
    c.set(10, 6, (70, 70, 74))
    c.set(10, 5, (70, 70, 74))
    for y in range(1, 7):
        for x in range(9, 15):
            if abs((x - 11.5) + (y - 3.5)) <= 3 and abs((x - 11.5) - (y - 3.5)) <= 2.5:
                c.set(x, y, shade(head, grain(x, y, 67) * 8 - (x - y - 8) * 5))
    c.outline((36, 36, 38))
    return c


TEXTURES["item/painter.png"] = lambda: painter(BLANK_HEAD)
for _name, _id in PAINTER_IDS.items():
    TEXTURES[f"item/{_id}.png"] = (lambda color: lambda: painter(color))(WALL_COLORS[_name])


def toolbox(full):
    """A steel box with a handle; open (an empty, dark inside under a raised lid) or closed (the lid
    down, a latch, and the tip of a tool showing under the handle)."""
    steel = (156, 160, 166)
    c = Canvas()
    for y in range(7, 14):
        for x in range(1, 15):
            c.set(x, y, shade(steel, grain(x, y, 68) * 8 - (y - 10) * 4))
    if full:
        c.hline(1, 14, 7, shade(steel, 30))
        c.set(7, 9, (70, 54, 34))
        c.set(8, 9, (70, 54, 34))
        c.set(4, 6, (200, 60, 40))
        c.set(5, 6, (200, 60, 40))
    else:
        for x in range(2, 14):
            c.set(x, 7, (44, 44, 48))
            c.set(x, 8, (60, 60, 64))
        c.hline(1, 14, 3, shade(steel, 20))
        c.vline(1, 3, 6, shade(steel, -10))
        c.vline(14, 3, 6, shade(steel, -10))
    c.hline(6, 9, 4 if full else 1, (90, 92, 96))
    c.vline(6, 4 if full else 1, 6 if full else 2, (90, 92, 96))
    c.vline(9, 4 if full else 1, 6 if full else 2, (90, 92, 96))
    c.outline((40, 40, 44))
    return c


TEXTURES["item/toolbox.png"] = lambda: toolbox(False)
TEXTURES["item/toolbox_full.png"] = lambda: toolbox(True)
