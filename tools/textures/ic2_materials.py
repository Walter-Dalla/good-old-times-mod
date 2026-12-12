"""Textures of IndustrialCraft 2's plain materials: the dusts and the ingots.

Original art drawn here; the file names are the 1.2.5 ids, which the item models
of Ic2MaterialsData reference.
"""

from textures import Canvas, grain, shade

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


TEXTURES = {}
for _dust in DUSTS:
    TEXTURES[f"item/{_dust}.png"] = dust_drawer(_dust)
TEXTURES["item/small_iron_dust.png"] = small_iron_dust
TEXTURES["item/refined_iron_ingot.png"] = refined_iron_ingot
TEXTURES["item/mixed_metal_ingot.png"] = mixed_metal_ingot
TEXTURES["item/uranium_ingot.png"] = uranium_ingot
