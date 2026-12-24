"""Textures of the Wireless Redstone triangulator.

The original paints the triangulator's icon again each tick: the needle, by its angle, over a
gradient in the colour of the frequency and a ring. Here the needle is drawn once for each of its
104 distinct drawings, in white, for the item model to pick and tint: the pointing half in one file,
the back and the sides in the other. NeedleRule (com.goodoldtimes.wirelessredstone.ether) has the same
arithmetic and numbers the drawings the same way; WirelessDevicesDataTest compares the two.

The gradient the frequency tints is the top half of gui/wirelessredstone/triangulator_source.png,
which tools/cut-sprites.py cuts from the original.
"""

import math
import struct
from pathlib import Path

from textures import Canvas
from textures.ic2_crops import _png_decoder

SOURCE = Path(__file__).resolve().parents[2] / (
    "src/main/resources/assets/good-old-times/textures/gui/wirelessredstone/triangulator_source.png")
SIZE = 16
WHITE = (255, 255, 255)
SIDE = 1
TIP = 2


def f32(value):
    """The value as a Java float."""
    return struct.unpack("f", struct.pack("f", value))[0]


def needle(angle):
    """The needle at an angle: {(column, row): SIDE or TIP}. Every height is flattened to half."""
    down = f32(math.cos(f32(angle)))
    right = f32(math.sin(f32(angle)))
    pixels = {}
    for i in range(-4, 5):
        pixels[int(8.5 + right * i * 0.3), int(7.5 - down * i * 0.3 * 0.5)] = SIDE
    for i in range(-8, 17):
        pixels[int(8.5 + right * i * 0.3), int(7.5 + down * i * 0.3 * 0.5)] = SIDE if i < 0 else TIP
    return pixels


def samples():
    """Angles that show every drawing: where a point of the needle leaves a pixel, and the middle of each stretch between."""
    edges = {0.0, math.pi / 2.0, math.pi, math.pi * 1.5, math.pi * 2.0}

    def add_mirrored(angle):
        edges.update((angle, math.pi - angle, math.pi + angle, math.pi * 2.0 - angle))

    for i in range(1, 17):
        reach = i * 0.3
        edge = 0.5
        while edge <= reach:
            add_mirrored(math.asin(edge / reach))
            if edge <= reach * 0.5:
                add_mirrored(math.acos(edge / (reach * 0.5)))
            edge += 1.0
    ordered = sorted(edges)
    yield ordered[0]
    for before, after in zip(ordered, ordered[1:]):
        yield (before + after) / 2.0
        yield after


def drawings():
    """The distinct drawings, in the order they appear from angle 0 up."""
    found = []
    for angle in samples():
        pixels = needle(angle)
        if pixels not in found:
            found.append(pixels)
    return found


def part(pixels, wanted):
    canvas = Canvas(SIZE, SIZE)
    for (x, y), value in pixels.items():
        if value == wanted:
            canvas.set(x, y, WHITE)
    return canvas


def gradient():
    _, _, rows = _png_decoder()(SOURCE.read_bytes(), SOURCE.name)
    canvas = Canvas(SIZE, SIZE)
    for y in range(SIZE):
        for x in range(SIZE):
            if rows[y][x][3]:
                canvas.set(x, y, rows[y][x])
    return canvas


TEXTURES = {"item/wireless_triangulator_tint.png": gradient}
for _number, _pixels in enumerate(drawings()):
    TEXTURES[f"item/wireless_triangulator_needle_tip_{_number}.png"] = lambda pixels=_pixels: part(pixels, TIP)
    TEXTURES[f"item/wireless_triangulator_needle_side_{_number}.png"] = lambda pixels=_pixels: part(pixels, SIDE)
