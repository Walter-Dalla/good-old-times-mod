"""Textures of BuildCraft's transport: the diamond pipe's filter screen, and the
geometry of a pipe tile, which the factory's drawings share.

A pipe model lays its boxes over the tile by their position (no explicit UV):
the core (4..12 on every axis) shows pixels 4..11 of both axes, an arm shows
one band (rows 4..11 or columns 4..11) from the core out to the tile's edge.
The pipe tiles and the waterproof item are the original sprites
(tools/tables/sprites/).
"""

from textures import fill_rect, shade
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


STRIPES = ((236, 200, 40), (34, 32, 30))


# ------------------------------------------------ BuildCraft transport: the filter screen

# The diamond pipe's directions, in the order of its filter screen's rows, and
# the colour that marks each one on its row.
DIRECTIONS = (
    ("down", (52, 52, 58)),
    ("up", (236, 236, 236)),
    ("north", (204, 40, 36)),
    ("south", (48, 80, 212)),
    ("west", (58, 166, 58)),
    ("east", (232, 204, 40)),
)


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
    "gui/container/diamond_transport_pipe.png": diamond_filter_screen,
}
