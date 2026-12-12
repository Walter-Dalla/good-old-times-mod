"""Textures of IndustrialCraft 2's EU network: the cables, the storage blocks
(BatBox, MFE, MFSU), the transformers and the storage screen.

The file names are the 1.2.5 ids; later lanes reference these exact paths from
their models, so a rename breaks them.
"""

from textures import Canvas, grain, shade
from textures.ironchests import SLOT_DARK, SLOT_LIGHT, chest_screen, slot_frame, slot_positions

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
        return bare_surface(conductor, seed, twisted=cable_id != "ultra_low_current_cable")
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


# ------------------------------------------------ IC2: storage blocks and transformers

WOOD = (150, 106, 60)
WOOD_FRAME = (92, 62, 32)

# Block id: (casing, tier). Casings: "wood" (planks in a dark wooden frame),
# "metal" and "heavy" (a framed metal plate; heavy adds an inner frame and
# bolts). The tier (1 LV, 2 MV, 3 HV) is the number of pips beside the
# transformer's high-voltage mark.
MACHINES = {
    "batbox": ("wood", 1),
    "mfe": ("metal", 2),
    "mfsu": ("heavy", 3),
    "lv_transformer": ("wood", 1),
    "mv_transformer": ("metal", 2),
    "hv_transformer": ("heavy", 3),
}
STORAGE_BLOCKS = ("batbox", "mfe", "mfsu")

# Plate and frame of the metal casings, per block.
METAL_COLORS = {
    "mfe": ((150, 156, 166), (70, 74, 82)),
    "mfsu": ((104, 108, 120), (36, 38, 46)),
    "mv_transformer": ((160, 160, 156), (78, 78, 74)),
    "hv_transformer": ((96, 100, 96), (34, 36, 34)),
}

# The active indicator: (idle, lit). Storage: full (green); transformer:
# stepping up under redstone (red).
STORAGE_LAMP = ((40, 66, 36), (112, 242, 84))
TRANSFORMER_LAMP = ((76, 30, 26), (255, 66, 44))
SOCKET_HOLE = (18, 18, 22)


def wooden_casing(seed):
    """Planks four rows tall with staggered seams, in a dark wooden frame."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            amount = grain(x // 3, y, seed) * 8 + grain(x, y, seed + 1) * 3
            if y % 4 == 3:
                amount -= 34
            c.set(x, y, shade(WOOD, amount))
        seam = ((y // 4) * 5 + 3) % 16
        if y % 4 != 3:
            c.set(seam, y, shade(WOOD, -30))
    _frame(c, WOOD_FRAME, shade(WOOD, 26))
    return c


def metal_casing(plate, frame, seed, heavy):
    """A grained metal plate in a frame; the heavy casing adds an inner frame
    and a bolt in every corner."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(plate, grain(x, y, seed) * 6))
    _frame(c, frame, shade(plate, 26))
    if heavy:
        inner = shade(frame, 24)
        c.hline(3, 12, 3, inner)
        c.hline(3, 12, 12, inner)
        c.vline(3, 3, 12, inner)
        c.vline(12, 3, 12, inner)
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(x, y, shade(plate, 50))
            c.set(x + (1 if x < 8 else -1), y + (1 if y < 8 else -1), frame)
    else:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(x, y, shade(plate, 44))
    return c


def _frame(c, frame, light):
    """A one-pixel frame on the edges, a light line inside its top and left."""
    c.hline(0, 15, 0, frame)
    c.hline(0, 15, 15, frame)
    c.vline(0, 0, 15, frame)
    c.vline(15, 0, 15, frame)
    c.hline(1, 14, 1, light)
    c.vline(1, 1, 14, light)


def casing(block_id, seed):
    kind, _ = MACHINES[block_id]
    if kind == "wood":
        return wooden_casing(seed)
    plate, frame = METAL_COLORS[block_id]
    return metal_casing(plate, frame, seed, kind == "heavy")


def copper_contacts(c):
    """Four small copper studs near the corners (the BatBox's contacts)."""
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        c.set(x, y, shade(COPPER, 40))
        c.set(x + 1, y, COPPER)
        c.set(x, y + 1, COPPER)
        c.set(x + 1, y + 1, shade(COPPER, -40))


def socket(c, rim):
    """The output socket: a 6 x 6 rim around a dark hole with two copper pins."""
    for y in range(4, 10):
        c.hline(5, 10, y, rim)
    c.hline(5, 10, 4, shade(rim, 30))
    c.vline(5, 4, 9, shade(rim, 30))
    for y in range(5, 9):
        c.hline(6, 9, y, SOCKET_HOLE)
    c.set(7, 6, COPPER)
    c.set(8, 7, COPPER)


