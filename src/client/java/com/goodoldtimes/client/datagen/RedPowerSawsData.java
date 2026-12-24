package com.goodoldtimes.client.datagen;

import com.goodoldtimes.redpower.RedPowerSaws;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

/** Data of RedPower 2's saws, added from {@link RedPowerData}. */
final class RedPowerSawsData {
	private RedPowerSawsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	/** Held as the fishing rod is, the other way round from a sword: 1.2.5 turned both with the same flag. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerSaws.IRON_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.RUBY_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.EMERALD_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.SAPPHIRE_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.DIAMOND_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower saws models";
		}
	}
}
