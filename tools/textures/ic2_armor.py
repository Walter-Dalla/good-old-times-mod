"""Textures of IndustrialCraft 2's armour: the iridium plate, the item icons of
the pieces and the layers worn on the body.

Original art drawn here; the item file names are the item ids, which the
models of Ic2ArmorData reference. The worn layers follow the game's 64 x 32
player layout and are named after the equipment asset (`bronze`, `nano`, ...)
that Ic2ArmorData writes: `entity/equipment/humanoid/<asset>.png` for the
helmet, chest piece and boots, `entity/equipment/humanoid_leggings/<asset>.png`
for the leggings.
"""

from textures import Canvas, fill_rect, grain, shade


def iridium_plate():
    """A square plate of pale alloy with four dark iridium studs and a diamond core."""
    c = Canvas()
    alloy = (196, 200, 208)
    for y in range(2, 14):
        for x in range(2, 14):
            c.set(x, y, shade(alloy, grain(x, y, 51) * 10))
    c.hline(2, 13, 2, shade(alloy, 36))
    c.vline(2, 2, 13, shade(alloy, 24))
    c.hline(2, 13, 13, shade(alloy, -50))
    c.vline(13, 2, 13, shade(alloy, -40))
    iridium = (226, 228, 236)
    dark = (70, 74, 86)
    for x0, y0 in ((3, 3), (10, 3), (3, 10), (10, 10)):
        fill_rect(c, x0, y0, 3, 3, dark)
        c.set(x0 + 1, y0 + 1, iridium)
    fill_rect(c, 7, 6, 2, 4, (120, 230, 230))
    c.set(6, 7, (90, 200, 210))
    c.set(9, 8, (60, 160, 176))
    c.set(7, 6, (230, 255, 255))
    c.outline((40, 42, 48))
    return c


# Item icons: a silhouette per kind of piece, '#' filled.
_SHAPES = {
    "helmet": (
        "................",
        "................",
        "................",
        "....########....",
        "...##########...",
        "..############..",
        "..############..",
        "..####....####..",
        "..###......###..",
        "..###......###..",
        "..##........##..",
        "................",
        "................",
        "................",
        "................",
        "................",
    ),
    "chestplate": (
        "................",
        "..####....####..",
        ".######..######.",
        ".##############.",
        ".##############.",
        ".##.########.##.",
        ".##.########.##.",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "................",
        "................",
        "................",
    ),
    "leggings": (
        "................",
        "...##########...",
        "...##########...",
        "...####..####...",
        "...####..####...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "................",
        "................",
        "................",
        "................",
    ),
    "boots": (
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "...###....###...",
        "..####....####..",
        ".#####....#####.",
        ".#####....#####.",
        "................",
        "................",
        "................",
    ),
    "pack": (
        "................",
        "...##......##...",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "...##########...",
        "................",
        "................",
        "................",
    ),
}


def _icon(kind, color, seed):
    """The silhouette of `kind` in `color`: grain, a light top-left edge, a dark lower-right edge."""
    c = Canvas()
    rows = _SHAPES[kind]

    def filled(x, y):
        return 0 <= y < 16 and 0 <= x < 16 and rows[y][x] == "#"

    for y in range(16):
        for x in range(16):
            if not filled(x, y):
                continue
            amount = grain(x, y, seed) * 10
            if not filled(x, y - 1) or not filled(x - 1, y):
                amount += 34
            elif not filled(x, y + 1) or not filled(x + 1, y):
                amount -= 40
            c.set(x, y, shade(color, amount))
    c.outline(shade(color, -110))
    return c


def _box(c, u, v, w, h, d, paint):
    """Paints the six faces of a model box laid out at (u, v), as the game unfolds it.

    paint(x, y, face, fx, fy, fw, fh) returns a colour or None; (fx, fy) is the pixel
    inside the face, (fw, fh) the face's size.
    """
    faces = (
        ("top", u + d, v, w, d),
        ("bottom", u + d + w, v, w, d),
        ("right", u, v + d, d, h),
        ("front", u + d, v + d, w, h),
        ("left", u + d + w, v + d, d, h),
        ("back", u + 2 * d + w, v + d, w, h),
    )
    for face, x0, y0, fw, fh in faces:
        for fy in range(fh):
            for fx in range(fw):
                color = paint(x0 + fx, y0 + fy, face, fx, fy, fw, fh)
                if color is not None:
                    c.set(x0 + fx, y0 + fy, color)