def high_voltage_mark(c, tier):
    """The transformer's high-voltage face: a round dot in a dark ring, and one
    pip per tier under it."""
    ring = (24, 24, 28)
    for y in range(3, 9):
        c.hline(6, 9, y, ring)
    c.vline(5, 4, 7, ring)
    c.vline(10, 4, 7, ring)
    for y in range(4, 8):
        c.hline(6, 9, y, COPPER)
    c.set(6, 4, ring)
    c.set(9, 4, ring)
    c.set(6, 7, ring)
    c.set(9, 7, ring)
    c.set(7, 5, shade(COPPER, 50))
    left = 8 - tier
    for i in range(tier):
        c.set(left + 2 * i, 10, (236, 236, 236))


def coil(c):
    """A transformer's side: copper windings across the middle."""
    for y in range(5, 10):
        c.hline(4, 11, y, shade(COPPER, 24 if y % 2 else -24))
    c.vline(3, 5, 9, (40, 40, 44))
    c.vline(12, 5, 9, (40, 40, 44))


def indicator(c, lamp):
    """A two-pixel lamp in a dark socket at the bottom middle of the face."""
    for y in range(12, 15):
        c.hline(6, 9, y, (20, 20, 22))
    c.hline(7, 8, 13, lamp)


def machine_face(block_id, front, lit):
    kind, tier = MACHINES[block_id]
    seed = list(MACHINES).index(block_id) * 2 + (1 if front else 0) + 40
    c = casing(block_id, seed)
    storage = block_id in STORAGE_BLOCKS
    if storage:
        if block_id == "batbox":
            copper_contacts(c)
        if front:
            rim = WOOD_FRAME if kind == "wood" else METAL_COLORS[block_id][1]
            socket(c, shade(rim, 20))
    elif front:
        high_voltage_mark(c, tier)
    else:
        coil(c)
    lamps = STORAGE_LAMP if storage else TRANSFORMER_LAMP
    indicator(c, lamps[1 if lit else 0])
    return c


def machine_face_drawer(block_id, front, lit):
    def draw():
        return machine_face(block_id, front, lit)

    draw.__name__ = f"machine_{block_id}_{'front' if front else 'side'}" + ("_active" if lit else "")
    return draw


# ------------------------------------------------ IC2: storage screen

# The screen of BatBox, MFE and MFSU: 176 x 166 used at the top left of a
# 256 x 256 sheet. The panel and the player inventory are the chest screen's
# with no chest slots (items from (8, 84), hotbar from (8, 142)); the screen
# class of the storage lane uses these coordinates, so change both together.
STORAGE_SCREEN = (176, 166)
STORAGE_SLOTS = ((56, 17), (56, 53))
CHARGE_INSIDE = (79, 34, 24, 16)  # x, y, width, height of the empty bar's inside
CHARGE_FILLED = (176, 14, 25, 16)  # the filled bar, blitted over the inside from the left
CHARGE_EMPTY = (44, 44, 48)
CHARGE_FULL = (88, 204, 255)


def charge_cells(c, x, y, w, h, color):
    """A bar of the colour: light top rows, dark bottom rows, a darker line
    every four columns between the cells."""
    for yy in range(h):
        amount = 40 if yy < 2 else 18 if yy < 5 else -30 if yy >= h - 2 else 0
        for xx in range(w):
            cell = -26 if xx % 4 == 3 else 0
            c.set(x + xx, y + yy, shade(color, amount + cell))


def storage_screen():
    width, height = STORAGE_SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for x, y in STORAGE_SLOTS:
        slot_frame(c, x, y)
    x, y, w, h = CHARGE_INSIDE
    c.hline(x - 1, x + w - 1, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + h - 1, SLOT_DARK)
    c.hline(x, x + w, y + h, SLOT_LIGHT)
    c.vline(x + w, y, y + h, SLOT_LIGHT)
    for yy in range(y, y + h):
        c.hline(x, x + w - 1, yy, CHARGE_EMPTY)
    for xx in range(x + 3, x + w, 4):
        c.vline(xx, y, y + h - 1, shade(CHARGE_EMPTY, -14))
    charge_cells(c, *CHARGE_FILLED, CHARGE_FULL)
    return c


TEXTURES = {}
for _cable in CABLES:
    TEXTURES[f"block/{_cable}.png"] = cable_surface_drawer(_cable)
    TEXTURES[f"item/{_cable}.png"] = cable_item_drawer(_cable)
for _cable in ("eu_detector_cable", "eu_splitter_cable"):
    TEXTURES[f"block/{_cable}_active.png"] = cable_surface_drawer(_cable, lit=True)
for _machine in MACHINES:
    for _face in ("front", "side"):
        TEXTURES[f"block/{_machine}_{_face}.png"] = machine_face_drawer(_machine, _face == "front", False)
        TEXTURES[f"block/{_machine}_{_face}_active.png"] = machine_face_drawer(_machine, _face == "front", True)
TEXTURES["gui/container/eu_storage.png"] = storage_screen
