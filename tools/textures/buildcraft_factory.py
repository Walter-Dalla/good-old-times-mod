"""Textures of BuildCraft's factory: the block tiles of the mining well, the
mining pipe, the quarry, the frame, the tank, the pump, the automatic crafting
table and the refinery, the entity textures of the quarry's arm and head, the
pump's tube, the builder robot, the laser and the refinery's moving parts, and
the two screens.

The file names are the ids the models and the renderers reference: a rename
breaks them. The pipe-like tiles (mining pipe, frame) are drawn as a cross, as
the pipe tiles of BuildCraft's transport (the same geometry).
"""

from textures import TRANSPARENT, Canvas, fill_rect, grain, shade
from textures.buildcraft import GOLD, IRON, WOOD
from textures.buildcraft_transport import SIZE, STRIPES, pipe_part, edge_light, centre_distance
from textures.ironchests import PANEL, SLOT_PITCH, chest_screen, slot_frame, slot_positions

CASING = (132, 132, 136)
CASING_DARK = (84, 84, 90)
DARK_METAL = (58, 60, 68)
BLUE = (48, 96, 200)
HOLE = (22, 22, 26)
GLASS = (176, 208, 226)
REFINERY_METAL = (104, 124, 112)

# ------------------------------------------------ casings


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


def _rivets(c, base):
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.set(x, y, shade(base, 30))
        c.set(x + 1 if x < 8 else x - 1, y + 1 if y < 8 else y - 1, shade(base, -30))


