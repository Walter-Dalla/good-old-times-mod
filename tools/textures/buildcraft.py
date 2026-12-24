"""Textures of BuildCraft: the fuel (still and flowing sprites).

Original art drawn here. The gears, the wrench, the buckets, every sheet of the
engines and the two engine screens are the original sprites
(tools/tables/sprites/); the frames of the oil come from the original's effects
(tools/liquid-frames.py). The flowing sprites are 32 x 32: the game's fluid
renderer samples the middle half of the flowing sprite on each face, so twice
the still sprite's size keeps the same pixel size on screen.
"""

from textures import Canvas, grain, shade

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


TEXTURES = {
    "block/fuel_still.png": fuel_still,
    "block/fuel_flow.png": fuel_flow,
}
