"""Textures of the Portal Gun devices: the block faces, the item icons and the
worn layer of the fall boots.

Original art drawn here by code; nothing is read from the original mod, and no
logo, character or mark of the third-party game is drawn: a plain industrial
test-lab look (light grey panels, dark frames, blue and orange accents). The
palette of the gun's own textures is reused.
"""

import math

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_armor import _humanoid, _plate
from textures.portalgun import BLUE, ORANGE

PANEL = (196, 200, 206)
DARK = (52, 56, 64)
FRAME = (86, 90, 100)
WHITE = (236, 238, 242)
PALE_BLUE = (170, 214, 255)
RED = (214, 44, 40)
PINK = (240, 150, 200)
GLASS = (150, 200, 235)
GREEN = (70, 190, 110)
LAMP_OFF = (28, 44, 92)


def _panel(color, seed, edge=-40, size=16):
    """A grained flat panel with a darker one-pixel edge."""
    c = Canvas(size, size)
    for y in range(size):
        for x in range(size):
            border = x in (0, size - 1) or y in (0, size - 1)
            c.set(x, y, shade(color, grain(x, y, seed) * 8 + (edge if border else 0)))
    return c


def _disc(c, cx, cy, radius, color):
    """A filled circle, centre at (cx, cy) in pixel-centre coordinates."""
    for y in range(c.height):
        for x in range(c.width):
            if math.hypot(x - cx, y - cy) <= radius:
                c.set(x, y, color)


def _ring(c, cx, cy, outer, inner, color):
    for y in range(c.height):
        for x in range(c.width):
            d = math.hypot(x - cx, y - cy)
            if inner <= d <= outer:
                c.set(x, y, color)


def _front(base, seed, nozzle_ring, nozzle):
    """A panel with a round nozzle: a dark ring around a coloured centre."""
    c = _panel(base, seed)
    _disc(c, 7.5, 7.5, 5.2, DARK)
    _ring(c, 7.5, 7.5, 5.2, 4.3, nozzle_ring)
    _disc(c, 7.5, 7.5, 3.6, nozzle)
    c.set(6, 6, shade(nozzle, 70))
    return c


def dissolving_field_emitter():
    """A dark post with a pale blue slit down its middle."""
    c = _panel(DARK, 201, edge=-18)
    fill_rect(c, 7, 1, 2, 14, PALE_BLUE)
    c.vline(6, 1, 14, shade(DARK, -20))
    c.vline(9, 1, 14, shade(DARK, -20))
    fill_rect(c, 2, 0, 12, 1, shade(DARK, 30))
    fill_rect(c, 2, 15, 12, 1, shade(DARK, 30))
    return c


