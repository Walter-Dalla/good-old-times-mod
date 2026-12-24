package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of Equivalent Exchange 2, one class per area. */
final class Ee2Data {
	private Ee2Data() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		Ee2MaterialsData.addProviders(pack);
		Ee2EmcData.addProviders(pack);
		Ee2KleinData.addProviders(pack);
		Ee2PowerData.addProviders(pack);
		Ee2PassiveData.addProviders(pack);
		Ee2TabletData.addProviders(pack);
		Ee2StoneData.addProviders(pack);
		Ee2ChestData.addProviders(pack);
		Ee2BagData.addProviders(pack);
	}
}
