package com.goodoldtimes.client.datagen;

import com.goodoldtimes.redpower.RedPowerLogicParts;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

/** Data of RedPower logic parts: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerLogicParts}. */
final class RedPowerLogicPartsData {
	private RedPowerLogicPartsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerLogicParts.STONE_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_ANODE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_CATHODE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_POINTER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_REDWIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.PLATE_ASSEMBLY, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.SILICON_CHIP, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.TAINTED_SILICON_CHIP, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_BUNDLE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower logic parts models";
		}
	}
}
