"""The two screens of IndustrialCraft 2's trade-o-mat. The faces of the trade-o-mat and the personal
safe and the coin are cut from the original sheets (tools/tables/sprites/texb.json).

The screen coordinates are the ones of TradeOMatMenu (slots) and TradeOMatScreen
(texts): change them together.
"""

from textures import fill_rect
from textures.ironchests import chest_screen, slot_frame, slot_positions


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
}
