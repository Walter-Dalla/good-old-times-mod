package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registers the tools and the module items of Logistics Pipes. */
public final class LogisticsItems {
	/** Opens the statistics of a pipe. */
	public static final Item NETWORK_MONITOR = CoreItems.register("logistics_network_monitor", Item::new, new Item.Properties());
	/** Orders items from a distance. */
	public static final Item REMOTE_ORDERER = CoreItems.register("logistics_remote_orderer", Item::new, new Item.Properties());

	private LogisticsItems() {
	}

	/** Called from {@code LogisticsPipes.register()}, after the pipes. */
	public static void register() {
		CoreCreativeTab.add(NETWORK_MONITOR, REMOTE_ORDERER);
	}
}
