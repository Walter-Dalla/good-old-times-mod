"""Textures of the shared core: the metal ingots, the tin ore and the tin block."""

from textures import Canvas, grain, shade


def _ingot(light_edge, top_face, body, shade_color, dark_edge, outline):
    """An ingot seen from the front and above: a sloped top face over a rectangular
    body, light edge on the top-left, dark edge on the bottom-right."""
    c = Canvas()
    # top face, widening downwards
    c.hline(5, 10, 4, light_edge)
    c.hline(4, 11, 5, top_face)
    c.hline(3, 12, 6, top_face)
    c.set(4, 5, light_edge)
    c.set(3, 6, light_edge)
    # front of the body
    for y in range(7, 11):
        c.hline(2, 13, y, body)
    c.hline(2, 13, 7, light_edge)  # the ridge between top and front
    c.vline(2, 7, 10, light_edge)
    c.hline(3, 12, 10, shade_color)
    c.vline(12, 8, 10, shade_color)
    c.vline(13, 7, 11, dark_edge)
    c.hline(2, 13, 11, dark_edge)
    # a small glint on the top face
    c.set(6, 5, light_edge)
    c.set(7, 5, light_edge)
    c.outline(outline)
    return c


def silver_ingot():
    """A pale grey ingot."""
    return _ingot(
        light_edge=(246, 248, 250),
        top_face=(222, 226, 231),
        body=(192, 197, 204),
        shade_color=(158, 163, 172),
        dark_edge=(104, 108, 118),
        outline=(60, 62, 70),
    )


def tin_ingot():
    """The silver ingot's shape in a duller, bluish grey."""
    return _ingot(
        light_edge=(232, 238, 244),
        top_face=(200, 209, 218),
        body=(168, 178, 190),
        shade_color=(136, 146, 160),
        dark_edge=(88, 96, 110),
        outline=(50, 54, 64),
    )


def bronze_ingot():
    """The silver ingot's shape in warm orange-brown bronze."""
    return _ingot(
        light_edge=(250, 214, 156),
        top_face=(226, 170, 102),
        body=(196, 132, 70),
        shade_color=(160, 102, 50),
        dark_edge=(112, 68, 32),
        outline=(64, 38, 18),
    )


STONE = (126, 126, 126)

# Specks of tin: (x, y) of the centre of each, drawn as a small cross-shaped cluster.
TIN_SPECKS = ((3, 3), (11, 2), (7, 7), (2, 11), (12, 10), (8, 13))


def _stone():
    """Plain stone: an even grey with a fixed per-pixel grain."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(STONE, grain(x, y, 7) * 9))
    return c


def tin_ore():
    """Stone with pale grey-blue specks, each with a light pixel and a dark rim."""
    c = _stone()
    speck = (184, 196, 214)
    for cx, cy in TIN_SPECKS:
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1), (1, 1)):
            c.set(cx + dx, cy + dy, shade(speck, grain(cx + dx, cy + dy, 3) * 10))
        c.set(cx - 1, cy - 1, (226, 234, 244))
        c.set(cx + 2, cy + 1, (84, 90, 102))
        c.set(cx + 1, cy + 2, (84, 90, 102))
    return c


def tin_block():
    """A plate of tin: bluish grey with grain, a light bevel on the top and left
    edges, a dark one on the bottom and right, and a faint inner frame."""
    base = (176, 186, 198)
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, shade(base, grain(x, y, 11) * 5))
    c.hline(0, 15, 0, (226, 232, 240))
    c.vline(0, 0, 15, (226, 232, 240))
    c.hline(1, 15, 15, (104, 112, 126))
    c.vline(15, 1, 15, (104, 112, 126))
    inner_light = (200, 208, 220)
    inner_dark = (146, 155, 168)
    c.hline(2, 13, 2, inner_dark)
    c.vline(2, 2, 13, inner_dark)
    c.hline(3, 13, 13, inner_light)
    c.vline(13, 3, 13, inner_light)
    return c


TEXTURES = {
    "item/silver_ingot.png": silver_ingot,
    "item/tin_ingot.png": tin_ingot,
    "item/bronze_ingot.png": bronze_ingot,
    "block/tin_ore.png": tin_ore,
    "block/tin_block.png": tin_block,
}
