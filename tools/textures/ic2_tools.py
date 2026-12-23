"""Textures of IndustrialCraft 2's tools that are still drawn: the lit nano saber, which the original
animates. The other tools are original sprites (tools/tables/sprites/texa.json), one per item
whatever its charge. A tool is held by its lower left corner, as the game's tools are.
"""

from textures import Canvas, grain, shade

CASING = (196, 160, 40)
GRIP = (58, 58, 64)
DARK = (34, 36, 42)


def _band(c, x0, y0, x1, y1, half, color, seed, light=True):
    """Every pixel within half of the segment (x0, y0)-(x1, y1), grained; lit on its upper left side."""
    dx, dy = x1 - x0, y1 - y0
    length2 = dx * dx + dy * dy or 1
    for y in range(16):
        for x in range(16):
            t = max(0.0, min(1.0, ((x - x0) * dx + (y - y0) * dy) / length2))
            px, py = x0 + t * dx - x, y0 + t * dy - y
            if px * px + py * py <= half * half:
                side = (px - py) if light else 0
                c.set(x, y, shade(color, grain(x, y, seed) * 10 + (20 if side > 0.5 else -20 if side < -0.5 else 0)))


def _saber(blade, seed):
    """A dark hilt at the lower left and a long blade toward the upper right."""
    c = Canvas()
    _band(c, 2, 13, 5, 10, 1.0, GRIP, seed)
    _band(c, 3, 8, 7, 12, 0.7, CASING, seed)
    _band(c, 6, 9, 13, 2, 1.0, blade, seed + 1)
    c.outline(DARK)
    return c


def nano_saber_active():
    """On: a glowing light-green blade."""
    c = _saber((150, 255, 170), 82)
    for i in range(6):
        c.set(8 + i, 7 - i, (230, 255, 235))
    return c


TEXTURES = {
    "item/nano_saber_active.png": nano_saber_active,
}
