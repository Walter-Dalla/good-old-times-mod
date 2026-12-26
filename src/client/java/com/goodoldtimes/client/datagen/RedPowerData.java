package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of RedPower 2: one class per area, all added from here. */
final class RedPowerData {
	private RedPowerData() {
	}

	/** Worldgen of every area that has some; called only from the static initializer of {@link CoreData}. */
	static void worldgen() {
		RedPowerOresData.worldgen();
		RedPowerStoneData.worldgen();
		RedPowerPlantsData.worldgen();
		RedPowerToolsData.worldgen();
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		RedPowerMaterialsData.addProviders(pack);
		RedPowerOresData.addProviders(pack);
		RedPowerStoneData.addProviders(pack);
		RedPowerPlantsData.addProviders(pack);
		RedPowerToolsData.addProviders(pack);
		RedPowerPaintData.addProviders(pack);
		RedPowerAlloyData.addProviders(pack);
		RedPowerLampsData.addProviders(pack);
		RedPowerLightingData.addProviders(pack);
		RedPowerTweaksData.addProviders(pack);
		RedPowerMicroData.addProviders(pack);
		RedPowerSawsData.addProviders(pack);
		RedPowerCuttingData.addProviders(pack);
		RedPowerHandToolsData.addProviders(pack);
		RedPowerBenchData.addProviders(pack);
		RedPowerLogicPartsData.addProviders(pack);
		RedPowerWiringData.addProviders(pack);
		RedPowerLogicData.addProviders(pack);
		RedPowerTubesData.addProviders(pack);
		RedPowerMachinesData.addProviders(pack);
		RedPowerControlData.addProviders(pack);
	}
}
