package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Data of Wireless Redstone: one class per area, all added from here. */
final class WirelessRedstoneData {
	private WirelessRedstoneData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		WirelessItemsData.addProviders(pack);
		WirelessFrequencyData.addProviders(pack);
		WirelessDevicesData.addProviders(pack);
		WirelessSniffersData.addProviders(pack);
		WirelessMapsData.addProviders(pack);
		WirelessEntitiesData.addProviders(pack);
		WirelessPartsData.addProviders(pack);
	}
}
