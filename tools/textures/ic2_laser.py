"""Textures of IndustrialCraft 2's mining laser: the beam drawn by
MiningLaserRenderer.

Original art drawn here; the file names are the ones the renderer and the
item model reference.
"""

from textures import Canvas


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


TEXTURES = {
    "entity/mining_laser.png": mining_laser_beam,
}
