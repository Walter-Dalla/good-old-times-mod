"""IndustrialCraft 2's processing machines: nothing is drawn any more. The faces are the original
tiles (tools/tables/sprites/texfaces.json) and the screens the original sheets
(tools/tables/sprites/guia.json; the iron furnace shows the game's own furnace). The bolt here
is what other modules still draw with.
"""

# What tools/textures/ic2_crops.py and ic2_mining.py still draw their screens with.
MACHINE_SCREEN = (176, 166)
BOLT_EMPTY = (88, 88, 92)
BOLT_FULL = (255, 220, 60)


def bolt(c, x, y, color):
    """A lightning bolt in a 14 x 14 box."""
    pixels = (
        (8, 0), (9, 0), (7, 1), (8, 1), (6, 2), (7, 2), (5, 3), (6, 3), (4, 4), (5, 4),
        (4, 5), (5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (7, 6), (8, 6), (6, 7), (7, 7),
        (5, 8), (6, 8), (4, 9), (5, 9), (3, 10), (4, 10), (3, 11), (2, 12), (2, 13),
        (9, 4), (8, 7), (7, 8), (6, 9), (5, 10),
    )
    for dx, dy in pixels:
        c.set(x + dx, y + dy, color)


TEXTURES = {}
