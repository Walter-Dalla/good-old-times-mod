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
		Ee2EnergyData.addProviders(pack);
		Ee2MachinesData.addProviders(pack);
		Ee2PedestalData.addProviders(pack);
		Ee2TorchData.addProviders(pack);
		Ee2NovaData.addProviders(pack);
		Ee2ToolsData.addProviders(pack);
		Ee2ArmorData.addProviders(pack);
		Ee2ElementsData.addProviders(pack);
		Ee2RingsData.addProviders(pack);
		Ee2DevicesData.addProviders(pack);
	}
}
