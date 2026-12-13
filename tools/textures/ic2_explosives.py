"""Textures of IndustrialCraft 2's explosives: the industrial TNT and the
nuke, each a block with its own side, top and bottom; the stick of dynamite
standing as a torch; and the dynamite items and the remote.

Original art drawn here; the file names are the ones the block models
(cube with top and bottom, torch) and the flat item models reference.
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


DYNAMITE_RED = (200, 44, 34)
FUSE = (214, 206, 180)
RESIN = (222, 150, 40)


def _stick(lamp):
    """A torch-shaped stick: the torch model reads only columns 7-8, rows 6-15.
    Red paper with a darker seam, a pale fuse end on top; a red lamp for the
    linked stick."""
    c = Canvas()
    for y in range(6, 16):
        c.set(7, y, shade(DYNAMITE_RED, grain(7, y, 91) * 12 + 10))
        c.set(8, y, shade(DYNAMITE_RED, grain(8, y, 91) * 12 - 25))
    c.hline(7, 8, 11, shade(DYNAMITE_RED, -60))
    c.set(7, 6, FUSE)
    c.set(8, 6, shade(FUSE, -40))
    c.set(7, 7, shade(FUSE, -20))
    if lamp:
        c.set(7, 6, (255, 70, 50))
        c.set(8, 6, (200, 30, 24))
    return c


def dynamite_block():
    return _stick(False)


def dynamite_remote_block():
    return _stick(True)


def _item_stick(seed):
    """A stick lying from the lower left to the upper right, a fuse curling out of its top."""
    c = Canvas()
    for i in range(9):
        x, y = 3 + i, 13 - i
        c.set(x, y, shade(DYNAMITE_RED, grain(x, y, seed) * 12 + 15))
        c.set(x + 1, y, shade(DYNAMITE_RED, grain(x + 1, y, seed) * 12 - 5))
        c.set(x + 1, y + 1, shade(DYNAMITE_RED, grain(x, y + 1, seed) * 12 - 35))
    for x, y in ((5, 12), (8, 9)):
        c.set(x, y, shade(DYNAMITE_RED, -60))
        c.set(x + 1, y, shade(DYNAMITE_RED, -60))
    for x, y in ((12, 4), (13, 3), (13, 2), (14, 1)):
        c.set(x, y, FUSE)
    c.set(14, 0, (255, 200, 60))
    return c


def dynamite_item():
    return _item_stick(92)


def sticky_dynamite_item():
    """The stick with blobs of resin along it."""
    c = _item_stick(93)
    for x, y in ((4, 13), (5, 13), (7, 10), (8, 11), (10, 7), (11, 8), (6, 11)):
        c.set(x, y, shade(RESIN, grain(x, y, 94) * 16 - 8))
    return c


def dynamite_remote_control():
    """A grey hand-held box with an antenna, a red button and a small screen."""
    c = Canvas()
    case = (112, 116, 122)
    fill_rect(c, 4, 6, 8, 10, case)
    for y in range(6, 16):
        c.set(4, y, shade(case, 30))
        c.set(11, y, shade(case, -40))
    c.hline(4, 11, 15, shade(case, -50))
    fill_rect(c, 5, 7, 6, 3, (40, 70, 52))
    c.set(6, 8, (120, 220, 130))
    fill_rect(c, 6, 11, 4, 3, (190, 30, 26))
    c.hline(6, 9, 11, (240, 80, 64))
    c.vline(10, 1, 5, (60, 62, 66))
    c.set(10, 0, (220, 40, 30))
    return c


TEXTURES = {
    "block/industrial_tnt_side.png": industrial_tnt_side,
    "block/industrial_tnt_top.png": industrial_tnt_top,
    "block/industrial_tnt_bottom.png": industrial_tnt_bottom,
    "block/nuke_side.png": nuke_side,
    "block/nuke_top.png": nuke_top,
    "block/nuke_bottom.png": nuke_bottom,
    "block/dynamite.png": dynamite_block,
    "block/dynamite_remote.png": dynamite_remote_block,
    "item/dynamite.png": dynamite_item,
    "item/sticky_dynamite.png": sticky_dynamite_item,
    "item/dynamite_remote_control.png": dynamite_remote_control,
}
