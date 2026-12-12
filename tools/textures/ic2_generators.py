"""Textures of IndustrialCraft 2's generators: the faces of the five blocks
(fuel generator, geothermal generator, water mill, solar panel, wind mill) and
their five screens.

Original art drawn here; the file names are the registry ids, which the models
of Ic2GeneratorsData and the screen class GeneratorScreen reference.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2 import charge_cells, indicator, metal_casing
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

# ------------------------------------------------ IC2: generator blocks

# Block id: (plate, frame). Every face is a framed metal plate with the lamp of
# the lit look at its bottom; the front (and the solar panel's top) adds the
# generator's own mark.
GENERATORS = {
    "ic2_generator": ((150, 152, 158), (64, 66, 72)),
    "geothermal_generator": ((122, 112, 106), (52, 44, 40)),
    "water_mill": ((138, 150, 166), (54, 62, 76)),
    "ic2_solar_panel": ((156, 158, 160), (70, 72, 74)),
    "wind_mill": ((170, 172, 176), (80, 82, 88)),
}

# The lit-look lamp: (idle, lit).
GENERATOR_LAMP = ((70, 44, 24), (255, 176, 64))
FIRE = ((255, 220, 90), (255, 140, 30), (196, 60, 20))
LAVA = ((255, 196, 60), (236, 96, 24), (150, 34, 14))
COOLED_LAVA = (92, 30, 18)
WATER = (64, 112, 220)
CELL_BLUE = (36, 54, 120)
SOOT = (26, 24, 24)


def firebox(c, lit):
    """The fuel generator's front: a dark firebox behind three grate bars, with
    flames in it while it burns."""
    fill_rect(c, 4, 4, 8, 7, SOOT)
    if lit:
        for x in range(4, 12):
            top = 6 + (x * 5 % 3)
            for y in range(top, 11):
                c.set(x, y, FIRE[min(2, (y - top) // 2)] if y > top else FIRE[0])
    for x in (5, 8, 10):
        c.vline(x, 4, 10, (90, 90, 96))
    c.hline(3, 12, 3, (40, 40, 44))
    c.hline(3, 12, 11, (40, 40, 44))


def lava_window(c, lit):
    """The geothermal generator's front: a round window on its lava tank."""
    for y in range(3, 11):
        for x in range(4, 12):
            dx, dy = x - 7.5, y - 6.5
            if dx * dx + dy * dy <= 16:
                if lit:
                    c.set(x, y, LAVA[(x + 2 * y + grain(x, y, 7)) % 3])
                else:
                    c.set(x, y, shade(COOLED_LAVA, grain(x, y, 7) * 10))
            elif dx * dx + dy * dy <= 22:
                c.set(x, y, (40, 34, 32))


def water_wheel(c, lit):
    """The water mill's front: a wheel of eight paddles on a hub, the water
    brighter while it turns."""
    water = shade(WATER, 40) if lit else WATER
    for y in range(2, 12):
        for x in range(3, 13):
            dx, dy = x - 7.5, y - 6.5
            ring = dx * dx + dy * dy
            if 9 <= ring <= 25 and (abs(dx) < 1 or abs(dy) < 1 or abs(abs(dx) - abs(dy)) < 1):
                c.set(x, y, (120, 86, 50))
            elif ring < 9:
                c.set(x, y, water)
    c.set(7, 6, (70, 50, 30))
    c.set(8, 7, (70, 50, 30))


def rotor(c, lit):
    """The wind mill's front: a hub with four blades along the diagonals."""
    blade = (236, 236, 232) if lit else (206, 206, 202)
    for i in range(1, 5):
        for x, y in ((7 - i, 6 - i), (8 + i, 6 - i), (7 - i, 7 + i), (8 + i, 7 + i)):
            c.set(x, y, blade)
            c.set(x + (1 if x < 8 else -1), y, shade(blade, -30))
    fill_rect(c, 7, 6, 2, 2, (60, 60, 66))


