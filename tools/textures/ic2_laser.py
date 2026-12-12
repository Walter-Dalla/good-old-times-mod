"""Textures of IndustrialCraft 2's mining laser: the item and the beam drawn
by MiningLaserRenderer.

Original art drawn here; the file names are the ones the renderer and the
item model reference.
"""

from textures import Canvas, fill_rect, grain, shade


def mining_laser_beam():
    """A red streak along the width (the beam's length): a white-hot core
    fading to transparent red at the top and bottom edges, dimmer towards the
    tail (right side)."""
    c = Canvas()
    # alpha and colour of each row, from the core (rows 7 and 8) outwards
    rows = {
        7: (255, 236, 228, 255), 8: (255, 236, 228, 255),
        6: (255, 96, 80, 240), 9: (255, 96, 80, 240),
        5: (230, 30, 24, 190), 10: (230, 30, 24, 190),
        4: (200, 16, 12, 120), 11: (200, 16, 12, 120),
        3: (170, 8, 8, 60), 12: (170, 8, 8, 60),
    }
    for y, (r, g, b, a) in rows.items():
        for x in range(16):
            fade = 1.0 - x / 24.0
            c.set(x, y, (r, g, b, int(a * fade)))
    return c


def mining_laser():
    """A blocky gun pointing up and right: a dark alloy body, a grip below,
    a red energy cell on its back and a glowing red lens at the muzzle."""
    c = Canvas()
    alloy = (92, 98, 110)
    # barrel, a diagonal band two pixels thick from the lower left to the upper right
    for i in range(9):
        x, y = 3 + i, 11 - i
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (0, -1)):
            c.set(x + dx, y + dy, shade(alloy, grain(x + dx, y + dy, 51) * 10))
    # light top edge of the barrel
    for i in range(9):
        c.set(3 + i, 10 - i, shade(alloy, 40))
    # grip
    fill_rect(c, 3, 12, 2, 3, (60, 52, 46))
    c.set(3, 12, (84, 74, 66))
    # energy cell on the back
    fill_rect(c, 5, 9, 2, 2, (190, 26, 22))
    c.set(5, 9, (240, 90, 80))
    # lens
    c.set(12, 3, (255, 70, 60))
    c.set(13, 2, (255, 200, 190))
    c.set(12, 2, (220, 30, 24))
    c.set(13, 3, (220, 30, 24))
    c.outline((30, 32, 38))
    return c


TEXTURES = {
    "item/mining_laser.png": mining_laser,
    "entity/mining_laser.png": mining_laser_beam,
}
