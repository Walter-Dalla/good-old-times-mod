"""Textures of IndustrialCraft 2's EU network: the cables, the storage blocks
(BatBox, MFE, MFSU), the transformers and the storage screen.

The file names are the 1.2.5 ids; later lanes reference these exact paths from
their models, so a rename breaks them.
"""

from textures import Canvas, grain, shade

# ------------------------------------------------ IC2: materials

COPPER = (206, 118, 64)
GOLD = (236, 196, 62)
IRON = (178, 180, 186)
TIN = (168, 176, 190)
RUBBER = (46, 44, 48)
GLASS = (210, 234, 242)

# ------------------------------------------------ IC2: cables

# Cable id: (kind, conductor colour, insulation layers). Kinds: "bare" (the
# metal itself), "insulated" (a rubber coat, banded once per layer), "glass"
# (the glass fibre), "detector" and "splitter" (insulated, with a status mark).
CABLES = {
    "copper_cable": ("insulated", COPPER, 1),
    "uninsulated_copper_cable": ("bare", COPPER, 0),
    "gold_cable": ("bare", GOLD, 0),
    "insulated_gold_cable": ("insulated", GOLD, 1),
    "double_insulated_gold_cable": ("insulated", GOLD, 2),
    "hv_cable": ("bare", IRON, 0),
    "insulated_hv_cable": ("insulated", IRON, 1),
    "double_insulated_hv_cable": ("insulated", IRON, 2),
    "quad_insulated_hv_cable": ("insulated", IRON, 4),
    "glass_fibre_cable": ("glass", GLASS, 0),
    "ultra_low_current_cable": ("bare", TIN, 0),
    "eu_detector_cable": ("detector", IRON, 1),
    "eu_splitter_cable": ("splitter", IRON, 1),
}

# Status marks of the detector and splitter cables: (idle, lit).
DETECTOR_LAMP = ((92, 38, 30), (255, 92, 60))
SPLITTER_LAMP = ((58, 70, 30), (196, 244, 72))
MARK_FRAME = (22, 22, 24)

# Shade of each row of a twisted strand, period 4: the strands read as a twist.
STRAND_SHADES = (24, 8, -8, -26)


def bare_surface(metal, seed, twisted=True):
    """Bare metal: strands running left to right, twisted (the shade climbs one
    row every two columns) or straight; tiles in both directions."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            phase = (y + (x // 2 if twisted else 0)) % 4
            c.set(x, y, shade(metal, STRAND_SHADES[phase] + grain(x, y, seed) * 5))
    return c


def rubber_surface(conductor, layers, seed):
    """A rubber coat with a ridge every 8 rows, the ridge as many rows thick as
    the coat has layers (so double and quad insulation read thicker), and a thin
    stripe of the conductor's colour that tells the metals apart."""
    c = Canvas()
    for y in range(16):
        row = y % 8
        if row == 0:
            amount = 28
        elif row < layers:
            amount = 14
        elif row == layers:
            amount = -16
        else:
            amount = 0
        for x in range(16):
            c.set(x, y, shade(RUBBER, amount + grain(x, y, seed) * 5))
    stripe = shade(conductor, -40)
    for y in range(16):
        if y % 8 != layers:
            c.set(11, y, stripe)
    return c


def glass_surface(seed):
    """Glass fibre: pale, nearly white fibres along the cable, a bright core."""
    c = Canvas()
    for y in range(16):
        amount = {1: 22, 3: -20}.get(y % 4, 0)
        for x in range(16):
            c.set(x, y, shade(GLASS, amount + grain(x, y, seed) * 4))
    c.hline(0, 15, 7, (246, 252, 255))
    c.hline(0, 15, 8, (236, 248, 252))
    return c


def detector_mark(c, lit):
    """A square lamp in a dark frame, in the middle of the surface."""
    lamp = DETECTOR_LAMP[1 if lit else 0]
    for y in range(5, 11):
        c.hline(5, 10, y, MARK_FRAME)
    for y in range(6, 10):
        c.hline(6, 9, y, lamp)
    c.set(6, 6, shade(lamp, 70 if lit else 20))