def _opening(c, x0, y0, size):
    """A square drill opening: a dark rim, the black hole, a lit lower lip."""
    fill_rect(c, x0 - 1, y0 - 1, size + 2, size + 2, CASING_DARK)
    fill_rect(c, x0, y0, size, size, HOLE)
    c.hline(x0, x0 + size - 1, y0 + size, shade(CASING, 30))
    for i in range(size):  # the drill bit's teeth, seen in the dark
        if i % 2 == 0:
            c.set(x0 + i, y0 + size // 2, shade(HOLE, 40))


def _hatch(c, base):
    """A hatch on a top: an inset square with a handle bar."""
    fill_rect(c, 3, 3, 10, 10, shade(base, -22))
    fill_rect(c, 4, 4, 8, 8, shade(base, -8))
    c.hline(3, 12, 3, shade(base, 18))
    c.vline(3, 3, 12, shade(base, 18))
    c.hline(6, 9, 7, shade(base, -60))
    c.hline(6, 9, 8, shade(base, 30))


def mining_well_front():
    c = _plate(CASING, 120)
    _rivets(c, CASING)
    _opening(c, 5, 5, 6)
    return c


def mining_well_side():
    c = _plate(CASING, 121)
    _rivets(c, CASING)
    for y in range(4, 12, 2):
        c.hline(4, 11, y, shade(CASING, -26))
    return c


def mining_well_back():
    c = _plate(CASING, 122)
    for x in range(3, 13, 3):
        c.vline(x, 3, 12, shade(CASING, -44))
        c.vline(x + 1, 3, 12, shade(CASING, 14))
    return c


def mining_well_top():
    c = _plate(CASING, 123)
    _hatch(c, CASING)
    return c


def quarry_front():
    c = _plate(CASING, 124)
    for y in (2, 3, 4):  # the gold band
        c.hline(1, SIZE - 2, y, shade(GOLD, grain(0, y, 5) * 4 - (20 if y == 4 else 0)))
    for x in range(1, SIZE - 1):
        c.set(x, 2, shade(GOLD, 22))
    _opening(c, 5, 7, 6)
    return c


def quarry_side():
    c = _plate(CASING, 125)
    _rivets(c, CASING)
    for y in (2, 3, 4):
        c.hline(1, SIZE - 2, y, shade(GOLD, grain(1, y, 6) * 4 - (20 if y == 4 else 0)))
    return c


def quarry_top():
    c = _plate(CASING, 126)
    _hatch(c, CASING)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.set(x, y, GOLD)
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


# ------------------------------------------------ pipe-like tiles


def _cross(colour_at, joint_shade=-40):
    """A tile of the transport pipes' geometry: edge, joint and glass pixels all
    solid, coloured by colour_at(x, y)."""
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            part = pipe_part(x, y)
            if part is None:
                continue
            colour = colour_at(x, y)
            if part == "edge":
                c.set(x, y, shade(colour, edge_light(x, y)))
            elif part == "joint":
                c.set(x, y, shade(colour, joint_shade))
            else:
                c.set(x, y, shade(colour, -12 - 6 * (1 - centre_distance(x, y))))
    return c


def mining_pipe():
    return _cross(lambda x, y: shade(CASING, grain(x, y, 130) * 5 + (10 if (x + y) % 4 == 0 else 0)))


def frame():
    return _cross(lambda x, y: shade(STRIPES[((x + y) // 2) % 2], grain(x, y, 131) * 4), joint_shade=-24)


# ------------------------------------------------ tank


def _tank_glass(c, x0, x1, y0, y1, seed):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.set(x, y, (*shade(GLASS, grain(x, y, seed) * 4)[:3], 120))
    for y in range(y0 + 1, y1 - 1):  # a bright streak on the left
        c.set(x0 + 2, y, (255, 255, 255, 150))
        if y % 3 == 0:
            c.set(x0 + 3, y, (255, 255, 255, 110))


def _tank_side(rim_bottom, seed):
    c = Canvas()
    _tank_glass(c, 0, SIZE - 1, 0, SIZE - 1, seed)
    rows = (0, 1, 14, 15) if rim_bottom else (0, 1)
    for y in rows:
        for x in range(SIZE):
            c.set(x, y, shade(IRON, grain(x, y, seed + 1) * 4 + (16 if y == 0 else -20 if y == 15 else 0)))
    for y in range(SIZE):
        c.set(0, y, shade(IRON, grain(0, y, seed + 1) * 4 + 12))
        c.set(SIZE - 1, y, shade(IRON, grain(SIZE - 1, y, seed + 1) * 4 - 36))
    return c


def tank_side():
    return _tank_side(True, 140)


def tank_side_stacked():
    return _tank_side(False, 141)


def tank_top():
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            ring = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            if ring < 2:
                c.set(x, y, shade(IRON, grain(x, y, 142) * 4 + (14 if ring == 0 else -14)))
            elif ring == 2:
                c.set(x, y, shade(IRON, -50))
            else:
                c.set(x, y, shade(GLASS, -70 + grain(x, y, 143) * 4))
    return c


# ------------------------------------------------ pump


def _pump_plate(seed):
    return _plate(DARK_METAL, seed)


def pump_side():
    c = _pump_plate(150)
    for y in (6, 7, 8, 9):
        c.hline(0, SIZE - 1, y, shade(BLUE, grain(0, y, 7) * 4 + (22 if y == 6 else -22 if y == 9 else 0)))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.set(x, y, shade(DARK_METAL, 34))
    return c


def _ring(c, cx, cy, outer, inner, colour):
    for y in range(SIZE):
        for x in range(SIZE):
            d2 = (x - cx) ** 2 + (y - cy) ** 2
            if inner * inner < d2 <= outer * outer:
                c.set(x, y, colour)


def pump_top():
    c = _pump_plate(151)
    _ring(c, 7.5, 7.5, 4.6, 3.0, shade(BLUE, 10))
    fill_rect(c, 6, 6, 4, 4, shade(DARK_METAL, -14))
    c.hline(6, 9, 6, shade(DARK_METAL, 22))
    return c


def pump_bottom():
    c = _pump_plate(152)
    _ring(c, 7.5, 7.5, 5.6, 4.0, shade(BLUE, -10))
    for y in range(SIZE):
        for x in range(SIZE):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 4.0 ** 2:
                c.set(x, y, shade(HOLE, grain(x, y, 153) * 4))
    c.hline(5, 10, 7, shade(HOLE, 36))
    c.hline(5, 10, 9, shade(HOLE, 36))
    return c


# ------------------------------------------------ automatic crafting table

PLANK = shade(WOOD, 8)


def _planks(seed):
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            c.set(x, y, shade(PLANK, grain(x, y, seed) * 6 - (18 if y % 4 == 3 else 0)))
    return c


def _small_gear(c, cx, cy, colour=IRON):
    """A 5 x 5 gear centred on (cx, cy): a ring with teeth on the axes and a dark hub."""
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            if abs(dx) == 2 and abs(dy) == 2:
                continue
            c.set(cx + dx, cy + dy, shade(colour, 8 * (-dx - dy) // 2))
    c.set(cx, cy, shade(colour, -90))


def auto_workbench_top():
    c = _planks(160)
    for i in (5, 10):  # the 3 x 3 grid
        c.vline(i, 2, 13, shade(PLANK, -60))
        c.hline(2, 13, i, shade(PLANK, -60))
    c.hline(2, 13, 2, shade(PLANK, -60))
    c.hline(2, 13, 13, shade(PLANK, -60))
    c.vline(2, 2, 13, shade(PLANK, -60))
    c.vline(13, 2, 13, shade(PLANK, -60))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        _small_gear(c, x, y)
    return c


def auto_workbench_side():
    c = _planks(161)
    c.hline(0, SIZE - 1, 0, shade(PLANK, -50))
    c.hline(0, SIZE - 1, SIZE - 1, shade(PLANK, -50))
    _small_gear(c, 7, 7)
    return c


# ------------------------------------------------ entities


def quarry_arm():
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            c.set(x, y, shade(STRIPES[((x + y) // 3) % 2], grain(x, y, 170) * 4))
    return c


def quarry_head():
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            c.set(x, y, shade((46, 46, 52), grain(x, y, 171) * 5 + (16 if (x + y) % 6 == 0 else 0)))
    c.hline(0, SIZE - 1, 0, (90, 90, 98))
    c.hline(0, SIZE - 1, SIZE - 1, (24, 24, 28))
    return c


def pump_tube():
    c = Canvas()
    base = (96, 118, 140)
    for y in range(SIZE):
        for x in range(SIZE):
            light = {0: -30, 1: 0, 2: 14, 3: 22}.get(min(x, SIZE - 1 - x), 22)
            c.set(x, y, shade(base, light + grain(x, y, 172) * 3 - (10 if y % 8 == 7 else 0)))
    return c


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


def laser_stripes():
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            red = ((x + y) // 2) % 2 == 0
            c.set(x, y, (232, 36, 32) if red else (244, 244, 244))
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
    "block/mining_well_front.png": mining_well_front,
    "block/mining_well_side.png": mining_well_side,
    "block/mining_well_back.png": mining_well_back,
    "block/mining_well_top.png": mining_well_top,
    "block/buildcraft_mining_pipe.png": mining_pipe,
    "block/quarry_front.png": quarry_front,
    "block/quarry_side.png": quarry_side,
    "block/quarry_top.png": quarry_top,
    "block/buildcraft_frame.png": frame,
    "block/buildcraft_tank_side.png": tank_side,
    "block/buildcraft_tank_side_stacked.png": tank_side_stacked,
    "block/buildcraft_tank_top.png": tank_top,
    "block/buildcraft_pump_side.png": pump_side,
    "block/buildcraft_pump_top.png": pump_top,
    "block/buildcraft_pump_bottom.png": pump_bottom,
    "block/auto_workbench_top.png": auto_workbench_top,
    "block/auto_workbench_side.png": auto_workbench_side,
    "block/refinery.png": refinery,
    "entity/factory/quarry_arm.png": quarry_arm,
    "entity/factory/quarry_head.png": quarry_head,
    "entity/factory/pump_tube.png": pump_tube,
    "entity/factory/builder_robot.png": builder_robot,
    "entity/factory/laser_stripes.png": laser_stripes,
    "entity/factory/refinery_magnet.png": refinery_magnet,
    "gui/container/auto_workbench.png": auto_workbench_screen,
    "gui/container/refinery.png": refinery_screen,
}
