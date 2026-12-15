package com.goodoldtimes.client.datagen;

import com.goodoldtimes.redpower.RedPowerMaterials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

/** Data of RedPower materials: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerMaterials}. */
final class RedPowerMaterialsData {
	private RedPowerMaterialsData() {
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
			generators.generateFlatItem(RedPowerMaterials.RED_ALLOY_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLUE_ALLOY_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BRASS_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILICON_BOULE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILICON_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLUE_DOPED_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.RED_DOPED_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.TINPLATE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.FINE_COPPER_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.FINE_IRON_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILVER_NUGGET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.TIN_NUGGET, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower materials models";
		}
	}
}
