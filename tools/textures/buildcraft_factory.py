"""Textures of BuildCraft's factory: the refinery's tank face and its moving
magnets, the builder robot and the two screens.

The other block tiles, the quarry's arm and head, the pump's tube and the laser
stripes are the original sprites (tools/tables/sprites/).

The file names are the ids the models and the renderers reference: a rename
breaks them.
"""

from textures import TRANSPARENT, Canvas, fill_rect, grain, shade
from textures.ironchests import PANEL, SLOT_PITCH, chest_screen, slot_frame, slot_positions

SIZE = 16  # a tile's side
REFINERY_METAL = (104, 124, 112)

# ------------------------------------------------ refinery


def _plate(base, seed, bevel=True):
    """A full tile of `base` metal with grain, a light top-left edge and a dark bottom-right edge."""
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            c.set(x, y, shade(base, grain(x, y, seed) * 5))
    if bevel:
        c.hline(0, SIZE - 1, 0, shade(base, 24))
        c.vline(0, 0, SIZE - 1, shade(base, 24))
        c.hline(0, SIZE - 1, SIZE - 1, shade(base, -40))
        c.vline(SIZE - 1, 0, SIZE - 1, shade(base, -40))
    return c


REFINERY_FRAME = 2  # width of the metal frame on the four edges of a tank face


def refinery():
    """A tank face: a metal frame and a band across rows 7 and 8 around two empty panes, so the
    liquid the renderer draws inside the tank shows through."""
    c = _plate(REFINERY_METAL, 127)
    c.hline(1, SIZE - 2, 7, shade(REFINERY_METAL, -34))
    c.hline(1, SIZE - 2, 8, shade(REFINERY_METAL, 20))
    for y in range(SIZE):
        for x in range(SIZE):
            frame = min(x, y, SIZE - 1 - x, SIZE - 1 - y) < REFINERY_FRAME
            if not frame and y not in (7, 8):
                c.pixels[y][x] = TRANSPARENT
    return c


# ------------------------------------------------ entities


def builder_robot():
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            c.set(x, y, shade((140, 140, 146), grain(x, y, 173) * 5))
    c.hline(0, SIZE - 1, 0, (176, 176, 182))
    c.vline(0, 0, SIZE - 1, (176, 176, 182))
    c.hline(0, SIZE - 1, SIZE - 1, (70, 70, 76))
    c.vline(SIZE - 1, 0, SIZE - 1, (70, 70, 76))
    fill_rect(c, 5, 6, 6, 4, (50, 20, 22))
    fill_rect(c, 6, 7, 4, 2, (224, 36, 30))
    c.set(6, 7, (255, 150, 140))
    return c


def refinery_magnet():
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            colour = (196, 40, 36) if y < 8 else (150, 150, 156)
            c.set(x, y, shade(colour, grain(x, y, 174) * 5))
    c.hline(0, SIZE - 1, 0, (236, 90, 80))
    c.hline(0, SIZE - 1, 7, (110, 20, 18))
    c.hline(0, SIZE - 1, 8, (196, 196, 202))
    c.hline(0, SIZE - 1, SIZE - 1, (80, 80, 86))
    c.vline(0, 0, SIZE - 1, shade((150, 150, 156), 20))
    c.vline(SIZE - 1, 0, SIZE - 1, (60, 60, 66))
    return c


# ------------------------------------------------ screens

WORKBENCH_SCREEN = (176, 166)
WORKBENCH_GRID = (29, 16)  # frame corner of the first cell of the 3 x 3 grid
RESULT_FRAME = (119, 30)  # corner of the 26 x 26 result frame
RESULT_SIZE = 26
REFINERY_SCREEN = (176, 208)
REFINERY_SLOTS = ((37, 53), (81, 53), (125, 53))  # frame corners
REFINERY_INVENTORY = (7, 122)  # frame corner of the inventory's first slot
REFINERY_HOTBAR_Y = 180


def _frame_at(c, x, y):
    """slot_frame takes the item corner; these positions are frame corners."""
    slot_frame(c, x + 1, y + 1)


def _arrow(c, x, y):
    """A right arrow 22 wide and 15 tall, its top-left at (x, y)."""
    dark = (55, 55, 55)
    fill_rect(c, x, y + 5, 14, 5, dark)
    for i in range(8):
        c.vline(x + 14 + i, y + i, y + 14 - i, dark)


def auto_workbench_screen():
    width, height = WORKBENCH_SCREEN
    c = chest_screen(0, 0, width, height)
    gx, gy = WORKBENCH_GRID
    for row in range(3):
        for col in range(3):
            _frame_at(c, gx + col * SLOT_PITCH, gy + row * SLOT_PITCH)
    _arrow(c, 90, 34)
    rx, ry = RESULT_FRAME
    fill_rect(c, rx, ry, RESULT_SIZE, RESULT_SIZE, (139, 139, 139))
    c.hline(rx, rx + RESULT_SIZE - 1, ry, (55, 55, 55))
    c.vline(rx, ry, ry + RESULT_SIZE - 1, (55, 55, 55))
    c.hline(rx + 1, rx + RESULT_SIZE - 1, ry + RESULT_SIZE - 1, (255, 255, 255))
    c.vline(rx + RESULT_SIZE - 1, ry + 1, ry + RESULT_SIZE - 1, (255, 255, 255))
    return c


def refinery_screen():
    width, height = REFINERY_SCREEN
    c = chest_screen(0, 0, width, height)
    # chest_screen lays the player's slots out for a chest panel; this one has them elsewhere
    for x, y in slot_positions(0, 0, width, height):
        fill_rect(c, x - 1, y - 1, 18, 18, PANEL)
    left, top = REFINERY_INVENTORY
    for row in range(3):
        for col in range(9):
            _frame_at(c, left + col * SLOT_PITCH, top + row * SLOT_PITCH)
    for col in range(9):
        _frame_at(c, left + col * SLOT_PITCH, REFINERY_HOTBAR_Y)
    for x, y in REFINERY_SLOTS:
        _frame_at(c, x, y)
    return c


TEXTURES = {
    "block/refinery.png": refinery,
    "entity/factory/builder_robot.png": builder_robot,
    "entity/factory/refinery_magnet.png": refinery_magnet,
    "gui/container/auto_workbench.png": auto_workbench_screen,
    "gui/container/refinery.png": refinery_screen,
}
