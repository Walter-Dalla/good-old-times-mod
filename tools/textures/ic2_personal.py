"""Textures of IndustrialCraft 2's personal area: the personal safe's faces
(front, side and top; the orientable cube written by Ic2PersonalData reads
block/personal_safe_front.png, block/personal_safe_side.png and
block/personal_safe_top.png) and the coin; the trade-o-mat's faces (the same
orientable cube, block/trade_o_mat_front.png, _side and _top) and its two
screens.

Original art drawn here; the file names are the ids the models of
Ic2PersonalData reference. The screen coordinates are the ones of
TradeOMatMenu (slots) and TradeOMatScreen (texts): change them together.
"""

from textures import Canvas, fill_rect, grain, shade
from textures.ic2_machines import machine_casing
from textures.ironchests import chest_screen, slot_frame, slot_positions

SAFE_SEED = 170
DOOR = (96, 100, 108)
DIAL = (196, 200, 208)
HANDLE = (60, 62, 68)
BOLT = (120, 124, 132)


def safe_front():
    """The steel casing with a heavy door: a raised plate, a round dial on the
    left half and a lever handle on the right, hinge bolts on the left edge."""
    c = machine_casing("steel", SAFE_SEED)
    fill_rect(c, 3, 3, 10, 10, DOOR)
    c.hline(3, 12, 3, shade(DOOR, 30))
    c.vline(3, 3, 12, shade(DOOR, 30))
    c.hline(3, 12, 12, shade(DOOR, -35))
    c.vline(12, 3, 12, shade(DOOR, -35))
    # the dial
    fill_rect(c, 5, 6, 3, 4, DIAL)
    fill_rect(c, 4, 7, 5, 2, DIAL)
    c.set(6, 7, shade(DIAL, -70))
    c.set(6, 8, shade(DIAL, -40))
    # the handle
    c.vline(10, 6, 9, HANDLE)
    c.set(9, 6, HANDLE)
    c.set(9, 9, HANDLE)
    # hinge bolts
    for y in (4, 11):
        c.set(2, y, BOLT)
    return c


def safe_side():
    """The steel casing crossed by two reinforcing bands."""
    c = machine_casing("steel", SAFE_SEED + 1)
    for y in (5, 10):
        c.hline(1, 14, y, shade(DOOR, -10))
        c.hline(1, 14, y + 1, shade(DOOR, -45))
    return c


def safe_top():
    """The steel casing with one band across, seen from above."""
    c = machine_casing("steel", SAFE_SEED + 2)
    c.vline(7, 1, 14, shade(DOOR, -10))
    c.vline(8, 1, 14, shade(DOOR, -45))
    return c


COIN = (176, 182, 190)
COIN_RIM = (96, 100, 108)


