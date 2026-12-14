"""Textures of the Portal Gun: the eight item textures, the portal surface,
the projectile, the spark particle and the crosshair indicators.

Original art drawn here by code; nothing is read from the original mod. The
portal, projectile, spark and indicator textures are white and grey with
alpha: the renderer tints them with the channel colour.
"""

import math

from textures import Canvas, fill_rect, grain, shade

BLUE = (0x05, 0x82, 0xFF)
ORANGE = (0xFF, 0xB0, 0x06)

BODY = {
    "def": (205, 208, 214),
    "coop_a": (150, 198, 240),
    "coop_b": (240, 218, 92),
    "self": (240, 150, 200),
}
TIP = {"blue": BLUE, "orange": ORANGE}


def portal_gun(body, tip):
    """A hand-held emitter pointing up and right: a rounded body with a dark
    grip below, two dark bands, a small side vent and a glowing tip."""
    c = Canvas()
    for i in range(8):
        x, y = 4 + i, 11 - i
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            c.set(x + dx, y + dy, shade(body, grain(x + dx, y + dy, 77) * 8))
    # lit upper edge and shaded lower edge of the body
    for i in range(8):
        c.set(4 + i, 10 - i, shade(body, 28))
        c.set(5 + i, 12 - i, shade(body, -40))
    # dark bands across the body
    for i in (2, 5):
        c.set(4 + i, 11 - i, (70, 74, 84))
        c.set(5 + i, 11 - i, (70, 74, 84))
    # grip
    fill_rect(c, 3, 12, 2, 3, (58, 60, 68))
    c.set(3, 12, (86, 88, 98))
    # vent
    c.set(7, 7, (70, 74, 84))
    # glowing tip: bright core, saturated ring
    glow = shade(tip, 0)
    c.set(12, 3, glow)
    c.set(13, 2, (255, 255, 255))
    c.set(12, 2, glow)
    c.set(13, 3, glow)
    c.set(14, 2, shade(tip, -70))
    c.set(13, 1, shade(tip, -70))
    c.outline((30, 32, 38))
    return c


def _item(channel, colour):
    return lambda: portal_gun(BODY[channel], TIP[colour])


def _oval(c, y0, height, rim_only=False, inside=None, frame=0):
    """Draws a portal oval in the cell of the canvas that starts at row y0."""
    width = c.width
    cx = (width - 1) / 2.0
    cy = y0 + (height - 1) / 2.0
    for y in range(y0, y0 + height):
        for x in range(width):
            nx = (x - cx) / (width / 2.0)
            ny = (y - cy) / (height / 2.0)
            d = math.sqrt(nx * nx + ny * ny)
            if d > 1.0:
                continue
            if d > 0.78:
                shade_value = 255 - int((d - 0.78) * 150)
                c.set(x, y, (shade_value, shade_value, shade_value, 255))
            elif not rim_only:
                if inside is None:
                    c.set(x, y, (210, 210, 210, 90))
                else:
                    c.set(x, y, inside(nx, ny, d, frame))


def portal_unlinked():
    """A closed oval: a bright rim around a dim, empty inside."""
    c = Canvas(16, 32)
    _oval(c, 0, 32)
    return c


def _swirl(nx, ny, d, frame):
    angle = math.atan2(ny, nx) + frame * (math.pi / 4.0)
    wave = 0.5 + 0.5 * math.sin(3.0 * angle + 7.0 * d)
    value = int(120 + 120 * wave * (1.0 - 0.3 * d))
    alpha = int(150 + 90 * wave)
    return (value, value, value, alpha)


def portal_linked():
    """Eight frames of 16 x 32, stacked: the rim with a swirl that turns by
    an eighth of a turn per frame, so the eight frames loop."""
    c = Canvas(16, 256)
    for frame in range(8):
        _oval(c, frame * 32, 32, inside=_swirl, frame=frame)
    return c


def portal_outline():
    """The rim only, for the outline seen through walls."""
    c = Canvas(16, 32)
    _oval(c, 0, 32, rim_only=True)
    return c


def projectile():
    """A soft ball: opaque white core fading to transparent grey."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 7.5
            if d > 1.0:
                continue
            value = int(255 - 60 * d)
            alpha = int(255 * (1.0 - d * d))
            c.set(x, y, (value, value, value, alpha))
    return c


def _spark(index):
    def draw():
        c = Canvas(8, 8)
        # a four-point star that shrinks and dims over the four frames
        reach = 3 - index
        alpha = 255 - 50 * index
        c.set(3, 3, (255, 255, 255, alpha))
        c.set(4, 3, (255, 255, 255, alpha))
        c.set(3, 4, (255, 255, 255, alpha))
        c.set(4, 4, (255, 255, 255, alpha))
        for k in range(1, reach + 1):
            tone = (235 - 25 * k, 235 - 25 * k, 235 - 25 * k, max(0, alpha - 40 * k))
            c.set(3 - k, 3, tone)
            c.set(3 - k, 4, tone)
            c.set(4 + k, 3, tone)
            c.set(4 + k, 4, tone)
            c.set(3, 3 - k, tone)
            c.set(4, 3 - k, tone)
            c.set(3, 4 + k, tone)
            c.set(4, 4 + k, tone)
        return c
    return draw


def _indicator(side, full):
    """A bracket left or right of the crosshair, filled or only outlined."""
    def draw():
        c = Canvas(32, 32)
        # bracket as a band of arc points around the centre, on one side
        sign = -1 if side == "left" else 1
        for y in range(32):
            for x in range(32):
                dx = (x - 15.5) * sign
                dy = y - 15.5
                d = math.hypot(dx, dy)
                if dx < 4 or d < 9 or d > 14:
                    continue
                if abs(dy) > 11:
                    continue
                edge = d < 10 or d > 13 or dx < 5
                if full:
                    c.set(x, y, (255, 255, 255, 255) if not edge else (200, 200, 200, 255))
                elif edge:
                    c.set(x, y, (230, 230, 230, 255))
        return c
    return draw


TEXTURES = {}
for _channel in BODY:
    for _colour in TIP:
        TEXTURES[f"item/portal_gun_{_channel}_{_colour}.png"] = _item(_channel, _colour)
TEXTURES.update({
    "entity/portalgun/portal_unlinked.png": portal_unlinked,
    "entity/portalgun/portal_linked.png": portal_linked,
    "entity/portalgun/portal_outline.png": portal_outline,
    "entity/portalgun/projectile.png": projectile,
})
for _i in range(4):
    TEXTURES[f"particle/portal_spark_{_i}.png"] = _spark(_i)
for _side in ("left", "right"):
    for _full, _name in ((True, "full"), (False, "empty")):
        TEXTURES[f"gui/portalgun/indicator_{_side}_{_name}.png"] = _indicator(_side, _full)
