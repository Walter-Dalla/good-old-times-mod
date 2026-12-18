"""Textures of the Portal Gun's flying things and turrets: the energy pellet,
the turret's bullet, the white line of its laser sight and the three turret skins.

Original art drawn here by code; nothing is read from the original mod, and no
logo, character or mark of the third-party game is drawn. The turret is our
own: a white egg-shaped body on three thin legs, one round eye and two side
panels.
"""

import math

from textures import Canvas, fill_rect, grain, shade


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
    """A 32 x 32 sheet laid out as the bullet's renderer reads it: a pale
    yellow dash in the top left 16 x 5, brightest along its middle line and
    fading at both ends, and a small bright dot in the 5 x 5 below it, the
    tail seen end on."""
    c = Canvas(32, 32)
    for y in range(5):
        across = 1.0 - abs(y - 2.0) / 2.5
        for x in range(16):
            along = 1.0 - abs(x - 7.5) / 8.0
            alpha = int(255 * min(1.0, along * 1.6) * across)
            if alpha > 0:
                c.set(x, y, (255, 250, int(150 + 80 * across), alpha))
    for y in range(5):
        for x in range(5):
            d = math.hypot(x - 2.0, y - 2.0) / 2.5
            if d < 1.0:
                c.set(x, 5 + y, (255, 250, int(150 + 80 * (1.0 - d)), int(255 * (1.0 - d * d))))
    return c


def turret_laser():
    """Plain white: the renderer colours the laser sight's line."""
    c = Canvas(4, 4)
    fill_rect(c, 0, 0, 4, 4, (255, 255, 255))
    return c


WHITE = (234, 236, 240)
DARK = (54, 58, 66)
GREY = (120, 126, 136)
BLACK = (20, 22, 26)

# The boxes of TurretGeometry (client/portalgun/TurretGeometry.java): name -> (u, v, width, height, depth).
# Its test keeps the rectangles apart; these numbers follow it by hand.
BOXES = {
    "shell": (0, 0, 5, 11, 5),
    "crown": (20, 0, 3, 1, 3),
    "base": (32, 0, 3, 1, 3),
    "eye": (44, 0, 3, 3, 1),
    "left_leg": (0, 16, 1, 6, 1),
    "right_leg": (4, 16, 1, 6, 1),
    "back_leg": (8, 16, 1, 6, 1),
    "left_panel": (12, 16, 1, 8, 4),
    "right_panel": (22, 16, 1, 8, 4),
    "left_panel_upper_barrel": (32, 28, 1, 1, 2),
    "left_panel_lower_barrel": (38, 28, 1, 1, 2),
    "right_panel_upper_barrel": (44, 28, 1, 1, 2),
    "right_panel_lower_barrel": (50, 28, 1, 1, 2),
}


def _faces(name):
    """The six faces of a box on the skin, as (x, y, w, h); north is the turret's front."""
    u, v, w, h, d = BOXES[name]
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "east": (u + d + w, v + d, d, h),
        "south": (u + d + w + d, v + d, w, h),
    }


def _paint(c, name, color, seed, edge=None):
    """Every face of a box in a grained colour, its border in `edge` when given."""
    for x, y, w, h in _faces(name).values():
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                border = edge is not None and (xx in (x, x + w - 1) or yy in (y, y + h - 1)) and w > 2 and h > 2
                c.set(xx, yy, shade(edge if border else color, grain(xx, yy, seed) * 5))


def _eye(c, iris):
    """The eye's front, a round lens: bright middle, the colour around it, dark corners."""
    for name, (x, y, w, h) in _faces("eye").items():
        fill_rect(c, x, y, w, h, BLACK)
    x, y, _, _ = _faces("eye")["north"]
    ring = shade(iris, -50)
    for dx, dy in ((1, 0), (0, 1), (2, 1), (1, 2)):
        c.set(x + dx, y + dy, ring)
    c.set(x + 1, y + 1, shade(iris, 30))


def _turret(iris, faulty=False):
    c = Canvas(64, 64)
    body = DARK if faulty else WHITE
    edge = GREY if faulty else shade(WHITE, -30)
    for name in ("shell", "crown", "base"):
        _paint(c, name, body, 31, edge if name == "shell" else None)
    if not faulty:
        # a dark seam down each side of the shell, where the panels come out
        for face in ("west", "east"):
            x, y, w, h = _faces("shell")[face]
            c.vline(x + w // 2, y + 2, y + h - 3, DARK)
    else:
        # the bare frame: open dark inside, lighter struts across the front and back
        for face in ("north", "south"):
            x, y, w, h = _faces("shell")[face]
            for row in (y + 3, y + 7):
                c.hline(x, x + w - 1, row, GREY)
    _eye(c, iris)
    for name in ("left_leg", "right_leg", "back_leg"):
        _paint(c, name, GREY, 7)
    for name in ("left_panel", "right_panel"):
        _paint(c, name, body, 13, edge)
    for name in BOXES:
        if name.endswith("_barrel"):
            _paint(c, name, DARK, 3)
            x, y, w, h = _faces(name)["north"]
            fill_rect(c, x, y, w, h, BLACK)
    return c


TEXTURES = {
    "entity/portalgun/pellet.png": pellet,
    "entity/portalgun/turret_bullet.png": turret_bullet,
    "entity/portalgun/turret_laser.png": turret_laser,
    "entity/portalgun/turret_guard.png": lambda: _turret((230, 40, 30)),
    "entity/portalgun/turret_singing.png": lambda: _turret((150, 210, 255)),
    "entity/portalgun/turret_faulty.png": lambda: _turret((245, 205, 40), faulty=True),
}
