package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of Logistics Pipes; delegates to the blocks and the items classes. */
final class LogisticsPipesData {
	private LogisticsPipesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		LogisticsBlocksData.addProviders(pack);
		LogisticsItemsData.addProviders(pack);
	}
}