def _plate(color, seed, trim=None):
    """A paint function: grained metal, darker at the face's edges, an optional trim colour on them."""

    def paint(x, y, face, fx, fy, fw, fh):
        edge = fx in (0, fw - 1) or fy in (0, fh - 1)
        if edge and trim is not None:
            return shade(trim, grain(x, y, seed) * 8)
        return shade(color, grain(x, y, seed) * 12 - (26 if edge else 0))

    return paint


def _only_rows(paint, first):
    """The same paint, limited to the side faces' rows from `first` down (boots, waist bands)."""

    def limited(x, y, face, fx, fy, fw, fh):
        if face in ("top", "bottom"):
            return paint(x, y, face, fx, fy, fw, fh) if face == "bottom" else None
        return paint(x, y, face, fx, fy, fw, fh) if fy >= first else None

    return limited


def _humanoid(head=None, body=None, arms=None, feet=None):
    """The body layer: helmet on the head box, chest on body and arms, boots on the legs' lower part."""
    c = Canvas(64, 32)
    if head:
        _box(c, 0, 0, 8, 8, 8, head)
    if body:
        _box(c, 16, 16, 8, 12, 4, body)
    if arms:
        _box(c, 40, 16, 4, 12, 4, arms)
    if feet:
        _box(c, 0, 16, 4, 12, 4, _only_rows(feet, 8))
    return c


def _leggings(paint):
    """The leggings layer: the waist band of the body box and the legs down to the boots."""
    c = Canvas(64, 32)

    def waist(x, y, face, fx, fy, fw, fh):
        if face in ("top", "bottom"):
            return None
        return paint(x, y, face, fx, fy, fw, fh) if fy >= 8 else None

    def legs(x, y, face, fx, fy, fw, fh):
        if face == "top":
            return None
        if face == "bottom" or fy < 9:
            return paint(x, y, face, fx, fy, fw, fh)
        return None

    _box(c, 16, 16, 8, 12, 4, waist)
    _box(c, 0, 16, 4, 12, 4, legs)
    return c


BRONZE = (196, 120, 58)
COMPOSITE = (118, 124, 132)


def bronze_layer():
    plate = _plate(BRONZE, 61)
    return _humanoid(head=plate, body=plate, arms=plate, feet=plate)


def bronze_leggings_layer():
    return _leggings(_plate(BRONZE, 62))


def composite_layer():
    """Grey alloy plates over a leather lining, seen at the edges."""
    plate = _plate(COMPOSITE, 63, trim=(120, 74, 40))
    return _humanoid(body=plate, arms=plate)


def composite_vest():
    c = _icon("chestplate", COMPOSITE, 64)
    for x in (5, 10):
        c.vline(x, 7, 12, (120, 74, 40))
    return c


RUBBER = (44, 44, 48)


def rubber_layer():
    """Black rubber boots with a white wool lining at the top."""
    rubber = _plate(RUBBER, 69)

    def paint(x, y, face, fx, fy, fw, fh):
        if face not in ("top", "bottom") and fy == 8:
            return shade((226, 226, 220), grain(x, y, 70) * 8)
        return rubber(x, y, face, fx, fy, fw, fh)

    return _humanoid(feet=paint)


def rubber_boots():
    c = _icon("boots", RUBBER, 71)
    for x in (3, 4, 5, 10, 11, 12):
        c.set(x, 6, (226, 226, 220))
    return c


NANO = (52, 56, 64)
NANO_GLOW = (70, 210, 230)
IRON = (200, 200, 204)
COPPER = (204, 120, 66)


