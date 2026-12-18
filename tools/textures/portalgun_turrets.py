"""Textures of the Portal Gun's flying things and turrets: the energy pellet,
the turret's bullet and the three turret skins.

Original art drawn here by code; nothing is read from the original mod, and no
logo, character or mark of the third-party game is drawn. The turret is our
own: a white egg-shaped body on three thin legs, one round eye and two side
panels.
"""

import math

from textures import Canvas


def pellet():
    """A soft ball: a white-hot core going orange, then transparent at the rim."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 7.5
            if d > 1.0:
                continue
            red = 255
            green = int(250 - 110 * d)
            blue = int(235 - 215 * d)
            alpha = int(255 * (1.0 - d * d))
            c.set(x, y, (red, green, blue, alpha))
    return c


def turret_bullet():
    """A pale yellow dash along the width, brightest in the middle line, fading at both ends."""
    c = Canvas(16, 4)
    for y in range(4):
        across = 1.0 - abs(y - 1.5) / 2.0
        for x in range(16):
            along = 1.0 - abs(x - 7.5) / 8.0
            alpha = int(255 * min(1.0, along * 1.6) * across)
            if alpha <= 0:
                continue
            c.set(x, y, (255, 250, int(150 + 80 * across), alpha))
    return c


TEXTURES = {
    "entity/portalgun/pellet.png": pellet,
    "entity/portalgun/turret_bullet.png": turret_bullet,
}
