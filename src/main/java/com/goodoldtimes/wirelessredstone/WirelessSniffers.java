package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Wireless Redstone: the two sniffers, with what their screen receives. */
public final class WirelessSniffers {
	public static final Item WIRELESS_SNIFFER = CoreItems.register("wireless_sniffer", properties -> new SnifferItem(properties, false),
			new Item.Properties().stacksTo(1));
	public static final Item PRIVATE_SNIFFER = CoreItems.register("private_sniffer", properties -> new SnifferItem(properties, true),
			new Item.Properties().stacksTo(1));

	private WirelessSniffers() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, WIRELESS_SNIFFER, PRIVATE_SNIFFER);
		SnifferPayloads.register();
	}
}