def _nano_paint(seed):
    """Dark carbon plates with a cyan seam down the middle of each front and back face."""
    plate = _plate(NANO, seed)

    def paint(x, y, face, fx, fy, fw, fh):
        if face in ("front", "back") and fw >= 4 and fx in (fw // 2 - 1, fw // 2) and 0 < fy < fh - 1:
            return shade(NANO_GLOW, grain(x, y, seed) * 10)
        return plate(x, y, face, fx, fy, fw, fh)

    return paint


def nano_layer():
    paint = _nano_paint(72)
    return _humanoid(head=paint, body=paint, arms=paint, feet=paint)


def nano_leggings_layer():
    return _leggings(_nano_paint(73))


def _nano_icon(kind, seed):
    """The silhouette in carbon black with a cyan seam down its middle."""
    c = _icon(kind, NANO, seed)
    # a cyan glint at the piece's centre column, where the piece is filled
    rows = _SHAPES[kind]
    for y in range(16):
        for x in (7, 8):
            if rows[y][x] == "#" and 0 < y < 15 and rows[y - 1][x] == "#" and rows[y + 1][x] == "#":
                c.set(x, y, NANO_GLOW)
    return c


def _pack_layer(body_color, cell_color, seed):
    """A box strapped on the back: only the back face of the body box and the straps on the front."""
    plate = _plate(body_color, seed)

    def paint(x, y, face, fx, fy, fw, fh):
        if face == "back":
            if 2 <= fx <= 5 and 3 <= fy <= 8 and fx % 2 == 0:
                return shade(cell_color, grain(x, y, seed) * 10)
            return plate(x, y, face, fx, fy, fw, fh)
        if face == "front" and fx in (1, fw - 2) and fy < 9:
            return (60, 46, 34)
        if face in ("right", "left", "top") and fx in (0, 1) or face == "top" and fy == 0:
            return plate(x, y, face, fx, fy, fw, fh)
        return None

    return _humanoid(body=paint)


def _pack_icon(body_color, cell_color, seed):
    c = _icon("pack", body_color, seed)
    for x in (5, 7, 9, 11):
        c.vline(x, 5, 10, cell_color)
    return c


BATPACK = (96, 100, 108)
LAPPACK = (40, 70, 170)


def solar_layer():
    """An iron helmet with a dark blue solar cell on top."""
    iron = _plate(IRON, 74)

    def paint(x, y, face, fx, fy, fw, fh):
        if face == "top" and 1 <= fx <= 6 and 1 <= fy <= 6:
            return (40, 60, 120) if (fx + fy) % 3 else (90, 120, 200)
        return iron(x, y, face, fx, fy, fw, fh)

    return _humanoid(head=paint)


def solar_helmet():
    c = _icon("helmet", IRON, 75)
    for x in range(5, 11):
        c.set(x, 3, (60, 90, 170))
        c.set(x, 4, (40, 60, 120))
    return c


def static_layer():
    """Iron boots with a copper wire wound round the ankle."""
    iron = _plate(IRON, 76)

    def paint(x, y, face, fx, fy, fw, fh):
        if face not in ("top", "bottom") and fy == 9:
            return COPPER
        return iron(x, y, face, fx, fy, fw, fh)

    return _humanoid(feet=paint)


def static_boots():
    c = _icon("boots", IRON, 77)
    for x in (3, 4, 5, 10, 11, 12):
        c.set(x, 9, COPPER)
    return c


TIN = (176, 184, 190)
FUEL = (196, 150, 40)


def _can(filled):
    """A tin jerrycan with a spout at the top left; the filled one shows its fuel through a window."""
    c = Canvas()
    for y in range(4, 15):
        for x in range(3, 13):
            c.set(x, y, shade(TIN, grain(x, y, 86) * 10))
    c.hline(3, 12, 4, shade(TIN, 30))
    c.vline(3, 4, 14, shade(TIN, 18))
    c.hline(3, 12, 14, shade(TIN, -50))
    c.vline(12, 4, 14, shade(TIN, -40))
    fill_rect(c, 4, 2, 2, 2, shade(TIN, -20))
    fill_rect(c, 8, 2, 4, 1, shade(TIN, -30))
    c.vline(8, 2, 3, shade(TIN, -30))
    c.vline(11, 2, 3, shade(TIN, -30))
    if filled:
        for y in range(7, 13):
            for x in range(5, 11):
                c.set(x, y, shade(FUEL, grain(x, y, 87) * 12 - (y - 7) * 4))
    else:
        fill_rect(c, 5, 7, 6, 6, shade(TIN, -26))
    c.outline((48, 50, 54))
    return c


def _jetpack_icon(body_color, flame_color, seed):
    """The pack with a nozzle under each tank and the flame's colour at the nozzles."""
    c = _icon("pack", body_color, seed)
    for x in (4, 11):
        c.vline(x, 4, 11, shade(body_color, 40))
        c.set(x, 13, flame_color)
        c.set(x, 14, shade(flame_color, -40))
    c.set(3, 13, shade(body_color, -50))
    c.set(12, 13, shade(body_color, -50))
    return c


JETPACK = (150, 152, 158)
JETPACK_FLAME = (240, 150, 40)
ELECTRIC_JETPACK = (64, 68, 80)
ELECTRIC_FLAME = (110, 200, 255)

QUANTUM = (38, 40, 58)
QUANTUM_GLOW = (190, 120, 255)


def _quantum_paint(seed):
    """Dark plates with a violet seam across the middle of each front and back face."""
    plate = _plate(QUANTUM, seed, trim=(70, 74, 100))

    def paint(x, y, face, fx, fy, fw, fh):
        if face in ("front", "back") and fh >= 4 and fy == fh // 2 and 0 < fx < fw - 1:
            return shade(QUANTUM_GLOW, grain(x, y, seed) * 10)
        return plate(x, y, face, fx, fy, fw, fh)

    return paint


def quantum_layer():
    paint = _quantum_paint(92)
    return _humanoid(head=paint, body=paint, arms=paint, feet=paint)


def quantum_leggings_layer():
    return _leggings(_quantum_paint(93))


def _quantum_icon(kind, seed):
    """The silhouette in dark alloy with a violet line across its middle."""
    c = _icon(kind, QUANTUM, seed)
    rows = _SHAPES[kind]
    filled = [y for y in range(16) if "#" in rows[y]]
    y = filled[len(filled) // 2]
    for x in range(16):
        if rows[y][x] == "#" and 0 < x < 15 and rows[y][x - 1] == "#" and rows[y][x + 1] == "#":
            c.set(x, y, QUANTUM_GLOW)
    return c


TEXTURES = {
    "item/iridium_plate.png": iridium_plate,
    "item/bronze_helmet.png": lambda: _icon("helmet", BRONZE, 65),
    "item/bronze_chestplate.png": lambda: _icon("chestplate", BRONZE, 66),
    "item/bronze_leggings.png": lambda: _icon("leggings", BRONZE, 67),
    "item/bronze_boots.png": lambda: _icon("boots", BRONZE, 68),
    "item/composite_vest.png": composite_vest,
    "entity/equipment/humanoid/bronze.png": bronze_layer,
    "entity/equipment/humanoid_leggings/bronze.png": bronze_leggings_layer,
    "entity/equipment/humanoid/composite.png": composite_layer,
    "item/rubber_boots.png": rubber_boots,
    "entity/equipment/humanoid/rubber.png": rubber_layer,
    "item/nano_helmet.png": lambda: _nano_icon("helmet", 78),
    "item/nano_chestplate.png": lambda: _nano_icon("chestplate", 79),
    "item/nano_leggings.png": lambda: _nano_icon("leggings", 80),
    "item/nano_boots.png": lambda: _nano_icon("boots", 81),
    "entity/equipment/humanoid/nano.png": nano_layer,
    "entity/equipment/humanoid_leggings/nano.png": nano_leggings_layer,
    "item/batpack.png": lambda: _pack_icon(BATPACK, (200, 40, 36), 82),
    "item/lappack.png": lambda: _pack_icon(LAPPACK, (120, 150, 255), 83),
    "entity/equipment/humanoid/batpack.png": lambda: _pack_layer(BATPACK, (200, 40, 36), 84),
    "entity/equipment/humanoid/lappack.png": lambda: _pack_layer(LAPPACK, (120, 150, 255), 85),
    "item/solar_helmet.png": solar_helmet,
    "entity/equipment/humanoid/solar.png": solar_layer,
    "item/static_boots.png": static_boots,
    "entity/equipment/humanoid/static.png": static_layer,
    "item/fuel_can.png": lambda: _can(False),
    "item/filled_fuel_can.png": lambda: _can(True),
    "item/jetpack.png": lambda: _jetpack_icon(JETPACK, JETPACK_FLAME, 88),
    "item/electric_jetpack.png": lambda: _jetpack_icon(ELECTRIC_JETPACK, ELECTRIC_FLAME, 89),
    "entity/equipment/humanoid/jetpack.png": lambda: _pack_layer(JETPACK, JETPACK_FLAME, 90),
    "entity/equipment/humanoid/electric_jetpack.png": lambda: _pack_layer(ELECTRIC_JETPACK, ELECTRIC_FLAME, 91),
    "item/quantum_helmet.png": lambda: _quantum_icon("helmet", 94),
    "item/quantum_chestplate.png": lambda: _quantum_icon("chestplate", 95),
    "item/quantum_leggings.png": lambda: _quantum_icon("leggings", 96),
    "item/quantum_boots.png": lambda: _quantum_icon("boots", 97),
    "entity/equipment/humanoid/quantum.png": quantum_layer,
    "entity/equipment/humanoid_leggings/quantum.png": quantum_leggings_layer,
}
