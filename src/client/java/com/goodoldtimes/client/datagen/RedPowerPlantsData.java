package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of RedPower 2's plants, added from {@link RedPowerData}. */
final class RedPowerPlantsData {
	private RedPowerPlantsData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
	}
}
