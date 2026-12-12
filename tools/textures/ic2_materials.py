"""Textures of IndustrialCraft 2's plain materials: the dusts, the ingots, the
crafting parts and upgrades, the two machine casings, the cells and the tin cans.

Original art drawn here; the file names are the 1.2.5 ids, which the models of
Ic2MaterialsData reference.
"""

from textures import Canvas, grain, shade
from textures.ic2 import metal_casing

# ------------------------------------------------ dusts

# Dust id: (base colour, grain seed). The pile is the same for every dust; the
# colour tells them apart.
DUSTS = {
    "coal_dust": ((52, 52, 56), 21),
    "iron_dust": ((176, 164, 156), 22),
    "gold_dust": ((236, 200, 70), 23),
    "copper_dust": ((214, 124, 70), 24),
    "tin_dust": ((176, 184, 198), 25),
    "bronze_dust": ((200, 140, 78), 26),
    "silver_dust": ((214, 218, 226), 27),
    "clay_dust": ((160, 166, 182), 28),
    "hydrated_coal_dust": ((44, 52, 66), 29),
}

# Width of the pile on each row, from the top row down (a heap, wider at the base).
PILE_ROWS = (2, 4, 6, 8, 10, 12, 12)
SMALL_PILE_ROWS = (2, 4, 6, 8)


