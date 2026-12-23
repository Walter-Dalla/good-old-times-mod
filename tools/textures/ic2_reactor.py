"""Textures of IndustrialCraft 2's nuclear reactor that are still drawn: the reactor's screen,
one sheet per size. The parts of its grid and the faces of the reactor and of its chamber are
original sprites (tools/tables/sprites/texa.json).

The file names are the ones the screen class ReactorScreen reads.
"""

from textures.ironchests import chest_screen, slot_frame, slot_positions

# ------------------------------------------------ IC2: reactor screen

# The screen is 176 x 222 at the top left of a 256 x 256 sheet, one sheet per
# size (3 to 9 columns): the chest screen's panel and player inventory (items
# from (8, 140), hotbar from (8, 198)) and the grid, 6 rows from y = 18, its
# left edge at 89 - 9 x size. ReactorMenu and ReactorScreen use these numbers:
# change them together.
SCREEN = (176, 222)
GRID_TOP = 18
GRID_CENTRE = 89
INVENTORY_TOP = 140
SIZES = range(3, 10)


def reactor_screen(size):
    width, height = SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, INVENTORY_TOP), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    left = GRID_CENTRE - 9 * size
    for row in range(6):
        for column in range(size):
            slot_frame(c, left + 18 * column, GRID_TOP + 18 * row)
    assert GRID_TOP + 18 * 6 <= INVENTORY_TOP - 12, "the grid runs into the inventory label"
    return c


def reactor_screen_drawer(size):
    def draw():
        return reactor_screen(size)

    draw.__name__ = f"reactor_screen_{size}"
    return draw


TEXTURES = {}
for _size in SIZES:
    TEXTURES[f"gui/container/nuclear_reactor_{_size}.png"] = reactor_screen_drawer(_size)
