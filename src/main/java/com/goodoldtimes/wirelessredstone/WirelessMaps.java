package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Wireless Redstone: the wireless map. */
public final class WirelessMaps {
	public static final Item WIRELESS_MAP = CoreItems.register("wireless_map", WirelessMapItem::new, new Item.Properties().stacksTo(1));

	private WirelessMaps() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, WIRELESS_MAP);
		MapNodes.register();
	}
}
