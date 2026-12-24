"""The white picture of the layer of the wireless map.

The original draws the squares of the emitters with texturing off; the game of
today asks for a picture, and the colour comes from the code.
"""

from textures import Canvas

WHITE = (255, 255, 255)
SIDE = 2


def white():
    c = Canvas(SIDE, SIDE)
    for y in range(SIDE):
        c.hline(0, SIDE - 1, y, WHITE)
    return c


TEXTURES = {
    "misc/white.png": white,
}