def coin():
    """A round refined iron coin, lit from the top left, with a raised rim and
    a stamped bar in the middle."""
    c = Canvas()
    centre = 7.5
    for y in range(16):
        for x in range(16):
            d = ((x - centre) ** 2 + (y - centre) ** 2) ** 0.5
            if d > 6.0:
                continue
            light = int((centre - x + centre - y) * 3)
            if d > 4.8:
                c.set(x, y, shade(COIN, light + 10))
            else:
                c.set(x, y, shade(COIN, light // 2 + grain(x, y, SAFE_SEED + 3) * 5 - 12))
    fill_rect(c, 6, 5, 4, 1, shade(COIN, 25))
    fill_rect(c, 7, 6, 2, 4, shade(COIN, 25))
    fill_rect(c, 6, 10, 4, 1, shade(COIN, 25))
    c.outline(COIN_RIM)
    return c


# ------------------------------------------------ IC2: trade-o-mat faces

TRADE_SEED = 180
PANEL_GLASS = (40, 70, 52)
PANEL_LIT = (120, 210, 140)
SLOT_MOUTH = (34, 36, 40)
BRASS = (200, 170, 80)


def trade_front():
    """The steel casing as a vending front: a green glass panel at the top
    showing a coin going over to a box, a coin slit under it on the left and a
    dark tray to take the goods at the bottom."""
    c = machine_casing("steel", TRADE_SEED)
    fill_rect(c, 3, 2, 10, 6, PANEL_GLASS)
    c.hline(3, 12, 2, shade(PANEL_GLASS, -20))
    # a coin, an arrow, a box
    fill_rect(c, 4, 4, 2, 2, PANEL_LIT)
    c.hline(7, 9, 5, PANEL_LIT)
    c.set(9, 4, PANEL_LIT)
    fill_rect(c, 10, 4, 2, 2, PANEL_LIT)
    # the coin slit, in a brass plate
    fill_rect(c, 3, 9, 3, 3, BRASS)
    c.vline(4, 9, 11, SLOT_MOUTH)
    # the goods tray
    fill_rect(c, 7, 10, 6, 3, SLOT_MOUTH)
    c.hline(7, 12, 13, shade(DOOR, 30))
    return c


def trade_side():
    """The steel casing with one reinforcing band, as the safe's sides."""
    c = machine_casing("steel", TRADE_SEED + 1)
    c.hline(1, 14, 7, shade(DOOR, -10))
    c.hline(1, 14, 8, shade(DOOR, -45))
    return c


def trade_top():
    """The steel casing, plain, seen from above."""
    return machine_casing("steel", TRADE_SEED + 2)


# ------------------------------------------------ IC2: trade-o-mat screens

# The slots of TradeOMatMenu, as (x, y) of the item, in the order demand, offer,
# payment, goods; the texts of TradeOMatScreen sit on the plain panel beside them.
OWNER_SLOTS = ((24, 17), (24, 53), (80, 17), (80, 53))
CUSTOMER_SLOTS = ((50, 19), (50, 38), (143, 17), (143, 53))
SCREEN = (176, 166)
DISPLAY_FILL = (160, 156, 120)
TRADE_ARROW = (139, 139, 139)


def down_arrow(c, x, y):
    """An arrow pointing down between two stacked slots, x the left edge of the
    upper slot's item and y the first pixel below its frame."""
    centre = x + 8
    for dx in range(-1, 2):
        c.vline(centre + dx, y + 2, y + 9, TRADE_ARROW)
    for i in range(5):
        c.hline(centre - 4 + i, centre + 4 - i, y + 10 + i, TRADE_ARROW)


def display_frame(c, x, y):
    """A slot frame whose inside is tinted: a sample the customer only looks at."""
    slot_frame(c, x, y)
    fill_rect(c, x, y, 16, 16, DISPLAY_FILL)


def trade_screen(slots, display):
    width, height = SCREEN
    assert slot_positions(0, 0, width, height)[0] == (8, 84), "the chest screen's inventory moved"
    c = chest_screen(0, 0, width, height)
    for index, (x, y) in enumerate(slots):
        if display and index < 2:
            display_frame(c, x, y)
        else:
            slot_frame(c, x, y)
    px, py = slots[2]
    gx, gy = slots[3]
    assert gx == px and gy - py == 36, "payment and goods are not stacked one slot apart"
    down_arrow(c, px, py + 17)
    return c


def trade_o_mat_owner_screen():
    """The owner's screen: the demand and offer samples on the left, payment
    over goods in the middle with an arrow between them."""
    return trade_screen(OWNER_SLOTS, False)


def trade_o_mat_customer_screen():
    """The customer's screen: the two samples tinted (shown, never taken) by
    their labels, payment over goods on the right with an arrow between them."""
    return trade_screen(CUSTOMER_SLOTS, True)


TEXTURES = {
    "gui/container/trade_o_mat_owner.png": trade_o_mat_owner_screen,
    "gui/container/trade_o_mat_customer.png": trade_o_mat_customer_screen,
    "block/trade_o_mat_front.png": trade_front,
    "block/trade_o_mat_side.png": trade_side,
    "block/trade_o_mat_top.png": trade_top,
    "item/coin.png": coin,
    "block/personal_safe_front.png": safe_front,
    "block/personal_safe_side.png": safe_side,
    "block/personal_safe_top.png": safe_top,
}
