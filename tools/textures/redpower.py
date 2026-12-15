"""Textures of the RedPower 2 port that the original has no picture for.

The lamp glow: the original draws it as an untextured box tinted per colour
(RenderLamp), so each colour gets one flat 16 x 16 square at half opacity.
Everything else of RedPower is cut from the original archives by
tools/cut-sprites.py.
"""

from textures import Canvas, fill_rect

# The 16 dye colours in the wool order (white ... black) and the tint of each lamp's glow.
LAMP_GLOW = (
    ("white", 0xFFFFFF), ("orange", 0xC06300), ("magenta", 0xB51AB5), ("light_blue", 0x6F84F1),
    ("yellow", 0xBFBF00), ("lime", 0x6BF100), ("pink", 0xF14675), ("gray", 0x535353),
    ("light_gray", 0x939393), ("cyan", 0x008787), ("purple", 0x5E00C0), ("blue", 0x1313C0),
    ("brown", 0x4F2700), ("green", 0x088700), ("red", 0xA20F06), ("black", 0x1F1F1F),
)
GLOW_ALPHA = 128


def lamp_glow(tint):
    canvas = Canvas(16, 16)
    colour = ((tint >> 16) & 0xFF, (tint >> 8) & 0xFF, tint & 0xFF, GLOW_ALPHA)
    fill_rect(canvas, 0, 0, 16, 16, colour)
    return canvas


TEXTURES = {
    f"block/{name}_lamp_glow.png": (lambda tint=tint: lamp_glow(tint)) for name, tint in LAMP_GLOW
}
