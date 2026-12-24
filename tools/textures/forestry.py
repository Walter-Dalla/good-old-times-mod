"""Textures of Forestry: the needle of the habitat locator, which the original draws in code over the item's icon.

One frame for each of 32 directions, clockwise, the first straight ahead (up).
"""

import math

from textures import Canvas

FRAMES = 32
GREY = (100, 100, 100)
RED = (255, 20, 20)


def _needle(frame):
    """A grey crossbar, then the needle over it: red from the middle to the tip, grey behind."""
    turn = 2 * math.pi * frame / FRAMES
    right, down = math.sin(turn), -math.cos(turn)
    canvas = Canvas()
    for k in range(-4, 5):
        canvas.set(int(8.5 + down * k * 0.3), int(7.5 - right * k * 0.15), GREY)
    for k in range(-8, 17):
        canvas.set(int(8.5 + right * k * 0.3), int(7.5 + down * k * 0.15), RED if k >= 0 else GREY)
    return canvas


TEXTURES = {
    f"item/habitat_locator_needle_{frame:02d}.png": lambda frame=frame: _needle(frame) for frame in range(FRAMES)
}
