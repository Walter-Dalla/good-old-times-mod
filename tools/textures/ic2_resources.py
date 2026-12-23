"""Texture of IndustrialCraft 2's rubber leaves, drawn here: 1.2.5 used the
leaves of the game's own terrain sheet. The other resource textures are cut from
the original sheets (tools/tables/sprites/texb.json).
"""

from textures import Canvas, grain, shade

# ------------------------------------------------ leaves and sapling

# The birch foliage colour of the game, drawn into the texture (the block takes no tint).
LEAF = (128, 167, 85)


def rubber_leaves():
    """Birch-green leaves with gaps, light and dark leaflets mixed."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            g = grain(x, y, 47)
            h = grain(y, x, 48)
            if g == -1 and h == -1:
                continue  # a gap in the foliage
            if g == 1 and h != -1:
                c.set(x, y, shade(LEAF, 24))
            elif h == 1:
                c.set(x, y, shade(LEAF, -26))
            else:
                c.set(x, y, LEAF)
    return c


TEXTURES = {
    "block/rubber_leaves.png": rubber_leaves,
}