def solar_cells(c):
    """The solar panel's top: four dark blue cells in a silver grid."""
    grid = (196, 198, 204)
    fill_rect(c, 1, 1, 14, 14, grid)
    for cx, cy in ((2, 2), (9, 2), (2, 9), (9, 9)):
        for y in range(cy, cy + 5):
            for x in range(cx, cx + 5):
                c.set(x, y, shade(CELL_BLUE, 30 if x - cx + y - cy < 2 else grain(x, y, 3) * 6))


def generator_face(block_id, face, lit):
    plate, frame = GENERATORS[block_id]
    seed = list(GENERATORS).index(block_id) * 3 + ("front", "side", "top").index(face) + 60
    c = metal_casing(plate, frame, seed, False)
    if face == "top":
        solar_cells(c)
        return c
    if face == "front":
        if block_id == "ic2_generator":
            firebox(c, lit)
        elif block_id == "geothermal_generator":
            lava_window(c, lit)
        elif block_id == "water_mill":
            water_wheel(c, lit)
        elif block_id == "wind_mill":
            rotor(c, lit)
        else:
            solar_cells_edge(c)
    else:
        vents(c, frame)
    indicator(c, GENERATOR_LAMP[1 if lit else 0])
    return c


def solar_cells_edge(c):
    """The solar panel's front: the edge of the cells under a silver lip."""
    c.hline(2, 13, 3, (196, 198, 204))
    for x in range(2, 14):
        c.set(x, 4, shade(CELL_BLUE, 20))
        c.set(x, 5, CELL_BLUE)


def vents(c, frame):
    """Three vent slits across a side."""
    for y in (4, 6, 8):
        c.hline(4, 11, y, shade(frame, -10))
        c.hline(4, 11, y + 1, shade(frame, 50))


def generator_face_drawer(block_id, face, lit):
    def draw():
        return generator_face(block_id, face, lit)

    draw.__name__ = f"generator_{block_id}_{face}" + ("_active" if lit else "")
    return draw


# ------------------------------------------------ IC2: generator screens

# Every screen is 176 x 166 at the top left of a 256 x 256 sheet: the chest
# screen's panel and player inventory (items from (8, 84), hotbar from
# (8, 142)), the generator's slots, a 14 x 14 gauge and, for the fuel and
# geothermal generators, the storage bar. GeneratorMenu (SLOTS) and
# GeneratorScreen (GAUGES, BARS and the three sprites) use these numbers:
# change them together.
SCREEN = (176, 166)
SLOTS = {
    "ic2_generator": ((65, 17), (65, 53)),
    "geothermal_generator": ((65, 17), (65, 53)),
    "water_mill": ((80, 17), (80, 53)),
    "ic2_solar_panel": ((80, 26),),
    "wind_mill": ((80, 26),),
}
GAUGE = 14
GAUGES = {
    "ic2_generator": (66, 36),
    "geothermal_generator": (66, 36),
    "water_mill": (80, 36),
    "ic2_solar_panel": (80, 45),
    "wind_mill": (80, 45),
}
# x, y, width, height of the inside of the storage bar's frame.
BARS = {
    "ic2_generator": (94, 35, 24, 17),
    "geothermal_generator": (89, 39, 22, 6),
}
GAUGE_SPRITE = (176, 0)  # the filled gauge, 14 x 14, drawn from the bottom up
HEAT_SPRITE = (190, 0)  # the wind mill's heat, 14 x 14, over its rotor
BAR_SPRITE = (176, 14)  # the filled storage bar, as large as the frame's inside
BAR_EMPTY = (44, 44, 48)
BAR_FULL = (88, 204, 255)

# Gauge id: (filled colours from top to bottom, shape). Shapes: "flame",
# "drop", "sun", "rotor".
GAUGE_LOOKS = {
    "ic2_generator": (FIRE, "flame"),
    "geothermal_generator": (LAVA, "drop"),
    "water_mill": (((150, 196, 255), (84, 140, 240), (40, 84, 200)), "drop"),
    "ic2_solar_panel": (((255, 250, 170), (255, 222, 80), (240, 170, 40)), "sun"),
    "wind_mill": (((236, 250, 255), (176, 222, 240), (110, 170, 200)), "rotor"),
}
HEAT = ((255, 140, 110), (236, 60, 40), (170, 24, 20))
GAUGE_EMPTY = (120, 120, 120)


