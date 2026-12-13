"""Textures of IndustrialCraft 2's tools: the electric tools and the bronze tools.

Original art drawn here; the file names are the item ids, which the models of
Ic2ToolsData reference. One texture per item, whatever its charge. Every tool
is held by its lower left corner, as the game's tools are.
"""

from textures import TRANSPARENT, Canvas, fill_rect, grain, shade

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


def _handle(c, x1, y1):
    """A wooden handle from the lower left corner to (x1, y1)."""
    _band(c, 2, 13, x1, y1, 0.8, WOOD, 70)


def bronze_pickaxe():
    """A curved bronze head across the top of a wooden handle."""
    c = Canvas()
    _handle(c, 11, 4)
    _band(c, 4, 2, 11, 3, 0.9, BRONZE, 71)
    _band(c, 11, 3, 13, 10, 0.9, BRONZE, 71)
    c.outline(DARK)
    return c


def bronze_axe():
    """A wide bronze blade on the upper end of a wooden handle."""
    c = Canvas()
    _handle(c, 11, 4)
    _band(c, 8, 3, 11, 6, 2.0, BRONZE, 72)
    _band(c, 9, 2, 12, 5, 1.0, BRONZE, 72)
    c.outline(DARK)
    return c


def bronze_shovel():
    """A rounded bronze blade on a wooden handle."""
    c = Canvas()
    _handle(c, 9, 6)
    _band(c, 10, 5, 12, 3, 1.8, BRONZE, 73)
    c.outline(DARK)
    return c


def bronze_sword():
    """A bronze blade, a bronze guard and a short wooden grip."""
    c = Canvas()
    _band(c, 5, 10, 13, 2, 1.0, BRONZE, 74)
    _band(c, 3, 8, 7, 12, 0.7, shade(BRONZE, -30), 75)
    _band(c, 2, 13, 4, 11, 0.8, WOOD, 70)
    c.outline(DARK)
    return c


def bronze_hoe():
    """A short bronze blade bent from the top of a wooden handle."""
    c = Canvas()
    _handle(c, 11, 4)
    _band(c, 8, 2, 12, 2, 0.9, BRONZE, 76)
    _band(c, 12, 2, 12, 4, 0.7, BRONZE, 76)
    c.outline(DARK)
    return c


def _saber(blade, seed):
    """A dark hilt at the lower left and a long blade toward the upper right."""
    c = Canvas()
    _band(c, 2, 13, 5, 10, 1.0, GRIP, seed)
    _band(c, 3, 8, 7, 12, 0.7, CASING, seed)
    _band(c, 6, 9, 13, 2, 1.0, blade, seed + 1)
    c.outline(DARK)
    return c


def nano_saber():
    """Off: a grey, unlit blade."""
    return _saber((110, 116, 126), 80)


def nano_saber_active():
    """On: a glowing light-green blade."""
    c = _saber((150, 255, 170), 82)
    for i in range(6):
        c.set(8 + i, 7 - i, (230, 255, 235))
    return c


def _scanner(screen, seed):
    """A handheld box with a screen and an antenna at the top right."""
    c = Canvas()
    fill_rect(c, 4, 5, 8, 10, shade(CASING, -40))
    for y in range(5, 15):
        for x in range(4, 12):
            c.set(x, y, shade(GRIP, grain(x, y, seed) * 8))
    fill_rect(c, 5, 6, 6, 4, screen)
    c.set(6, 7, (240, 240, 240))
    c.set(8, 8, (240, 240, 240))
    fill_rect(c, 5, 11, 2, 2, RED)
    fill_rect(c, 8, 11, 2, 2, (60, 160, 60))
    c.vline(10, 1, 4, STEEL)
    c.set(10, 1, RED)
    c.outline(DARK)
    return c


def od_scanner():
    """A green screen."""
    return _scanner((40, 140, 60), 84)


def ov_scanner():
    """A blue screen."""
    return _scanner((40, 90, 170), 85)


def eu_meter():
    """A yellow meter with a dial and two probe wires."""
    c = Canvas()
    for y in range(3, 12):
        for x in range(4, 12):
            c.set(x, y, shade(CASING, grain(x, y, 86) * 8))
    fill_rect(c, 5, 4, 6, 4, (230, 230, 220))
    c.set(6, 6, DARK)
    c.set(7, 5, DARK)
    c.set(8, 5, RED)
    _band(c, 5, 12, 3, 14, 0.5, RED, 87, light=False)
    _band(c, 10, 12, 12, 14, 0.5, DARK, 87, light=False)
    c.outline(DARK)
    return c


def _wrench(head, seed):
    """An open-jawed head at the upper right on a straight handle."""
    c = Canvas()
    _band(c, 2, 13, 10, 5, 1.0, head, seed)
    _band(c, 10, 5, 12, 2, 1.6, head, seed)
    _band(c, 10, 5, 13, 4, 1.4, head, seed)
    c.set(12, 3, TRANSPARENT)
    c.set(13, 2, TRANSPARENT)
    c.outline(DARK)
    return c


def ic2_wrench():
    """A bronze wrench."""
    return _wrench(BRONZE, 88)


def electric_wrench():
    """A steel wrench with a yellow motor on its handle."""
    c = _wrench(STEEL, 89)
    _band(c, 4, 11, 7, 8, 1.6, CASING, 90)
    c.set(5, 10, RED)
    c.outline(DARK)
    return c


def cutter():
    """Two crossed steel blades over two red handles."""
    c = Canvas()
    _band(c, 2, 13, 7, 8, 0.8, RED, 91)
    _band(c, 7, 13, 7, 8, 0.8, shade(RED, -30), 92)
    _band(c, 7, 8, 12, 3, 0.8, STEEL, 93)
    _band(c, 7, 8, 9, 2, 0.6, STEEL, 94)
    c.set(7, 8, DARK)
    c.outline(DARK)
    return c


TEXTURES = {
    "item/mining_drill.png": mining_drill,
    "item/diamond_drill.png": diamond_drill,
    "item/chainsaw.png": chainsaw,
    "item/electric_hoe.png": electric_hoe,
    "item/electric_treetap.png": electric_treetap,
    "item/bronze_pickaxe.png": bronze_pickaxe,
    "item/bronze_axe.png": bronze_axe,
    "item/bronze_shovel.png": bronze_shovel,
    "item/bronze_sword.png": bronze_sword,
    "item/bronze_hoe.png": bronze_hoe,
    "item/nano_saber.png": nano_saber,
    "item/nano_saber_active.png": nano_saber_active,
    "item/od_scanner.png": od_scanner,
    "item/ov_scanner.png": ov_scanner,
    "item/eu_meter.png": eu_meter,
    "item/ic2_wrench.png": ic2_wrench,
    "item/electric_wrench.png": electric_wrench,
    "item/cutter.png": cutter,
}
