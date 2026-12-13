"""Textures of IndustrialCraft 2's devices: the frequency transmitter.

Original art drawn here; the file names are the ids the models of Ic2DevicesData
reference.
"""

from textures import Canvas, grain, shade

DARK = (34, 36, 42)
BODY = (70, 74, 84)
STEEL = (150, 156, 166)
SIGNAL = (80, 150, 255)
LED = (60, 200, 90)


def frequency_transmitter():
    """A small dark remote with a keypad, a green lamp and an antenna sending blue waves."""
    c = Canvas()
    for y in range(6, 15):
        for x in range(5, 11):
            c.set(x, y, shade(BODY, grain(x, y, 95) * 8))
    c.hline(5, 10, 6, shade(BODY, 30))
    c.set(9, 7, LED)
    for y in (9, 11, 13):
        c.set(6, y, STEEL)
        c.set(8, y, STEEL)
    c.vline(9, 2, 5, STEEL)
    c.outline(DARK)
    # the waves, drawn after the outline so they stay thin
    c.set(9, 0, SIGNAL)
    c.set(11, 1, SIGNAL)
    c.set(12, 2, SIGNAL)
    c.set(12, 3, SIGNAL)
    c.set(11, 4, SIGNAL)
    c.set(13, 0, shade(SIGNAL, -40))
    c.set(14, 1, shade(SIGNAL, -40))
    c.set(14, 2, shade(SIGNAL, -40))
    return c


TEXTURES = {
    "item/frequency_transmitter.png": frequency_transmitter,
}
