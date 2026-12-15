package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.world.PaintRule;

import net.minecraft.world.item.Item;

/** Registration of the RedPower 2 paint area; the creative tab lists the items in this order. */
public final class RedPowerPaint {
	/** Draws copper and iron into fine wire. */
	public static final CraftToolItem DIAMOND_DRAWPLATE = CoreItems.register("diamond_drawplate",
			properties -> new CraftToolItem(properties, PaintRule.DRAWPLATE_USES), new Item.Properties());
	/** Cards wool into string. */
	public static final CraftToolItem WOOL_CARD = CoreItems.register("wool_card",
			properties -> new CraftToolItem(properties, PaintRule.WOOL_CARD_USES), new Item.Properties());

	private RedPowerPaint() {
	}

	static void register() {
		CoreCreativeTab.add(DIAMOND_DRAWPLATE, WOOL_CARD);
	}
}
