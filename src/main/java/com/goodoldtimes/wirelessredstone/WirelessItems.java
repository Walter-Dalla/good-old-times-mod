package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of Wireless Redstone items; each creative tab lists its items in this order. */
public final class WirelessItems {
	public static final Item OBSIDIAN_STICK = CoreItems.register("obsidian_stick", Item::new, new Item.Properties());
	public static final Item STONE_BOWL = CoreItems.register("stone_bowl", Item::new, new Item.Properties());
	public static final Item RETHER_PEARL = CoreItems.register("rether_pearl", Item::new, new Item.Properties());
	public static final Item WIRELESS_TRANSCEIVER = CoreItems.register("wireless_transceiver", Item::new, new Item.Properties());
	public static final Item BLAZE_TRANSCEIVER = CoreItems.register("blaze_transceiver", Item::new, new Item.Properties());
	public static final Item RECEIVER_DISH = CoreItems.register("receiver_dish", Item::new, new Item.Properties());
	public static final Item BLAZE_RECEIVER_DISH = CoreItems.register("blaze_receiver_dish", Item::new, new Item.Properties());

	private WirelessItems() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, OBSIDIAN_STICK, STONE_BOWL, RETHER_PEARL,
				WIRELESS_TRANSCEIVER, BLAZE_TRANSCEIVER, RECEIVER_DISH, BLAZE_RECEIVER_DISH);
	}
}
