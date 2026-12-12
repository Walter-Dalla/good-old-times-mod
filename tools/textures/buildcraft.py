"""Textures of BuildCraft: the oil and the fuel (still and flowing sprites) and
their two buckets.

Original art drawn here. The flowing sprites are 32 x 32: the game's fluid
renderer samples the middle half of the flowing sprite on each face, so twice
the still sprite's size keeps the same pixel size on screen.
"""

from textures import Canvas, grain, shade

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


TEXTURES = {
    "block/oil_still.png": oil_still,
    "block/oil_flow.png": oil_flow,
    "block/fuel_still.png": fuel_still,
    "block/fuel_flow.png": fuel_flow,
    "item/oil_bucket.png": oil_bucket,
    "item/fuel_bucket.png": fuel_bucket,
}
