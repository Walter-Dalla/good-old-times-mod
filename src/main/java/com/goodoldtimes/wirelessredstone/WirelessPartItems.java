package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.minecraft.world.item.Item;

/** The items of the wireless parts, in the order of the creative tab. */
public final class WirelessPartItems {
	public static final WirelessPartItem WIRELESS_TRANSMITTER = CoreItems.register("wireless_transmitter", properties -> new WirelessPartItem(properties, PartRule.TRANSMITTER), new Item.Properties());
	public static final WirelessPartItem WIRELESS_RECEIVER = CoreItems.register("wireless_receiver", properties -> new WirelessPartItem(properties, PartRule.RECEIVER), new Item.Properties());
	public static final WirelessPartItem WIRELESS_JAMMER = CoreItems.register("wireless_jammer", properties -> new WirelessPartItem(properties, PartRule.JAMMER), new Item.Properties());

	private WirelessPartItems() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, WIRELESS_TRANSMITTER, WIRELESS_RECEIVER, WIRELESS_JAMMER);
	}
}
