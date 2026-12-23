"""Textures of IndustrialCraft 2's generators: the five screens (fuel generator,
geothermal generator, water mill, solar panel, wind mill), which the screen
class GeneratorScreen references by registry id. The blocks' faces are the
original tiles (tools/tables/sprites/texfaces.json).
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2 import charge_cells
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

FIRE = ((255, 220, 90), (255, 140, 30), (196, 60, 20))
LAVA = ((255, 196, 60), (236, 96, 24), (150, 34, 14))
CELL_BLUE = (36, 54, 120)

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


TEXTURES = {f"gui/container/{_generator}.png": generator_screen_drawer(_generator) for _generator in SLOTS}
