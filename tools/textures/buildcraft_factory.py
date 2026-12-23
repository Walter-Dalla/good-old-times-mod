"""Textures of BuildCraft's factory: the refinery's tank face and its moving
magnets and the builder robot.

The other block tiles, the quarry's arm and head, the pump's tube and the laser
stripes and the refinery's screen are the original sprites (tools/tables/sprites/); the automatic
crafting table's screen is the game's own crafting table panel.

The file names are the ids the models and the renderers reference: a rename
breaks them.
"""

from textures import TRANSPARENT, Canvas, fill_rect, grain, shade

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


TEXTURES = {
    "block/refinery.png": refinery,
    "entity/factory/builder_robot.png": builder_robot,
    "entity/factory/refinery_magnet.png": refinery_magnet,
}
