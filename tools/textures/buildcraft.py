"""Textures of BuildCraft: the oil and the fuel (still and flowing sprites) and
the two engine screens.

Original art drawn here. The gears, the wrench, the buckets and every sheet of
the engines are the original sprites (tools/tables/sprites/). The flowing
sprites are 32 x 32: the game's fluid renderer samples the middle half
of the flowing sprite on each face, so twice the still sprite's size keeps the
same pixel size on screen.
"""

from textures import Canvas, grain, shade
from textures.ic2_generators import FIRE, bar_frame, gauge_empty, gauge_sprite
from textures.ironchests import chest_screen, slot_frame, slot_positions

OIL = (22, 20, 24)
FUEL = (226, 204, 52)


def _liquid(size, base, seed, spread, ripple):
    """A full square of `base` with grain and darker diagonal ripples every few rows."""
    c = Canvas(size, size)
    for y in range(size):
        for x in range(size):
            amount = grain(x, y, seed) * spread
            if (x + 2 * y) % 7 == 0:
                amount += ripple
            c.set(x, y, shade(base, amount))
    return c


def oil_still():
    """Black, opaque oil with a faint sheen."""
    c = _liquid(16, OIL, 61, 4, 6)
    for x, y in ((3, 4), (4, 4), (11, 9), (12, 9), (7, 13)):
        c.set(x, y, shade(OIL, 24))
    return c


def oil_flow():
    """The oil's flowing sprite: the still pattern, sheen streaks along the flow."""
    c = _liquid(32, OIL, 62, 4, 6)
    for x in range(4, 32, 9):
        for y in range(0, 32, 3):
            c.set(x, y, shade(OIL, 18))
    return c


def fuel_still():
    """Clear yellow fuel, lighter specks."""
    c = _liquid(16, FUEL, 63, 6, -14)
    for x, y in ((2, 3), (9, 6), (13, 12), (5, 11)):
        c.set(x, y, shade(FUEL, 26))
    return c


def fuel_flow():
    """The fuel's flowing sprite, 32 x 32."""
    c = _liquid(32, FUEL, 64, 6, -14)
    for x in range(3, 32, 8):
        for y in range(1, 32, 4):
            c.set(x, y, shade(FUEL, 22))
    return c


# ------------------------------------------------ engines: screens

# Each screen is 176 x 166 at the top left of a 256 x 256 sheet: the chest
# screen's panel and player inventory (items from (8, 84), hotbar from
# (8, 142)) and the engine's slot at EngineMenu's position. The steam engine
# adds the empty flame over the slot and the lit flame (14 x 14) beside the
# panel; the combustion engine, the two empty gauges (16 x 58) and their marks
# beside the panel. EngineMenu (slotX) and EngineScreen use these numbers:
# change them together.
SCREEN_SIZE = (176, 166)
# Engine id: its slot's item corner.
ENGINE_SCREENS = {
    "steam_engine": (80, 41),
    "combustion_engine": (52, 41),
}
FLAME = (80, 24)
FLAME_SPRITE = (176, 0)
GAUGES = ((104, 19), (122, 19))
GAUGE_SIZE = (16, 58)
MARKS = (176, 0)
MARK_COLOUR = (40, 40, 44)


def gauge_marks(c, left, top):
    """Ticks down the left edge of a gauge: a long one every 12 rows from the bottom, a short one between."""
    w, h = GAUGE_SIZE
    for row in range(6, h, 6):
        y = top + h - 1 - row
        length = 8 if row % 12 == 0 else 4
        c.hline(left, left + length - 1, y, MARK_COLOUR)


def engine_screen(engine_id):
    width, height = SCREEN_SIZE
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    slot_frame(c, *ENGINE_SCREENS[engine_id])
    if engine_id == "steam_engine":
        gauge_empty(c, *FLAME, "flame")
        gauge_sprite(c, *FLAME_SPRITE, FIRE, "flame")
        assert FLAME_SPRITE[0] >= width, "the flame sprite overlaps the panel"
    else:
        w, h = GAUGE_SIZE
        for x, y in GAUGES:
            assert x + w <= width and y + h <= height, "a gauge leaves the panel"
            bar_frame(c, x, y, w, h)
        assert MARKS[0] >= width and MARKS[0] + w <= c.width, "the marks overlap the panel or leave the sheet"
        gauge_marks(c, *MARKS)
    return c


def _engine_screen_textures():
    return {f"gui/container/{engine_id}.png": (lambda e=engine_id: engine_screen(e)) for engine_id in ENGINE_SCREENS}


TEXTURES = {
    **_engine_screen_textures(),
    "block/oil_still.png": oil_still,
    "block/oil_flow.png": oil_flow,
    "block/fuel_still.png": fuel_still,
    "block/fuel_flow.png": fuel_flow,
}
