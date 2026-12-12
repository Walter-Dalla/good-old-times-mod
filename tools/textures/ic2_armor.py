"""Textures of IndustrialCraft 2's armour: the iridium plate and the pieces
worn on the body.

Original art drawn here; the file names are the item ids, which the models of
Ic2ArmorData reference.
"""

from textures import Canvas, fill_rect, grain, shade


def iridium_plate():
    """A square plate of pale alloy with four dark iridium studs and a diamond core."""
    c = Canvas()
    alloy = (196, 200, 208)
    for y in range(2, 14):
        for x in range(2, 14):
            c.set(x, y, shade(alloy, grain(x, y, 51) * 10))
    c.hline(2, 13, 2, shade(alloy, 36))
    c.vline(2, 2, 13, shade(alloy, 24))
    c.hline(2, 13, 13, shade(alloy, -50))
    c.vline(13, 2, 13, shade(alloy, -40))
    iridium = (226, 228, 236)
    dark = (70, 74, 86)
    for x0, y0 in ((3, 3), (10, 3), (3, 10), (10, 10)):
        fill_rect(c, x0, y0, 3, 3, dark)
        c.set(x0 + 1, y0 + 1, iridium)
    fill_rect(c, 7, 6, 2, 4, (120, 230, 230))
    c.set(6, 7, (90, 200, 210))
    c.set(9, 8, (60, 160, 176))
    c.set(7, 6, (230, 255, 255))
    c.outline((40, 42, 48))
    return c


TEXTURES = {
    "item/iridium_plate.png": iridium_plate,
}
