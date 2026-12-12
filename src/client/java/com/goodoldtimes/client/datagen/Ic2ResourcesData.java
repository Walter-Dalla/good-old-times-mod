package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of the IndustrialCraft 2 resources (ores, rubber tree); called from {@link Ic2Data#addProviders}. */
final class Ic2ResourcesData {
	private Ic2ResourcesData() {
	}

	/**
	 * Queues the IndustrialCraft 2 worldgen through {@link CoreData#features}, {@link CoreData#placedFeatures}
	 * and {@link CoreData#biomeModifiers}; called only from the static initializer of {@link CoreData}.
	 */
	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
	}
}
