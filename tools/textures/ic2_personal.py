"""Textures of IndustrialCraft 2's personal area: the personal safe's faces
(front, side and top; the orientable cube written by Ic2PersonalData reads
block/personal_safe_front.png, block/personal_safe_side.png and
block/personal_safe_top.png) and the coin.

Original art drawn here; the file names are the ids the models of
Ic2PersonalData reference.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_machines import machine_casing

SAFE_SEED = 170
DOOR = (96, 100, 108)
DIAL = (196, 200, 208)
HANDLE = (60, 62, 68)
BOLT = (120, 124, 132)


def safe_front():
    """The steel casing with a heavy door: a raised plate, a round dial on the
    left half and a lever handle on the right, hinge bolts on the left edge."""
    c = machine_casing("steel", SAFE_SEED)
    fill_rect(c, 3, 3, 10, 10, DOOR)
    c.hline(3, 12, 3, shade(DOOR, 30))
    c.vline(3, 3, 12, shade(DOOR, 30))
    c.hline(3, 12, 12, shade(DOOR, -35))
    c.vline(12, 3, 12, shade(DOOR, -35))
    # the dial
    fill_rect(c, 5, 6, 3, 4, DIAL)
    fill_rect(c, 4, 7, 5, 2, DIAL)
    c.set(6, 7, shade(DIAL, -70))
    c.set(6, 8, shade(DIAL, -40))
    # the handle
    c.vline(10, 6, 9, HANDLE)
    c.set(9, 6, HANDLE)
    c.set(9, 9, HANDLE)
    # hinge bolts
    for y in (4, 11):
        c.set(2, y, BOLT)
    return c


def safe_side():
    """The steel casing crossed by two reinforcing bands."""
    c = machine_casing("steel", SAFE_SEED + 1)
    for y in (5, 10):
        c.hline(1, 14, y, shade(DOOR, -10))
        c.hline(1, 14, y + 1, shade(DOOR, -45))
    return c


def safe_top():
    """The steel casing with one band across, seen from above."""
    c = machine_casing("steel", SAFE_SEED + 2)
    c.vline(7, 1, 14, shade(DOOR, -10))
    c.vline(8, 1, 14, shade(DOOR, -45))
    return c


COIN = (176, 182, 190)
COIN_RIM = (96, 100, 108)


def coin():
    """A round refined iron coin, lit from the top left, with a raised rim and
    a stamped bar in the middle."""
    c = Canvas()
    centre = 7.5
    for y in range(16):
        for x in range(16):
            d = ((x - centre) ** 2 + (y - centre) ** 2) ** 0.5
            if d > 6.0:
                continue
            light = int((centre - x + centre - y) * 3)
            if d > 4.8:
                c.set(x, y, shade(COIN, light + 10))
            else:
                c.set(x, y, shade(COIN, light // 2 + grain(x, y, SAFE_SEED + 3) * 5 - 12))
    fill_rect(c, 6, 5, 4, 1, shade(COIN, 25))
    fill_rect(c, 7, 6, 2, 4, shade(COIN, 25))
    fill_rect(c, 6, 10, 4, 1, shade(COIN, 25))
    c.outline(COIN_RIM)
    return c


TEXTURES = {
    "item/coin.png": coin,
    "block/personal_safe_front.png": safe_front,
    "block/personal_safe_side.png": safe_side,
    "block/personal_safe_top.png": safe_top,
}