def _pile(color, seed, rows, bottom):
    """A heap of dust whose base sits on row `bottom`: a light rim on the upper-left
    slope, a dark one on the lower-right, grain all over, a dark outline."""
    c = Canvas()
    top = bottom - len(rows) + 1
    for i, width in enumerate(rows):
        y = top + i
        x0 = 8 - width // 2
        x1 = x0 + width - 1
        for x in range(x0, x1 + 1):
            c.set(x, y, shade(color, grain(x, y, seed) * 14))
        c.set(x0, y, shade(color, 34))
        c.set(x1, y, shade(color, -40))
    c.hline(8 - rows[-1] // 2 + 1, 8 + rows[-1] // 2 - 1, bottom, shade(color, -34))
    # a few bright grains near the top
    c.set(8, top + 1, shade(color, 46))
    c.set(6, top + 3, shade(color, 40))
    c.set(9, top + 4, shade(color, 36))
    c.outline(shade(color, -90))
    return c


def dust_drawer(dust_id):
    color, seed = DUSTS[dust_id]

    def draw():
        c = _pile(color, seed, PILE_ROWS, 12)
        if dust_id == "hydrated_coal_dust":
            # damp: a few blue drops on the coal
            for x, y in ((6, 8), (10, 10), (8, 11)):
                c.set(x, y, (80, 120, 200))
        return c

    return draw


def small_iron_dust():
    """The iron dust's pile, smaller and lower."""
    color, seed = DUSTS["iron_dust"]
    return _pile(color, seed, SMALL_PILE_ROWS, 12)


# ------------------------------------------------ ingots

def _ingot_bar(light, body, dark, outline):
    """A bar seen from the front and a little above: a lighter top strip, a body,
    a dark bottom edge and right side, a dark outline."""
    c = Canvas()
    c.hline(4, 11, 5, light)
    c.hline(3, 12, 6, light)
    for y in range(7, 11):
        c.hline(2, 13, y, body)
    c.vline(2, 7, 10, light)
    c.hline(2, 13, 7, shade(light, -10))
    c.vline(13, 7, 11, dark)
    c.hline(2, 13, 11, dark)
    c.set(5, 5, shade(light, 30))
    c.set(6, 5, shade(light, 30))
    for y in range(8, 11):
        for x in range(3, 13):
            if grain(x, y, 31) > 0:
                c.set(x, y, shade(body, 8))
    c.outline(outline)
    return c


def refined_iron_ingot():
    """Iron grey, cooler and cleaner than the game's ingot, with a polished stripe."""
    c = _ingot_bar(light=(236, 238, 242), body=(186, 190, 198), dark=(98, 102, 112), outline=(46, 48, 54))
    c.hline(4, 11, 9, (214, 218, 226))
    return c


def mixed_metal_ingot():
    """Three layers of metal in one bar: iron on top, bronze in the middle, tin below."""
    c = _ingot_bar(light=(222, 222, 226), body=(176, 176, 182), dark=(92, 92, 98), outline=(44, 44, 50))
    c.hline(3, 12, 8, (196, 136, 72))
    c.hline(3, 12, 9, (176, 116, 58))
    c.hline(3, 12, 10, (164, 174, 188))
    return c


def uranium_ingot():
    """A dark green bar with a faint glow on its top."""
    c = _ingot_bar(light=(150, 214, 118), body=(78, 132, 60), dark=(34, 66, 28), outline=(18, 34, 14))
    c.set(8, 5, (204, 250, 170))
    return c


# ------------------------------------------------ parts

def _board(board, trace, chip):
    """A circuit board: a rectangle with a darker rim, copper-coloured traces and
    a chip in the middle."""
    c = Canvas()
    for y in range(3, 13):
        c.hline(2, 13, y, shade(board, grain(2, y, 41) * 4))
    c.hline(2, 13, 3, shade(board, 30))
    c.hline(2, 13, 12, shade(board, -40))
    c.vline(13, 3, 12, shade(board, -40))
    for y in (5, 10):
        c.hline(3, 12, y, trace)
    for x in (4, 11):
        c.vline(x, 5, 10, trace)
    for y in range(6, 10):
        c.hline(6, 9, y, chip)
    c.hline(6, 9, 6, shade(chip, 40))
    for x in (6, 9):
        c.set(x, 5, (200, 200, 206))
        c.set(x, 10, (200, 200, 206))
    c.outline(shade(board, -90))
    return c


def electronic_circuit():
    """A green board with copper traces and a black chip."""
    return _board((54, 128, 58), (206, 150, 72), (30, 30, 34))


def advanced_circuit():
    """A blue board with red traces (redstone) and a glowing chip."""
    c = _board((48, 82, 150), (200, 46, 40), (36, 36, 44))
    c.set(7, 7, (120, 240, 255))
    c.set(8, 8, (120, 240, 255))
    return c


def _plate(color, seed):
    """A square plate with a light top-left bevel and a dark bottom-right one."""
    c = Canvas()
    for y in range(3, 13):
        for x in range(3, 13):
            c.set(x, y, shade(color, grain(x, y, seed) * 8))
    c.hline(3, 12, 3, shade(color, 36))
    c.vline(3, 3, 12, shade(color, 36))
    c.hline(3, 12, 12, shade(color, -40))
    c.vline(12, 3, 12, shade(color, -40))
    c.outline(shade(color, -90))
    return c


def advanced_alloy():
    """A grey plate banded with bronze and tin, the three layers of the alloy."""
    c = _plate((150, 150, 158), 42)
    for x in range(4, 12):
        c.set(x, 6, (190, 130, 70))
        c.set(x, 9, (176, 184, 198))
    return c


def carbon_fibre():
    """Loose dark threads, crossing at random."""
    c = Canvas()
    thread = (60, 60, 66)
    for i, (x0, y0) in enumerate(((3, 4), (5, 2), (2, 9), (7, 5), (4, 12))):
        for step in range(8):
            c.set(x0 + step, y0 + (step + i) // 3, shade(thread, (step % 2) * 22))
    c.outline((22, 22, 26))
    return c


def carbon_mesh():
    """Dark threads woven over and under into a square mesh."""
    c = Canvas()
    for y in range(3, 13):
        for x in range(3, 13):
            over = (x + y) % 2 == 0
            c.set(x, y, (70, 70, 78) if over else (40, 40, 46))
    c.outline((20, 20, 24))
    return c


def carbon_plate():
    """A smooth near-black plate with a faint weave."""
    c = _plate((46, 46, 52), 43)
    for y in range(5, 11, 2):
        c.hline(5, 10, y, (58, 58, 66))
    return c


def _ball(color, seed, radius):
    """A ball shaded from the upper left."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            if dx * dx + dy * dy <= radius * radius:
                light = int(-(dx + dy) * 4)
                c.set(x, y, shade(color, light + grain(x, y, seed) * 10))
    c.outline(shade(color, -80))
    return c


def coal_ball():
    """A loose ball of coal dust with a flint glint."""
    c = _ball((58, 58, 62), 44, 5.5)
    c.set(6, 6, (150, 150, 156))
    return c


def compressed_coal_ball():
    """The coal ball pressed smaller and darker."""
    return _ball((36, 36, 40), 45, 4.5)


def _chunk(color, seed):
    """An angular lump with a few facets."""
    c = Canvas()
    rows = ((6, 9), (4, 11), (3, 12), (3, 12), (3, 13), (4, 12), (4, 11), (5, 10), (7, 9))
    for i, (x0, x1) in enumerate(rows):
        y = 4 + i
        for x in range(x0, x1 + 1):
            facet = 20 if x < 7 and y < 8 else (-20 if x > 9 else 0)
            c.set(x, y, shade(color, facet + grain(x, y, seed) * 8))
    c.outline(shade(color, -60))
    return c


def coal_chunk():
    """A hard faceted lump of coal with a bright facet."""
    c = _chunk((44, 44, 50), 46)
    c.set(5, 6, (170, 170, 180))
    c.set(6, 5, (170, 170, 180))
    return c


def hydrated_coal():
    """A dark lump with damp blue patches."""
    c = _chunk((40, 46, 58), 47)
    for x, y in ((6, 8), (9, 6), (8, 10), (11, 8)):
        c.set(x, y, (70, 110, 190))
    return c


def plantball():
    """A ball of leaves, green with darker spots."""
    c = _ball((70, 150, 52), 48, 5.5)
    for x, y in ((5, 8), (9, 5), (10, 10), (7, 11)):
        c.set(x, y, (40, 96, 30))
    return c


def compressed_plants():
    """Plant matter pressed into a dense brick."""
    c = _plate((66, 116, 44), 49)
    for y in (5, 8, 11):
        c.hline(4, 11, y, (48, 88, 32))
    return c


def scrap():
    """A pile of scrap: bits of metal, rubber and wire."""
    c = Canvas()
    bits = (
        ((4, 9, 4, 2), (140, 120, 100)),
        ((8, 7, 4, 3), (110, 112, 118)),
        ((5, 11, 6, 2), (98, 80, 64)),
        ((10, 10, 3, 3), (60, 58, 62)),
        ((6, 6, 2, 3), (170, 110, 70)),
    )
    for (x, y, w, h), color in bits:
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                c.set(xx, yy, shade(color, grain(xx, yy, 50) * 14))
    c.outline((36, 30, 26))
    return c



def scrap_box():
    """A wooden crate with scrap showing between its slats."""
    c = Canvas()
    wood = (150, 108, 62)
    for y in range(3, 14):
        for x in range(2, 14):
            c.set(x, y, shade(wood, grain(x, y, 54) * 12))
    for y in (3, 8, 13):
        c.hline(2, 13, y, shade(wood, -40))
    for x in (2, 13):
        c.vline(x, 3, 13, shade(wood, -40))
    bits = ((4, 5, (110, 112, 118)), (7, 6, (140, 120, 100)), (10, 5, (60, 58, 62)),
            (5, 10, (170, 110, 70)), (9, 11, (98, 80, 64)))
    for x, y, color in bits:
        c.set(x, y, color)
        c.set(x + 1, y, shade(color, -20))
    c.outline((48, 34, 20))
    return c

def uu_matter():
    """A drop of purple matter with a bright highlight."""
    c = Canvas()
    color = (150, 40, 170)
    widths = (1, 1, 3, 3, 5, 7, 7, 9, 9, 9, 7, 5)
    for i, width in enumerate(widths):
        y = 2 + i
        x0 = 8 - width // 2
        for x in range(x0, x0 + width):
            c.set(x, y, shade(color, (8 - x) * 6 - i * 2))
    c.set(6, 8, (240, 170, 250))
    c.set(6, 9, (220, 140, 240))
    c.outline((60, 10, 70))
    return c


def iridium_ore():
    """Pale, silvery crystals with a faint violet sheen, in a cluster."""
    c = Canvas()
    crystal = (214, 216, 226)
    for x0, y0, height in ((5, 5, 7), (8, 3, 9), (11, 6, 6)):
        for y in range(y0, y0 + height):
            c.set(x0, y, shade(crystal, 20))
            c.set(x0 + 1, y, shade(crystal, -24))
        c.set(x0, y0 - 1, (250, 250, 255))
    c.hline(4, 12, 12, (150, 140, 170))
    c.outline((70, 66, 86))
    return c


def _module(color, mark):
    """An upgrade module: a square card with a connector strip at the bottom and
    a mark in the middle."""
    c = _plate(color, 51)
    c.hline(5, 10, 12, (220, 180, 60))
    mark(c)
    return c


def overclocker_upgrade():
    """A cyan card with a snowflake: the module runs a machine faster and colder."""
    def mark(c):
        white = (236, 248, 255)
        c.hline(5, 10, 7, white)
        c.vline(7, 4, 10, white)
        c.set(5, 5, white)
        c.set(9, 5, white)
        c.set(5, 9, white)
        c.set(9, 9, white)
    return _module((64, 150, 200), mark)


def transformer_upgrade():
    """A grey card with an upward arrow: the module raises the voltage a machine takes."""
    def mark(c):
        arrow = (250, 220, 70)
        c.vline(7, 5, 10, arrow)
        c.vline(8, 5, 10, arrow)
        c.hline(5, 10, 6, arrow)
        c.hline(6, 9, 5, arrow)
    return _module((120, 122, 130), mark)


def energy_storage_upgrade():
    """A dark card with a small battery: the module lets a machine store more energy."""
    def mark(c):
        body = (90, 200, 80)
        for y in range(5, 11):
            c.hline(6, 9, y, body)
        c.hline(7, 8, 4, (200, 200, 206))
        c.hline(6, 9, 5, shade(body, 40))
    return _module((70, 70, 84), mark)


# ------------------------------------------------ machine casings

def machine_block():
    """The plain machine casing: an iron plate in a dark frame."""
    return metal_casing((166, 168, 174), (72, 74, 80), 52, heavy=False)


def advanced_machine_block():
    """The advanced casing: a darker plate with an inner frame and corner bolts."""
    return metal_casing((116, 120, 130), (40, 42, 50), 53, heavy=True)


PARTS = {
    "electronic_circuit": electronic_circuit,
    "advanced_circuit": advanced_circuit,
    "advanced_alloy": advanced_alloy,
    "carbon_fibre": carbon_fibre,
    "carbon_mesh": carbon_mesh,
    "carbon_plate": carbon_plate,
    "coal_ball": coal_ball,
    "compressed_coal_ball": compressed_coal_ball,
    "coal_chunk": coal_chunk,
    "plantball": plantball,
    "compressed_plants": compressed_plants,
    "hydrated_coal": hydrated_coal,
    "scrap": scrap,
    "scrap_box": scrap_box,
    "uu_matter": uu_matter,
    "iridium_ore": iridium_ore,
    "overclocker_upgrade": overclocker_upgrade,
    "transformer_upgrade": transformer_upgrade,
    "energy_storage_upgrade": energy_storage_upgrade,
}


# ------------------------------------------------ cells and tin cans

CELL_GLASS = (206, 222, 230)
CELL_CAP = (150, 154, 162)

# Cell id: contents colour, or None for the empty cell.
CELLS = {
    "empty_cell": None,
    "water_cell": (52, 90, 220),
    "lava_cell": (236, 110, 30),
    "hydrated_coal_cell": (40, 46, 60),
    "bio_cell": (96, 150, 50),
    "coalfuel_cell": (90, 70, 40),
    "biofuel_cell": (180, 200, 60),
    "electrolyzed_water_cell": (130, 200, 250),
    "coolant_cell": (60, 200, 190),
}


def cell_drawer(cell_id):
    contents = CELLS[cell_id]

    def draw():
        """A small glass tube with a metal cap and bottom, filled up to the shoulder."""
        c = Canvas()
        for y in range(4, 13):
            c.hline(5, 10, y, CELL_GLASS if contents is None else shade(contents, grain(5, y, 61) * 6))
        if contents is not None:
            c.vline(6, 5, 11, shade(contents, 50))  # the light on the glass
        else:
            c.vline(6, 5, 11, (244, 250, 252))
        c.vline(10, 4, 12, shade(CELL_GLASS if contents is None else contents, -40))
        c.hline(6, 9, 2, CELL_CAP)
        c.hline(5, 10, 3, shade(CELL_CAP, -20))
        c.hline(5, 10, 13, shade(CELL_CAP, -30))
        if cell_id == "electrolyzed_water_cell":
            for x, y in ((7, 6), (8, 9), (7, 11)):
                c.set(x, y, (236, 248, 255))
        if cell_id == "coolant_cell":
            c.hline(7, 9, 8, (220, 250, 250))
        c.outline((50, 54, 62))
        return c

    return draw


def _can(label):
    """A short tin can: grey body, rims at the top and bottom, a label band."""
    c = Canvas()
    tin = (178, 184, 194)
    for y in range(5, 13):
        c.hline(4, 11, y, shade(tin, (4 - abs(y - 8)) * 3))
    c.hline(4, 11, 4, shade(tin, 30))
    c.hline(4, 11, 12, shade(tin, -36))
    c.vline(4, 5, 11, shade(tin, 20))
    c.vline(11, 5, 11, shade(tin, -30))
    if label is not None:
        for y in range(7, 11):
            c.hline(5, 10, y, label)
        c.hline(5, 10, 7, shade(label, 30))
    c.outline((56, 60, 68))
    return c


def tin_can():
    """An empty tin can, open on top."""
    c = _can(None)
    c.hline(5, 10, 4, (90, 94, 102))
    return c


def filled_tin_can():
    """A closed tin can with a red label."""
    return _can((196, 52, 44))


TEXTURES = {}
for _dust in DUSTS:
    TEXTURES[f"item/{_dust}.png"] = dust_drawer(_dust)
TEXTURES["item/small_iron_dust.png"] = small_iron_dust
TEXTURES["item/refined_iron_ingot.png"] = refined_iron_ingot
TEXTURES["item/mixed_metal_ingot.png"] = mixed_metal_ingot
TEXTURES["item/uranium_ingot.png"] = uranium_ingot
for _part, _draw in PARTS.items():
    TEXTURES[f"item/{_part}.png"] = _draw
TEXTURES["block/machine_block.png"] = machine_block
TEXTURES["block/advanced_machine_block.png"] = advanced_machine_block
for _cell in CELLS:
    TEXTURES[f"item/{_cell}.png"] = cell_drawer(_cell)
TEXTURES["item/tin_can.png"] = tin_can
TEXTURES["item/filled_tin_can.png"] = filled_tin_can
