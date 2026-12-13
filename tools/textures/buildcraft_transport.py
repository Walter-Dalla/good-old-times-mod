"""Textures of BuildCraft's transport: the pipe tiles, the waterproof item and
the diamond pipe's filter screen.

A pipe model lays its boxes over the tile by their position (no explicit UV):
the core (4..12 on every axis) shows pixels 4..11 of both axes, an arm shows
one band (rows 4..11 or columns 4..11) from the core out to the tile's edge.
So every tile is drawn as a cross: two bands with the material's edges two
pixels wide (4-5 and 10-11), the glass between them, a joint ring where the band
meets the block's edge; the corners outside both bands are never seen in the world and stay
transparent (the item shows the tile flat, as a crossing of pipes).

The file names are the pipe ids; the models of the pipes reference these exact
paths, so a rename breaks them.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.buildcraft import DIAMOND, GOLD, IRON, WOOD
from textures.ironchests import PANEL, SLOT_PITCH, chest_screen, slot_frame, slot_positions

# ------------------------------------------------ BuildCraft transport: geometry

EDGE_LOW = 4
EDGE_HIGH = 11
EDGES = (EDGE_LOW, EDGE_LOW + 1, EDGE_HIGH - 1, EDGE_HIGH)  # the material, two pixels each side
SIZE = 16


def _in_band(v):
    return EDGE_LOW <= v <= EDGE_HIGH


def pipe_part(x, y):
    """What a pixel of a pipe tile is: "edge" (the material's lines along the
    pipe), "joint" (the ring at the block's edge), "glass" (inside the tube) or
    None (outside both bands)."""
    across_h, across_v = _in_band(y), _in_band(x)
    if not across_h and not across_v:
        return None
    if across_h and across_v:
        return "edge" if x in EDGES or y in EDGES else "glass"
    along, across = (x, y) if across_h else (y, x)
    if across in EDGES:
        return "edge"
    if along in (0, SIZE - 1):
        return "joint"
    return "glass"


def centre_distance(x, y):
    """How far a pixel of the bands lies from the tube's middle line (0 on the
    two middle rows or columns, 1 next to the edges, 3 on the outer edge line)."""
    across = y if _in_band(y) and not _in_band(x) else x if _in_band(x) and not _in_band(y) else None
    if across is None:
        return min(_middle_distance(x), _middle_distance(y))
    return _middle_distance(across)


def _middle_distance(v):
    return 7 - v if v <= 7 else v - 8


# Lit from the top left: the low edges lighter, the high ones darker.
EDGE_LIGHT = {EDGES[0]: 16, EDGES[1]: 0, EDGES[2]: -10, EDGES[3]: -28}


def edge_light(x, y):
    """The shade of an edge pixel: the darkest of the edge lines it lies on."""
    if _in_band(x) and _in_band(y):
        lines = [v for v in (x, y) if v in EDGES]
    else:
        lines = [y if _in_band(y) else x]
    return min(EDGE_LIGHT[v] for v in lines)


# ------------------------------------------------ BuildCraft transport: materials

COBBLESTONE = (118, 118, 118)
STONE = (138, 138, 138)
OBSIDIAN = (32, 24, 46)
STRIPES = ((236, 200, 40), (34, 32, 30))
SEAL = (68, 168, 58)  # the waterproof pipes' seal and the sealing paste
POWER_CORE = (196, 32, 24)  # the conductive pipes' core
GLINT = (255, 255, 255, 72)


def material_colour(material, x, y, seed):
    """The material's colour at a pixel, with its own texture."""
    if material == "wooden":
        # grain running along the pipe, darker every third line
        return shade(WOOD, grain(x, y, seed) * 8 - (12 if (x + y) % 3 == 0 else 0))
    if material == "cobblestone":
        return shade(COBBLESTONE, grain(x, y, seed) * 18 + grain(x // 2, y // 2, seed + 1) * 10)
    if material == "stone":
        return shade(STONE, grain(x, y, seed) * 5)
    if material == "iron":
        return shade(IRON, grain(x, y, seed) * 4)
    if material == "golden":
        return shade(GOLD, grain(x, y, seed) * 6 + (18 if (x - y) % 5 == 0 else 0))
    if material == "diamond":
        return shade(DIAMOND, grain(x, y, seed) * 6 + (26 if (x + 2 * y) % 7 == 0 else 0))
    if material == "obsidian":
        speck = (34, 10, 46) if grain(x, y, seed + 2) > 0 and (x * y) % 5 == 1 else (0, 0, 0)
        base = shade(OBSIDIAN, grain(x, y, seed) * 6)
        return (base[0] + speck[0], base[1] + speck[1], base[2] + speck[2], 255)
    if material == "stripes":
        return shade(STRIPES[((x + y) // 2) % 2], grain(x, y, seed) * 4)
    raise ValueError(f"no material {material}")


# ------------------------------------------------ BuildCraft transport: pipes

# Pipe id: (material, transport). Transports: "items" (clear glass), "fluids"
# (the glass and a green seal on the joints and the core's corners), "power"
# (a red core along the tube), "structure" (no glass: solid material).
PIPES = {
    "wooden_transport_pipe": ("wooden", "items"),
    "cobblestone_transport_pipe": ("cobblestone", "items"),
    "stone_transport_pipe": ("stone", "items"),
    "iron_transport_pipe": ("iron", "items"),
    "golden_transport_pipe": ("golden", "items"),
    "diamond_transport_pipe": ("diamond", "items"),
    "obsidian_transport_pipe": ("obsidian", "items"),
    "stripes_transport_pipe": ("stripes", "items"),
    "wooden_waterproof_pipe": ("wooden", "fluids"),
    "cobblestone_waterproof_pipe": ("cobblestone", "fluids"),
    "stone_waterproof_pipe": ("stone", "fluids"),
    "iron_waterproof_pipe": ("iron", "fluids"),
    "golden_waterproof_pipe": ("golden", "fluids"),
    "wooden_conductive_pipe": ("wooden", "power"),
    "stone_conductive_pipe": ("stone", "power"),
    "golden_conductive_pipe": ("golden", "power"),
    "cobblestone_structure_pipe": ("cobblestone", "structure"),
}
CORE_CORNERS = ((EDGE_LOW, EDGE_LOW), (EDGE_HIGH, EDGE_LOW), (EDGE_LOW, EDGE_HIGH), (EDGE_HIGH, EDGE_HIGH))


def pipe_tile(pipe_id, plain=False):
    """The tile of a pipe. `plain`: the band filled with the material, no glass
    (the closed-looking arm)."""
    material, transport = PIPES[pipe_id]
    seed = list(PIPES).index(pipe_id) + 80
    solid = plain or transport == "structure"
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            part = pipe_part(x, y)
            if part is None:
                continue
            colour = material_colour(material, x, y, seed)
            if part == "edge":
                c.set(x, y, shade(colour, edge_light(x, y)))
            elif part == "joint":
                c.set(x, y, shade(colour, -40))
            elif solid:
                c.set(x, y, shade(colour, -12 - 6 * (1 - centre_distance(x, y))))
            elif (x + y) % 9 == 0 and centre_distance(x, y) == 1:
                c.set(x, y, GLINT)
    if transport == "fluids":
        _seal(c)
    elif transport == "power":
        _power_core(c)
    return c


def _joint_ring(c, colour, seed):
    """A ring of `colour` two pixels deep at each joint, darker on the block's edge."""
    for y in range(SIZE):
        for x in range(SIZE):
            if _in_band(x) == _in_band(y):
                continue  # outside both bands, or in the core
            along = x if _in_band(y) else y
            if along in (0, 1, SIZE - 2, SIZE - 1):
                c.set(x, y, shade(colour, grain(x, y, seed) * 8 - (24 if along in (0, SIZE - 1) else 0)))


def _seal(c):
    """The waterproof mark: a green ring at each joint and green core corners."""
    _joint_ring(c, SEAL, 90)
    for x, y in CORE_CORNERS:
        c.set(x, y, shade(SEAL, 10))


def _power_core(c):
    """The conductive mark: a red core two pixels wide along both bands."""
    for y in range(SIZE):
        for x in range(SIZE):
            if pipe_part(x, y) in ("glass", "joint") and centre_distance(x, y) == 0:
                c.set(x, y, shade(POWER_CORE, 30 if (x + y) % 4 == 0 else 0))


def pipe_tile_drawer(pipe_id, plain=False):
    def draw():
        return pipe_tile(pipe_id, plain)

    draw.__name__ = f"pipe_tile_{pipe_id}" + ("_plain" if plain else "")
    return draw


# ------------------------------------------------ BuildCraft transport: faces that differ

# The plain arm: the wooden pipes on the arm facing the block they pull from,
# the iron pipes on every arm but the open exit.
SOURCE_PIPES = ("wooden_transport_pipe", "wooden_waterproof_pipe", "wooden_conductive_pipe")
CLOSED_PIPES = ("iron_transport_pipe", "iron_waterproof_pipe")

# The diamond pipe's directions, in the order of its filter screen's rows, and
# the colour that marks each one on its arm and on its row.
DIRECTIONS = (
    ("down", (52, 52, 58)),
    ("up", (236, 236, 236)),
    ("north", (204, 40, 36)),
    ("south", (48, 80, 212)),
    ("west", (58, 166, 58)),
    ("east", (232, 204, 40)),
)
DIRECTION_TINT = 96  # alpha of the direction's colour over the glass


def diamond_direction_tile(direction):
    """The diamond pipe's arm toward `direction`: its tile, the joint ring and
    a tint over the glass in the direction's colour."""
    colour = dict(DIRECTIONS)[direction]
    c = pipe_tile("diamond_transport_pipe")
    for y in range(SIZE):
        for x in range(SIZE):
            if pipe_part(x, y) == "glass":
                c.set(x, y, (*colour, DIRECTION_TINT))
    _joint_ring(c, colour, 100)
    return c


def diamond_direction_drawer(direction):
    def draw():
        return diamond_direction_tile(direction)

    draw.__name__ = f"diamond_direction_tile_{direction}"
    return draw


POWER_GLOW = ((255, 150, 90), (236, 56, 30), (172, 24, 18))  # middle, body, rim


def pipe_power():
    """The glow inside a conductive pipe carrying power: opaque, brightest in the middle rows."""
    middle, body, rim = POWER_GLOW
    c = Canvas()
    for y in range(SIZE):
        for x in range(SIZE):
            distance = _middle_distance(y)
            base = middle if distance == 0 else body if distance < 6 else rim
            c.set(x, y, shade(base, grain(x, y, 95) * 10))
    return c


# ------------------------------------------------ BuildCraft transport: the waterproof item

SEAL_OUTLINE = (24, 64, 22)


def pipe_waterproof():
    """A lump of green sealing paste, lit from the top left, with a drip on its right."""
    c = Canvas()
    cx, cy = 7.5, 9.0
    for y in range(SIZE):
        for x in range(SIZE):
            dx, dy = (x - cx) / 5.6, (y - cy) / 4.4
            if dx * dx + dy * dy <= 1:
                c.set(x, y, shade(SEAL, grain(x, y, 96) * 8 + int((dx + dy) * -18)))
    # the peak where the paste was pulled up, and the drip
    for x, y in ((6, 4), (7, 4), (7, 3), (12, 13), (12, 14)):
        c.set(x, y, shade(SEAL, 6))
    for x, y in ((5, 6), (6, 6), (4, 7), (7, 5)):
        c.set(x, y, shade(SEAL, 48))
    c.outline(SEAL_OUTLINE)
    return c


# ------------------------------------------------ BuildCraft transport: the filter screen

# The diamond pipe's screen: panel size, first filter slot, player inventory
# and hotbar (item corners). DiamondPipeMenu and its screen use these numbers:
# change them together.
FILTER_SCREEN = (175, 225)
FILTER_SLOTS = (8, 18)
FILTER_COLUMNS = 9
INVENTORY = (8, 140)
HOTBAR_Y = 198
INVENTORY_LABEL_Y = FILTER_SCREEN[1] - 97  # where the screen writes "Inventory"
ROW_MARK = (3, 3)  # x and width of the colour mark left of each filter row
BEVEL = 3  # the panel's border, outline and bevel, on every side


def filter_slot_positions():
    """Item corners of the filter slots, row by row in the order of DIRECTIONS."""
    left, top = FILTER_SLOTS
    return [
        [(left + col * SLOT_PITCH, top + row * SLOT_PITCH) for col in range(FILTER_COLUMNS)]
        for row in range(len(DIRECTIONS))
    ]


def inventory_slot_positions():
    left, top = INVENTORY
    rows = [(left + col * SLOT_PITCH, top + row * SLOT_PITCH) for row in range(3) for col in range(9)]
    return rows + [(left + col * SLOT_PITCH, HOTBAR_Y) for col in range(9)]


def _inside_panel(x, y, w, h):
    width, height = FILTER_SCREEN
    return x >= BEVEL and y >= BEVEL and x + w <= width - BEVEL and y + h <= height - BEVEL


def diamond_filter_screen():
    width, height = FILTER_SCREEN
    c = chest_screen(0, 0, width, height)
    # chest_screen lays the player's slots out as a chest does; this screen puts them elsewhere
    for x, y in slot_positions(0, 0, width, height):
        assert _inside_panel(x - 1, y - 1, 18, 18), "a chest slot to wipe lies on the bevel"
        fill_rect(c, x - 1, y - 1, 18, 18, PANEL)
    mark_x, mark_w = ROW_MARK
    for (direction, colour), row in zip(DIRECTIONS, filter_slot_positions()):
        for x, y in row:
            assert _inside_panel(x - 1, y - 1, 18, 18), f"a {direction} filter slot leaves the panel"
            assert y + 17 <= INVENTORY_LABEL_Y, "the filter rows reach the inventory label"
            slot_frame(c, x, y)
        y = row[0][1]
        assert _inside_panel(mark_x, y, mark_w, 16) and mark_x + mark_w < row[0][0] - 1, "a row mark leaves its place"
        fill_rect(c, mark_x, y, mark_w, 16, colour)
        # a darker left and bottom line, so the white mark stands out beside the white bevel
        c.vline(mark_x, y, y + 15, shade(colour, -60))
        c.hline(mark_x, mark_x + mark_w - 1, y + 15, shade(colour, -60))
    for x, y in inventory_slot_positions():
        assert _inside_panel(x - 1, y - 1, 18, 18), "an inventory slot leaves the panel"
        assert y - 1 > INVENTORY_LABEL_Y + 8, "the inventory overlaps its label"
        slot_frame(c, x, y)
    return c


TEXTURES = {
    **{f"block/{pipe_id}.png": pipe_tile_drawer(pipe_id) for pipe_id in PIPES},
    **{f"block/{pipe_id}_source.png": pipe_tile_drawer(pipe_id, plain=True) for pipe_id in SOURCE_PIPES},
    **{f"block/{pipe_id}_closed.png": pipe_tile_drawer(pipe_id, plain=True) for pipe_id in CLOSED_PIPES},
    **{f"block/diamond_transport_pipe_{d}.png": diamond_direction_drawer(d) for d, _ in DIRECTIONS},
    "block/pipe_power.png": pipe_power,
    "item/pipe_waterproof.png": pipe_waterproof,
    "gui/container/diamond_transport_pipe.png": diamond_filter_screen,
}
