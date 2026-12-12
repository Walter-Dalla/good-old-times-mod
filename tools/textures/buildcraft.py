"""Textures of BuildCraft: the three engines (slab face, slab edge, trunk; the
moving parts the block entity renderer draws: slab, bellows, the trunk in the
four stage colours), the five gears and the wrench, the oil and the fuel
(still and flowing sprites) and their two buckets.

Original art drawn here. The flowing sprites are 32 x 32: the game's fluid
renderer samples the middle half of the flowing sprite on each face, so twice
the still sprite's size keeps the same pixel size on screen.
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
IRON_DARK = (92, 92, 98)


def _bucket(contents):
    """An iron bucket seen from the front and a little above, filled with `contents`."""
    c = Canvas()
    # body: wider at the top, rows y 6..14
    for y in range(6, 15):
        inset = (y - 6) // 4
        x0, x1 = 3 + inset, 12 - inset
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(IRON, grain(x, y, 65) * 6 - (x - 3) * 3))
    # rim and contents seen from above
    c.hline(3, 12, 5, shade(IRON, 20))
    for x in range(4, 12):
        c.set(x, 6, shade(contents, grain(x, 6, 66) * 8))
        c.set(x, 7, shade(contents, grain(x, 7, 67) * 8 - 10))
    c.hline(3, 12, 8, IRON_DARK)
    c.outline((40, 40, 44))
    # thin handle arching over the rim, drawn after the outline so its inside stays clear
    c.hline(5, 10, 1, IRON_DARK)
    c.set(4, 2, IRON_DARK)
    c.set(11, 2, IRON_DARK)
    c.set(3, 3, IRON_DARK)
    c.set(12, 3, IRON_DARK)
    return c


def oil_bucket():
    return _bucket(OIL)


def fuel_bucket():
    return _bucket(FUEL)


WOOD = (150, 112, 62)
STONE = (128, 128, 128)
GOLD = (236, 196, 48)
DIAMOND = (92, 220, 214)


def _gear(material):
    """A round gear of `material`, eight square teeth, a dark hub hole in the middle."""
    c = Canvas()
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            r2 = dx * dx + dy * dy
            if r2 <= 5.2 * 5.2:
                # lit from the top left
                c.set(x, y, shade(material, grain(x, y, 70) * 7 + int((dy + dx) * -2)))
    # teeth: two pixels wide, on the axes and the diagonals
    teeth = [(7, 0), (8, 0), (7, 1), (8, 1), (7, 14), (8, 14), (7, 15), (8, 15),
             (0, 7), (0, 8), (1, 7), (1, 8), (14, 7), (14, 8), (15, 7), (15, 8),
             (2, 2), (3, 2), (2, 3), (12, 2), (13, 2), (13, 3),
             (2, 12), (2, 13), (3, 13), (13, 12), (12, 13), (13, 13)]
    for x, y in teeth:
        c.set(x, y, shade(material, grain(x, y, 71) * 6 - 4))
    for y in range(6, 10):
        for x in range(6, 10):
            if (x, y) not in ((6, 6), (9, 6), (6, 9), (9, 9)):
                c.set(x, y, (0, 0, 0, 0))
    c.outline(shade(material, -90))
    return c


def wooden_gear():
    return _gear(WOOD)


def stone_gear():
    return _gear(STONE)


def iron_gear():
    return _gear(IRON)


def gold_gear():
    return _gear(GOLD)


def diamond_gear():
    return _gear(DIAMOND)


def buildcraft_wrench():
    """An iron wrench lying from bottom left to top right, an open jaw at the top."""
    c = Canvas()
    # handle: a diagonal bar three pixels thick
    for i in range(2, 11):
        x, y = i, 15 - i
        for dx, dy in ((0, 0), (1, 0), (0, -1)):
            c.set(x + dx, y + dy, shade(IRON, grain(x + dx, y + dy, 72) * 6 - i))
    # jaw: a ring around the top right end, open toward the corner
    for x, y in ((10, 2), (11, 2), (12, 2), (9, 3), (9, 4), (9, 5), (10, 6), (11, 6),
                 (12, 5), (13, 4), (13, 3), (10, 5), (12, 6), (13, 5)):
        c.set(x, y, shade(IRON, 12 - x))
    c.outline((40, 40, 44))
    return c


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

# The block entity renderer (EngineRenderer) draws each moving part as one
# box with its own texture, in the game's cube layout: for a box w x h x d
# at texture offset (0, 0), the two flat faces are the d-tall squares at
# (d, 0) and (d + w, 0), and the four sides one row of height h at y = d,
# widths d, w, d, w from x = 0. Sheet sizes and boxes are those of
# EngineRenderer: change both together.
SLAB_BOX = (16, 4, 16)
SLAB_SHEET = (64, 32)
CHAMBER_BOX = (10, 2, 10)
CHAMBER_SHEET = (64, 32)
TRUNK_BOX = (8, 12, 8)
TRUNK_SHEET = (32, 32)
CHAMBER = (78, 62, 48)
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


def engine_slab(material, seed):
    """The moving slab of an engine: its faces as the base slab's (the trunk's dark square in the
    middle), its edge the slab edge."""
    top = _engine_top(material, seed)
    edge = _engine_side(material, seed + 1)
    return _box(SLAB_SHEET, SLAB_BOX, top.get, lambda x, y: edge.get(x % 16, y))


def engine_chamber():
    """The bellows between the slabs: dark leather, each box a fold, lighter along its middle."""
    def flat(x, y):
        return shade(CHAMBER, grain(x, y, 90) * 6 - 10)

    def side(x, y):
        return shade(CHAMBER, grain(x, y, 91) * 6 + (14 if x % 10 not in (0, 9) else -6) - 12 * y)

    return _box(CHAMBER_SHEET, CHAMBER_BOX, flat, side)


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
    for index, (kind, material) in enumerate(ENGINE_MATERIALS.items()):
        textures[f"entity/engine/{kind}.png"] = lambda m=material, s=80 + index * 3: engine_slab(m, s)
    textures["entity/engine/chamber.png"] = engine_chamber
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
    "item/wooden_gear.png": wooden_gear,
    "item/stone_gear.png": stone_gear,
    "item/iron_gear.png": iron_gear,
    "item/gold_gear.png": gold_gear,
    "item/diamond_gear.png": diamond_gear,
    "item/buildcraft_wrench.png": buildcraft_wrench,
    "block/oil_still.png": oil_still,
    "block/oil_flow.png": oil_flow,
    "block/fuel_still.png": fuel_still,
    "block/fuel_flow.png": fuel_flow,
    "item/oil_bucket.png": oil_bucket,
    "item/fuel_bucket.png": fuel_bucket,
}
