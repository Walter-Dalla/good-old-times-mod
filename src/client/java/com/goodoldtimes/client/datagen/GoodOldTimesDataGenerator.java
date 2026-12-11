package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * The {@code fabric-datagen} entrypoint: {@code ./gradlew runDatagen} writes into
 * {@code src/main/generated}. Each recreated mod adds its providers to the pack here.
 */
public class GoodOldTimesDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		pack.addProvider(CoreItemTags::new);
		pack.addProvider(CoreModels::new);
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

	private static final class CoreItemTags extends FabricTagsProvider.ItemTagsProvider {
		CoreItemTags(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			builder(CoreTags.SILVER_INGOTS)
					.add(BuiltInRegistries.ITEM.getResourceKey(CoreItems.SILVER_INGOT).orElseThrow());
		}
	}

	private static final class CoreModels extends FabricModelProvider {
		CoreModels(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(CoreItems.SILVER_INGOT, ModelTemplates.FLAT_ITEM);
		}
	}
}
