"""Textures of IndustrialCraft 2's brewing: the booze barrel (top, side and the
side with a treetap in it, read by the models of Ic2BrewingData), the barrel item,
the stone mug empty and full (one look per drink: the five beer ages, the black
stuff and rum), the coffee powder and the three coffee mugs.

Original art drawn here; the file names are the ids (and the mug looks) the
models of Ic2BrewingData reference.
"""

from textures import Canvas, fill_rect, grain, shade

STAVE = (140, 98, 52)
STAVE_DARK = (96, 64, 30)
HOOP = (70, 72, 78)
HOOP_LIGHT = (130, 134, 140)
LID = (162, 120, 70)
TAP = (120, 84, 46)
TAP_SPOUT = (60, 44, 28)

STONE = (128, 128, 128)
STONE_DARK = (82, 82, 82)
STONE_LIGHT = (170, 170, 170)

# drink colours of the mug looks: the beer darkens with its age
DRINKS = {
    "brew": (226, 196, 96),
    "youngster": (214, 170, 60),
    "beer": (196, 136, 34),
    "ale": (150, 88, 30),
    "dragonblood": (150, 30, 24),
    "black_stuff": (28, 22, 20),
    "rum": (176, 92, 40),
}
FOAM = (238, 232, 214)
COFFEE_COLD = (120, 84, 56)
COFFEE_DARK = (52, 32, 20)
COFFEE_MILK = (150, 104, 66)
POWDER = (92, 58, 34)


def _staves(seed):
    """Vertical oak staves with two dark iron hoops."""
    c = Canvas()
    for x in range(16):
        edge = x % 4 == 0
        for y in range(16):
            base = STAVE_DARK if edge else STAVE
            c.set(x, y, shade(base, grain(x, y, seed) * 10))
    for y in (3, 12):
        c.hline(0, 15, y, HOOP)
        c.hline(0, 15, y - 1, HOOP_LIGHT)
    return c


def barrel_side():
    return _staves(170)


def barrel_tapped():
    """The side with a wooden treetap driven in, spout down."""
    c = _staves(170)
    fill_rect(c, 6, 6, 4, 3, TAP)
    c.hline(6, 9, 6, shade(TAP, 30))
    fill_rect(c, 7, 9, 2, 3, TAP)
    c.set(7, 12, TAP_SPOUT)
    c.set(8, 12, TAP_SPOUT)
    return c


def barrel_top():
    """The round lid: planks inside a hoop ring."""
    c = Canvas()
    for x in range(16):
        for y in range(16):
            c.set(x, y, shade(LID, grain(x, y, 171) * 10 - (12 if y % 5 == 0 else 0)))
    for i in range(16):
        c.set(i, 0, HOOP)
        c.set(i, 15, HOOP)
        c.set(0, i, HOOP)
        c.set(15, i, HOOP)
    c.set(7, 7, STAVE_DARK)
    c.set(8, 7, STAVE_DARK)
    return c


def barrel_item():
    """A small barrel lying on its side."""
    c = Canvas()
    for y in range(4, 13):
        bulge = 1 if 6 <= y <= 10 else 0
        for x in range(3 - bulge, 13 + bulge):
            c.set(x, y, shade(STAVE, grain(x, y, 172) * 10 - (14 if y in (5, 11) else 0)))
    for y in range(5, 12):
        c.set(5, y, HOOP)
        c.set(10, y, HOOP)
    c.outline(STAVE_DARK)
    return c


def _mug(drink=None, foam=False):
    """A stone mug with its handle on the right; filled to the brim with ``drink``."""
    c = Canvas()
    for y in range(4, 15):
        for x in range(3, 11):
            c.set(x, y, shade(STONE, grain(x, y, 173) * 10))
    for y in (6, 11):
        c.hline(11, 12, y, STONE)
    c.vline(13, 7, 10, STONE)
    c.hline(4, 9, 4, STONE_DARK)
    if drink is not None:
        c.hline(4, 9, 4, drink)
        c.hline(4, 9, 5, shade(drink, -20))
        if foam:
            c.hline(4, 9, 3, FOAM)
            c.set(5, 2, FOAM)
            c.set(8, 2, FOAM)
    c.vline(3, 5, 14, STONE_LIGHT)
    c.outline(STONE_DARK)
    return c


def empty_mug():
    return _mug()


def _drink_drawer(look):
    def draw():
        return _mug(DRINKS[look], foam=look not in ("black_stuff", "rum"))

    draw.__name__ = f"booze_mug_{look}"
    return draw


def cold_coffee_mug():
    return _mug(COFFEE_COLD)


def dark_coffee_mug():
    return _mug(COFFEE_DARK)


def coffee_mug():
    return _mug(COFFEE_MILK, foam=True)


def coffee_powder():
    """A small heap of ground coffee."""
    c = Canvas()
    for y in range(8, 14):
        half = y - 7
        for x in range(8 - half, 8 + half):
            c.set(x, y, shade(POWDER, grain(x, y, 174) * 18))
    c.outline(shade(POWDER, -40))
    return c


TEXTURES = {
    "block/booze_barrel_side.png": barrel_side,
    "block/booze_barrel_tapped.png": barrel_tapped,
    "block/booze_barrel_top.png": barrel_top,
    "item/booze_barrel.png": barrel_item,
    "item/empty_mug.png": empty_mug,
    "item/coffee_powder.png": coffee_powder,
    "item/cold_coffee_mug.png": cold_coffee_mug,
    "item/dark_coffee_mug.png": dark_coffee_mug,
    "item/coffee_mug.png": coffee_mug,
}
for _look in DRINKS:
    TEXTURES[f"item/booze_mug_{_look}.png"] = _drink_drawer(_look)
