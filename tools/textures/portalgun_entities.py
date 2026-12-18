"""Skins of the Portal Gun entities drawn with a model: the gun pedestal.

Original art drawn here by code; nothing is read from the original mod, and no
logo, character or mark of the third-party game is drawn: the same plain
test-lab look as the devices (white panels, dark frames).
"""

from textures import Canvas, fill_rect, grain, shade
from textures.portalgun_devices import DARK, PALE_BLUE, WHITE

# The pedestal's boxes, as PedestalGeometry lays them on its 64 x 32 sheet:
# (u, v, width, height, depth) in pixels. Keep the two in step.
PEDESTAL_BOXES = {
    "foot": (0, 0, 12, 3, 12),
    "plate": (0, 15, 8, 1, 8),
    "collar": (32, 15, 4, 2, 4),
    "column": (48, 0, 2, 6, 2),
    "rod": (56, 0, 1, 6, 1),
    "clamp": (48, 8, 4, 1, 2),
    "near_prong": (48, 12, 2, 3, 1),
    "far_prong": (54, 12, 2, 3, 1),
    "indicator": (32, 21, 4, 2, 1),
}
PEDESTAL_DARK = {"clamp", "near_prong", "far_prong"}
PEDESTAL_ACCENT = {"indicator"}


def _box_skin(c, u, v, w, h, d, color, seed):
    """Paints the six faces of one box where the game reads them, each face with a darker rim."""
    faces = (
        (u + d, v, w, d),  # top
        (u + d + w, v, w, d),  # bottom
        (u, v + d, d, h),  # one side
        (u + d, v + d, w, h),  # front
        (u + d + w, v + d, d, h),  # other side
        (u + 2 * d + w, v + d, w, h),  # back
    )
    for fx, fy, fw, fh in faces:
        for y in range(fy, fy + fh):
            for x in range(fx, fx + fw):
                rim = fw > 2 and fh > 2 and (x in (fx, fx + fw - 1) or y in (fy, fy + fh - 1))
                c.set(x, y, shade(color, grain(x, y, seed) * 6 + (-26 if rim else 0)))


def pedestal():
    """White foot and column, dark clamp, a pale blue indicator, a thin dark band at the column's foot."""
    c = Canvas(64, 32)
    for index, (name, (u, v, w, h, d)) in enumerate(PEDESTAL_BOXES.items()):
        color = DARK if name in PEDESTAL_DARK else PALE_BLUE if name in PEDESTAL_ACCENT else WHITE
        _box_skin(c, u, v, w, h, d, color, 311 + index)
    # the column's lowest row, on its four sides, is a dark band
    u, v, w, h, d = PEDESTAL_BOXES["column"]
    fill_rect(c, u, v + d + h - 1, 2 * (w + d), 1, shade(DARK, 20))
    return c


TEXTURES = {
    "entity/portalgun/pedestal.png": pedestal,
}
