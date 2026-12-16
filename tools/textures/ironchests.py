"""Shared drawing of chest-like screens, used by the other modules.

Iron Chests itself draws nothing here: its skins, screens and upgrade icons are
the originals, written by tools/import-original-textures.py.
"""

from textures import Canvas, fill_rect

SLOT_PITCH = 18
CHEST_LEFT = 12
CHEST_TOP = 8
PLAYER_INVENTORY_WIDTH = 9 * SLOT_PITCH
SCREEN_CANVAS = 256

PANEL = (198, 198, 198)
PANEL_LIGHT = (255, 255, 255)
PANEL_DARK = (85, 85, 85)
PANEL_EDGE = (0, 0, 0)
SLOT_FILL = (139, 139, 139)
SLOT_DARK = (55, 55, 55)
SLOT_LIGHT = (255, 255, 255)


def slot_positions(columns, rows, width, height):
    """Top-left item corner of every slot, as ChestLayout computes it."""
    positions = []
    for i in range(columns * rows):
        positions.append((CHEST_LEFT + (i % columns) * SLOT_PITCH, CHEST_TOP + (i // columns) * SLOT_PITCH))
    left = (width - PLAYER_INVENTORY_WIDTH) // 2 + 1
    for row in range(3):
        y = height - (4 - row) * SLOT_PITCH - 10
        positions += [(left + col * SLOT_PITCH, y) for col in range(9)]
    positions += [(left + col * SLOT_PITCH, height - 24) for col in range(9)]
    return positions


def slot_frame(c, x, y):
    """The 18 x 18 frame around an item at (x, y): dark top-left, light bottom-right."""
    fill_rect(c, x - 1, y - 1, 18, 18, SLOT_FILL)
    c.hline(x - 1, x + 15, y - 1, SLOT_DARK)
    c.vline(x - 1, y - 1, y + 15, SLOT_DARK)
    c.hline(x, x + 16, y + 16, SLOT_LIGHT)
    c.vline(x + 16, y, y + 16, SLOT_LIGHT)


def chest_screen(columns, rows, width, height):
    c = Canvas(SCREEN_CANVAS, SCREEN_CANVAS)
    # panel with rounded corners: black outline, white bevel top-left, dark bevel bottom-right
    fill_rect(c, 1, 1, width - 2, height - 2, PANEL)
    c.hline(2, width - 3, 0, PANEL_EDGE)
    c.hline(2, width - 3, height - 1, PANEL_EDGE)
    c.vline(0, 2, height - 3, PANEL_EDGE)
    c.vline(width - 1, 2, height - 3, PANEL_EDGE)
    for corner in ((1, 1), (width - 2, 1), (1, height - 2), (width - 2, height - 2)):
        c.set(*corner, PANEL_EDGE)
    c.hline(2, width - 4, 1, PANEL_LIGHT)
    c.hline(2, width - 4, 2, PANEL_LIGHT)
    c.vline(1, 2, height - 4, PANEL_LIGHT)
    c.vline(2, 2, height - 4, PANEL_LIGHT)
    c.hline(3, width - 3, height - 2, PANEL_DARK)
    c.hline(3, width - 3, height - 3, PANEL_DARK)
    c.vline(width - 2, 3, height - 3, PANEL_DARK)
    c.vline(width - 3, 3, height - 3, PANEL_DARK)
    c.set(width - 3, 2, PANEL)
    c.set(2, height - 3, PANEL)
    for x, y in slot_positions(columns, rows, width, height):
        slot_frame(c, x, y)
    return c
