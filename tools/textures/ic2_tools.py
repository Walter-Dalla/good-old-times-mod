"""Textures of IndustrialCraft 2's tools: the electric tools and the bronze tools.

Original art drawn here; the file names are the item ids, which the models of
Ic2ToolsData reference. One texture per item, whatever its charge. Every tool
is held by its lower left corner, as the game's tools are.
"""

from textures import Canvas, grain, shade

STEEL = (150, 156, 166)
CASING = (196, 160, 40)
GRIP = (58, 58, 64)
DARK = (34, 36, 42)
WOOD = (122, 88, 48)
BRONZE = (196, 128, 60)
RED = (220, 40, 30)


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


def _drill(bit, bit_light, seed):
    """A grip at the lower left, a yellow casing with a red light, a cone bit toward the upper right."""
    c = Canvas()
    _band(c, 2, 13, 5, 10, 1.0, GRIP, seed)
    _band(c, 5, 10, 9, 6, 1.9, CASING, seed)
    c.set(7, 8, RED)
    _band(c, 9, 6, 12, 3, 1.2, bit, seed + 1)
    _band(c, 12, 3, 14, 1, 0.6, bit, seed + 1)
    c.set(11, 4, bit_light)
    c.set(13, 2, bit_light)
    c.outline(DARK)
    return c


def mining_drill():
    """An iron bit on a yellow casing."""
    return _drill(STEEL, (220, 224, 230), 61)


def diamond_drill():
    """A diamond bit on a yellow casing."""
    return _drill((60, 200, 190), (200, 255, 250), 62)


def chainsaw():
    """A grip, a red motor body and a long toothed blade toward the upper right."""
    c = Canvas()
    _band(c, 2, 13, 4, 11, 1.0, GRIP, 63)
    _band(c, 4, 11, 7, 8, 2.0, (200, 50, 36), 63)
    _band(c, 7, 8, 13, 2, 1.3, STEEL, 64)
    # teeth along the lower right edge of the blade
    for i in range(0, 6, 2):
        c.set(10 + i // 2 * 2, 7 - i // 2 * 2, (226, 230, 236))
    c.set(5, 9, (250, 200, 60))
    c.outline(DARK)
    return c


def electric_hoe():
    """A grip, a yellow casing and a steel blade bent down at the upper end."""
    c = Canvas()
    _band(c, 2, 13, 6, 9, 1.0, GRIP, 65)
    _band(c, 6, 9, 10, 5, 1.6, CASING, 65)
    c.set(8, 7, RED)
    _band(c, 10, 5, 12, 3, 0.8, STEEL, 66)
    _band(c, 9, 2, 13, 2, 0.9, STEEL, 66)
    _band(c, 9, 2, 9, 4, 0.7, STEEL, 66)
    c.outline(DARK)
    return c


def electric_treetap():
    """The treetap's spout on a yellow casing with a red light."""
    c = Canvas()
    _band(c, 3, 12, 9, 6, 2.0, CASING, 67)
    c.set(5, 10, RED)
    _band(c, 9, 6, 13, 2, 0.8, STEEL, 68)
    _band(c, 2, 13, 3, 12, 1.0, GRIP, 67)
    c.outline(DARK)
    return c


TEXTURES = {
    "item/mining_drill.png": mining_drill,
    "item/diamond_drill.png": diamond_drill,
    "item/chainsaw.png": chainsaw,
    "item/electric_hoe.png": electric_hoe,
    "item/electric_treetap.png": electric_treetap,
}
