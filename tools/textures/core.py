"""Textures of the shared core: the silver ingot."""

from textures import Canvas


def silver_ingot():
    """A pale grey ingot seen from the front and above: a sloped top face over a
    rectangular body, light edge on the top-left, dark edge on the bottom-right."""
    light_edge = (246, 248, 250)
    top_face = (222, 226, 231)
    body = (192, 197, 204)
    shade = (158, 163, 172)
    dark_edge = (104, 108, 118)
    outline = (60, 62, 70)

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
    c.hline(3, 12, 10, shade)
    c.vline(12, 8, 10, shade)
    c.vline(13, 7, 11, dark_edge)
    c.hline(2, 13, 11, dark_edge)
    # a small glint on the top face
    c.set(6, 5, light_edge)
    c.set(7, 5, light_edge)
    c.outline(outline)
    return c


TEXTURES = {
    "item/silver_ingot.png": silver_ingot,
}
