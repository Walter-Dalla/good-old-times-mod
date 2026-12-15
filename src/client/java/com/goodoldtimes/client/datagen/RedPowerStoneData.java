package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of RedPower 2's marble, basalt and volcano, added from {@link RedPowerData}. */
final class RedPowerStoneData {
	private RedPowerStoneData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
	}
}
