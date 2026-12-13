"""Textures of IndustrialCraft 2's nuclear reactor: the parts of its grid, the
faces of the reactor and of its chamber, and the reactor's screen.

Original art drawn here; the file names are the registry ids, which the models
of Ic2ReactorData and the screen class ReactorScreen reference.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2 import metal_casing
from textures.ic2_materials import CELL_CAP
from textures.ironchests import chest_screen, slot_frame, slot_positions

# ------------------------------------------------ IC2: reactor parts

# Cell id: (contents colour, mark). The cells are the material cells' glass
# tube; the mark tells the uranium states apart.
REACTOR_CELLS = {
    "uranium_cell": ((70, 196, 58), "glow"),
    "near_depleted_uranium_cell": ((70, 92, 60), "dull"),
    "depleted_isotope_cell": ((104, 96, 84), "speck"),
    "re_enriched_uranium_cell": ((44, 150, 40), "spark"),
}


def reactor_cell(cell_id):
    contents, mark = REACTOR_CELLS[cell_id]
    c = Canvas()
    for y in range(4, 13):
        c.hline(5, 10, y, shade(contents, grain(5, y, 71) * 8))
    c.vline(6, 5, 11, shade(contents, 50))
    c.vline(10, 4, 12, shade(contents, -40))
    c.hline(6, 9, 2, CELL_CAP)
    c.hline(5, 10, 3, shade(CELL_CAP, -20))
    c.hline(5, 10, 13, shade(CELL_CAP, -30))
    if mark == "glow":
        for x, y in ((8, 6), (7, 8), (9, 10)):
            c.set(x, y, (190, 255, 150))
    elif mark == "spark":
        for x, y in ((8, 5), (7, 7), (9, 8), (8, 11)):
            c.set(x, y, (230, 255, 120))
    elif mark == "speck":
        for x, y in ((8, 6), (9, 9), (7, 11)):
            c.set(x, y, (60, 56, 50))
    else:
        c.hline(7, 9, 9, shade(contents, -24))
    c.outline((40, 46, 40))
    return c


def reactor_cell_drawer(cell_id):
    def draw():
        return reactor_cell(cell_id)

    draw.__name__ = f"reactor_cell_{cell_id}"
    return draw


PLATING = (96, 100, 108)
DISPERSER_FIN = (204, 120, 60)


def reactor_plating():
    """A thick square plate of dark alloy, bevelled, with a rivet in each corner."""
    c = Canvas()
    for y in range(2, 14):
        for x in range(2, 14):
            c.set(x, y, shade(PLATING, grain(x, y, 73) * 8))
    c.hline(2, 13, 2, shade(PLATING, 44))
    c.vline(2, 2, 13, shade(PLATING, 30))
    c.hline(2, 13, 13, shade(PLATING, -40))
    c.vline(13, 2, 13, shade(PLATING, -30))
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.set(x, y, shade(PLATING, 70))
        c.set(x + 1, y + 1 if y < 8 else y - 1, shade(PLATING, -50))
    fill_rect(c, 6, 6, 4, 4, shade(PLATING, -16))
    c.outline((34, 36, 40))
    return c


def heat_disperser():
    """The plate of the plating crossed by copper fins that carry the heat away."""
    c = reactor_plating()
    for y in (4, 7, 10):
        c.hline(4, 11, y, DISPERSER_FIN)
        c.hline(4, 11, y + 1, shade(DISPERSER_FIN, -60))
    return c


# ------------------------------------------------ IC2: reactor blocks

REACTOR_PLATE = (88, 96, 90)
REACTOR_FRAME = (40, 46, 42)
CHAMBER_PLATE = (120, 126, 122)
CHAMBER_FRAME = (56, 62, 58)
# The core window of the reactor's sides: (idle, active).
REACTOR_CORE = ((34, 60, 30), (120, 255, 90))


def reactor_side(lit):
    """The heavy casing with a barred window on the core, glowing green while the reactor is on."""
    c = metal_casing(REACTOR_PLATE, REACTOR_FRAME, 81, True)
    core = REACTOR_CORE[1 if lit else 0]
    for y in range(5, 11):
        for x in range(5, 11):
            c.set(x, y, shade(core, grain(x, y, 83) * (10 if lit else 4)))
    for x in (6, 9):
        c.vline(x, 5, 10, REACTOR_FRAME)
    return c


def reactor_top(lit):
    """The lid: the heavy casing with a round hatch, its rim lit while the reactor is on."""
    c = metal_casing(REACTOR_PLATE, REACTOR_FRAME, 85, True)
    rim = REACTOR_CORE[1 if lit else 0]
    for y in range(4, 12):
        for x in range(4, 12):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d <= 12.5:
                c.set(x, y, shade(REACTOR_PLATE, -30 + grain(x, y, 87) * 4))
            elif d <= 16.5:
                c.set(x, y, rim)
    return c


def chamber_side():
    """A lighter casing with vertical cooling ribs."""
    c = metal_casing(CHAMBER_PLATE, CHAMBER_FRAME, 89, False)
    for x in (4, 7, 10):
        c.vline(x, 3, 12, shade(CHAMBER_FRAME, 10))
        c.vline(x + 1, 3, 12, shade(CHAMBER_PLATE, 30))
    return c


def reactor_block_drawer(face, lit):
    def draw():
        return reactor_side(lit) if face == "side" else reactor_top(lit)

    draw.__name__ = f"nuclear_reactor_{face}" + ("_active" if lit else "")
    return draw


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


TEXTURES = {f"item/{_cell}.png": reactor_cell_drawer(_cell) for _cell in REACTOR_CELLS}
TEXTURES["item/reactor_plating.png"] = reactor_plating
TEXTURES["item/heat_disperser.png"] = heat_disperser
for _face in ("side", "top"):
    TEXTURES[f"block/nuclear_reactor_{_face}.png"] = reactor_block_drawer(_face, False)
    TEXTURES[f"block/nuclear_reactor_{_face}_active.png"] = reactor_block_drawer(_face, True)
TEXTURES["block/reactor_chamber_side.png"] = chamber_side
for _size in SIZES:
    TEXTURES[f"gui/container/nuclear_reactor_{_size}.png"] = reactor_screen_drawer(_size)
