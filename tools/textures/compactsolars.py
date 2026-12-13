"""Textures of the Compact Solars addon: the faces of the three solar arrays
(low, medium and high voltage).

Original art drawn here. Every array has a single look (no working variant); the
top is a grid of solar cells, denser and with another accent colour at each
voltage. The file names are the registry ids the models reference
(block/<id>_top.png, _bottom.png, _side.png).
"""

from textures import fill_rect, shade
from textures.ic2 import metal_casing
from textures.ic2_generators import CELL_BLUE

# Array id: (plate, frame, accent, cells per row, seed).
ARRAYS = {
    "lv_solar_array": ((150, 152, 156), (62, 66, 74), (232, 196, 64), 2, 150),
    "mv_solar_array": ((142, 148, 160), (54, 60, 78), (72, 200, 120), 3, 153),
    "hv_solar_array": ((134, 142, 162), (44, 52, 84), (96, 150, 255), 4, 156),
}


def top(array_id):
    plate, frame, accent, cells, seed = ARRAYS[array_id]
    c = metal_casing(plate, frame, seed, False)
    fill_rect(c, 1, 1, 14, 14, shade(accent, -30))
    # cells x cells blue cells separated by one-pixel lines of the accent colour
    size = (14 - (cells + 1)) // cells
    used = cells * size + cells + 1
    start = 1 + (14 - used) // 2
    for row in range(cells):
        for col in range(cells):
            x0 = start + 1 + col * (size + 1)
            y0 = start + 1 + row * (size + 1)
            for y in range(size):
                for x in range(size):
                    c.set(x0 + x, y0 + y, shade(CELL_BLUE, 34 if x + y < 2 else 4 * ((x * 3 + y * 5 + seed) % 3)))
    for i in range(cells + 1):
        line = start + i * (size + 1)
        c.hline(start, start + used - 1, line, accent)
        c.vline(line, start, start + used - 1, accent)
    return c


def bottom(array_id):
    plate, frame, accent, cells, seed = ARRAYS[array_id]
    c = metal_casing(plate, frame, seed + 1, True)
    fill_rect(c, 5, 5, 6, 6, shade(frame, 10))
    c.hline(5, 10, 5, shade(frame, -20))
    c.vline(5, 5, 10, shade(frame, -20))
    return c


def side(array_id):
    plate, frame, accent, cells, seed = ARRAYS[array_id]
    c = metal_casing(plate, frame, seed + 2, False)
    # the edge of the cell layer under a lip, then an accent stripe and its shade
    c.hline(2, 13, 3, shade(plate, 40))
    for x in range(2, 14):
        c.set(x, 4, shade(CELL_BLUE, 20))
        c.set(x, 5, CELL_BLUE)
    c.hline(2, 13, 8, accent)
    c.hline(2, 13, 9, shade(accent, -60))
    for y in (11, 12):
        c.hline(4, 11, y, shade(frame, -10) if y == 11 else shade(plate, 50))
    return c


def drawer(build, array_id):
    def draw():
        return build(array_id)

    draw.__name__ = f"{build.__name__}_{array_id}"
    return draw


TEXTURES = {}
for _array in ARRAYS:
    TEXTURES[f"block/{_array}_top.png"] = drawer(top, _array)
    TEXTURES[f"block/{_array}_bottom.png"] = drawer(bottom, _array)
    TEXTURES[f"block/{_array}_side.png"] = drawer(side, _array)
