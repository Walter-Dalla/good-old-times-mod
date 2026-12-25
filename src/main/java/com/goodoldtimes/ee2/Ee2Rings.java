package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.ring.HarvestRingItem;

import net.minecraft.world.item.Item;

/** Registration of the rings of Equivalent Exchange 2; each creative tab lists its items in this order. */
public final class Ee2Rings {
	public static final HarvestRingItem HARVEST_GODDESS_BAND = CoreItems.register("harvest_goddess_band", HarvestRingItem::new, new Item.Properties()
			.stacksTo(1));

	private Ee2Rings() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, HARVEST_GODDESS_BAND);
	}
}
