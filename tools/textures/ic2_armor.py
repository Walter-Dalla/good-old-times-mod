"""The armour textures of IndustrialCraft 2 are original sprites (tools/tables/sprites/texa.json).
What stays here is the drawing on the game's 64 x 32 player layout that other modules use.
"""

from textures import Canvas, grain, shade


def _box(c, u, v, w, h, d, paint):
    """Paints the six faces of a model box laid out at (u, v), as the game unfolds it.

    paint(x, y, face, fx, fy, fw, fh) returns a colour or None; (fx, fy) is the pixel
    inside the face, (fw, fh) the face's size.
    """
    faces = (
        ("top", u + d, v, w, d),
        ("bottom", u + d + w, v, w, d),
        ("right", u, v + d, d, h),
        ("front", u + d, v + d, w, h),
        ("left", u + d + w, v + d, d, h),
        ("back", u + 2 * d + w, v + d, w, h),
    )
    for face, x0, y0, fw, fh in faces:
        for fy in range(fh):
            for fx in range(fw):
                color = paint(x0 + fx, y0 + fy, face, fx, fy, fw, fh)
                if color is not None:
                    c.set(x0 + fx, y0 + fy, color)


def _plate(color, seed, trim=None):
    """A paint function: grained metal, darker at the face's edges, an optional trim colour on them."""

    def paint(x, y, face, fx, fy, fw, fh):
        edge = fx in (0, fw - 1) or fy in (0, fh - 1)
        if edge and trim is not None:
            return shade(trim, grain(x, y, seed) * 8)
        return shade(color, grain(x, y, seed) * 12 - (26 if edge else 0))

    return paint


def _only_rows(paint, first):
    """The same paint, limited to the side faces' rows from `first` down (boots, waist bands)."""

    def limited(x, y, face, fx, fy, fw, fh):
        if face in ("top", "bottom"):
            return paint(x, y, face, fx, fy, fw, fh) if face == "bottom" else None
        return paint(x, y, face, fx, fy, fw, fh) if fy >= first else None

    return limited


def _humanoid(head=None, body=None, arms=None, feet=None):
    """The body layer: helmet on the head box, chest on body and arms, boots on the legs' lower part."""
    c = Canvas(64, 32)
    if head:
        _box(c, 0, 0, 8, 8, 8, head)
    if body:
        _box(c, 16, 16, 8, 12, 4, body)
    if arms:
        _box(c, 40, 16, 4, 12, 4, arms)
    if feet:
        _box(c, 0, 16, 4, 12, 4, _only_rows(feet, 8))
    return c


TEXTURES = {}
