package com.goodoldtimes.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

import net.minecraft.core.RegistrySetBuilder;

/**
 * The {@code fabric-datagen} entrypoint: {@code ./gradlew runDatagen} writes into
 * {@code src/main/generated}. Each recreated mod adds its providers to the pack here, each provider
 * with its own name; block and item tags go through {@link CoreData}, the only tag writer.
 */
public class GoodOldTimesDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		CoreData.addProviders(pack);
		IronChestsData.addProviders(pack);
		Ic2Data.addProviders(pack);
		AdvancedMachinesData.addProviders(pack);
		CompactSolarsData.addProviders(pack);
		BuildCraftData.addProviders(pack);
		LogisticsPipesData.addProviders(pack);
		ForestryData.addProviders(pack);
		RedPowerData.addProviders(pack);
		WirelessRedstoneData.addProviders(pack);
		EnderStorageData.addProviders(pack);
		PortalGunData.addProviders(pack);
		MusicBoxData.addProviders(pack);
		Ee2Data.addProviders(pack);
	}

	/**
	 * The worldgen registries the datagen writes (features, placed features, biome modifiers, enchantments),
	 * all through {@link CoreData}'s queues. Fabric may call this before {@link #onInitializeDataGenerator}.
	 */
	@Override
	public void buildRegistry(RegistrySetBuilder builder) {
		CoreData.buildRegistry(builder);
	}
}
