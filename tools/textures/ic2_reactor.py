"""Textures of IndustrialCraft 2's nuclear reactor: the parts of its grid.

Original art drawn here; the file names are the registry ids, which the models
of Ic2ReactorData reference.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_materials import CELL_CAP, CELL_GLASS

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


TEXTURES = {f"item/{_cell}.png": reactor_cell_drawer(_cell) for _cell in REACTOR_CELLS}
TEXTURES["item/reactor_plating.png"] = reactor_plating
TEXTURES["item/heat_disperser.png"] = heat_disperser