def splitter_mark(c, lit):
    """Two lamps side by side in one dark frame, split by a gap."""
    lamp = SPLITTER_LAMP[1 if lit else 0]
    for y in range(5, 11):
        c.hline(3, 12, y, MARK_FRAME)
    for y in range(6, 10):
        c.hline(4, 6, y, lamp)
        c.hline(9, 11, y, lamp)
    c.set(4, 6, shade(lamp, 60 if lit else 20))
    c.set(9, 6, shade(lamp, 60 if lit else 20))


def cable_surface(cable_id, lit=False):
    kind, conductor, layers = CABLES[cable_id]
    seed = list(CABLES).index(cable_id) + 20
    if kind == "bare":
        return bare_surface(conductor, seed, twisted=conductor is not TIN)
    if kind == "glass":
        return glass_surface(seed)
    c = rubber_surface(conductor, layers, seed)
    if kind == "detector":
        detector_mark(c, lit)
    elif kind == "splitter":
        splitter_mark(c, lit)
    return c


# The item: a short piece from the bottom-left to the top-right. For a pixel,
# d = x - y runs along the piece and p = x + y - 15 across it (negative = the
# lit upper-left side). The piece spans |d| <= ITEM_HALF_LENGTH; an insulated
# piece is coated for |d| <= ITEM_COAT_HALF_LENGTH and shows its conductor beyond.
ITEM_HALF_LENGTH = 10
ITEM_COAT_HALF_LENGTH = 7
CORE_ACROSS = (-1, 0)
COAT_ACROSS = {1: (-1, 0, 1), 2: (-2, -1, 0, 1), 4: (-2, -1, 0, 1, 2)}
COAT_BAND_STEP = {2: 4, 4: 3}


def cable_item(cable_id):
    kind, conductor, layers = CABLES[cable_id]
    c = Canvas()
    for y in range(16):
        for x in range(16):
            d, p = x - y, x + y - 15
            if abs(d) > ITEM_HALF_LENGTH:
                continue
            if kind == "bare":
                if p in CORE_ACROSS:
                    twist = -14 if (d // 2) % 2 else 0
                    c.set(x, y, shade(conductor, (30 if p < 0 else 0) + twist))
                continue
            if kind == "glass":
                if p in (-1, 0, 1):
                    c.set(x, y, shade(GLASS, {-1: 20, 0: 0, 1: -34}[p]))
                continue
            if abs(d) > ITEM_COAT_HALF_LENGTH:
                if p in CORE_ACROSS:
                    c.set(x, y, shade(conductor, 30 if p < 0 else 0))
                continue
            across = COAT_ACROSS[layers]
            if p not in across:
                continue
            amount = 30 if p == across[0] else -18 if p == across[-1] else 0
            if layers in COAT_BAND_STEP and d % COAT_BAND_STEP[layers] == 0:
                amount += 16  # the seams of the extra layers, as bands around the coat
            c.set(x, y, shade(RUBBER, amount))
    if kind in ("detector", "splitter"):
        lamp = (DETECTOR_LAMP if kind == "detector" else SPLITTER_LAMP)[1]
        for y in range(16):
            for x in range(16):
                if abs(x - y) <= 1 and abs(x + y - 15) <= 1:
                    c.set(x, y, lamp)
    outline = (16, 16, 18) if kind not in ("bare", "glass") else shade(conductor, -120)
    c.outline(outline)
    return c


def cable_surface_drawer(cable_id, lit=False):
    def draw():
        return cable_surface(cable_id, lit)

    draw.__name__ = f"cable_surface_{cable_id}" + ("_active" if lit else "")
    return draw


def cable_item_drawer(cable_id):
    def draw():
        return cable_item(cable_id)

    draw.__name__ = f"cable_item_{cable_id}"
    return draw


TEXTURES = {}
for _cable in CABLES:
    TEXTURES[f"block/{_cable}.png"] = cable_surface_drawer(_cable)
    TEXTURES[f"item/{_cable}.png"] = cable_item_drawer(_cable)
for _cable in ("eu_detector_cable", "eu_splitter_cable"):
    TEXTURES[f"block/{_cable}_active.png"] = cable_surface_drawer(_cable, lit=True)
