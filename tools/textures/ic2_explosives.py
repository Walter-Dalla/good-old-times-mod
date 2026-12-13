"""Textures of IndustrialCraft 2's explosives: the industrial TNT and the
nuke, each a block with its own side, top and bottom.

Original art drawn here; the file names are the ones the block models
(cube with top and bottom) reference.
"""

from textures import Canvas, fill_rect, grain, shade


def _bundle(seed, stick, band, label, mark):
    """Side of a bundle of explosive sticks: vertical sticks with a dark seam
    between them, a band across the middle and a small label with a mark."""
    c = Canvas()
    for x in range(16):
        for y in range(16):
            seam = x % 4 == 3
            base = shade(stick, -40) if seam else stick
            c.set(x, y, shade(base, grain(x, y, seed) * 12 - 6))
    # light top and dark bottom edge of every stick
    for x in range(16):
        if x % 4 != 3:
            c.set(x, 0, shade(stick, 30))
            c.set(x, 15, shade(stick, -50))
    fill_rect(c, 0, 6, 16, 4, band)
    for x in range(16):
        c.set(x, 6, shade(band, 30))
        c.set(x, 9, shade(band, -40))
    fill_rect(c, 5, 6, 6, 4, label)
    mark(c)
    return c


def _ends(seed, stick, core, fuse):
    """Top or bottom: the round ends of the sticks in a 4 x 4 grid, with a
    fuse in the middle when given."""
    c = Canvas()
    fill_rect(c, 0, 0, 16, 16, shade(stick, -60))
    for gx in range(4):
        for gy in range(4):
            x0, y0 = gx * 4, gy * 4
            fill_rect(c, x0, y0, 3, 3, shade(stick, grain(gx, gy, seed) * 14 - 7))
            c.set(x0 + 1, y0 + 1, core)
    if fuse is not None:
        fill_rect(c, 7, 7, 2, 2, fuse)
        c.set(7, 7, shade(fuse, 40))
    return c


def _itnt_mark(c):
    # three small dots: a stronger charge than the game's TNT
    for x in (6, 8, 10):
        c.set(x, 8, (40, 36, 34))


def _nuke_mark(c):
    # a trefoil-like mark: a centre dot and three short blades
    ink = (24, 22, 20)
    c.set(8, 8, ink)
    c.set(7, 7, ink)
    c.set(9, 7, ink)
    c.set(8, 9, ink)
    c.set(6, 7, ink)
    c.set(10, 7, ink)


ITNT_STICK = (196, 62, 40)
ITNT_BAND = (226, 222, 204)
ITNT_LABEL = (240, 214, 96)

NUKE_STICK = (84, 104, 66)
NUKE_BAND = (60, 62, 66)
NUKE_LABEL = (236, 208, 52)


def industrial_tnt_side():
    """Red sticks with a pale band and a yellow label."""
    return _bundle(71, ITNT_STICK, ITNT_BAND, ITNT_LABEL, _itnt_mark)


def industrial_tnt_top():
    return _ends(72, ITNT_STICK, (110, 30, 22), (70, 64, 58))


def industrial_tnt_bottom():
    return _ends(73, ITNT_STICK, (110, 30, 22), None)


def nuke_side():
    """Olive drab casings with a dark band and a yellow warning label."""
    return _bundle(81, NUKE_STICK, NUKE_BAND, NUKE_LABEL, _nuke_mark)


def nuke_top():
    return _ends(82, NUKE_STICK, (120, 200, 70), (70, 64, 58))


def nuke_bottom():
    return _ends(83, NUKE_STICK, (120, 200, 70), None)


TEXTURES = {
    "block/industrial_tnt_side.png": industrial_tnt_side,
    "block/industrial_tnt_top.png": industrial_tnt_top,
    "block/industrial_tnt_bottom.png": industrial_tnt_bottom,
    "block/nuke_side.png": nuke_side,
    "block/nuke_top.png": nuke_top,
    "block/nuke_bottom.png": nuke_bottom,
}
