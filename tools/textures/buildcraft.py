"""Textures of BuildCraft: the three engines' static faces (slab face, slab
edge, trunk), the trunk in the four stage colours that the block entity
renderer draws, the oil and the fuel (still and flowing sprites) and the two
engine screens.

Original art drawn here. The gears, the wrench, the buckets and the engines'
slab and bellows sheets are the original sprites (tools/tables/sprites/). The
flowing sprites are 32 x 32: the game's fluid renderer samples the middle half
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


IRON = (168, 168, 172)
WOOD = (150, 112, 62)
STONE = (128, 128, 128)
GOLD = (236, 196, 48)
DIAMOND = (92, 220, 214)


TRUNK = (54, 92, 196)
ENGINE_MATERIALS = {
    "redstone_engine": WOOD,
    "steam_engine": STONE,
    "combustion_engine": IRON,
}


def _engine_top(material, seed):
    """The face of an engine slab: the material framed by a darker border, a dark square in the
    middle where the trunk passes."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c.set(x, y, shade(material, grain(x, y, seed) * 8 - (34 if edge else 0)))
    for y in range(4, 12):
        for x in range(4, 12):
            inner = 5 <= x <= 10 and 5 <= y <= 10
            c.set(x, y, shade(material, -70 if inner else -40))
    return c


def _engine_side(material, seed):
    """The edge of an engine slab, four pixels high (the models read rows 0 to 3); the rest repeats it."""
    c = Canvas()
    for y in range(16):
        row = y % 4
        for x in range(16):
            amount = grain(x, y, seed) * 8
            if row in (0, 3):
                amount -= 34
            if x in (0, 15):
                amount -= 20
            c.set(x, y, shade(material, amount))
    return c


def _engine_trunk(seed, colour=TRUNK):
    """The trunk between the slabs, blue (the engine's first stage) unless told, with a ring every four rows."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            amount = grain(x, y, seed) * 6 + (8 if 6 <= x <= 8 else 0)
            if y % 4 == 3:
                amount -= 40
            c.set(x, y, shade(colour, amount))
    return c


def _engine_textures():
    textures = {}
    for index, (kind, material) in enumerate(ENGINE_MATERIALS.items()):
        seed = 80 + index * 3
        textures[f"block/{kind}_top.png"] = lambda m=material, s=seed: _engine_top(m, s)
        textures[f"block/{kind}_side.png"] = lambda m=material, s=seed + 1: _engine_side(m, s)
        textures[f"block/{kind}_trunk.png"] = lambda s=seed + 2: _engine_trunk(s)
    return textures


# ------------------------------------------------ engines: moving parts

TRUNK_BOX = (8, 12, 8)
TRUNK_SHEET = (32, 32)
# The trunk's colour by heat stage; the explosion stage shows red.
TRUNK_STAGES = {
    "blue": TRUNK,
    "green": (58, 164, 66),
    "yellow": (222, 190, 40),
    "red": (204, 48, 36),
}


def _box(sheet, box, flat, side):
    """A sheet with the box's two flat faces drawn by flat(x, y) and its side row by side(x, y),
    each called with coordinates local to its face."""
    w, h, d = box
    c = Canvas(*sheet)
    assert 2 * (w + d) <= c.width and d + h <= c.height, "the box leaves the sheet"
    for left in (d, d + w):
        for y in range(d):
            for x in range(w):
                c.set(left + x, y, flat(x, y))
    # The renderer draws the boxes without the entity models' scale(-1, -1, 1): the side row's top
    # lands at the box's bottom, so the row is written upside down and side(x, 0) shows on top.
    for x in range(2 * (w + d)):
        for y in range(h):
            c.set(x, d + y, side(x, h - 1 - y))
    return c


def engine_trunk(colour, seed):
    """The trunk in a stage's colour: a brighter stripe down each side, a dark ring every four rows."""
    def flat(x, y):
        edge = x in (0, 7) or y in (0, 7)
        return shade(colour, grain(x, y, seed) * 6 - (30 if edge else 0))

    def side(x, y):
        amount = grain(x, y, seed + 1) * 6 + (10 if x % 8 in (3, 4) else 0)
        if y % 4 == 3:
            amount -= 40
        return shade(colour, amount)

    return _box(TRUNK_SHEET, TRUNK_BOX, flat, side)


def _engine_entity_textures():
    textures = {}
    for index, (stage, colour) in enumerate(TRUNK_STAGES.items()):
        textures[f"entity/engine/trunk_{stage}.png"] = lambda c=colour, s=94 + index * 2: engine_trunk(c, s)
    return textures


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
    **_engine_textures(),
    **_engine_entity_textures(),
    **_engine_screen_textures(),
    "block/oil_still.png": oil_still,
    "block/oil_flow.png": oil_flow,
    "block/fuel_still.png": fuel_still,
    "block/fuel_flow.png": fuel_flow,
}