def in_shape(shape, x, y):
    """Whether the pixel (x, y) of a 14 x 14 gauge belongs to the shape."""
    dx, dy = x - 6.5, y - 6.5
    if shape == "flame":
        half = (y + 1) * 6 // 14
        return y >= 1 and abs(dx) <= half and not (y < 6 and (x + y) % 5 == 0)
    if shape == "drop":
        if y < 6:
            return abs(dx) <= y * 0.8
        return dx * dx + (dy - 1.5) ** 2 <= 30
    if shape == "sun":
        ring = dx * dx + dy * dy
        return ring <= 12 or (ring <= 42 and (abs(dx) < 1 or abs(dy) < 1 or abs(abs(dx) - abs(dy)) < 1))
    # rotor: a hub and four blades along the axes
    return (abs(dx) < 1.5 and abs(dy) < 6.5) or (abs(dy) < 1.5 and abs(dx) < 6.5)


def gauge_sprite(c, left, top, colours, shape):
    for y in range(GAUGE):
        band = colours[min(2, y * 3 // GAUGE)]
        for x in range(GAUGE):
            if in_shape(shape, x, y):
                c.set(left + x, top + y, shade(band, grain(x, y, 5) * 6))


def gauge_empty(c, left, top, shape):
    for y in range(GAUGE):
        for x in range(GAUGE):
            if in_shape(shape, x, y):
                c.set(left + x, top + y, shade(GAUGE_EMPTY, -24 if (x + y) % 2 else -14))


def bar_frame(c, x, y, w, h):
    """A sunken frame around the bar's inside, the empty bar in it."""
    c.hline(x - 1, x + w - 1, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + h - 1, SLOT_DARK)
    c.hline(x, x + w, y + h, SLOT_LIGHT)
    c.vline(x + w, y, y + h, SLOT_LIGHT)
    fill_rect(c, x, y, w, h, BAR_EMPTY)


def generator_screen(block_id):
    width, height = SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in SLOTS[block_id]:
        slot_frame(c, x, y)
    colours, shape = GAUGE_LOOKS[block_id]
    gx, gy = GAUGES[block_id]
    assert gx + GAUGE <= width and gy + GAUGE <= height, "the gauge leaves the panel"
    gauge_empty(c, gx, gy, shape)
    gauge_sprite(c, *GAUGE_SPRITE, colours, shape)
    if block_id == "wind_mill":
        gauge_sprite(c, *HEAT_SPRITE, HEAT, shape)
    if block_id in BARS:
        x, y, w, h = BARS[block_id]
        bar_frame(c, x, y, w, h)
        u, v = BAR_SPRITE
        # The screen blits at most the frame's inside: the sprite is exactly that size, and it
        # sits beside the panel, clear of the gauge sprites above it.
        assert u >= width and v >= GAUGE_SPRITE[1] + GAUGE, "the bar sprite overlaps another"
        assert u + w <= c.width and v + h <= c.height, "the bar sprite leaves the sheet"
        charge_cells(c, u, v, w, h, BAR_FULL)
    for u, v in (GAUGE_SPRITE, HEAT_SPRITE):
        assert u >= width and u + GAUGE <= c.width, "a gauge sprite overlaps the panel or leaves the sheet"
    return c


def generator_screen_drawer(block_id):
    def draw():
        return generator_screen(block_id)

    draw.__name__ = f"generator_screen_{block_id}"
    return draw


TEXTURES = {}
for _generator in GENERATORS:
    for _face in ("front", "side"):
        TEXTURES[f"block/{_generator}_{_face}.png"] = generator_face_drawer(_generator, _face, False)
        TEXTURES[f"block/{_generator}_{_face}_active.png"] = generator_face_drawer(_generator, _face, True)
    TEXTURES[f"gui/container/{_generator}.png"] = generator_screen_drawer(_generator)
TEXTURES["block/ic2_solar_panel_top.png"] = generator_face_drawer("ic2_solar_panel", "top", False)