def dissolving_field():
    """A mostly transparent pale blue veil (alpha about 25%) with a few brighter flecks."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, (*PALE_BLUE, 64))
    for x, y in ((2, 3), (9, 1), (13, 6), (5, 9), (11, 12), (3, 14), (8, 6)):
        c.set(x, y, (225, 242, 255, 150))
    return c


def _plate_block(raised):
    c = _panel(PANEL, 211, edge=-60)
    fill_rect(c, 1, 1, 14, 1, shade(PANEL, 26))
    _disc(c, 7.5, 7.5, 5.8, shade(DARK, -10))
    _disc(c, 7.5, 7.5, 4.8, (96, 118, 146) if raised else DARK)
    _ring(c, 7.5, 7.5, 5.8, 5.0, FRAME)
    if raised:
        c.set(5, 5, (190, 214, 240))
        c.set(6, 5, (190, 214, 240))
    return c


def launch_plate():
    return _plate_block(False)


def launch_plate_raised():
    return _plate_block(True)


def _indicator_block(lamp):
    c = _panel(FRAME, 215, edge=-30)
    fill_rect(c, 3, 3, 10, 10, DARK)
    fill_rect(c, 4, 4, 8, 8, lamp)
    c.hline(4, 11, 4, shade(lamp, 40))
    c.vline(4, 4, 11, shade(lamp, 24))
    return c


def signal_indicator_off():
    return _indicator_block(LAMP_OFF)


def signal_indicator_on():
    return _indicator_block(ORANGE)


def cube_vent_side():
    """A tube with a ring around its middle."""
    c = _panel((150, 156, 166), 221, edge=-30)
    for y in (6, 9):
        c.hline(0, 15, y, DARK)
    fill_rect(c, 0, 7, 16, 2, shade(PANEL, 20))
    return c


def cube_vent_top():
    """A plain cap."""
    c = _panel((168, 174, 184), 222, edge=-34)
    _ring(c, 7.5, 7.5, 5.5, 4.6, FRAME)
    return c


def cube_vent_bottom():
    """A closed iris: dark blades meeting at the centre."""
    c = _panel(DARK, 223, edge=-10)
    _disc(c, 7.5, 7.5, 6.4, (74, 78, 90))
    for i in range(6):
        angle = i * math.pi / 3.0
        for r in range(1, 7):
            c.set(int(round(7.5 + math.cos(angle) * r)), int(round(7.5 + math.sin(angle) * r)), shade(DARK, -20))
    _ring(c, 7.5, 7.5, 6.4, 5.6, (130, 136, 148))
    return c


def pellet_launcher_side():
    return _panel(PANEL, 231)


def pellet_launcher_front():
    return _front(PANEL, 232, FRAME, (60, 64, 76))


def pellet_launcher_back():
    c = _panel(shade(PANEL, -24), 233)
    _disc(c, 7.5, 7.5, 2.4, DARK)
    return c


def pellet_catcher_side():
    return _panel(PANEL, 234)


def pellet_catcher_front():
    return _front(PANEL, 235, FRAME, (60, 64, 76))


def pellet_catcher_front_on():
    return _front(PANEL, 235, FRAME, ORANGE)


def heat_beam_emitter_side():
    return _panel(shade(PANEL, -12), 241)


def heat_beam_emitter_front():
    return _front(shade(PANEL, -12), 242, DARK, RED)


def heat_beam_receiver_side():
    return _panel(shade(PANEL, -12), 243)


def heat_beam_receiver_front():
    return _front(shade(PANEL, -12), 244, DARK, (62, 36, 40))


def heat_beam_receiver_front_on():
    return _front(shade(PANEL, -12), 244, DARK, (255, 110, 70))


def heat_beam_sensor_side():
    return _panel(shade(PANEL, -12), 245)


def heat_beam_sensor_front():
    return _front(shade(PANEL, -12), 246, DARK, (62, 36, 40))


def heat_beam_sensor_front_on():
    return _front(shade(PANEL, -12), 246, DARK, (255, 150, 70))


def test_checkpoint_top():
    """A floor tile with a plain green ring."""
    c = _panel((176, 182, 190), 251, edge=-50)
    _ring(c, 7.5, 7.5, 5.8, 4.2, GREEN)
    return c


def test_checkpoint_side():
    return _panel((150, 156, 166), 252, edge=-40)


def test_checkpoint_bottom():
    return _panel(shade(DARK, 10), 253, edge=-14)


def _cube_face(circle, centre=None):
    """A grey cube face with a framed circle."""
    c = _panel((172, 178, 188), 261, edge=-50)
    fill_rect(c, 1, 1, 14, 1, shade(PANEL, 30))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.set(x, y, FRAME)
    _disc(c, 7.5, 7.5, 5.6, FRAME)
    _disc(c, 7.5, 7.5, 4.4, circle)
    if centre is not None:
        _disc(c, 7.5, 7.5, 2.4, centre)
    c.set(6, 6, shade(circle, 50))
    return c


def weight_cube():
    return _cube_face((128, 134, 146))


def friendly_cube():
    return _cube_face(PINK)


def prism_cube():
    """The face with a glass centre."""
    return _cube_face((120, 128, 144), GLASS)


def prism_cube_lens():
    """The face with a round lens."""
    c = _cube_face((120, 128, 144))
    _disc(c, 7.5, 7.5, 3.6, (40, 52, 80))
    _ring(c, 7.5, 7.5, 3.6, 2.8, (200, 226, 250))
    c.set(6, 6, (255, 255, 255))
    return c


def test_radio_front():
    """A small grey box with a dial."""
    c = _panel((156, 162, 172), 271, edge=-50)
    _disc(c, 7.5, 7.5, 4.6, DARK)
    _disc(c, 7.5, 7.5, 3.6, (200, 204, 212))
    for i in range(6):
        angle = -math.pi / 2 + i * math.pi / 3.0 - math.pi / 3.0
        c.set(int(round(7.5 + math.cos(angle) * 5.6)), int(round(7.5 + math.sin(angle) * 5.6)), shade(PANEL, 40))
    c.vline(7, 4, 7, DARK)
    c.vline(8, 4, 7, DARK)
    return c


def test_radio_side():
    c = _panel((156, 162, 172), 272, edge=-50)
    for y in (4, 6, 8, 10):
        c.hline(3, 12, y, shade(DARK, 20))
    return c


def test_radio_top():
    c = _panel((168, 174, 184), 273, edge=-50)
    fill_rect(c, 3, 6, 10, 4, DARK)
    return c


TEXTURES = {
    "block/dissolving_field_emitter.png": dissolving_field_emitter,
    "block/dissolving_field.png": dissolving_field,
    "block/launch_plate.png": launch_plate,
    "block/launch_plate_raised.png": launch_plate_raised,
    "block/signal_indicator_off.png": signal_indicator_off,
    "block/signal_indicator_on.png": signal_indicator_on,
    "block/cube_vent_side.png": cube_vent_side,
    "block/cube_vent_top.png": cube_vent_top,
    "block/cube_vent_bottom.png": cube_vent_bottom,
    "block/pellet_launcher_side.png": pellet_launcher_side,
    "block/pellet_launcher_front.png": pellet_launcher_front,
    "block/pellet_launcher_back.png": pellet_launcher_back,
    "block/pellet_catcher_side.png": pellet_catcher_side,
    "block/pellet_catcher_front.png": pellet_catcher_front,
    "block/pellet_catcher_front_on.png": pellet_catcher_front_on,
    "block/heat_beam_emitter_side.png": heat_beam_emitter_side,
    "block/heat_beam_emitter_front.png": heat_beam_emitter_front,
    "block/heat_beam_receiver_side.png": heat_beam_receiver_side,
    "block/heat_beam_receiver_front.png": heat_beam_receiver_front,
    "block/heat_beam_receiver_front_on.png": heat_beam_receiver_front_on,
    "block/heat_beam_sensor_side.png": heat_beam_sensor_side,
    "block/heat_beam_sensor_front.png": heat_beam_sensor_front,
    "block/heat_beam_sensor_front_on.png": heat_beam_sensor_front_on,
    "block/test_checkpoint_top.png": test_checkpoint_top,
    "block/test_checkpoint_side.png": test_checkpoint_side,
    "block/test_checkpoint_bottom.png": test_checkpoint_bottom,
    "block/weight_cube.png": weight_cube,
    "block/friendly_cube.png": friendly_cube,
    "block/prism_cube.png": prism_cube,
    "block/prism_cube_lens.png": prism_cube_lens,
    "block/test_radio_side.png": test_radio_side,
    "block/test_radio_front.png": test_radio_front,
    "block/test_radio_top.png": test_radio_top,
}


def _ellipse(c, cx, cy, rx, ry, color):
    for y in range(c.height):
        for x in range(c.width):
            if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                c.set(x, y, color)


def portal_spawner_icon():
    """A small frame with a blue corner above and an orange corner below."""
    c = Canvas()
    fill_rect(c, 2, 2, 12, 12, FRAME)
    fill_rect(c, 4, 4, 8, 8, DARK)
    fill_rect(c, 2, 2, 4, 4, BLUE)
    fill_rect(c, 10, 10, 4, 4, ORANGE)
    c.set(3, 3, shade(BLUE, 60))
    c.set(11, 11, shade(ORANGE, 40))
    c.outline((26, 28, 34))
    return c


def pedestal_icon():
    """A short white column with a dark clamp."""
    c = Canvas()
    fill_rect(c, 5, 2, 6, 11, WHITE)
    c.vline(5, 2, 12, shade(WHITE, 16))
    c.vline(10, 2, 12, shade(WHITE, -46))
    fill_rect(c, 4, 6, 8, 3, DARK)
    c.hline(4, 11, 6, FRAME)
    fill_rect(c, 3, 13, 10, 1, FRAME)
    c.outline((30, 32, 40))
    return c


def _boot(c, dx):
    fill_rect(c, 3 + dx, 3, 4, 7, WHITE)
    c.vline(3 + dx, 3, 9, shade(WHITE, 14))
    fill_rect(c, 3 + dx, 10, 7, 2, WHITE)
    c.hline(3 + dx, 9 + dx, 11, shade(WHITE, -46))
    fill_rect(c, 3 + dx, 12, 3, 1, DARK)
    c.set(3 + dx, 13, (150, 156, 166))
    c.set(5 + dx, 13, (150, 156, 166))
    c.set(4 + dx, 12, (150, 156, 166))
    c.hline(3 + dx, 6 + dx, 3, FRAME)


def fall_boot_icon():
    """One white boot with a dark spring heel."""
    c = Canvas()
    _boot(c, 1)
    c.outline((30, 32, 40))
    return c


def fall_boots_icon():
    """The pair: two smaller boots side by side."""
    c = Canvas()
    for dx, top in ((-1, 0), (4, 2)):
        fill_rect(c, 3 + dx, 3 + top, 3, 6, WHITE)
        fill_rect(c, 3 + dx, 9 + top, 6, 2, WHITE)
        c.hline(3 + dx, 8 + dx, 10 + top, shade(WHITE, -46))
        fill_rect(c, 3 + dx, 11 + top, 2, 1, DARK)
        c.hline(3 + dx, 5 + dx, 3 + top, FRAME)
    c.outline((30, 32, 40))
    return c


def _vent_item(cube):
    c = Canvas()
    fill_rect(c, 4, 2, 8, 12, (150, 156, 166))
    c.vline(4, 2, 13, shade(PANEL, 20))
    c.vline(11, 2, 13, shade(DARK, 20))
    fill_rect(c, 4, 7, 8, 2, DARK)
    fill_rect(c, 6, 10, 4, 4, shade(cube, -50))
    fill_rect(c, 7, 11, 2, 2, cube)
    c.outline((30, 32, 40))
    return c


def _turret(eye, frame_only=False):
    c = Canvas()
    for lx, ly in ((4, 14), (8, 14), (11, 14)):
        c.vline(lx if lx != 8 else 8, 11, ly, DARK)
    c.set(3, 14, DARK)
    c.set(12, 14, DARK)
    if frame_only:
        _ellipse(c, 7.5, 6.5, 4.4, 5.2, DARK)
        _ellipse(c, 7.5, 6.5, 3.2, 4.0, (0, 0, 0, 0))
        fill_rect(c, 7, 3, 2, 8, DARK)
    else:
        _ellipse(c, 7.5, 6.5, 4.4, 5.2, WHITE)
        _ellipse(c, 9.0, 8.0, 3.2, 3.6, shade(WHITE, -40))
        c.vline(5, 3, 8, shade(WHITE, 16))
    fill_rect(c, 6, 5, 3, 3, DARK)
    c.set(7, 6, eye)
    c.set(8, 6, eye)
    c.outline((30, 32, 40))
    return c


def _disc_item(centre):
    c = Canvas()
    _disc(c, 7.5, 7.5, 6.8, (30, 30, 36))
    _ring(c, 7.5, 7.5, 5.8, 5.6, (70, 72, 82))
    _ring(c, 7.5, 7.5, 4.6, 4.4, (60, 62, 72))
    _disc(c, 7.5, 7.5, 2.6, centre)
    c.set(7, 7, (30, 30, 36))
    c.set(4, 4, (120, 124, 136))
    c.set(5, 3, (120, 124, 136))
    return c


def _boots_layer():
    """The worn layer: feet and lower legs white, the heel (back face) dark."""
    white = _plate(WHITE, 281)

    def paint(x, y, face, fx, fy, fw, fh):
        if face == "back" and fy >= fh - 3:
            return shade(DARK, grain(x, y, 282) * 6)
        return white(x, y, face, fx, fy, fw, fh)

    return _humanoid(feet=paint)


TEXTURES.update({
    "item/portal_spawner.png": portal_spawner_icon,
    "item/portal_gun_pedestal.png": pedestal_icon,
    "item/fall_boot.png": fall_boot_icon,
    "item/fall_boots.png": fall_boots_icon,
    "item/launch_plate.png": launch_plate,
    "item/dissolving_field_emitter.png": dissolving_field_emitter,
    "item/signal_indicator.png": signal_indicator_on,
    "item/weight_cube_vent.png": lambda: _vent_item((172, 178, 188)),
    "item/friendly_cube_vent.png": lambda: _vent_item(PINK),
    "item/prism_cube_vent.png": lambda: _vent_item(GLASS),
    "item/heat_beam_emitter.png": heat_beam_emitter_front,
    "item/heat_beam_receiver.png": heat_beam_receiver_front,
    "item/heat_beam_sensor.png": heat_beam_sensor_front,
    "item/guard_turret.png": lambda: _turret(RED),
    "item/singing_turret.png": lambda: _turret((140, 210, 255)),
    "item/faulty_turret.png": lambda: _turret((240, 200, 40), frame_only=True),
    "item/music_disc_closing_song.png": lambda: _disc_item(BLUE),
    "item/music_disc_radio_tune.png": lambda: _disc_item((150, 156, 166)),
    "item/music_disc_second_closing_song.png": lambda: _disc_item(ORANGE),
    "entity/equipment/humanoid/fall_boots.png": _boots_layer,
})
